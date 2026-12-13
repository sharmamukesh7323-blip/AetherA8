package com.aether.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import com.aether.ai.actions.DeviceActionExecutor
import com.aether.ai.data.*
import com.aether.ai.network.*
import com.aether.ai.ui.AetherDashboard
import com.aether.ai.ui.AetherTheme
import com.aether.ai.voice.AetherVoiceManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = AetherRepository(applicationContext)
        val actionExecutor = DeviceActionExecutor(applicationContext, repository)
        setContent { AetherAppRoot(this, repository, actionExecutor) }
    }
}

@Composable
fun AetherAppRoot(context: Context, repository: AetherRepository, actionExecutor: DeviceActionExecutor) {
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(repository.getSettings()) }
    var messages by remember {
        mutableStateOf(repository.getMessages().ifEmpty {
            listOf(ChatMessage(text = "Greetings, ${settings.userName}. Aether AI Core is online.", isUser = false))
        })
    }
    var notes by remember { mutableStateOf(repository.getNotes()) }
    var isThinking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isOnline by remember { mutableStateOf(checkNetwork(context)) }
    var sendTrigger by remember { mutableStateOf<(String) -> Unit>({}) }

    val voiceManager = remember {
        AetherVoiceManager(context, onSpeechResult = { sendTrigger(it) }, onSpeechError = { errorMessage = it })
    }
    DisposableEffect(Unit) { onDispose { voiceManager.release() } }

    val isListening by voiceManager.isListening.collectAsState()
    val isSpeaking by voiceManager.isSpeaking.collectAsState()
    val micRms by voiceManager.rmsLevel.collectAsState()
    val partialTranscript by voiceManager.partialTranscript.collectAsState()

    val coreState = when {
        isListening -> AiCoreState.LISTENING
        isThinking -> AiCoreState.THINKING
        isSpeaking -> AiCoreState.SPEAKING
        else -> AiCoreState.IDLE
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) voiceManager.startListening(settings.language)
        else errorMessage = "Microphone permission required."
    }

    fun handleSendMessage(userText: String) {
        if (userText.isBlank()) return
        errorMessage = null
        voiceManager.stopSpeaking()

        val updated = messages + ChatMessage(text = userText, isUser = true)
        messages = updated
        repository.saveMessages(updated)

        isOnline = checkNetwork(context)
        if (!isOnline) {
            val reply = "Offline Mode: Local time is ${actionExecutor.getCurrentDateTimeFormatted()}."
            messages = messages + ChatMessage(text = reply, isUser = false)
            return
        }

        scope.launch {
            isThinking = true
            try {
                val api = RetrofitClientFactory.create(settings.backendUrl)
                val res = api.sendMessage(
                    token = settings.clientToken,
                    request = ChatRequestDto(
                        message = userText,
                        history = updated.takeLast(8).map { HistoryDto(it.text, it.isUser) },
                        language = settings.language,
                        userName = settings.userName,
                        deviceContext = DeviceContextDto(actionExecutor.getCurrentDateTimeFormatted())
                    )
                )
                val badge = if (settings.allowDeviceActions) actionExecutor.executeIntent(res.intent, res.intentData) else null
                notes = repository.getNotes()
                val finalMsgs = messages + ChatMessage(text = res.reply, isUser = false, actionBadge = badge)
                messages = finalMsgs
                repository.saveMessages(finalMsgs)
                if (settings.autoSpeakResponses) voiceManager.speak(res.reply, settings.language, settings.speechRate, settings.speechPitch)
            } catch (e: Exception) {
                errorMessage = "Backend error: ${e.localizedMessage ?: "Check Backend URL"}"
            } finally {
                isThinking = false
            }
        }
    }

    sendTrigger = ::handleSendMessage

    AetherTheme(darkTheme = settings.isDarkMode) {
        AetherDashboard(
            coreState = coreState,
            micRms = micRms,
            partialTranscript = partialTranscript,
            messages = messages,
            notes = notes,
            settings = settings,
            isOnline = isOnline,
            errorMessage = errorMessage,
            onSendMessage = { handleSendMessage(it) },
            onMicClick = {
                if (isListening) voiceManager.stopListening()
                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    voiceManager.startListening(settings.language)
                } else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onCoreClick = {
                if (coreState == AiCoreState.SPEAKING) voiceManager.stopSpeaking()
                else if (coreState == AiCoreState.LISTENING) voiceManager.stopListening()
                else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    voiceManager.startListening(settings.language)
                } else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onCopyMessage = { actionExecutor.copyToClipboard(it); Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show() },
            onShareMessage = { actionExecutor.shareText(it) },
            onUpdateSettings = { settings = it; repository.saveSettings(it) },
            onClearHistory = { repository.clearChatHistory(); messages = listOf(ChatMessage(text = "History cleared.", isUser = false)) },
            onDismissError = { errorMessage = null }
        )
    }
}

private fun checkNetwork(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
