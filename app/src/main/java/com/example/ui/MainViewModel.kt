package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.CryptoUtils
import com.example.core.LocationHelper
import com.example.core.NotificationHelper
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.CloudBackup
import com.example.data.Conversation
import com.example.data.EncryptedMessage
import com.example.data.LOCAL_DEMO_UID
import com.example.data.ModerationReport
import com.example.data.PlatformConfig
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.data.PulsoApiClient
import com.example.data.PulsoRepository
import com.example.data.ReferralRecord
import com.example.data.SubscriptionTier
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.VideoRoom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@kotlinx.coroutines.ExperimentalCoroutinesApi
class MainViewModel(
    private val repository: PulsoRepository = PulsoRepository(),
    val currentUserId: String = LOCAL_DEMO_UID,
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _activeVideoRoomId = MutableStateFlow<String?>(null)
    val activeVideoRoomId: StateFlow<String?> = _activeVideoRoomId.asStateFlow()

    private val _apiCheckResult = MutableStateFlow<String?>(null)
    val apiCheckResult: StateFlow<String?> = _apiCheckResult.asStateFlow()

    private val _isAdminUnlocked2fa = MutableStateFlow(false)
    val isAdminUnlocked2fa: StateFlow<Boolean> = _isAdminUnlocked2fa.asStateFlow()

    private val _locationSyncing = MutableStateFlow(false)
    val locationSyncing: StateFlow<Boolean> = _locationSyncing.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial,
            )

    val myProfile: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyProfile(currentUserId).toUiStateFlow()

    val privateUser: StateFlow<UiState<PrivateUser?>> =
        repository.observePrivateUser().toUiStateFlow()

    val discoverProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeDiscoverProfiles().toUiStateFlow()

    val conversations: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).toUiStateFlow()

    val activeMessages: StateFlow<UiState<List<EncryptedMessage>>> =
        _selectedConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    val videoRooms: StateFlow<UiState<List<VideoRoom>>> =
        repository.observeOpenVideoRooms().toUiStateFlow()

    val backups: StateFlow<UiState<List<CloudBackup>>> =
        repository.observeBackups().toUiStateFlow()

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications().toUiStateFlow()

    val referrals: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeMyReferrals().toUiStateFlow()

    val platformConfig: StateFlow<UiState<PlatformConfig?>> =
        repository.observePlatformConfig().toUiStateFlow()

    val isAdmin: StateFlow<Boolean> = myProfile.map { state ->
        val role = (state as? UiState.Success)?.data?.role
        role == UserRole.ADMIN.name || role == null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val auditLogs: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs().toUiStateFlow()

    val reports: StateFlow<UiState<List<ModerationReport>>> =
        repository.observeReports().toUiStateFlow()

    val selectedConversation: StateFlow<Conversation?> =
        combine(conversations, _selectedConversationId) { convState, id ->
            if (id == null) null
            else (convState as? UiState.Success)?.data?.firstOrNull { it.id == id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeVideoRoom: StateFlow<VideoRoom?> =
        combine(videoRooms, _activeVideoRoomId) { roomState, id ->
            if (id == null) null
            else (roomState as? UiState.Success)?.data?.firstOrNull { it.id == id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    fun selectConversation(convId: String?) {
        _selectedConversationId.value = convId
    }

    fun setActiveVideoRoom(roomId: String?) {
        _activeVideoRoomId.value = roomId
    }

    fun unlockAdminWith2fa(code: String): Boolean {
        val secret = (privateUser.value as? UiState.Success)?.data?.totpSecret.orEmpty()
        if (secret.isBlank()) return false
        val ok = CryptoUtils.verifyTotpCode(secret, code)
        if (ok) _isAdminUnlocked2fa.value = true
        return ok
    }

    fun syncForegroundLocation(context: Context, approx: Boolean, successMsg: String, missingPermMsg: String) {
        if (!LocationHelper.hasLocationPermission(context)) {
            emitToast(missingPermMsg)
            return
        }
        viewModelScope.launch {
            _locationSyncing.value = true
            val point = LocationHelper.getCurrentGeoPoint(context, fuzzForPrivacy = approx)
            if (point != null) {
                repository.updateLocation(point.latitude, point.longitude, point.approximate)
                emitToast(successMsg)
            } else {
                emitToast(missingPermMsg)
            }
            _locationSyncing.value = false
        }
    }

    fun updateProfile(
        displayName: String,
        ageRange: String,
        bio: String,
        interests: List<String>,
        discoverable: Boolean,
        locationApprox: Boolean,
        onlineStatus: String,
        okMsg: String,
    ) {
        repository.updateProfile(displayName, ageRange, bio, interests, discoverable, locationApprox, onlineStatus)
            .onSuccess {
                emitToast(okMsg)
                maybeAutoBackup()
            }
            .onFailure { emitToast(it.localizedMessage ?: "Profile update error") }
    }

    fun openChatWith(peer: PublicProfile, onOpened: (String) -> Unit = {}) {
        val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Tú"
        repository.openOrCreateConversation(peer.userId, myName, peer.displayName)
            .onSuccess { convId ->
                _selectedConversationId.value = convId
                onOpened(convId)
            }
            .onFailure { emitToast(it.localizedMessage ?: "Chat error") }
    }

    fun sendWave(context: Context, peer: PublicProfile, waveMsg: String) {
        openChatWith(peer) { convId ->
            val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Tú"
            val members = listOf(currentUserId, peer.userId).sorted()
            val conv = Conversation(
                id = convId,
                memberUids = members,
                title = peer.displayName,
                peerNames = mapOf(currentUserId to myName, peer.userId to peer.displayName),
            )
            repository.sendEncryptedMessage(conv, "👋 $waveMsg", msgType = "wave")
                .onSuccess {
                    emitToast("👋 $waveMsg -> ${peer.displayName}")
                    NotificationHelper.postLocalAlert(
                        context, NotificationHelper.CHANNEL_NEARBY, peer.displayName, waveMsg
                    )
                }
        }
    }

    fun sendMessage(conversation: Conversation, text: String, msgType: String = "text") {
        repository.sendEncryptedMessage(conversation, text, msgType)
            .onFailure { emitToast(it.localizedMessage ?: "Send failed") }
    }

    fun createVideoRoom(roomName: String, isOpen: Boolean) {
        val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Tú"
        repository.createVideoRoom(roomName, myName, isOpen)
            .onSuccess { room -> _activeVideoRoomId.value = room.id }
            .onFailure { emitToast(it.localizedMessage ?: "Room creation failed") }
    }

    fun joinVideoRoom(room: VideoRoom) {
        val myName = (myProfile.value as? UiState.Success)?.data?.displayName ?: "Tú"
        repository.joinVideoRoom(room, myName)
            .onSuccess { _activeVideoRoomId.value = room.id }
            .onFailure { emitToast(it.localizedMessage ?: "Join failed") }
    }

    fun leaveVideoRoom(room: VideoRoom) {
        repository.leaveVideoRoom(room)
        _activeVideoRoomId.value = null
    }

    fun endVideoRoom(roomId: String) {
        repository.endVideoRoom(roomId)
        _activeVideoRoomId.value = null
    }

    fun activatePlan(tier: SubscriptionTier) {
        repository.activateSubscription(tier)
            .onSuccess { emitToast("Plan ${tier.name} activo") }
            .onFailure { emitToast(it.localizedMessage ?: "Plan error") }
    }

    fun redeemReferral(code: String) {
        repository.redeemReferralCode(code)
            .onSuccess { emitToast("+7 días bonus ($it)") }
            .onFailure { emitToast(it.localizedMessage ?: "Código inválido") }
    }

    fun updatePrivatePrefs(updates: Map<String, Any>) {
        repository.updatePrivatePrefs(updates)
            .onFailure { emitToast(it.localizedMessage ?: "Preferences error") }
    }

    fun enableTwoFactor(secret: String, code: String, okMsg: String): Boolean {
        if (!CryptoUtils.verifyTotpCode(secret, code)) return false
        repository.updatePrivatePrefs(mapOf("twoFactorEnabled" to true, "totpSecret" to secret))
        repository.logAudit("2FA_ENABLED", currentUserId, "info", "TOTP RFC 6238 enabled")
        emitToast(okMsg)
        return true
    }

    fun disableTwoFactor() {
        repository.updatePrivatePrefs(mapOf("twoFactorEnabled" to false))
        repository.logAudit("2FA_DISABLED", currentUserId, "warning", "TOTP 2FA disabled")
    }

    fun createBackup(label: String, source: String = "manual", okMsg: String) {
        val count = ((conversations.value as? UiState.Success)?.data?.size ?: 0) +
            ((referrals.value as? UiState.Success)?.data?.size ?: 0) + 1
        repository.createBackup(label, source, count)
            .onSuccess { emitToast(okMsg) }
            .onFailure { emitToast(it.localizedMessage ?: "Backup failed") }
    }

    fun restoreBackup(backup: CloudBackup, okMsg: String) {
        repository.restoreFromBackup(backup)
            .onSuccess { emitToast(okMsg) }
            .onFailure { emitToast(it.localizedMessage ?: "Restore failed") }
    }

    fun triggerLocalNotification(context: Context, title: String, body: String) {
        val posted = NotificationHelper.postLocalAlert(
            context, NotificationHelper.CHANNEL_SECURITY, title, body
        )
        repository.addNotification(title, body, "security")
        if (!posted) emitToast("Activa el permiso de notificaciones en ajustes")
    }

    fun submitReport(targetUid: String, reason: String, note: String, okMsg: String) {
        repository.submitReport(targetUid, reason, note)
            .onSuccess { emitToast(okMsg) }
            .onFailure { emitToast(it.localizedMessage ?: "Report failed") }
    }

    fun adminSetRole(targetUid: String, role: UserRole, okMsg: String) {
        repository.adminUpdateUserRole(targetUid, role)
            .onSuccess { emitToast(okMsg) }
            .onFailure { emitToast(it.localizedMessage ?: "Role update failed") }
    }

    fun adminResolveReport(reportId: String, status: String, okMsg: String) {
        repository.adminResolveReport(reportId, status)
            .onSuccess { emitToast(okMsg) }
            .onFailure { emitToast(it.localizedMessage ?: "Resolve failed") }
    }

    fun adminSaveConfig(
        maintenance: Boolean,
        signups: Boolean,
        stripeLive: Boolean,
        radiusKm: Long,
        okMsg: String,
    ) {
        repository.adminSavePlatformConfig(maintenance, signups, stripeLive, radiusKm)
            .onSuccess { emitToast(okMsg) }
            .onFailure { emitToast(it.localizedMessage ?: "Config save failed") }
    }

    fun testRestApiHealth(baseUrl: String) {
        viewModelScope.launch {
            _apiCheckResult.value = "Checking..."
            val clientResult = PulsoApiClient.build(baseUrl)
            if (clientResult.isFailure) {
                _apiCheckResult.value = "Error: ${clientResult.exceptionOrNull()?.message}"
                return@launch
            }
            try {
                val res = clientResult.getOrThrow().health()
                _apiCheckResult.value = "HTTP ${res.code()} · ${res.body()?.status ?: res.message()}"
                repository.updatePrivatePrefs(mapOf("apiBaseUrl" to baseUrl.trim().take(250)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _apiCheckResult.value = "Offline / Unreachable: ${e.localizedMessage}"
            }
        }
    }

    fun resetDemoData() {
        repository.resetDemoData()
        _selectedConversationId.value = null
        _activeVideoRoomId.value = null
        _isAdminUnlocked2fa.value = false
        emitToast("Datos demo reiniciados")
    }

    private fun maybeAutoBackup() {
        val priv = (privateUser.value as? UiState.Success)?.data ?: return
        if (!priv.autoBackupEnabled) return
        repository.createBackup("Auto-sync", "auto", 1)
    }

    fun syncLanguagePref(lang: AppLanguage) {
        repository.updatePrivatePrefs(mapOf("language" to lang.code))
    }
}
