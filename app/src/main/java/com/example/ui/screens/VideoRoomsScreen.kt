package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.S
import com.example.data.UiState
import com.example.data.VideoRoom
import com.example.ui.components.E2eeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PulsoAvatar
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusOnline

@Composable
fun VideoRoomsScreen(
    currentUserId: String,
    roomsState: UiState<List<VideoRoom>>,
    activeRoom: VideoRoom?,
    onCreateRoom: (name: String, isOpen: Boolean) -> Unit,
    onJoinRoom: (VideoRoom) -> Unit,
    onLeaveRoom: (VideoRoom) -> Unit,
    onEndRoom: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val strings = S
    var showCreateDialog by remember { mutableStateOf(false) }
    var roomName by remember { mutableStateOf("") }
    var isOpen by remember { mutableStateOf(true) }

    if (activeRoom != null) {
        BackHandler { onLeaveRoom(activeRoom) }
        ActiveVideoStage(
            currentUserId = currentUserId,
            room = activeRoom,
            onCopyCode = {
                clipboard.setText(AnnotatedString(activeRoom.roomCode))
                onToast(strings.copiedMsg)
            },
            onLeave = { onLeaveRoom(activeRoom) },
            onEnd = { onEndRoom(activeRoom.id) },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(S.roomsTitle, style = MaterialTheme.typography.headlineLarge)
                Text(
                    S.webrtcNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("create_room_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = S.createRoom, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(S.createRoom)
            }
        }

        when (roomsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> EmptyStateView(Icons.Rounded.Videocam, S.roomsTitle, roomsState.message)
            is UiState.Success -> {
                val activeRooms = roomsState.data.filter { it.status == "active" }
                if (activeRooms.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Videocam,
                        title = S.emptyRoomsTitle,
                        subtitle = S.emptyRoomsSubtitle,
                        actionLabel = S.createRoom,
                        onAction = { showCreateDialog = true },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(activeRooms, key = { it.id }) { room ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(room.roomName, style = MaterialTheme.typography.titleLarge)
                                        E2eeBadge("E2EE")
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${room.roomCode} · ${room.participantUids.size}/${room.maxParticipants} ${S.participantsLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = MonoFontFamily,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onJoinRoom(room) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("join_room_${room.id}"),
                                        ) {
                                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Entrar")
                                        }
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(room.roomCode))
                                            onToast(strings.copiedMsg)
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(S.createRoom) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it.take(60) },
                        label = { Text(S.roomNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("room_name_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isOpen,
                            onClick = { isOpen = true },
                            label = { Text(S.roomVisibilityOpen) },
                        )
                        FilterChip(
                            selected = !isOpen,
                            onClick = { isOpen = false },
                            label = { Text(S.roomVisibilityInvite) },
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateRoom(roomName.ifBlank { "Pulso Lounge" }, isOpen)
                    roomName = ""
                    showCreateDialog = false
                }) { Text(S.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(S.cancel) }
            },
        )
    }
}

@Composable
private fun ActiveVideoStage(
    currentUserId: String,
    room: VideoRoom,
    onCopyCode: () -> Unit,
    onLeave: () -> Unit,
    onEnd: () -> Unit,
) {
    var micOn by remember { mutableStateOf(true) }
    var camOn by remember { mutableStateOf(true) }
    var speakerOn by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
    ) {
        Image(
            painter = painterResource(R.drawable.img_video_ambient),
            contentDescription = room.roomName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(room.roomName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "${room.roomCode} · ${room.e2eeFingerprint.take(9)}",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = PulseAmber,
                    )
                }
                E2eeBadge("E2EE")
                IconButton(onClick = onCopyCode) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = S.copy, tint = Color.White)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                S.activeCallNotice,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f),
            )
            Spacer(Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (room.participantUids.size <= 1) 1 else 2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(room.participantUids, key = { it }) { uid ->
                    val name = room.participantNames[uid] ?: "Member"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                if (uid == currentUserId) StatusOnline.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(22.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PulsoAvatar(name = name, photoUrl = null, size = 72.dp, showStatus = false)
                            Spacer(Modifier.height(10.dp))
                            Text(name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            if (uid == room.hostUid) {
                                Text("HOST", style = MaterialTheme.typography.labelSmall, color = PulseAmber)
                            }
                        }
                    }
                }
            }

            // Call controls
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { micOn = !micOn },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (micOn) Color.White.copy(alpha = 0.14f) else StatusDanger),
                    ) {
                        Icon(if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff, contentDescription = "Mic", tint = Color.White)
                    }
                    IconButton(
                        onClick = { camOn = !camOn },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (camOn) Color.White.copy(alpha = 0.14f) else StatusDanger),
                    ) {
                        Icon(if (camOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff, contentDescription = "Cam", tint = Color.White)
                    }
                    IconButton(
                        onClick = { speakerOn = !speakerOn },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (speakerOn) PulseCoral.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f)),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speaker", tint = Color.White)
                    }
                    if (room.hostUid == currentUserId) {
                        Button(
                            onClick = onEnd,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = S.endCall, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        OutlinedButton(onClick = onLeave, shape = RoundedCornerShape(20.dp)) {
                            Text(S.leaveCall, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
