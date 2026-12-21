package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OnlinePrediction
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.ExportHelper
import com.example.core.S
import com.example.data.AuditLog
import com.example.data.CloudBackup
import com.example.data.Conversation
import com.example.data.ModerationReport
import com.example.data.PlatformConfig
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.data.PulsoApiClient
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.VideoRoom
import com.example.ui.components.BarDistributionChart
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatTile
import com.example.ui.components.TierPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseViolet
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusOnline

@Composable
fun InsightsScreen(
    language: AppLanguage,
    isAdmin: Boolean,
    isAdminUnlocked2fa: Boolean,
    privateUser: PrivateUser?,
    profilesState: UiState<List<PublicProfile>>,
    conversationsState: UiState<List<Conversation>>,
    roomsState: UiState<List<VideoRoom>>,
    backupsState: UiState<List<CloudBackup>>,
    auditLogsState: UiState<List<AuditLog>>,
    reportsState: UiState<List<ModerationReport>>,
    configState: UiState<PlatformConfig?>,
    apiCheckResult: String?,
    onVerify2faForAdmin: (String) -> Boolean,
    onAdminSetRole: (String, UserRole) -> Unit,
    onAdminResolveReport: (String, String) -> Unit,
    onAdminSaveConfig: (Boolean, Boolean, Boolean, Long) -> Unit,
    onTestApiHealth: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val backups = (backupsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val config = (configState as? UiState.Success)?.data

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            S.insightsTitle,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(S.tabAnalytics) },
                modifier = Modifier.testTag("tab_analytics"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(S.tabAdmin) },
                modifier = Modifier.testTag("tab_admin"),
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(S.tabApi) },
                modifier = Modifier.testTag("tab_api"),
            )
        }

        when (selectedTab) {
            0 -> AnalyticsTab(
                profiles = profiles,
                conversationsCount = conversations.size,
                rooms = rooms,
                backupsCount = backups.size,
                reportsCount = reports.size,
                auditLogs = auditLogs,
                onToast = onToast,
            )
            1 -> AdminTab(
                isAdmin = isAdmin,
                twoFactorEnabled = privateUser?.twoFactorEnabled == true,
                isAdminUnlocked2fa = isAdminUnlocked2fa,
                profiles = profiles,
                auditLogs = auditLogs,
                reports = reports,
                config = config,
                onVerify2fa = onVerify2faForAdmin,
                onSetRole = onAdminSetRole,
                onResolveReport = onAdminResolveReport,
                onSaveConfig = onAdminSaveConfig,
            )
            2 -> RestApiTab(
                language = language,
                savedBaseUrl = privateUser?.apiBaseUrl.orEmpty(),
                apiCheckResult = apiCheckResult,
                onTestHealth = onTestApiHealth,
            )
        }
    }
}

@Composable
private fun AnalyticsTab(
    profiles: List<PublicProfile>,
    conversationsCount: Int,
    rooms: List<VideoRoom>,
    backupsCount: Int,
    reportsCount: Int,
    auditLogs: List<AuditLog>,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val strings = S
    val onlineCount = profiles.count { it.onlineStatus == "online" }
    val freeCount = profiles.count { it.tier == "FREE" }
    val plusCount = profiles.count { it.tier == "PLUS" }
    val proCount = profiles.count { it.tier == "PRO" }
    val sparkSeries = listOf(
        profiles.size.toFloat(),
        (profiles.size + conversationsCount).toFloat(),
        (onlineCount + rooms.size + 1).toFloat(),
        (auditLogs.size.coerceAtMost(20) + backupsCount).toFloat(),
        (profiles.size + rooms.size + backupsCount + 1).toFloat(),
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(S.kpiProfiles, profiles.size.toString(), Icons.Rounded.Group, PulseCoral, Modifier.weight(1f))
                StatTile(S.kpiOnline, onlineCount.toString(), Icons.Rounded.OnlinePrediction, StatusOnline, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(S.kpiChats, conversationsCount.toString(), Icons.Rounded.ChatBubble, PulseViolet, Modifier.weight(1f))
                StatTile(S.kpiRooms, rooms.count { it.status == "active" }.toString(), Icons.Rounded.Videocam, PulseAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(S.kpiBackups, backupsCount.toString(), Icons.Rounded.Backup, StatusOnline, Modifier.weight(1f))
                StatTile(S.kpiReports, reportsCount.toString(), Icons.Rounded.Flag, StatusDanger, Modifier.weight(1f))
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(S.activityChartTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SparklineChart(values = sparkSeries, lineColor = PulseCoral)
                }
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(S.tierBreakdownTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    BarDistributionChart(
                        listOf(
                            Triple("FREE", freeCount, MaterialTheme.colorScheme.outline),
                            Triple("PLUS", plusCount, PulseViolet),
                            Triple("PRO", proCount, PulseAmber),
                        )
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val csv = ExportHelper.buildCsvReport(profiles, rooms, auditLogs, conversationsCount, backupsCount)
                        ExportHelper.shareText(context, "Pulso Analytics CSV", csv, "text/csv")
                        onToast(strings.exportSuccess)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = strings.exportCsv, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.exportCsv)
                }
                OutlinedButton(
                    onClick = {
                        val json = ExportHelper.buildJsonReport(profiles, rooms, auditLogs, conversationsCount, backupsCount)
                        ExportHelper.shareText(context, "Pulso Analytics JSON", json, "application/json")
                        onToast(strings.exportSuccess)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_json_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(S.exportJson)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AdminTab(
    isAdmin: Boolean,
    twoFactorEnabled: Boolean,
    isAdminUnlocked2fa: Boolean,
    profiles: List<PublicProfile>,
    auditLogs: List<AuditLog>,
    reports: List<ModerationReport>,
    config: PlatformConfig?,
    onVerify2fa: (String) -> Boolean,
    onSetRole: (String, UserRole) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onSaveConfig: (Boolean, Boolean, Boolean, Long) -> Unit,
) {
    if (!isAdmin) {
        EmptyStateView(
            icon = Icons.Rounded.AdminPanelSettings,
            title = S.adminRestrictedTitle,
            subtitle = S.adminRestrictedDesc,
        )
        return
    }

    var totpInput by remember { mutableStateOf("") }
    var totpError by remember { mutableStateOf(false) }

    if (twoFactorEnabled && !isAdminUnlocked2fa) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = PulseAmber, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(12.dp))
            Text(S.verify2faToUnlock, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = totpInput,
                onValueChange = { totpInput = it.filter(Char::isDigit).take(6); totpError = false },
                label = { Text(S.enterTotpCode) },
                isError = totpError,
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                if (!onVerify2fa(totpInput)) totpError = true
            }) { Text(S.verifyCode) }
        }
        return
    }

    var maintenance by remember(config?.maintenanceMode) { mutableStateOf(config?.maintenanceMode ?: false) }
    var signups by remember(config?.signupsEnabled) { mutableStateOf(config?.signupsEnabled ?: true) }
    var stripeLive by remember(config?.stripeLiveEnabled) { mutableStateOf(config?.stripeLiveEnabled ?: false) }
    var radiusText by remember(config?.defaultRadiusKm) { mutableStateOf((config?.defaultRadiusKm ?: 50L).toString()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader(S.platformSettings) }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(S.maintenanceMode, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(S.signupsEnabled, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = signups, onCheckedChange = { signups = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Stripe Live Mode", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = stripeLive, onCheckedChange = { stripeLive = it })
                    }
                    OutlinedTextField(
                        value = radiusText,
                        onValueChange = { radiusText = it.filter(Char::isDigit).take(3) },
                        label = { Text(S.defaultRadiusLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSaveConfig(maintenance, signups, stripeLive, radiusText.toLongOrNull() ?: 50L) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text(S.saveConfig) }
                }
            }
        }

        item { SectionHeader(S.roleManagement) }
        items(profiles, key = { "role_${it.userId}" }) { p ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(p.displayName, style = MaterialTheme.typography.titleMedium)
                        TierPill(p.tier)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = p.role == role.name,
                                onClick = { onSetRole(p.userId, role) },
                                label = { Text(role.name) },
                            )
                        }
                    }
                }
            }
        }

        item { SectionHeader(S.moderationReports) }
        if (reports.isEmpty()) {
            item { Text(S.noReports, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(reports, key = { "rep_${it.id}" }) { rep ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rep.reason.uppercase()} · ${rep.status}", style = MaterialTheme.typography.titleSmall)
                            Text(rep.note.ifBlank { rep.targetUid }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (rep.status != "resolved") {
                            OutlinedButton(onClick = { onResolveReport(rep.id, "resolved") }) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Resolve", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader(S.auditTrailTitle) }
        if (auditLogs.isEmpty()) {
            item { Text(S.noAuditLogs, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(auditLogs.take(20), key = { "log_${it.id}" }) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "${log.action} · ${log.severity.uppercase()}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.severity == "warning") PulseAmber else StatusOnline,
                        )
                        Text(log.detail, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun RestApiTab(
    language: AppLanguage,
    savedBaseUrl: String,
    apiCheckResult: String?,
    onTestHealth: (String) -> Unit,
) {
    var baseUrl by remember(savedBaseUrl) { mutableStateOf(savedBaseUrl.ifBlank { "https://api.pulso.example" }) }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Http, contentDescription = null, tint = PulseViolet)
                        Spacer(Modifier.width(8.dp))
                        Text(S.tabApi, style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text(S.apiBaseUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onTestHealth(baseUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_health_check_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text(S.apiHealthCheck) }
                    if (!apiCheckResult.isNullOrBlank()) {
                        Text(
                            apiCheckResult,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = PulseAmber,
                        )
                    }
                }
            }
        }
        item { SectionHeader(S.apiEndpointsTitle) }
        items(PulsoApiClient.endpoints) { spec ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = when (spec.method) {
                            "GET" -> StatusOnline.copy(alpha = 0.16f)
                            "POST" -> PulseCoral.copy(alpha = 0.16f)
                            else -> PulseAmber.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            spec.method,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (spec.method) {
                                "GET" -> StatusOnline
                                "POST" -> PulseCoral
                                else -> PulseAmber
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.path, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (language == AppLanguage.ES) spec.summaryEs else spec.summaryEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
