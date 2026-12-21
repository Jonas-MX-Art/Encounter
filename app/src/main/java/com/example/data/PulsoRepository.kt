package com.example.data

import com.example.core.CryptoUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.util.UUID

const val LOCAL_DEMO_UID = "local_demo_user"

class PulsoRepository {
    private val now = System.currentTimeMillis()
    private val myRefCode = CryptoUtils.generateReferralCode(LOCAL_DEMO_UID)

    private val _profiles = MutableStateFlow(seedProfiles(now, myRefCode))
    private val _privateUser = MutableStateFlow(seedPrivateUser(now))
    private val _conversations = MutableStateFlow(seedConversations(now))
    private val _messages = MutableStateFlow(seedMessages(now))
    private val _videoRooms = MutableStateFlow(seedVideoRooms(now))
    private val _backups = MutableStateFlow<List<CloudBackup>>(emptyList())
    private val _notifications = MutableStateFlow(seedNotifications(now))
    private val _referrals = MutableStateFlow<List<ReferralRecord>>(emptyList())
    private val _auditLogs = MutableStateFlow(seedAuditLogs(now))
    private val _reports = MutableStateFlow<List<ModerationReport>>(emptyList())
    private val _platformConfig = MutableStateFlow<PlatformConfig?>(
        PlatformConfig(
            id = "global",
            maintenanceMode = false,
            signupsEnabled = true,
            minAppVersion = "1.0",
            stripeLiveEnabled = false,
            defaultRadiusKm = 50L,
            updatedBy = LOCAL_DEMO_UID,
            updatedAtMs = now,
        )
    )

    private val knownReferralCodes = mapOf(
        "PULSO-MATEO7" to "peer_mateo",
        "PULSO-SOFIA4" to "peer_sofia",
        "PULSO-LUCAS9" to "peer_lucas",
        "PULSO-DEMO25" to "peer_elena",
    )

    // ---- Realtime Local Streams ----

    fun observeDiscoverProfiles(): Flow<List<PublicProfile>> =
        _profiles.map { list -> list.filter { it.discoverable } }

    fun observeAllProfiles(): Flow<List<PublicProfile>> = _profiles

    fun observeMyProfile(userId: String): Flow<PublicProfile?> =
        _profiles.map { list -> list.firstOrNull { it.userId == userId } }

    fun observePrivateUser(): Flow<PrivateUser?> = _privateUser

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        _conversations.map { list ->
            list.filter { userId in it.memberUids }
                .sortedByDescending { it.updatedAtMs }
        }

    fun observeMessages(conversationId: String): Flow<List<EncryptedMessage>> =
        _messages.map { map ->
            map[conversationId].orEmpty().sortedBy { it.createdAtMs }
        }

    fun observeOpenVideoRooms(): Flow<List<VideoRoom>> =
        _videoRooms.map { list -> list.sortedByDescending { it.updatedAtMs } }

    fun observeBackups(): Flow<List<CloudBackup>> =
        _backups.map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeNotifications(): Flow<List<AppNotification>> =
        _notifications.map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        _auditLogs.map { list -> list.sortedByDescending { it.createdAtMs } }

    fun observeReports(): Flow<List<ModerationReport>> =
        _reports.map { list -> list.sortedByDescending { it.updatedAtMs } }

    fun observePlatformConfig(): Flow<PlatformConfig?> = _platformConfig

    fun observeMyReferrals(): Flow<List<ReferralRecord>> =
        _referrals.map { list -> list.sortedByDescending { it.createdAtMs } }

    // ---- Profile & Location ----

    fun updateProfile(
        displayName: String,
        ageRange: String,
        bio: String,
        interests: List<String>,
        discoverable: Boolean,
        locationApprox: Boolean,
        onlineStatus: String,
    ): Result<Unit> {
        val safeName = displayName.trim().take(40).ifBlank { "Tú" }
        val safeInterests = interests.map { it.trim().take(32) }.filter { it.isNotEmpty() }.take(8)
        _profiles.update { list ->
            list.map { p ->
                if (p.userId == LOCAL_DEMO_UID) {
                    p.copy(
                        displayName = safeName,
                        ageRange = ageRange.take(16),
                        bio = bio.trim().take(240),
                        interests = safeInterests,
                        discoverable = discoverable,
                        locationApprox = locationApprox,
                        onlineStatus = onlineStatus,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                } else p
            }
        }
        logAudit("PROFILE_UPDATED", LOCAL_DEMO_UID, "info", "Updated profile ($safeName)")
        return Result.success(Unit)
    }

    fun updateLocation(lat: Double, lon: Double, approx: Boolean): Result<Unit> {
        _profiles.update { list ->
            list.map { p ->
                if (p.userId == LOCAL_DEMO_UID) {
                    p.copy(
                        latitude = lat.coerceIn(-90.0, 90.0),
                        longitude = lon.coerceIn(-180.0, 180.0),
                        locationApprox = approx,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                } else p
            }
        }
        logAudit("LOCATION_SYNCED", LOCAL_DEMO_UID, "info", "GPS updated (approx=$approx)")
        return Result.success(Unit)
    }

    // ---- E2EE Private Chat ----

    fun openOrCreateConversation(peerUid: String, myName: String, peerName: String): Result<String> {
        val members = listOf(LOCAL_DEMO_UID, peerUid).sorted()
        val convId = "conv_${CryptoUtils.sha256Hex(members.joinToString("_")).take(20)}"
        val existing = _conversations.value.firstOrNull { it.id == convId }
        if (existing == null) {
            val fingerprint = CryptoUtils.shortFingerprint("pulso-conv|$convId|${members.joinToString(":")}")
            val ts = System.currentTimeMillis()
            val conv = Conversation(
                id = convId,
                memberUids = members,
                title = peerName.take(80).ifBlank { "Chat" },
                peerNames = mapOf(LOCAL_DEMO_UID to myName.take(40), peerUid to peerName.take(40)),
                safetyFingerprint = fingerprint,
                lastMessageLabel = "🔒 E2EE",
                lastSenderUid = LOCAL_DEMO_UID,
                createdAtMs = ts,
                updatedAtMs = ts,
            )
            _conversations.update { it + conv }
        }
        return Result.success(convId)
    }

    fun sendEncryptedMessage(
        conversation: Conversation,
        plaintext: String,
        msgType: String = "text",
    ): Result<Unit> {
        val cleanText = plaintext.trim()
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val encrypted = CryptoUtils.encryptMessage(cleanText, conversation.id, conversation.memberUids)
        val ts = System.currentTimeMillis()
        val msg = EncryptedMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            conversationId = conversation.id,
            senderId = LOCAL_DEMO_UID,
            memberUids = conversation.memberUids,
            ciphertext = encrypted.ciphertext,
            iv = encrypted.iv,
            keyFingerprint = encrypted.keyFingerprint,
            msgType = msgType,
            createdAtMs = ts,
        )
        _messages.update { map ->
            val current = map[conversation.id].orEmpty()
            map + (conversation.id to (current + msg))
        }
        val label = when (msgType) {
            "wave" -> "👋 Wave"
            "location" -> "📍 Location"
            "call_invite" -> "📹 Video invite"
            else -> "🔒 Encrypted message"
        }
        _conversations.update { list ->
            list.map { c ->
                if (c.id == conversation.id) c.copy(lastMessageLabel = label, lastSenderUid = LOCAL_DEMO_UID, updatedAtMs = ts)
                else c
            }
        }
        return Result.success(Unit)
    }

    // ---- Video Rooms ----

    fun createVideoRoom(roomName: String, hostName: String, isOpen: Boolean): Result<VideoRoom> {
        val id = "room_${UUID.randomUUID().toString().take(8)}"
        val roomCode = CryptoUtils.generateRoomCode()
        val fp = CryptoUtils.shortFingerprint("room|$id|$roomCode")
        val ts = System.currentTimeMillis()
        val room = VideoRoom(
            id = id,
            hostUid = LOCAL_DEMO_UID,
            roomName = roomName.trim().take(60).ifBlank { "Pulso Lounge" },
            roomCode = roomCode,
            e2eeFingerprint = fp,
            visibility = if (isOpen) "open" else "invite",
            status = "active",
            participantUids = listOf(LOCAL_DEMO_UID),
            participantNames = mapOf(LOCAL_DEMO_UID to hostName.take(40)),
            maxParticipants = 8L,
            createdAtMs = ts,
            updatedAtMs = ts,
        )
        _videoRooms.update { listOf(room) + it }
        logAudit("ROOM_CREATED", id, "info", "Created encrypted room $roomCode")
        return Result.success(room)
    }

    fun joinVideoRoom(room: VideoRoom, myName: String): Result<Unit> {
        _videoRooms.update { list ->
            list.map { r ->
                if (r.id == room.id && !r.participantUids.contains(LOCAL_DEMO_UID)) {
                    r.copy(
                        participantUids = (r.participantUids + LOCAL_DEMO_UID).distinct().take(12),
                        participantNames = r.participantNames + (LOCAL_DEMO_UID to myName.take(40)),
                        updatedAtMs = System.currentTimeMillis(),
                    )
                } else r
            }
        }
        return Result.success(Unit)
    }

    fun leaveVideoRoom(room: VideoRoom): Result<Unit> {
        _videoRooms.update { list ->
            list.map { r ->
                if (r.id == room.id) {
                    r.copy(
                        participantUids = r.participantUids.filterNot { it == LOCAL_DEMO_UID },
                        participantNames = r.participantNames.filterKeys { it != LOCAL_DEMO_UID },
                        updatedAtMs = System.currentTimeMillis(),
                    )
                } else r
            }
        }
        return Result.success(Unit)
    }

    fun endVideoRoom(roomId: String): Result<Unit> {
        _videoRooms.update { list ->
            list.map { r ->
                if (r.id == roomId) r.copy(status = "ended", updatedAtMs = System.currentTimeMillis()) else r
            }
        }
        logAudit("ROOM_ENDED", roomId, "info", "Ended video room")
        return Result.success(Unit)
    }

    // ---- Subscriptions, Prefs, 2FA, Referrals ----

    fun updatePrivatePrefs(updates: Map<String, Any>): Result<Unit> {
        _privateUser.update { current ->
            current.copy(
                twoFactorEnabled = updates["twoFactorEnabled"] as? Boolean ?: current.twoFactorEnabled,
                totpSecret = updates["totpSecret"] as? String ?: current.totpSecret,
                biometricEnabled = updates["biometricEnabled"] as? Boolean ?: current.biometricEnabled,
                notifMessages = updates["notifMessages"] as? Boolean ?: current.notifMessages,
                notifNearby = updates["notifNearby"] as? Boolean ?: current.notifNearby,
                notifCalls = updates["notifCalls"] as? Boolean ?: current.notifCalls,
                notifSecurity = updates["notifSecurity"] as? Boolean ?: current.notifSecurity,
                quietHoursEnabled = updates["quietHoursEnabled"] as? Boolean ?: current.quietHoursEnabled,
                language = updates["language"] as? String ?: current.language,
                themeMode = updates["themeMode"] as? String ?: current.themeMode,
                autoBackupEnabled = updates["autoBackupEnabled"] as? Boolean ?: current.autoBackupEnabled,
                apiBaseUrl = updates["apiBaseUrl"] as? String ?: current.apiBaseUrl,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        return Result.success(Unit)
    }

    fun activateSubscription(tier: SubscriptionTier): Result<Unit> {
        val status = if (tier == SubscriptionTier.FREE) "inactive" else "active"
        _privateUser.update { u ->
            u.copy(tier = tier.name, subscriptionStatus = status, updatedAtMs = System.currentTimeMillis())
        }
        _profiles.update { list ->
            list.map { p ->
                if (p.userId == LOCAL_DEMO_UID) p.copy(tier = tier.name, updatedAtMs = System.currentTimeMillis()) else p
            }
        }
        logAudit("PLAN_CHANGED", LOCAL_DEMO_UID, "info", "Plan set to ${tier.name}")
        return Result.success(Unit)
    }

    fun redeemReferralCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        if (code == myRefCode) return Result.failure(IllegalArgumentException("No puedes canjear tu propio código"))
        val ownerUid = knownReferralCodes[code]
            ?: return Result.failure(IllegalArgumentException("Prueba: PULSO-MATEO7 o PULSO-SOFIA4"))
        if (_referrals.value.any { it.code == code }) {
            return Result.failure(IllegalArgumentException("Código ya canjeado"))
        }
        val rec = ReferralRecord(
            id = "ref_${UUID.randomUUID().toString().take(8)}",
            code = code,
            referrerUid = ownerUid,
            referredUid = LOCAL_DEMO_UID,
            status = "rewarded",
            bonusDays = 7L,
            createdAtMs = System.currentTimeMillis(),
        )
        _referrals.update { listOf(rec) + it }
        _privateUser.update { u ->
            u.copy(
                referredByCode = code,
                referralCount = u.referralCount + 1L,
                bonusDays = u.bonusDays + 7L,
                updatedAtMs = System.currentTimeMillis(),
            )
        }
        logAudit("REFERRAL_REDEEMED", code, "info", "+7 bonus days awarded")
        return Result.success(code)
    }

    // ---- Notifications ----

    fun addNotification(title: String, body: String, category: String): Result<Unit> {
        val n = AppNotification(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            userId = LOCAL_DEMO_UID,
            title = title.take(80),
            body = body.take(280),
            category = category,
            unread = true,
            createdAtMs = System.currentTimeMillis(),
        )
        _notifications.update { listOf(n) + it }
        return Result.success(Unit)
    }

    // ---- Local Backups ----

    fun createBackup(label: String, source: String, itemCount: Int): Result<Unit> {
        val profile = _profiles.value.firstOrNull { it.userId == LOCAL_DEMO_UID }
        val priv = _privateUser.value
        val json = JSONObject().apply {
            put("version", 1)
            put("exportedAtMs", System.currentTimeMillis())
            put("displayName", profile?.displayName ?: "")
            put("bio", profile?.bio ?: "")
            put("language", priv?.language ?: "es")
            put("themeMode", priv?.themeMode ?: "DARK")
            put("notifMessages", priv?.notifMessages ?: true)
            put("notifNearby", priv?.notifNearby ?: true)
            put("notifCalls", priv?.notifCalls ?: true)
            put("notifSecurity", priv?.notifSecurity ?: true)
            put("quietHoursEnabled", priv?.quietHoursEnabled ?: false)
            put("autoBackupEnabled", priv?.autoBackupEnabled ?: true)
        }.toString()
        val checksum = CryptoUtils.sha256Hex(json)
        val sizeBytes = json.toByteArray(Charsets.UTF_8).size.toLong()
        val bkp = CloudBackup(
            id = "bkp_${UUID.randomUUID().toString().take(8)}",
            userId = LOCAL_DEMO_UID,
            label = label.take(80).ifBlank { "Snapshot" },
            source = if (source == "auto") "auto" else "manual",
            checksumSha256 = checksum,
            itemCount = itemCount.toLong(),
            sizeBytes = sizeBytes,
            payloadJson = json,
            createdAtMs = System.currentTimeMillis(),
        )
        _backups.update { listOf(bkp) + it }
        logAudit("BACKUP_CREATED", LOCAL_DEMO_UID, "info", "Local SHA-256 ${checksum.take(8)} ($sizeBytes B)")
        return Result.success(Unit)
    }

    fun restoreFromBackup(backup: CloudBackup): Result<Unit> {
        return try {
            val obj = JSONObject(backup.payloadJson)
            updatePrivatePrefs(
                mapOf(
                    "language" to obj.optString("language", "es"),
                    "themeMode" to obj.optString("themeMode", "DARK"),
                    "notifMessages" to obj.optBoolean("notifMessages", true),
                    "notifNearby" to obj.optBoolean("notifNearby", true),
                    "notifCalls" to obj.optBoolean("notifCalls", true),
                    "notifSecurity" to obj.optBoolean("notifSecurity", true),
                    "quietHoursEnabled" to obj.optBoolean("quietHoursEnabled", false),
                    "autoBackupEnabled" to obj.optBoolean("autoBackupEnabled", true),
                )
            )
            val restoredName = obj.optString("displayName", "")
            val restoredBio = obj.optString("bio", "")
            if (restoredName.isNotBlank()) {
                _profiles.update { list ->
                    list.map { p ->
                        if (p.userId == LOCAL_DEMO_UID) p.copy(displayName = restoredName, bio = restoredBio) else p
                    }
                }
            }
            logAudit("BACKUP_RESTORED", backup.id, "warning", "Restored ${backup.label}")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- Reports, Admin & Config ----

    fun submitReport(targetUid: String, reason: String, note: String): Result<Unit> {
        val ts = System.currentTimeMillis()
        val rep = ModerationReport(
            id = "rep_${UUID.randomUUID().toString().take(8)}",
            reporterUid = LOCAL_DEMO_UID,
            targetUid = targetUid,
            reason = reason,
            note = note.trim().take(400),
            status = "open",
            createdAtMs = ts,
            updatedAtMs = ts,
        )
        _reports.update { listOf(rep) + it }
        logAudit("REPORT_SUBMITTED", targetUid, "warning", "Reason: $reason")
        return Result.success(Unit)
    }

    fun adminUpdateUserRole(targetUid: String, newRole: UserRole): Result<Unit> {
        _profiles.update { list ->
            list.map { p ->
                if (p.userId == targetUid) {
                    p.copy(
                        role = newRole.name,
                        verifiedBadge = newRole == UserRole.ADMIN || newRole == UserRole.MODERATOR,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                } else p
            }
        }
        logAudit("ROLE_UPDATED", targetUid, "warning", "Role set to ${newRole.name}")
        return Result.success(Unit)
    }

    fun adminResolveReport(reportId: String, status: String): Result<Unit> {
        _reports.update { list ->
            list.map { r ->
                if (r.id == reportId) r.copy(status = status, updatedAtMs = System.currentTimeMillis()) else r
            }
        }
        logAudit("REPORT_STATUS", reportId, "info", "Status -> $status")
        return Result.success(Unit)
    }

    fun adminSavePlatformConfig(
        maintenanceMode: Boolean,
        signupsEnabled: Boolean,
        stripeLiveEnabled: Boolean,
        defaultRadiusKm: Long,
    ): Result<Unit> {
        _platformConfig.value = PlatformConfig(
            id = "global",
            maintenanceMode = maintenanceMode,
            signupsEnabled = signupsEnabled,
            minAppVersion = "1.0",
            stripeLiveEnabled = stripeLiveEnabled,
            defaultRadiusKm = defaultRadiusKm.coerceIn(1L, 500L),
            updatedBy = LOCAL_DEMO_UID,
            updatedAtMs = System.currentTimeMillis(),
        )
        logAudit("CONFIG_SAVED", "global", "warning", "radius=${defaultRadiusKm}km maint=$maintenanceMode")
        return Result.success(Unit)
    }

    fun resetDemoData() {
        val ts = System.currentTimeMillis()
        _profiles.value = seedProfiles(ts, myRefCode)
        _privateUser.value = seedPrivateUser(ts)
        _conversations.value = seedConversations(ts)
        _messages.value = seedMessages(ts)
        _videoRooms.value = seedVideoRooms(ts)
        _backups.value = emptyList()
        _notifications.value = seedNotifications(ts)
        _referrals.value = emptyList()
        _auditLogs.value = seedAuditLogs(ts)
        _reports.value = emptyList()
    }

    fun logAudit(action: String, target: String, severity: String, detail: String) {
        val log = AuditLog(
            id = "log_${UUID.randomUUID().toString().take(8)}",
            actorUid = LOCAL_DEMO_UID,
            action = action.take(60),
            target = target.take(128),
            severity = severity,
            detail = detail.take(300),
            createdAtMs = System.currentTimeMillis(),
        )
        _auditLogs.update { listOf(log) + it }
    }

    private companion object {
        fun seedPrivateUser(ts: Long) = PrivateUser(
            id = LOCAL_DEMO_UID,
            userId = LOCAL_DEMO_UID,
            email = "Modo demo local (sin cuenta)",
            tier = "FREE",
            subscriptionStatus = "inactive",
            language = "es",
            themeMode = "DARK",
            autoBackupEnabled = true,
            createdAtMs = ts,
            updatedAtMs = ts,
        )

        fun seedProfiles(ts: Long, myRefCode: String) = listOf(
            PublicProfile(
                id = LOCAL_DEMO_UID,
                userId = LOCAL_DEMO_UID,
                displayName = "Tú (Admin Demo)",
                ageRange = "25-34",
                bio = "Explorando Pulso en modo local sin cuenta ni contraseña.",
                interests = listOf("Café", "Diseño", "Música"),
                latitude = 40.4168,
                longitude = -3.7038,
                onlineStatus = "online",
                role = "ADMIN",
                tier = "PRO",
                referralCode = myRefCode,
                verifiedBadge = true,
                createdAtMs = ts,
                updatedAtMs = ts,
            ),
            PublicProfile(
                id = "peer_mateo",
                userId = "peer_mateo",
                displayName = "Mateo",
                ageRange = "25-34",
                bio = "Arquitectura, fotografía nocturna y buen café de especialidad.",
                interests = listOf("Café", "Foto", "Viajes"),
                latitude = 40.4220,
                longitude = -3.7010,
                onlineStatus = "online",
                role = "USER",
                tier = "PRO",
                referralCode = "PULSO-MATEO7",
                verifiedBadge = true,
                createdAtMs = ts - 3600_000L,
                updatedAtMs = ts - 60_000L,
            ),
            PublicProfile(
                id = "peer_sofia",
                userId = "peer_sofia",
                displayName = "Sofía",
                ageRange = "25-34",
                bio = "Live DJ sets, arte digital y escapadas de fin de semana.",
                interests = listOf("Música", "Arte", "Cine"),
                latitude = 40.4090,
                longitude = -3.6920,
                onlineStatus = "online",
                role = "MODERATOR",
                tier = "PLUS",
                referralCode = "PULSO-SOFIA4",
                verifiedBadge = true,
                createdAtMs = ts - 7200_000L,
                updatedAtMs = ts - 180_000L,
            ),
            PublicProfile(
                id = "peer_lucas",
                userId = "peer_lucas",
                displayName = "Lucas",
                ageRange = "18-24",
                bio = "Correr por el parque, conciertos indie y tecnología móvil.",
                interests = listOf("Running", "Tech", "Indie"),
                latitude = 40.4400,
                longitude = -3.7200,
                onlineStatus = "away",
                role = "USER",
                tier = "FREE",
                referralCode = "PULSO-LUCAS9",
                verifiedBadge = false,
                createdAtMs = ts - 9000_000L,
                updatedAtMs = ts - 900_000L,
            ),
            PublicProfile(
                id = "peer_elena",
                userId = "peer_elena",
                displayName = "Elena",
                ageRange = "35-44",
                bio = "Ciberseguridad, senderismo y tardes de vinilos.",
                interests = listOf("Seguridad", "Montaña", "Vinilos"),
                latitude = 40.4850,
                longitude = -3.6650,
                onlineStatus = "online",
                role = "USER",
                tier = "PLUS",
                referralCode = "PULSO-DEMO25",
                verifiedBadge = true,
                createdAtMs = ts - 12000_000L,
                updatedAtMs = ts - 300_000L,
            ),
            PublicProfile(
                id = "peer_diego",
                userId = "peer_diego",
                displayName = "Diego",
                ageRange = "25-34",
                bio = "Cocina fusión, videojuegos y ciclismo urbano.",
                interests = listOf("Cocina", "Bici", "Gaming"),
                latitude = 40.3910,
                longitude = -3.7380,
                onlineStatus = "offline",
                role = "USER",
                tier = "FREE",
                referralCode = "PULSO-DIEGO3",
                verifiedBadge = false,
                createdAtMs = ts - 16000_000L,
                updatedAtMs = ts - 4200_000L,
            ),
        )

        fun seedConversations(ts: Long): List<Conversation> {
            val members = listOf(LOCAL_DEMO_UID, "peer_mateo").sorted()
            val convId = "conv_${CryptoUtils.sha256Hex(members.joinToString("_")).take(20)}"
            return listOf(
                Conversation(
                    id = convId,
                    memberUids = members,
                    title = "Mateo",
                    peerNames = mapOf(LOCAL_DEMO_UID to "Tú", "peer_mateo" to "Mateo"),
                    safetyFingerprint = CryptoUtils.shortFingerprint("pulso-conv|$convId|${members.joinToString(":")}"),
                    lastMessageLabel = "🔒 Encrypted message",
                    lastSenderUid = "peer_mateo",
                    createdAtMs = ts - 1200_000L,
                    updatedAtMs = ts - 120_000L,
                )
            )
        }

        fun seedMessages(ts: Long): Map<String, List<EncryptedMessage>> {
            val members = listOf(LOCAL_DEMO_UID, "peer_mateo").sorted()
            val convId = "conv_${CryptoUtils.sha256Hex(members.joinToString("_")).take(20)}"
            val enc1 = CryptoUtils.encryptMessage(
                "¡Hola! Este chat está cifrado con AES-256-GCM en tu dispositivo.",
                convId,
                members,
            )
            val enc2 = CryptoUtils.encryptMessage(
                "Puedes probar mensajes, saludos, ubicación y salas de video sin cuenta.",
                convId,
                members,
            )
            return mapOf(
                convId to listOf(
                    EncryptedMessage(
                        id = "msg_seed_1",
                        conversationId = convId,
                        senderId = "peer_mateo",
                        memberUids = members,
                        ciphertext = enc1.ciphertext,
                        iv = enc1.iv,
                        keyFingerprint = enc1.keyFingerprint,
                        msgType = "text",
                        createdAtMs = ts - 600_000L,
                    ),
                    EncryptedMessage(
                        id = "msg_seed_2",
                        conversationId = convId,
                        senderId = "peer_mateo",
                        memberUids = members,
                        ciphertext = enc2.ciphertext,
                        iv = enc2.iv,
                        keyFingerprint = enc2.keyFingerprint,
                        msgType = "text",
                        createdAtMs = ts - 120_000L,
                    ),
                )
            )
        }

        fun seedVideoRooms(ts: Long): List<VideoRoom> = listOf(
            VideoRoom(
                id = "room_seed_1",
                hostUid = "peer_sofia",
                roomName = "Lounge Nocturno",
                roomCode = "PULSO1",
                e2eeFingerprint = CryptoUtils.shortFingerprint("room|room_seed_1|PULSO1"),
                visibility = "open",
                status = "active",
                participantUids = listOf("peer_sofia", "peer_mateo"),
                participantNames = mapOf("peer_sofia" to "Sofía", "peer_mateo" to "Mateo"),
                maxParticipants = 8L,
                createdAtMs = ts - 1800_000L,
                updatedAtMs = ts - 240_000L,
            ),
            VideoRoom(
                id = "room_seed_2",
                hostUid = "peer_elena",
                roomName = "Charla Seguridad E2EE",
                roomCode = "E2EE42",
                e2eeFingerprint = CryptoUtils.shortFingerprint("room|room_seed_2|E2EE42"),
                visibility = "open",
                status = "active",
                participantUids = listOf("peer_elena"),
                participantNames = mapOf("peer_elena" to "Elena"),
                maxParticipants = 6L,
                createdAtMs = ts - 3600_000L,
                updatedAtMs = ts - 500_000L,
            ),
        )

        fun seedNotifications(ts: Long) = listOf(
            AppNotification(
                id = "notif_seed_1",
                userId = LOCAL_DEMO_UID,
                title = "Modo local activo",
                body = "Firebase y el inicio de sesión fueron desactivados para pruebas inmediatas.",
                category = "system",
                unread = true,
                createdAtMs = ts,
            )
        )

        fun seedAuditLogs(ts: Long) = listOf(
            AuditLog(
                id = "log_seed_1",
                actorUid = LOCAL_DEMO_UID,
                action = "LOCAL_MODE_STARTED",
                target = LOCAL_DEMO_UID,
                severity = "info",
                detail = "App started in local no-login preview mode",
                createdAtMs = ts,
            )
        )
    }
}
