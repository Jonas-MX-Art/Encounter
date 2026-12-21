package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CryptoUtils
import com.example.core.S
import com.example.data.Conversation
import com.example.data.EncryptedMessage
import com.example.data.UiState
import com.example.ui.components.E2eeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PulsoAvatar
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.StatusEncrypted

@Composable
fun ChatsScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    selectedConversation: Conversation?,
    messagesState: UiState<List<EncryptedMessage>>,
    onSelectConversation: (String?) -> Unit,
    onSendMessage: (Conversation, String, String) -> Unit,
    onStartVideoRoomFromChat: (Conversation) -> Unit,
) {
    val strings = S
    if (selectedConversation != null) {
        BackHandler { onSelectConversation(null) }
        ChatThreadView(
            currentUserId = currentUserId,
            conversation = selectedConversation,
            messagesState = messagesState,
            onBack = { onSelectConversation(null) },
            onSend = { text, type -> onSendMessage(selectedConversation, text, type) },
            onVideoInvite = {
                onSendMessage(selectedConversation, "📹 ${strings.callInviteSent}", "call_invite")
                onStartVideoRoomFromChat(selectedConversation)
            },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(S.chatsTitle, style = MaterialTheme.typography.headlineLarge)
                E2eeBadge("AES-256")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                S.e2eeBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when (conversationsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> EmptyStateView(
                icon = Icons.Rounded.Lock,
                title = S.chatsTitle,
                subtitle = conversationsState.message,
            )
            is UiState.Success -> {
                val convs = conversationsState.data
                if (convs.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.Lock,
                        title = S.emptyChatsTitle,
                        subtitle = S.emptyChatsSubtitle,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(convs, key = { it.id }) { conv ->
                            val peerUid = conv.memberUids.firstOrNull { it != currentUserId } ?: ""
                            val peerName = conv.peerNames[peerUid] ?: conv.title
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectConversation(conv.id) }
                                    .testTag("conversation_${conv.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PulsoAvatar(name = peerName, photoUrl = null, size = 50.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                peerName,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            E2eeBadge("E2EE")
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            conv.lastMessageLabel.ifBlank { S.encryptedLabel },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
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

@Composable
private fun ChatThreadView(
    currentUserId: String,
    conversation: Conversation,
    messagesState: UiState<List<EncryptedMessage>>,
    onBack: () -> Unit,
    onSend: (String, String) -> Unit,
    onVideoInvite: () -> Unit,
) {
    val strings = S
    val peerUid = conversation.memberUids.firstOrNull { it != currentUserId } ?: ""
    val peerName = conversation.peerNames[peerUid] ?: conversation.title
    var draft by remember { mutableStateOf("") }
    var showKeyDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = S.close)
                }
                PulsoAvatar(name = peerName, photoUrl = null, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(peerName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "AES-256-GCM · ${conversation.safetyFingerprint.take(9)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEncrypted,
                    )
                }
                IconButton(onClick = { showKeyDialog = true }) {
                    Icon(Icons.Rounded.Security, contentDescription = S.safetyNumber, tint = StatusEncrypted)
                }
                IconButton(onClick = onVideoInvite) {
                    Icon(Icons.Rounded.Videocam, contentDescription = S.roomsTitle, tint = PulseCoral)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                val plaintext = remember(msg.id, msg.ciphertext) {
                    CryptoUtils.decryptMessage(msg.ciphertext, msg.iv, conversation.id, conversation.memberUids)
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
                ) {
                    Surface(
                        color = if (isMine) PulseCoral else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp,
                        ),
                        modifier = Modifier.widthIn(max = 280.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                plaintext,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Encrypted",
                                    tint = if (isMine) Color.White.copy(alpha = 0.7f) else StatusEncrypted,
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    msg.msgType.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick encrypted actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = { onSend("👋", "wave") }) {
                Icon(Icons.Rounded.WavingHand, contentDescription = S.sendWave, tint = MaterialTheme.colorScheme.secondary)
            }
            IconButton(onClick = { onSend("📍 ${strings.locationSharedLabel}", "location") }) {
                Icon(Icons.Rounded.MyLocation, contentDescription = strings.locationSharedLabel, tint = MaterialTheme.colorScheme.tertiary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(S.messageHint) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
                shape = RoundedCornerShape(24.dp),
                singleLine = true,
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(PulseCoral)
                    .clickable(enabled = draft.isNotBlank()) {
                        onSend(draft, "text")
                        draft = ""
                    }
                    .testTag("chat_send_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }

    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text(S.verifyKeyTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(S.e2eeBanner, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            conversation.safetyFingerprint,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = StatusEncrypted,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text(S.close) }
            },
        )
    }
}
