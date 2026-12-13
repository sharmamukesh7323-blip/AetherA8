package com.aether.ai.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

enum class AiCoreState { IDLE, LISTENING, THINKING, SPEAKING }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val actionBadge: String? = null
)

data class AetherNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AetherSettings(
    val backendUrl: String = "http://10.0.2.2:3000/",
    val clientToken: String = "aether-client-token-v1",
    val userName: String = "Commander",
    val language: String = "English",
    val isDarkMode: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val autoSpeakResponses: Boolean = true,
    val saveChatHistory: Boolean = true,
    val allowDeviceActions: Boolean = true
)

class AetherRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aether_secure_vault", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getSettings(): AetherSettings {
        val json = prefs.getString("settings_json", null) ?: return AetherSettings()
        return try { gson.fromJson(json, AetherSettings::class.java) } catch (_: Exception) { AetherSettings() }
    }

    fun saveSettings(settings: AetherSettings) {
        prefs.edit().putString("settings_json", gson.toJson(settings)).apply()
    }

    fun getMessages(): List<ChatMessage> {
        val json = prefs.getString("chat_history_json", null) ?: return emptyList()
        val type = object : TypeToken<List<ChatMessage>>() {}.type
        return try { gson.fromJson(json, type) } catch (_: Exception) { emptyList() }
    }

    fun saveMessages(messages: List<ChatMessage>) {
        if (!getSettings().saveChatHistory) return
        prefs.edit().putString("chat_history_json", gson.toJson(messages.takeLast(100))).apply()
    }

    fun clearChatHistory() {
        prefs.edit().remove("chat_history_json").apply()
    }

    fun getNotes(): List<AetherNote> {
        val json = prefs.getString("aether_notes_json", null) ?: return emptyList()
        val type = object : TypeToken<List<AetherNote>>() {}.type
        return try { gson.fromJson(json, type) } catch (_: Exception) { emptyList() }
    }

    fun addNote(title: String, content: String): AetherNote {
        val current = getNotes().toMutableList()
        val note = AetherNote(title = title, content = content)
        current.add(0, note)
        prefs.edit().putString("aether_notes_json", gson.toJson(current)).apply()
        return note
    }
}
