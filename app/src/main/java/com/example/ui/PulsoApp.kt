package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppLanguage
import com.example.core.BiometricHelper
import com.example.core.LocalPrefs
import com.example.core.PreferencesStore
import com.example.core.S
import com.example.data.LOCAL_DEMO_UID
import com.example.data.UiState
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.ProfileHubScreen
import com.example.ui.screens.VideoRoomsScreen
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private enum class PulsoTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    DISCOVER(Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    CHATS(Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    ROOMS(Icons.Rounded.Videocam, Icons.Outlined.Videocam, "nav_rooms"),
    INSIGHTS(Icons.Rounded.Analytics, Icons.Outlined.Analytics, "nav_insights"),
    PROFILE(Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile"),
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@Composable
fun PulsoApp(
    localPrefs: LocalPrefs,
    prefsStore: PreferencesStore,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUserId = LOCAL_DEMO_UID
    val viewModel: MainViewModel = viewModel()

    var biometricUnlocked by remember(localPrefs.biometricLockEnabled) {
        mutableStateOf(!localPrefs.biometricLockEnabled || !BiometricHelper.canAuthenticate(context))
    }

    if (!biometricUnlocked) {
        BiometricLockScreen(onUnlocked = { biometricUnlocked = true })
        return
    }

    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val privateUser by viewModel.privateUser.collectAsStateWithLifecycle()
    val discoverProfiles by viewModel.discoverProfiles.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val selectedConversation by viewModel.selectedConversation.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val videoRooms by viewModel.videoRooms.collectAsStateWithLifecycle()
    val activeVideoRoom by viewModel.activeVideoRoom.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val referrals by viewModel.referrals.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isAdminUnlocked2fa by viewModel.isAdminUnlocked2fa.collectAsStateWithLifecycle()
    val apiCheckResult by viewModel.apiCheckResult.collectAsStateWithLifecycle()
    val locationSyncing by viewModel.locationSyncing.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(PulsoTab.DISCOVER) }
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = S

    LaunchedEffect(viewModel) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabLabel: @Composable (PulsoTab) -> String = { tab ->
        when (tab) {
            PulsoTab.DISCOVER -> strings.navDiscover
            PulsoTab.CHATS -> strings.navChats
            PulsoTab.ROOMS -> strings.navRooms
            PulsoTab.INSIGHTS -> strings.navInsights
            PulsoTab.PROFILE -> strings.navProfile
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        PulsoTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tabLabel(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        PulsoTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tabLabel(tab)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        PulsoTab.DISCOVER -> DiscoverScreen(
                            currentUserId = currentUserId,
                            myProfileState = myProfile,
                            profilesState = discoverProfiles,
                            locationSyncing = locationSyncing,
                            onSyncLocation = {
                                val approx = (myProfile as? UiState.Success)?.data?.locationApprox ?: true
                                viewModel.syncForegroundLocation(
                                    context = context,
                                    approx = approx,
                                    successMsg = strings.locationUpdated,
                                    missingPermMsg = strings.locationPermissionNeeded,
                                )
                            },
                            onSendWave = { peer ->
                                viewModel.sendWave(context, peer, strings.sendWave)
                            },
                            onStartChat = { peer ->
                                viewModel.openChatWith(peer) { currentTab = PulsoTab.CHATS }
                            },
                            onSubmitReport = { target, reason, note ->
                                viewModel.submitReport(target, reason, note, strings.reportSubmitted)
                            },
                            onCreateQuickRoom = {
                                currentTab = PulsoTab.ROOMS
                            },
                        )

                        PulsoTab.CHATS -> ChatsScreen(
                            currentUserId = currentUserId,
                            conversationsState = conversations,
                            selectedConversation = selectedConversation,
                            messagesState = activeMessages,
                            onSelectConversation = { viewModel.selectConversation(it) },
                            onSendMessage = { conv, text, type -> viewModel.sendMessage(conv, text, type) },
                            onStartVideoRoomFromChat = { conv ->
                                viewModel.createVideoRoom(conv.title, isOpen = false)
                                currentTab = PulsoTab.ROOMS
                            },
                        )

                        PulsoTab.ROOMS -> VideoRoomsScreen(
                            currentUserId = currentUserId,
                            roomsState = videoRooms,
                            activeRoom = activeVideoRoom,
                            onCreateRoom = { name, isOpen -> viewModel.createVideoRoom(name, isOpen) },
                            onJoinRoom = { room -> viewModel.joinVideoRoom(room) },
                            onLeaveRoom = { room -> viewModel.leaveVideoRoom(room) },
                            onEndRoom = { roomId -> viewModel.endVideoRoom(roomId) },
                            onToast = { viewModel.emitToast(it) },
                        )

                        PulsoTab.INSIGHTS -> InsightsScreen(
                            language = localPrefs.language,
                            isAdmin = isAdmin,
                            isAdminUnlocked2fa = isAdminUnlocked2fa,
                            privateUser = (privateUser as? UiState.Success)?.data,
                            profilesState = discoverProfiles,
                            conversationsState = conversations,
                            roomsState = videoRooms,
                            backupsState = backups,
                            auditLogsState = auditLogs,
                            reportsState = reports,
                            configState = platformConfig,
                            apiCheckResult = apiCheckResult,
                            onVerify2faForAdmin = { code -> viewModel.unlockAdminWith2fa(code) },
                            onAdminSetRole = { uid, role -> viewModel.adminSetRole(uid, role, strings.roleUpdatedMsg) },
                            onAdminResolveReport = { id, status -> viewModel.adminResolveReport(id, status, strings.reportResolvedMsg) },
                            onAdminSaveConfig = { m, s, st, r -> viewModel.adminSaveConfig(m, s, st, r, strings.configSaved) },
                            onTestApiHealth = { url -> viewModel.testRestApiHealth(url) },
                            onToast = { viewModel.emitToast(it) },
                        )

                        PulsoTab.PROFILE -> ProfileHubScreen(
                            localPrefs = localPrefs,
                            myProfileState = myProfile,
                            privateUserState = privateUser,
                            referralsState = referrals,
                            backupsState = backups,
                            onSaveProfile = { name, age, bio, interests, disc, approx, status ->
                                viewModel.updateProfile(name, age, bio, interests, disc, approx, status, strings.saveChanges)
                            },
                            onActivatePlan = { tier -> viewModel.activatePlan(tier) },
                            onRedeemReferral = { code -> viewModel.redeemReferral(code) },
                            onUpdatePrivatePrefs = { updates -> viewModel.updatePrivatePrefs(updates) },
                            onSetThemeMode = { mode: ThemeMode -> scope.launch { prefsStore.setThemeMode(mode) } },
                            onSetDynamicColor = { enabled -> scope.launch { prefsStore.setDynamicColor(enabled) } },
                            onSetLanguage = { lang: AppLanguage ->
                                scope.launch { prefsStore.setLanguage(lang) }
                                viewModel.syncLanguagePref(lang)
                            },
                            onSetBiometricLock = { enabled -> scope.launch { prefsStore.setBiometricLock(enabled) } },
                            onEnable2fa = { secret, code -> viewModel.enableTwoFactor(secret, code, strings.twoFactorEnabledMsg) },
                            onDisable2fa = { viewModel.disableTwoFactor() },
                            onCreateBackup = { label -> viewModel.createBackup(label, "manual", strings.backupCreatedMsg) },
                            onRestoreBackup = { bkp -> viewModel.restoreBackup(bkp, strings.backupRestoredMsg) },
                            onTestNotification = {
                                viewModel.triggerLocalNotification(context, strings.appName, strings.liveSyncNote)
                            },
                            onSignOut = {
                                viewModel.resetDemoData()
                            },
                            onToast = { viewModel.emitToast(it) },
                        )
                    }
                }
            }
        }
    }
}
