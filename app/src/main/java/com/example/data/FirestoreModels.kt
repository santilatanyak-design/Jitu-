package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CourseCategory(val label: String) {
    SEO("SEO & Search"),
    PAID_ADS("Paid Ads"),
    EMAIL("Email & CRM"),
    CONTENT("Content"),
    ANALYTICS("Analytics");

    companion object {
        fun fromRaw(raw: String): CourseCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SEO
    }
}

enum class PaymentMethod(val label: String, val caption: String) {
    CARD("Card", "Visa, Mastercard, RuPay"),
    UPI("UPI", "Instant VPA transfer"),
    WALLET("Wallet", "Digital wallet / NetBanking");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CARD
    }
}

enum class DownloadStatus(val label: String) {
    ACTIVE("Active"),
    REVOKED("Revoked"),
    EXPIRED("Expired");

    companion object {
        fun fromRaw(raw: String): DownloadStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class DeliveryStatus(val label: String) {
    DELIVERED("Delivered"),
    RESENT("Resent"),
    QUEUED("Queued");

    companion object {
        fun fromRaw(raw: String): DeliveryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DELIVERED
    }
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = CourseCategory.SEO.name,
    val priceUsd: Double = 0.0,
    val pageCount: Long = 100L,
    val fileSizeMb: Double = 10.0,
    val edition: String = "2026 Edition",
    val rating: Double = 4.9,
    val description: String = "",
    val modules: List<String> = emptyList(),
    val coverKey: String = "seo",
    val featured: Boolean = false,
    val published: Boolean = true,
    val authorName: String = "Jitu Nayak",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: CourseCategory
        get() = CourseCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class CustomerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val deliveryEmail: String = "",
    val companyName: String? = null,
    val autoEmailReceipts: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val courseCategory: String = CourseCategory.SEO.name,
    val coverKey: String = "seo",
    val pageCount: Long = 100L,
    val amountSubtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val amountTotal: Double = 0.0,
    val promoCode: String? = null,
    val paymentMethod: String = PaymentMethod.CARD.name,
    val paymentLast4: String? = null,
    val gatewayRef: String = "",
    val paymentMode: String = "SANDBOX_TEST",
    val status: String = "PAID",
    val recipientEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SecureDownload(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val coverKey: String = "seo",
    val fileName: String = "",
    val secureToken: String = "",
    val secureUrl: String = "",
    val downloadCount: Long = 0L,
    val maxDownloads: Long = 5L,
    val expiresAtEpochMs: Long = 0L,
    val status: String = DownloadStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: DownloadStatus
        get() = DownloadStatus.fromRaw(status)

    val expiredByClock: Boolean
        get() = expiresAtEpochMs > 0L && System.currentTimeMillis() > expiresAtEpochMs

    val quotaExhausted: Boolean
        get() = downloadCount >= maxDownloads

    val usable: Boolean
        get() = statusEnum == DownloadStatus.ACTIVE && !expiredByClock && !quotaExhausted
}

@Keep
@IgnoreExtraProperties
data class EmailDelivery(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val courseTitle: String = "",
    val recipientEmail: String = "",
    val senderEmail: String = "delivery@jitudigital.com",
    val subject: String = "",
    val bodyPreview: String = "",
    val secureUrl: String = "",
    val deliveryStatus: String = DeliveryStatus.DELIVERED.name,
    val attemptNumber: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: DeliveryStatus
        get() = DeliveryStatus.fromRaw(deliveryStatus)
}

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val priceUsd: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
