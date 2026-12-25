package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogSeedData
import com.example.data.CheckoutResult
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.CustomerProfile
import com.example.data.EmailDelivery
import com.example.data.JituRepository
import com.example.data.Order
import com.example.data.PaymentMethod
import com.example.data.PdfDocumentGenerator
import com.example.data.SecureDownload
import com.example.data.UiState
import com.example.data.evaluatePromoDiscount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class StoreViewModel(
    private val repository: JituRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val isVerifiedAdmin: Boolean,
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<CourseCategory?>(null)
    val selectedCategory: StateFlow<CourseCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _lastCheckoutResult = MutableStateFlow<CheckoutResult?>(null)
    val lastCheckoutResult: StateFlow<CheckoutResult?> = _lastCheckoutResult.asStateFlow()

    val catalogCourses: StateFlow<List<Course>> = repository.observePublishedCourses()
        .map { remote ->
            val remoteIds = remote.map { it.id }.toSet()
            val merged = remote + CatalogSeedData.starterCourses.filterNot { it.id in remoteIds }
            merged
        }
        .catch { error ->
            val fsError = error.unwrapFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Using starter catalog fallback due to stream error", fsError ?: error)
            emit(CatalogSeedData.starterCourses)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = CatalogSeedData.starterCourses,
        )

    val profileState: StateFlow<UiState<CustomerProfile?>> = repository.observeProfile(currentUserId)
        .map<CustomerProfile?, UiState<CustomerProfile?>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow(error, "Unable to load customer profile") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val ordersState: StateFlow<UiState<List<Order>>> = repository.observeOrders(currentUserId)
        .map<List<Order>, UiState<List<Order>>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow(error, "Unable to load order history") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val downloadsState: StateFlow<UiState<List<SecureDownload>>> = repository.observeDownloads(currentUserId)
        .map<List<SecureDownload>, UiState<List<SecureDownload>>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow(error, "Unable to load secure download links") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val emailDeliveriesState: StateFlow<UiState<List<EmailDelivery>>> = repository.observeEmailDeliveries(currentUserId)
        .map<List<EmailDelivery>, UiState<List<EmailDelivery>>> { UiState.Success(it) }
        .catch { error -> emitErrorOrRethrow(error, "Unable to load email delivery logs") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val bookmarksState: StateFlow<UiState<Set<String>>> = repository.observeBookmarks(currentUserId)
        .map<List<com.example.data.Bookmark>, UiState<Set<String>>> { list ->
            UiState.Success(list.map { it.courseId }.toSet())
        }
        .catch { error -> emitErrorOrRethrow(error, "Unable to load saved guides") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureCustomerProfile(
                displayName = userDisplayName.ifBlank { "Jitu Reader" },
                email = userEmail.ifBlank { "reader@jitudigital.com" },
            )
        }
    }

    fun selectCategory(category: CourseCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearLastCheckoutResult() {
        _lastCheckoutResult.value = null
    }

    fun findCourseById(courseId: String): Course? =
        catalogCourses.value.firstOrNull { it.id == courseId }
            ?: CatalogSeedData.starterCourses.firstOrNull { it.id == courseId }

    fun toggleBookmark(course: Course, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(course, currentlySaved)
                .onSuccess {
                    emitToast(if (currentlySaved) "Removed from saved list" else "Saved to wishlist")
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Couldn't update bookmark")
                }
        }
    }

    fun completeCheckout(
        course: Course,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        promoInput: String,
        recipientEmail: String,
        onSuccess: (CheckoutResult) -> Unit,
    ) {
        if (_isBusy.value) return
        val (validCode, discountPercent) = evaluatePromoDiscount(promoInput)
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.completeSandboxCheckout(
                course = course,
                paymentMethod = paymentMethod,
                paymentLast4 = paymentReference,
                promoCode = validCode,
                discountPercent = discountPercent,
                recipientEmail = recipientEmail,
            )
            _isBusy.value = false
            result
                .onSuccess { checkout ->
                    _lastCheckoutResult.value = checkout
                    emitToast("Payment confirmed • PDF link emailed to ${checkout.recipientEmail}")
                    onSuccess(checkout)
                }
                .onFailure { error ->
                    emitToast(error.localizedMessage ?: "Checkout failed. Please check your details.")
                }
        }
    }

    fun generateAndTrackPdf(
        context: Context,
        download: SecureDownload,
        onFileReady: (File) -> Unit,
    ) {
        if (_isBusy.value) return
        val course = findCourseById(download.courseId) ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val trackResult = repository.recordDownloadUsage(download)
            if (trackResult.isFailure) {
                _isBusy.value = false
                emitToast(trackResult.exceptionOrNull()?.localizedMessage ?: "Download link is unavailable.")
                return@launch
            }
            try {
                val pdfFile = PdfDocumentGenerator.generateCoursePdf(
                    context = context,
                    course = course,
                    orderNumber = download.orderNumber,
                    recipientEmail = userEmail.ifBlank { "customer@jitudigital.com" },
                    secureToken = download.secureToken,
                    fileName = download.fileName,
                )
                onFileReady(pdfFile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "Failed to build PDF file.")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportPdfToUri(
        context: Context,
        download: SecureDownload,
        destinationUri: Uri,
    ) {
        val course = findCourseById(download.courseId) ?: return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val temp = PdfDocumentGenerator.generateCoursePdf(
                    context = context,
                    course = course,
                    orderNumber = download.orderNumber,
                    recipientEmail = userEmail.ifBlank { "customer@jitudigital.com" },
                    secureToken = download.secureToken,
                    fileName = download.fileName,
                )
                PdfDocumentGenerator.copyFileToUri(context, temp, destinationUri)
                    .onSuccess { emitToast("PDF saved to your device") }
                    .onFailure { emitToast(it.localizedMessage ?: "Failed to save PDF") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitToast(e.localizedMessage ?: "Could not export PDF")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun rotateLink(download: SecureDownload) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.rotateSecureLink(download)
                .onSuccess { emitToast("Fresh secure download link generated (valid 7 days)") }
                .onFailure { emitToast(it.localizedMessage ?: "Could not rotate link") }
            _isBusy.value = false
        }
    }

    fun revokeLink(download: SecureDownload) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.revokeSecureLink(download)
                .onSuccess { emitToast("Secure link revoked immediately") }
                .onFailure { emitToast(it.localizedMessage ?: "Could not revoke link") }
            _isBusy.value = false
        }
    }

    fun resendEmail(delivery: EmailDelivery, targetEmail: String, currentDownloads: List<SecureDownload>) {
        viewModelScope.launch {
            _isBusy.value = true
            val latestLink = currentDownloads.firstOrNull { it.orderId == delivery.orderId }?.secureUrl
                ?: delivery.secureUrl
            val nextAttempt = delivery.attemptNumber + 1L
            repository.resendDeliveryEmail(
                delivery = delivery,
                targetEmail = targetEmail,
                latestSecureUrl = latestLink,
                nextAttempt = nextAttempt,
            )
                .onSuccess { emitToast("Email receipt resent to $targetEmail") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to resend email") }
            _isBusy.value = false
        }
    }

    fun updateCustomerProfile(
        displayName: String,
        deliveryEmail: String,
        companyName: String,
        autoEmailReceipts: Boolean,
        onSaved: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(displayName, deliveryEmail, companyName, autoEmailReceipts)
                .onSuccess {
                    emitToast("Profile & email preferences updated")
                    onSaved()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Unable to save profile") }
            _isBusy.value = false
        }
    }

    fun publishNewCourse(
        title: String,
        subtitle: String,
        category: CourseCategory,
        priceUsd: Double,
        pageCount: Long,
        description: String,
        coverKey: String,
        onPublished: () -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishCourse(title, subtitle, category, priceUsd, pageCount, description, coverKey)
                .onSuccess {
                    emitToast("PDF guide published to storefront catalog")
                    onPublished()
                }
                .onFailure { emitToast(it.localizedMessage ?: "Unable to publish guide") }
            _isBusy.value = false
        }
    }

    fun showMessage(msg: String) {
        emitToast(msg)
    }

    private fun emitToast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<UiState<T>>.emitErrorOrRethrow(
        error: Throwable,
        fallback: String,
    ) {
        val fsError = error.unwrapFirestoreException()
        if (fsError == null && error is CancellationException) throw error
        val root = fsError ?: error
        Log.w(TAG, fallback, root)
        emit(UiState.Error(root.localizedMessage ?: fallback))
    }

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "StoreViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
