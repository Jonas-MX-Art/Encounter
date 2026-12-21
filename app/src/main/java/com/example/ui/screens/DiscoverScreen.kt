package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.ExportHelper
import com.example.core.LocationHelper
import com.example.core.S
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiveRadarCanvas
import com.example.ui.components.PulsoAvatar
import com.example.ui.components.TierPill
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseViolet
import com.example.ui.theme.StatusAway
import com.example.ui.theme.StatusOnline

private enum class DiscoverFilter { ALL, ONLINE, VERIFIED, KM5, KM25 }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    currentUserId: String,
    myProfileState: UiState<PublicProfile?>,
    profilesState: UiState<List<PublicProfile>>,
    locationSyncing: Boolean,
    onSyncLocation: () -> Unit,
    onSendWave: (PublicProfile) -> Unit,
    onStartChat: (PublicProfile) -> Unit,
    onSubmitReport: (targetUid: String, reason: String, note: String) -> Unit,
    onCreateQuickRoom: () -> Unit,
) {
    val context = LocalContext.current
    val strings = S
    var radarMode by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(DiscoverFilter.ALL) }
    var selectedProfile by remember { mutableStateOf<PublicProfile?>(null) }
    var reportTarget by remember { mutableStateOf<PublicProfile?>(null) }
    var reportReason by remember { mutableStateOf("harassment") }
    var reportNote by remember { mutableStateOf("") }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            onSyncLocation()
        }
    }

    val myProfile = (myProfileState as? UiState.Success)?.data
    val myLat = myProfile?.latitude ?: 40.4168
    val myLon = myProfile?.longitude ?: -3.7038

    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allProfiles, filter, myLat, myLon, currentUserId) {
        allProfiles
            .filter { p ->
                val dist = LocationHelper.haversineKm(myLat, myLon, p.latitude, p.longitude)
                when (filter) {
                    DiscoverFilter.ALL -> true
                    DiscoverFilter.ONLINE -> p.onlineStatus == "online"
                    DiscoverFilter.VERIFIED -> p.verifiedBadge
                    DiscoverFilter.KM5 -> dist <= 5.0 || p.userId == currentUserId
                    DiscoverFilter.KM25 -> dist <= 25.0 || p.userId == currentUserId
                }
            }
            .sortedWith(
                compareByDescending<PublicProfile> { it.userId == currentUserId }
                    .thenBy { LocationHelper.haversineKm(myLat, myLon, it.latitude, it.longitude) }
            )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.nearbyTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = if (myProfile?.locationApprox == true) strings.locationApproxLabel else strings.liveSyncNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (LocationHelper.hasLocationPermission(context)) onSyncLocation()
                            else locPermLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                )
                            )
                        },
                        modifier = Modifier.testTag("sync_location_button"),
                    ) {
                        if (locationSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.MyLocation, contentDescription = strings.updateLocation, tint = PulseAmber)
                        }
                    }
                    IconButton(
                        onClick = { radarMode = !radarMode },
                        modifier = Modifier.testTag("toggle_radar_button"),
                    ) {
                        Icon(
                            imageVector = if (radarMode) Icons.Rounded.GridView else Icons.Rounded.Radar,
                            contentDescription = if (radarMode) strings.gridMode else strings.radarMode,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Filters
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                val itemsList = listOf(
                    DiscoverFilter.ALL to strings.filterAll,
                    DiscoverFilter.ONLINE to strings.filterOnline,
                    DiscoverFilter.VERIFIED to strings.filterVerified,
                    DiscoverFilter.KM5 to strings.filterWithin5km,
                    DiscoverFilter.KM25 to strings.filterWithin25km,
                )
                items(itemsList) { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("filter_${key.name.lowercase()}"),
                    )
                }
            }

            AnimatedVisibility(visible = radarMode) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    LiveRadarCanvas(
                        myLat = myLat,
                        myLon = myLon,
                        profiles = filtered.filter { it.userId != currentUserId },
                    )
                }
            }

            when (profilesState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }

                is UiState.Error -> EmptyStateView(
                    icon = Icons.Rounded.Radar,
                    title = strings.nearbyTitle,
                    subtitle = profilesState.message,
                )

                is UiState.Success -> {
                    val othersCount = filtered.count { it.userId != currentUserId }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.userId }) { profile ->
                            val distKm = LocationHelper.haversineKm(myLat, myLon, profile.latitude, profile.longitude)
                            val distLabel = if (profile.userId == currentUserId) strings.youBadge
                            else LocationHelper.formatDistance(distKm, strings)
                            DiscoverTile(
                                profile = profile,
                                distanceLabel = distLabel,
                                isMe = profile.userId == currentUserId,
                                onClick = { selectedProfile = profile },
                            )
                        }

                        if (othersCount == 0) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.padding(top = 6.dp),
                                ) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.Share,
                                        title = strings.emptyNearbyTitle,
                                        subtitle = strings.emptyNearbySubtitle,
                                        actionLabel = strings.shareInviteCode,
                                        onAction = {
                                            val code = myProfile?.referralCode ?: "PULSO"
                                            ExportHelper.shareText(
                                                context,
                                                strings.appName,
                                                "Únete a Pulso con mi código: $code",
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateQuickRoom,
            containerColor = PulseCoral,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("quick_room_fab"),
        ) {
            Icon(Icons.Rounded.Videocam, contentDescription = strings.createRoom)
        }
    }

    selectedProfile?.let { profile ->
        ModalBottomSheet(onDismissRequest = { selectedProfile = null }) {
            val isMe = profile.userId == currentUserId
            val distKm = LocationHelper.haversineKm(myLat, myLon, profile.latitude, profile.longitude)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsoAvatar(
                        name = profile.displayName,
                        photoUrl = profile.photoUrl,
                        size = 72.dp,
                        onlineStatus = profile.onlineStatus,
                        verified = profile.verifiedBadge,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            TierPill(profile.tier)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${profile.ageRange} · ${if (isMe) strings.youBadge else LocationHelper.formatDistance(distKm, strings)} · ${profile.role}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    profile.bio.ifBlank { "—" },
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (profile.interests.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profile.interests) { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                if (!isMe) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSendWave(profile)
                                selectedProfile = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("wave_profile_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.WavingHand, contentDescription = strings.sendWave, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.sendWave)
                        }
                        Button(
                            onClick = {
                                onStartChat(profile)
                                selectedProfile = null
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                                .testTag("chat_profile_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.ChatBubble, contentDescription = strings.startChat, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.startChat)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = {
                            reportTarget = profile
                            selectedProfile = null
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = strings.reportUser, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.reportUser, color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    reportTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("${strings.reportUser}: ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("spam", "harassment", "safety").forEach { r ->
                            FilterChip(
                                selected = reportReason == r,
                                onClick = { reportReason = r },
                                label = { Text(r) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reportNote,
                        onValueChange = { reportNote = it.take(300) },
                        label = { Text(strings.blockNoteHint) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReport(target.userId, reportReason, reportNote)
                    reportNote = ""
                    reportTarget = null
                }) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun DiscoverTile(
    profile: PublicProfile,
    distanceLabel: String,
    isMe: Boolean,
    onClick: () -> Unit,
) {
    val dotColor = when (profile.onlineStatus) {
        "online" -> StatusOnline
        "away" -> StatusAway
        else -> MaterialTheme.colorScheme.outline
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(PulseCoral.copy(alpha = 0.72f), PulseViolet.copy(alpha = 0.72f))))
            .clickable(onClick = onClick)
            .testTag("discover_tile_${profile.userId}"),
    ) {
        if (profile.photoUrl.isNotBlank()) {
            AsyncImage(
                model = profile.photoUrl,
                contentDescription = profile.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = profile.displayName.take(1).uppercase(),
                style = MaterialTheme.typography.displayLarge,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.15f),
                        0.55f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.84f),
                    )
                ),
        )
        // Top status pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = distanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
            if (isMe) {
                Surface(color = PulseAmber, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        profile.tier,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
        }
        if (profile.verifiedBadge) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Verified",
                tint = PulseAmber,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(20.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = profile.bio.ifBlank { profile.ageRange },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
