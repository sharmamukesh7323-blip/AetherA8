package com.aether.ai.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.ai.data.*

data class QuickAction(val title: String, val prompt: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AetherDashboard(
    coreState: AiCoreState,
    micRms: Float,
    partialTranscript: String,
    messages: List<ChatMessage>,
    notes: List<AetherNote>,
    settings: AetherSettings,
    isOnline: Boolean,
    errorMessage: String?,
    onSendMessage: (String) -> Unit,
    onMicClick: () -> Unit,
    onCoreClick: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onShareMessage: (String) -> Unit,
    onUpdateSettings: (AetherSettings) -> Unit,
    onClearHistory: () -> Unit,
    onDismissError: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val quickActions = remember {
        listOf(
            QuickAction("Weather", "What is the current weather today?", Icons.Default.Cloud),
            QuickAction("Date & Time", "Tell me the exact current date and time.", Icons.Default.Schedule),
            QuickAction("Set Reminder", "Remind me to check emails in 15 minutes", Icons.Default.Alarm),
            QuickAction("Take Note", "Take a note: Review Aether AI project", Icons.Default.EditNote),
            QuickAction("Open YouTube", "Open YouTube", Icons.Default.PlayCircle)
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val bgBrush = if (settings.isDarkMode) {
        Brush.verticalGradient(listOf(Color(0xFF030711), Color(0xFF09152B), Color(0xFF040914)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFE3F1FC), Color(0xFFF5FAFF), Color(0xFFDCECFB)))
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("AETHER AI", fontWeight = FontWeight.Bold, letterSpacing = 2.sp, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isOnline) Color(0x3300E676) else Color(0x33FF5252),
                                border = BorderStroke(1.dp, if (isOnline) Color(0xFF00E676) else Color(0xFFFF5252))
                            ) {
                                Text(
                                    text = if (isOnline) "ONLINE" else "OFFLINE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOnline) Color(0xFF00E676) else Color(0xFFFF5252),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text("Welcome back, ${settings.userName}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                    }
                },
                actions = {
                    IconButton(onClick = { showNotesDialog = true }) { Icon(Icons.Default.Description, "Notes", tint = MaterialTheme.colorScheme.primary) }
                    IconButton(onClick = { onUpdateSettings(settings.copy(autoSpeakResponses = !settings.autoSpeakResponses)) }) {
                        Icon(if (settings.autoSpeakResponses) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, "TTS", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showSettingsSheet = true }) { Icon(Icons.Default.Settings, "Settings", tint = MaterialTheme.colorScheme.primary) }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).navigationBarsPadding().imePadding()
                ) {
                    OutlinedTextField(
                        value = if (coreState == AiCoreState.LISTENING && partialTranscript.isNotBlank()) partialTranscript else inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text(if (coreState == AiCoreState.LISTENING) "Listening..." else "Ask Aether anything...", fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (inputText.isNotBlank()) {
                        IconButton(
                            onClick = { val msg = inputText.trim(); inputText = ""; onSendMessage(msg) },
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    IconButton(
                        onClick = onMicClick,
                        modifier = Modifier.size(50.dp).clip(CircleShape).background(if (coreState == AiCoreState.LISTENING) Color(0xFFFF1744) else MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(if (coreState == AiCoreState.LISTENING) Icons.Default.Stop else Icons.Default.Mic, "Mic", tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize().background(bgBrush).padding(innerPadding)) {
            if (errorMessage != null) {
                Surface(
                    color = Color(0x33FF5252),
                    border = BorderStroke(1.dp, Color(0xFFFF5252)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(errorMessage, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = onDismissError, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.Close, "Dismiss") }
                    }
                }
            }

            HolographicCore(state = coreState, micRms = micRms, onCoreClick = onCoreClick)

            Text(
                text = when (coreState) {
                    AiCoreState.IDLE -> "CORE READY 鈥� TAP OR SPEAK"
                    AiCoreState.LISTENING -> "LISTENING TO VOICE..."
                    AiCoreState.THINKING -> "NEURAL PROCESSING..."
                    AiCoreState.SPEAKING -> "AETHER SPEAKING (TAP TO INTERRUPT)"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quickActions) { action ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { onSendMessage(action.prompt) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Icon(action.icon, action.title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(action.title, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                items(messages, key = { it.id }) { msg ->
                    Column(horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start, modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = if (msg.isUser) MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, if (msg.isUser) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(msg.text, fontSize = 14.sp)
                                if (!msg.actionBadge.isNullOrBlank()) {
                                    Text("鈿� ${msg.actionBadge}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                                }
                                if (!msg.isUser) {
                                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                        Icon(Icons.Default.ContentCopy, "Copy", modifier = Modifier.size(16.dp).clickable { onCopyMessage(msg.text) })
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(Icons.Default.Share, "Share", modifier = Modifier.size(16.dp).clickable { onShareMessage(msg.text) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }, containerColor = MaterialTheme.colorScheme.surface) {
            var backendUrl by remember { mutableStateOf(settings.backendUrl) }
            var userName by remember { mutableStateOf(settings.userName) }
            var language by remember { mutableStateOf(settings.language) }
            var isDarkMode by remember { mutableStateOf(settings.isDarkMode) }
            var speechRate by remember { mutableFloatStateOf(settings.speechRate) }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(20.dp)) {
                Text("AETHER CORE SETTINGS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = userName, onValueChange = { userName = it }, label = { Text("Your Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = backendUrl, onValueChange = { backendUrl = it }, label = { Text("Backend HTTPS URL") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("English", "Hindi", "Hinglish").forEach { lang ->
                        FilterChip(selected = language == lang, onClick = { language = lang }, label = { Text(lang) })
                    }
                }
                Text("Speech Speed: ${String.format("%.1f", speechRate)}x")
                Slider(value = speechRate, onValueChange = { speechRate = it }, valueRange = 0.6f..1.8f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark Mode", modifier = Modifier.weight(1f))
                    Switch(checked = isDarkMode, onCheckedChange = { isDarkMode = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { onClearHistory(); showSettingsSheet = false }, modifier = Modifier.weight(1f)) { Text("Clear History") }
                    Button(onClick = {
                        onUpdateSettings(settings.copy(backendUrl = backendUrl.trim(), userName = userName.trim(), language = language, isDarkMode = isDarkMode, speechRate = speechRate))
                        showSettingsSheet = false
                    }, modifier = Modifier.weight(1f)) { Text("Save") }
                }
            }
        }
    }

    if (showNotesDialog) {
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("Saved Notes (${notes.size})") },
            text = {
                if (notes.isEmpty()) Text("No notes yet.")
                else Column { notes.forEach { Text("鈥� ${it.title}: ${it.content}", modifier = Modifier.padding(vertical = 4.dp)) } }
            },
            confirmButton = { TextButton(onClick = { showNotesDialog = false }) { Text("Close") } }
        )
    }
}
