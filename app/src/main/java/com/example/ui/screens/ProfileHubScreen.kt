package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.BiometricHelper
import com.example.core.CryptoUtils
import com.example.core.ExportHelper
import com.example.core.LocalPrefs
import com.example.core.NotificationHelper
import com.example.core.S
import com.example.data.CloudBackup
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.data.ReferralRecord
import com.example.data.SubscriptionTier
import com.example.data.UiState
import com.example.ui.components.PulsoAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.TierPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusOnline
import com.example.ui.theme.ThemeMode

@Composable
fun ProfileHubScreen(
    localPrefs: LocalPrefs,
    myProfileState: UiState<PublicProfile?>,
    privateUserState: UiState<PrivateUser?>,
    referralsState: UiState<List<ReferralRecord>>,
    backupsState: UiState<List<CloudBackup>>,
    onSaveProfile: (String, String, String, List<String>, Boolean, Boolean, String) -> Unit,
    onActivatePlan: (SubscriptionTier) -> Unit,
    onRedeemReferral: (String) -> Unit,
    onUpdatePrivatePrefs: (Map<String, Any>) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onEnable2fa: (String, String) -> Boolean,
    onDisable2fa: () -> Unit,
    onCreateBackup: (String) -> Unit,
    onRestoreBackup: (CloudBackup) -> Unit,
    onTestNotification: () -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val strings = S
    val profile = (myProfileState as? UiState.Success)?.data
    val priv = (privateUserState as? UiState.Success)?.data
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()
    val backups = (backupsState as? UiState.Success)?.data.orEmpty()

    var showEditDialog by remember { mutableStateOf(false) }
    var show2faDialog by remember { mutableStateOf(false) }
    var pendingSecret by remember { mutableStateOf(CryptoUtils.generateTotpSecret()) }
    var totpInput by remember { mutableStateOf("") }
    var totpError by remember { mutableStateOf(false) }
    var referralInput by remember { mutableStateOf("") }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestNotification()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Profile Header
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PulsoAvatar(
                        name = profile?.displayName ?: "Pulso",
                        photoUrl = profile?.photoUrl,
                        size = 66.dp,
                        onlineStatus = profile?.onlineStatus ?: "online",
                        verified = profile?.verifiedBadge == true,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile?.displayName ?: "Pulso Member", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.width(8.dp))
                            TierPill(profile?.tier ?: "FREE")
                        }
                        Text(
                            "${profile?.role ?: "USER"} · ${priv?.email.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            profile?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                        )
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = S.editProfile)
                    }
                }
            }
        }

        // Subscriptions & Stripe
        item { SectionHeader(S.subscriptionTitle) }
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_pro_banner),
                            contentDescription = S.subscriptionTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = PulseAmber)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${S.currentPlan}: ${priv?.tier ?: "FREE"}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubscriptionTier.entries.forEach { tier ->
                                val selected = (priv?.tier ?: "FREE") == tier.name
                                FilterChip(
                                    selected = selected,
                                    onClick = { onActivatePlan(tier) },
                                    label = { Text("${tier.badge} ${tier.priceMonthly}") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Text(
                            S.stripeNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Referrals
        item { SectionHeader(S.referralsTitle) }
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Image(
                        painter = painterResource(R.drawable.img_referral_gift),
                        contentDescription = S.referralsTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                    )
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val myCode = profile?.referralCode ?: "PULSO"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(S.yourCode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(myCode, fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleLarge, color = PulseAmber)
                            }
                            Row {
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(myCode))
                                    onToast(strings.copiedMsg)
                                }) { Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy) }
                                IconButton(onClick = {
                                    ExportHelper.shareText(context, strings.appName, "Únete a Pulso con mi código: $myCode")
                                }) { Icon(Icons.Rounded.Share, contentDescription = strings.shareInviteCode) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("${S.referralsCount}: ${referrals.size}", style = MaterialTheme.typography.labelLarge)
                            Text("${S.bonusDaysLabel}: ${priv?.bonusDays ?: 0}", style = MaterialTheme.typography.labelLarge, color = StatusOnline)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = referralInput,
                                onValueChange = { referralInput = it.uppercase().take(24) },
                                placeholder = { Text(S.redeemHint) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    onRedeemReferral(referralInput)
                                    referralInput = ""
                                },
                                enabled = referralInput.length >= 6,
                                shape = RoundedCornerShape(14.dp),
                            ) { Text(S.redeemAction) }
                        }
                    }
                }
            }
        }

        // Security: Biometrics + 2FA TOTP
        item { SectionHeader(S.securityTitle) }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = PulseCoral)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(S.biometricLockLabel, style = MaterialTheme.typography.titleMedium)
                                Text(S.biometricDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = localPrefs.biometricLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !BiometricHelper.canAuthenticate(context)) {
                                    onToast(strings.biometricUnavailable)
                                } else {
                                    onSetBiometricLock(enabled)
                                    onUpdatePrivatePrefs(mapOf("biometricEnabled" to enabled))
                                }
                            },
                            modifier = Modifier.testTag("biometric_toggle"),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = PulseAmber)
                            Spacer(Modifier.width(10.dp))
                            Text(S.twoFactorLabel, style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = priv?.twoFactorEnabled == true,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    pendingSecret = CryptoUtils.generateTotpSecret()
                                    totpInput = ""
                                    totpError = false
                                    show2faDialog = true
                                } else {
                                    onDisable2fa()
                                }
                            },
                            modifier = Modifier.testTag("two_factor_toggle"),
                        )
                    }
                }
            }
        }

        // Notifications
        item { SectionHeader(S.notificationsTitle) }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow(S.notifMessages, priv?.notifMessages ?: true) {
                        onUpdatePrivatePrefs(mapOf("notifMessages" to it))
                    }
                    ToggleRow(S.notifNearby, priv?.notifNearby ?: true) {
                        onUpdatePrivatePrefs(mapOf("notifNearby" to it))
                    }
                    ToggleRow(S.notifCalls, priv?.notifCalls ?: true) {
                        onUpdatePrivatePrefs(mapOf("notifCalls" to it))
                    }
                    ToggleRow(S.notifSecurity, priv?.notifSecurity ?: true) {
                        onUpdatePrivatePrefs(mapOf("notifSecurity" to it))
                    }
                    ToggleRow(S.quietHours, priv?.quietHoursEnabled ?: false) {
                        onUpdatePrivatePrefs(mapOf("quietHoursEnabled" to it))
                    }
                    OutlinedButton(
                        onClick = {
                            if (NotificationHelper.hasNotificationPermission(context)) onTestNotification()
                            else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else onTestNotification()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(S.testNotification)
                    }
                    Text(
                        S.fcmNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Cloud Backups
        item { SectionHeader(S.backupsTitle) }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow(S.autoBackupLabel, priv?.autoBackupEnabled ?: true) {
                        onUpdatePrivatePrefs(mapOf("autoBackupEnabled" to it))
                    }
                    Button(
                        onClick = { onCreateBackup("Manual snapshot") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_backup_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(S.createBackupNow)
                    }
                    if (backups.isEmpty()) {
                        Text(S.noBackups, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        items(backups.take(5), key = { "bkp_${it.id}" }) { bkp ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${bkp.label} (${bkp.source})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "SHA-256: ${bkp.checksumSha256.take(12)} · ${bkp.sizeBytes} B",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { onRestoreBackup(bkp) }) {
                        Icon(Icons.Rounded.Restore, contentDescription = S.restoreBackup, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(S.restoreBackup)
                    }
                }
            }
        }

        // Theme & Language
        item { SectionHeader(S.appearanceTitle) }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.SYSTEM to S.themeSystem,
                                ThemeMode.DARK to S.themeDark,
                                ThemeMode.LIGHT to S.themeLight,
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = localPrefs.themeMode == mode,
                                    onClick = {
                                        onSetThemeMode(mode)
                                        onUpdatePrivatePrefs(mapOf("themeMode" to mode.name))
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    ToggleRow(S.dynamicColorLabel, localPrefs.useDynamicColor, onSetDynamicColor)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = localPrefs.language == lang,
                                    onClick = { onSetLanguage(lang) },
                                    label = { Text(lang.label) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = S.signOut, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(S.signOut)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile?.displayName.orEmpty()) }
        var age by remember { mutableStateOf(profile?.ageRange ?: "25-34") }
        var bio by remember { mutableStateOf(profile?.bio.orEmpty()) }
        var discoverable by remember { mutableStateOf(profile?.discoverable ?: true) }
        var approx by remember { mutableStateOf(profile?.locationApprox ?: true) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(S.editProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text(S.displayNameLabel) }, singleLine = true)
                    OutlinedTextField(value = age, onValueChange = { age = it.take(16) }, label = { Text(S.ageRangeLabel) }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(240) }, label = { Text(S.bioLabel) }, maxLines = 3)
                    ToggleRow(S.discoverableLabel, discoverable) { discoverable = it }
                    ToggleRow(S.locationApproxLabel, approx) { approx = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfile(name, age, bio, profile?.interests ?: listOf("Música"), discoverable, approx, profile?.onlineStatus ?: "online")
                    showEditDialog = false
                }) { Text(S.saveChanges) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(S.cancel) } },
        )
    }

    if (show2faDialog) {
        val currentLiveCode = remember(pendingSecret) { CryptoUtils.computeTotpCode(pendingSecret) }
        AlertDialog(
            onDismissRequest = { show2faDialog = false },
            title = { Text(S.twoFactorSetupTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            pendingSecret,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    TextButton(onClick = {
                        clipboard.setText(AnnotatedString(pendingSecret))
                        onToast(strings.copiedMsg)
                    }) { Text(strings.copy) }
                    Text(
                        "Demo live TOTP: $currentLiveCode",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = PulseAmber,
                    )
                    OutlinedTextField(
                        value = totpInput,
                        onValueChange = { totpInput = it.filter(Char::isDigit).take(6); totpError = false },
                        label = { Text(S.enterTotpCode) },
                        isError = totpError,
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (onEnable2fa(pendingSecret, totpInput)) show2faDialog = false
                    else totpError = true
                }) { Text(S.verifyCode) }
            },
            dismissButton = { TextButton(onClick = { show2faDialog = false }) { Text(S.cancel) } },
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
