package com.example.data

import androidx.annotation.Keep

enum class UserRole { USER, MODERATOR, ADMIN }
enum class SubscriptionTier(val priceMonthly: String, val badge: String) {
    FREE("$0", "FREE"),
    PLUS("$9.99", "PLUS"),
    PRO("$19.99", "PRO"),
}

@Keep
data class PublicProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val ageRange: String = "25-34",
    val bio: String = "",
    val photoUrl: String = "",
    val interests: List<String> = emptyList(),
    val latitude: Double = 40.4168,
    val longitude: Double = -3.7038,
    val locationApprox: Boolean = true,
    val discoverable: Boolean = true,
    val onlineStatus: String = "online",
    val role: String = "USER",
    val tier: String = "FREE",
    val referralCode: String = "",
    val verifiedBadge: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class PrivateUser(
    val id: String = "",
    val userId: String = "",
    val email: String = "",
    val twoFactorEnabled: Boolean = false,
    val totpSecret: String = "",
    val biometricEnabled: Boolean = false,
    val referredByCode: String = "",
    val referralCount: Long = 0L,
    val bonusDays: Long = 0L,
    val tier: String = "FREE",
    val subscriptionStatus: String = "inactive",
    val stripeCustomerRef: String = "",
    val notifMessages: Boolean = true,
    val notifNearby: Boolean = true,
    val notifCalls: Boolean = true,
    val notifSecurity: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val language: String = "es",
    val themeMode: String = "DARK",
    val autoBackupEnabled: Boolean = true,
    val apiBaseUrl: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class CloudBackup(
    val id: String = "",
    val userId: String = "",
    val label: String = "",
    val source: String = "manual",
    val checksumSha256: String = "",
    val itemCount: Long = 0L,
    val sizeBytes: Long = 0L,
    val payloadJson: String = "{}",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class AppNotification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "system",
    val unread: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class Conversation(
    val id: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val peerNames: Map<String, String> = emptyMap(),
    val safetyFingerprint: String = "",
    val lastMessageLabel: String = "",
    val lastSenderUid: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class EncryptedMessage(
    val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val ciphertext: String = "",
    val iv: String = "",
    val keyFingerprint: String = "",
    val msgType: String = "text",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class VideoRoom(
    val id: String = "",
    val hostUid: String = "",
    val roomName: String = "",
    val roomCode: String = "",
    val e2eeFingerprint: String = "",
    val visibility: String = "open",
    val status: String = "active",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val maxParticipants: Long = 8L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class ReferralRecord(
    val id: String = "",
    val code: String = "",
    val referrerUid: String = "",
    val referredUid: String = "",
    val status: String = "redeemed",
    val bonusDays: Long = 7L,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class AuditLog(
    val id: String = "",
    val actorUid: String = "",
    val action: String = "",
    val target: String = "",
    val severity: String = "info",
    val detail: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class ModerationReport(
    val id: String = "",
    val reporterUid: String = "",
    val targetUid: String = "",
    val reason: String = "other",
    val note: String = "",
    val status: String = "open",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Keep
data class PlatformConfig(
    val id: String = "global",
    val maintenanceMode: Boolean = false,
    val signupsEnabled: Boolean = true,
    val minAppVersion: String = "1.0",
    val stripeLiveEnabled: Boolean = false,
    val defaultRadiusKm: Long = 50L,
    val updatedBy: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
