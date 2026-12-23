package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class ZubyRepository(
    private val database: ZubyDatabase,
    private val preferences: ZubyPreferences,
) {
    val settings: StateFlow<ZubySettings> = preferences.settings
    val messages: Flow<List<ConversationMessageEntity>> = database.conversationDao().observeAll()
    val actionLogs: Flow<List<ActionLogEntity>> = database.actionLogDao().observeRecent()
    val codeSnippets: Flow<List<CodeSnippetEntity>> = database.codeSnippetDao().observeAll()
    val friendMessages: Flow<List<FriendMessageEntity>> = database.friendMessageDao().observeAll()
    val wakeWords: Flow<List<WakeWordEntity>> = database.wakeWordDao().observeAll()
    val hfModels: Flow<List<HfModelEntity>> = database.hfModelDao().observeAll()

    suspend fun ensureSeeded() {
        if (database.wakeWordDao().count() == 0) {
            ZubyDatabase.DEFAULT_WAKE_WORDS.forEach { database.wakeWordDao().insert(it) }
        }
        if (database.hfModelDao().count() == 0) {
            database.hfModelDao().insertAll(ZubyDatabase.DEFAULT_HF_MODELS)
        }
    }

    fun updateSettings(transform: (ZubySettings) -> ZubySettings) = preferences.update(transform)

    suspend fun addMessage(message: ConversationMessageEntity): Long =
        database.conversationDao().insert(message)

    suspend fun addActionLog(entry: ActionLogEntity): Long =
        database.actionLogDao().insert(entry)

    suspend fun saveSnippet(snippet: CodeSnippetEntity): Long =
        database.codeSnippetDao().insert(snippet)

    suspend fun deleteSnippet(id: Long) = database.codeSnippetDao().deleteById(id)

    suspend fun addFriendMessage(msg: FriendMessageEntity): Long =
        database.friendMessageDao().insert(msg)

    suspend fun updateFriendMessage(msg: FriendMessageEntity) =
        database.friendMessageDao().update(msg)

    suspend fun deleteFriendMessage(id: Long) = database.friendMessageDao().deleteById(id)

    suspend fun addWakeWord(phrase: String, languageCode: String, sensitivity: Float) {
        val cleaned = phrase.trim().lowercase()
        if (cleaned.isNotEmpty()) {
            database.wakeWordDao().insert(
                WakeWordEntity(
                    phrase = cleaned,
                    languageCode = languageCode,
                    sensitivity = sensitivity.coerceIn(0.3f, 0.95f),
                    enabled = true,
                )
            )
        }
    }

    suspend fun updateWakeWord(entry: WakeWordEntity) = database.wakeWordDao().update(entry)

    suspend fun deleteWakeWord(id: Long) = database.wakeWordDao().deleteById(id)

    suspend fun addCustomHfModel(repoId: String, displayName: String, taskType: HfTaskType, description: String) {
        val cleanedRepo = repoId.trim()
        if (cleanedRepo.contains("/")) {
            database.hfModelDao().insert(
                HfModelEntity(
                    repoId = cleanedRepo,
                    displayName = displayName.ifBlank { cleanedRepo.substringAfter("/") },
                    taskType = taskType.name,
                    description = description.ifBlank { "Custom Hugging Face model" },
                    isCustom = true,
                )
            )
        }
    }

    suspend fun deleteHfModel(repoId: String) = database.hfModelDao().deleteByRepo(repoId)

    suspend fun wipeConversationHistory() {
        database.conversationDao().clearAll()
        database.actionLogDao().clearAll()
    }

    suspend fun wipeAllLocalData() {
        database.conversationDao().clearAll()
        database.actionLogDao().clearAll()
        database.codeSnippetDao().clearAll()
        database.friendMessageDao().clearAll()
    }
}
