package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationMessageEntity::class,
        ActionLogEntity::class,
        CodeSnippetEntity::class,
        FriendMessageEntity::class,
        WakeWordEntity::class,
        HfModelEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ZubyDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun actionLogDao(): ActionLogDao
    abstract fun codeSnippetDao(): CodeSnippetDao
    abstract fun friendMessageDao(): FriendMessageDao
    abstract fun wakeWordDao(): WakeWordDao
    abstract fun hfModelDao(): HfModelDao

    companion object {
        @Volatile
        private var INSTANCE: ZubyDatabase? = null

        fun getInstance(context: Context): ZubyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ZubyDatabase::class.java,
                    "zuby_local.db",
                ).build()
                INSTANCE = instance
                instance
            }
        }

        val DEFAULT_WAKE_WORDS = listOf(
            WakeWordEntity(phrase = "hey zuby", languageCode = "en-US", sensitivity = 0.68f, enabled = true),
            WakeWordEntity(phrase = "zuby", languageCode = "en-US", sensitivity = 0.72f, enabled = true),
            WakeWordEntity(phrase = "hola zuby", languageCode = "es-ES", sensitivity = 0.65f, enabled = false),
        )

        val DEFAULT_HF_MODELS = listOf(
            HfModelEntity(
                repoId = "meta-llama/Llama-3.1-8B-Instruct",
                displayName = "Llama 3.1 8B Instruct",
                taskType = HfTaskType.CHAT.name,
                description = "Balanced open-weight conversational reasoning via HF Router.",
            ),
            HfModelEntity(
                repoId = "Qwen/Qwen2.5-7B-Instruct",
                displayName = "Qwen 2.5 7B Instruct",
                taskType = HfTaskType.CHAT.name,
                description = "Strong multilingual assistant across English, Hindi, CJK & EU.",
            ),
            HfModelEntity(
                repoId = "Qwen/Qwen2.5-Coder-7B-Instruct",
                displayName = "Qwen 2.5 Coder 7B",
                taskType = HfTaskType.CODE.name,
                description = "Focused code generation, debugging, and refactoring model.",
            ),
            HfModelEntity(
                repoId = "mistralai/Mistral-7B-Instruct-v0.3",
                displayName = "Mistral 7B Instruct",
                taskType = HfTaskType.CHAT.name,
                description = "Fast, crisp replies and structured instruction following.",
            ),
            HfModelEntity(
                repoId = "facebook/bart-large-cnn",
                displayName = "BART Large CNN",
                taskType = HfTaskType.SUMMARIZE.name,
                description = "Privacy-friendly summarization of long chats or screen text.",
            ),
            HfModelEntity(
                repoId = "Helsinki-NLP/opus-mt-en-es",
                displayName = "OPUS-MT EN→ES",
                taskType = HfTaskType.TRANSLATE.name,
                description = "Lightweight neural translation between English and Spanish.",
            ),
        )
    }
}
