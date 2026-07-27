package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AboutModal
import com.example.ui.components.AiCoreAnimation
import com.example.ui.components.ChatBubble
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.HistoryDrawer
import com.example.ui.components.JarvisHeader
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DeepCharcoalBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.UserBubbleBg
import com.example.ui.theme.VioletAccent
import com.example.ui.viewmodel.JarvisViewModel
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val currentSessionId by viewModel.currentSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.currentMessages.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val inputText by viewModel.inputText.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current

    var showAboutModal by remember { mutableStateOf(false) }
    var showNewChatConfirm by remember { mutableStateOf(false) }

    val groupedSessions = remember(allSessions) {
        viewModel.getGroupedSessions(allSessions)
    }

    // Auto-scroll when new messages arrive or thinking status changes
    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty() || isThinking) {
            val targetIndex = (messages.size + (if (isThinking) 1 else 0)).coerceAtLeast(0)
            if (targetIndex > 0) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HistoryDrawer(
                groups = groupedSessions,
                currentSessionId = currentSessionId,
                onSelectSession = { sessionId ->
                    viewModel.selectSession(sessionId)
                    coroutineScope.launch { drawerState.close() }
                },
                onNewChat = {
                    showNewChatConfirm = true
                    coroutineScope.launch { drawerState.close() }
                },
                onDeleteSession = { sessionId ->
                    viewModel.deleteSession(sessionId)
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                JarvisHeader(
                    onMenuClick = { coroutineScope.launch { drawerState.open() } },
                    onNewChatClick = {
                        if (messages.isNotEmpty()) {
                            showNewChatConfirm = true
                        } else {
                            viewModel.startNewChat()
                        }
                    },
                    onAboutClick = { showAboutModal = true }
                )
            },
            containerColor = DeepCharcoalBg,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Main Chat Message Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (messages.isEmpty() && !isThinking) {
                        EmptyChatState(
                            onSuggestionClick = { suggestion ->
                                viewModel.onInputTextChanged(suggestion)
                                viewModel.sendMessage()
                            }
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
                        ) {
                            items(messages, key = { it.messageId }) { msg ->
                                ChatBubble(
                                    message = msg
                                )
                            }

                            if (isThinking) {
                                item {
                                    ThinkingIndicator(text = "JarvisCore is synthesizing intelligence...")
                                }
                            }
                        }
                    }

                    // Friendly Error Recovery Toast/Banner
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        AnimatedVisibility(
                            visible = errorMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            GlassCard(
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = Color(0xFF2E1520),
                                gradientBorder = Brush.linearGradient(listOf(Color.Red.copy(alpha = 0.8f), VioletAccent))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = errorMessage ?: "Jarvis is thinking too hard, try again 🤖",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row {
                                        TextButton(onClick = {
                                            viewModel.clearError()
                                            viewModel.sendMessage()
                                        }) {
                                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Retry", color = CyanAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(onClick = { viewModel.clearError() }, modifier = Modifier.size(32.dp)) {
                                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Bar Area
                ChatInputBar(
                    inputText = inputText,
                    onInputChanged = { viewModel.onInputTextChanged(it) },
                    onSend = {
                        keyboardController?.hide()
                        viewModel.sendMessage()
                    },
                    isBusy = isThinking
                )
            }
        }
    }

    if (showAboutModal) {
        AboutModal(onDismiss = { showAboutModal = false })
    }

    if (showNewChatConfirm) {
        ConfirmDialog(
            onConfirm = { viewModel.startNewChat() },
            onDismiss = { showNewChatConfirm = false }
        )
    }
}

@Composable
fun EmptyChatState(
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AiCoreAnimation(size = 96.dp, isThinking = false)
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "JARVIS CORE 1.15",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp
        )
        Text(
            text = "AsiCloud Flagship Intelligence",
            color = VioletAccent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Ask anything in Uzbek, Russian, or English — real-time intelligence at your fingertips.",
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        val suggestions = listOf(
            "Salom Jarvis, Toshkent haqi̇da gapirib ber 👋",
            "Расскажи интересные факты про ИИ и будущее 🤖",
            "What are the key differences between quantum and classical computing?"
        )

        suggestions.forEach { suggestion ->
            GlassCard(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = UserBubbleBg.copy(alpha = 0.6f),
                gradientBorder = Brush.linearGradient(listOf(GlassBorder, Color.Transparent)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSuggestionClick(suggestion) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💬",
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = suggestion,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
fun ThinkingIndicator(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AiCoreAnimation(size = 32.dp, isThinking = true)
        Spacer(modifier = Modifier.width(12.dp))
        GlassCard(
            shape = RoundedCornerShape(16.dp),
            backgroundColor = DarkSurface.copy(alpha = 0.8f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = text,
                    color = CyanAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun ChatInputBar(
    inputText: String,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    isBusy: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DeepCharcoalBg,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Text Input Field
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChanged,
                placeholder = {
                    Text(
                        text = "Ask Jarvis anything...",
                        color = TextTertiary,
                        fontSize = 14.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = DarkSurface,
                    focusedBorderColor = CyanAccent,
                    unfocusedBorderColor = GlassBorder,
                    cursorColor = CyanAccent
                ),
                shape = RoundedCornerShape(22.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (inputText.isNotBlank() && !isBusy) onSend()
                }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Send Button
            val canSend = inputText.isNotBlank() && !isBusy
            val sendBg = if (canSend) {
                Brush.linearGradient(listOf(CyanAccent, VioletAccent))
            } else {
                Brush.linearGradient(listOf(GlassBorder, GlassBorder))
            }

            IconButton(
                onClick = onSend,
                enabled = canSend,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(brush = sendBg)
                    .testTag("send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Message",
                    tint = if (canSend) Color.Black else TextTertiary
                )
            }
        }
    }
}
