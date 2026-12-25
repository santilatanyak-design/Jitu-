package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import kotlin.math.abs
import kotlin.math.roundToInt

data class CheckoutResult(
    val orderId: String,
    val orderNumber: String,
    val downloadId: String,
    val secureUrl: String,
    val emailDeliveryId: String,
    val recipientEmail: String,
)

class JituRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val random = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun generateToken(): String {
        val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return buildString {
            append("tok_")
            repeat(24) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    private fun generateOrderNumber(): String {
        val digits = 1000 + abs(random.nextInt(8999))
        return "JD-2026-$digits"
    }

    private fun generateGatewayRef(): String {
        val digits = 100000 + abs(random.nextInt(899999))
        return "sbx_tx_$digits"
    }

    private fun buildSafeFileName(title: String): String {
        val slug = title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(64)
            .ifBlank { "jitu_digital_guide" }
        return "${slug}.pdf"
    }

    fun observePublishedCourses(): Flow<List<Course>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("courses")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Course::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "courses")
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<CustomerProfile?> = flow {
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CustomerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, "users/$userId")
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Order::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/orders")
                    }
                    throw error
                }
        )
    }

    fun observeDownloads(userId: String): Flow<List<SecureDownload>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("downloads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SecureDownload::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/downloads")
                    }
                    throw error
                }
        )
    }

    fun observeEmailDeliveries(userId: String): Flow<List<EmailDelivery>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("emailDeliveries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EmailDelivery::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/emailDeliveries")
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Bookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = error.unwrapFirestoreException()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "users/$userId/bookmarks")
                    }
                    throw error
                }
        )
    }

    suspend fun ensureCustomerProfile(
        displayName: String,
        email: String,
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Jitu Reader" }.take(100)
                val safeEmail = email.trim().ifBlank { "reader@jitudigital.com" }.take(200)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "deliveryEmail" to safeEmail,
                    "companyName" to "",
                    "autoEmailReceipts" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        deliveryEmail: String,
        companyName: String,
        autoEmailReceipts: Boolean,
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val trimmedName = displayName.trim()
            val trimmedEmail = deliveryEmail.trim()
            require(trimmedName.length in 1..100) { "Display name must be 1–100 characters." }
            require(trimmedEmail.length in 3..200 && trimmedEmail.contains("@")) { "Enter a valid delivery email." }

            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to trimmedName,
                    "deliveryEmail" to trimmedEmail,
                    "companyName" to companyName.trim().take(120),
                    "autoEmailReceipts" to autoEmailReceipts,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(course: Course, currentlySaved: Boolean): Result<Unit> {
        var path = "users/unknown/bookmarks/${course.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("bookmarks").document(course.id)
            path = ref.path
            if (currentlySaved) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "priceUsd" to course.priceUsd.coerceIn(0.0, 10000.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeSandboxCheckout(
        course: Course,
        paymentMethod: PaymentMethod,
        paymentLast4: String?,
        promoCode: String?,
        discountPercent: Double,
        recipientEmail: String,
    ): Result<CheckoutResult> {
        var path = "users/unknown/orders"
        return try {
            val uid = requireUserId()
            val safeEmail = recipientEmail.trim().take(200)
            require(safeEmail.contains("@") && safeEmail.length >= 3) { "Enter a valid delivery email address." }

            val subtotal = (course.priceUsd * 100.0).roundToInt() / 100.0
            val discount = ((subtotal * discountPercent) * 100.0).roundToInt() / 100.0
            val total = ((subtotal - discount).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0

            val userRef = db.collection("users").document(uid)
            val orderRef = userRef.collection("orders").document()
            val downloadRef = userRef.collection("downloads").document()
            val emailRef = userRef.collection("emailDeliveries").document()
            path = orderRef.path

            val orderNumber = generateOrderNumber()
            val gatewayRef = generateGatewayRef()
            val token = generateToken()
            val secureUrl = "https://downloads.jitudigital.com/s/$token"
            val expiresAt = System.currentTimeMillis() + (7L * 24L * 60L * 60L * 1000L) // 7 days
            val fileName = buildSafeFileName(course.title)

            val orderPayload = mapOf(
                "userId" to uid,
                "orderNumber" to orderNumber,
                "courseId" to course.id,
                "courseTitle" to course.title.take(140),
                "courseCategory" to course.category,
                "coverKey" to course.coverKey,
                "pageCount" to course.pageCount.coerceIn(1L, 2000L),
                "amountSubtotal" to subtotal,
                "discountAmount" to discount,
                "amountTotal" to total,
                "promoCode" to promoCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(32),
                "paymentMethod" to paymentMethod.name,
                "paymentLast4" to paymentLast4?.trim()?.takeIf { it.isNotBlank() }?.take(40),
                "gatewayRef" to gatewayRef,
                "paymentMode" to "SANDBOX_TEST",
                "status" to "PAID",
                "recipientEmail" to safeEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val downloadPayload = mapOf(
                "userId" to uid,
                "orderId" to orderRef.id,
                "orderNumber" to orderNumber,
                "courseId" to course.id,
                "courseTitle" to course.title.take(140),
                "coverKey" to course.coverKey,
                "fileName" to fileName,
                "secureToken" to token,
                "secureUrl" to secureUrl,
                "downloadCount" to 0L,
                "maxDownloads" to 5L,
                "expiresAtEpochMs" to expiresAt,
                "status" to DownloadStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val emailBody = buildString {
                append("Thank you for purchasing ${course.title} from Jitu Digital! ")
                append("Your sandbox order $orderNumber (Total: ${formatCurrency(total)}) is confirmed. ")
                append("Your personal PDF download link is active for 7 days with up to 5 downloads. ")
                append("You can also open, export, or rotate this link anytime inside your Customer Dashboard.")
            }

            val emailPayload = mapOf(
                "userId" to uid,
                "orderId" to orderRef.id,
                "orderNumber" to orderNumber,
                "courseTitle" to course.title.take(140),
                "recipientEmail" to safeEmail,
                "senderEmail" to "delivery@jitudigital.com",
                "subject" to "Your Jitu Digital PDF: ${course.title}".take(200),
                "bodyPreview" to emailBody.take(2000),
                "secureUrl" to secureUrl,
                "deliveryStatus" to DeliveryStatus.DELIVERED.name,
                "attemptNumber" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            batch.set(downloadRef, downloadPayload)
            batch.set(emailRef, emailPayload)
            batch.commit().await()

            Result.success(
                CheckoutResult(
                    orderId = orderRef.id,
                    orderNumber = orderNumber,
                    downloadId = downloadRef.id,
                    secureUrl = secureUrl,
                    emailDeliveryId = emailRef.id,
                    recipientEmail = safeEmail,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDownloadUsage(download: SecureDownload): Result<Unit> {
        var path = "users/unknown/downloads/${download.id}"
        return try {
            val uid = requireUserId()
            require(download.statusEnum == DownloadStatus.ACTIVE) { "This download link has been revoked." }
            require(download.downloadCount < download.maxDownloads) { "Download quota reached. Rotate link to continue." }
            val ref = db.collection("users").document(uid)
                .collection("downloads").document(download.id)
            path = ref.path
            ref.update(
                mapOf(
                    "downloadCount" to download.downloadCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rotateSecureLink(download: SecureDownload): Result<String> {
        var path = "users/unknown/downloads/${download.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("downloads").document(download.id)
            path = ref.path
            val newToken = generateToken()
            val newUrl = "https://downloads.jitudigital.com/s/$newToken"
            val newExpiry = System.currentTimeMillis() + (7L * 24L * 60L * 60L * 1000L)
            ref.update(
                mapOf(
                    "secureToken" to newToken,
                    "secureUrl" to newUrl,
                    "expiresAtEpochMs" to newExpiry,
                    "status" to DownloadStatus.ACTIVE.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(newUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeSecureLink(download: SecureDownload): Result<Unit> {
        var path = "users/unknown/downloads/${download.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("downloads").document(download.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to DownloadStatus.REVOKED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resendDeliveryEmail(
        delivery: EmailDelivery,
        targetEmail: String,
        latestSecureUrl: String,
        nextAttempt: Long,
    ): Result<Unit> {
        var path = "users/unknown/emailDeliveries"
        return try {
            val uid = requireUserId()
            val safeEmail = targetEmail.trim().take(200)
            require(safeEmail.contains("@") && safeEmail.length >= 3) { "Enter a valid recipient email." }
            val ref = db.collection("users").document(uid)
                .collection("emailDeliveries").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "orderId" to delivery.orderId,
                "orderNumber" to delivery.orderNumber,
                "courseTitle" to delivery.courseTitle,
                "recipientEmail" to safeEmail,
                "senderEmail" to "delivery@jitudigital.com",
                "subject" to "Resent • Your Jitu Digital PDF: ${delivery.courseTitle}".take(200),
                "bodyPreview" to "Here is a fresh copy of your secure PDF download link for order ${delivery.orderNumber}. Keep this email private — links expire after 7 days and allow up to 5 downloads.",
                "secureUrl" to latestSecureUrl,
                "deliveryStatus" to DeliveryStatus.RESENT.name,
                "attemptNumber" to nextAttempt.coerceIn(1L, 50L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishCourse(
        title: String,
        subtitle: String,
        category: CourseCategory,
        priceUsd: Double,
        pageCount: Long,
        description: String,
        coverKey: String,
    ): Result<Unit> {
        var path = "courses"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanSubtitle = subtitle.trim()
            val cleanDesc = description.trim()
            require(cleanTitle.length in 3..120) { "Title must be 3–120 characters." }
            require(cleanSubtitle.length in 3..200) { "Subtitle must be 3–200 characters." }
            require(cleanDesc.length in 10..2000) { "Description must be at least 10 characters." }
            val ref = db.collection("courses").document()
            path = ref.path
            val payload = mapOf(
                "title" to cleanTitle,
                "subtitle" to cleanSubtitle,
                "category" to category.name,
                "priceUsd" to priceUsd.coerceIn(0.0, 10000.0),
                "pageCount" to pageCount.coerceIn(1L, 2000L),
                "fileSizeMb" to ((pageCount * 0.14).coerceIn(1.0, 490.0) * 10.0).roundToInt() / 10.0,
                "edition" to "2026 Edition",
                "rating" to 4.9,
                "description" to cleanDesc,
                "modules" to listOf(
                    "01 · Foundations & Core Framework",
                    "02 · Tactical Campaign Playbook",
                    "03 · Measurement & Scaling Checklist",
                ),
                "coverKey" to coverKey,
                "featured" to false,
                "published" to true,
                "authorName" to "Jitu Nayak",
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
