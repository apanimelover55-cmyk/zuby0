package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversation_messages ORDER BY timestamp ASC")
    fun observeAll(): Flow<List<ConversationMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ConversationMessageEntity): Long

    @Query("DELETE FROM conversation_messages")
    suspend fun clearAll()
}

@Dao
interface ActionLogDao {
    @Query("SELECT * FROM action_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<ActionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ActionLogEntity): Long

    @Query("DELETE FROM action_logs")
    suspend fun clearAll()
}

@Dao
interface CodeSnippetDao {
    @Query("SELECT * FROM code_snippets ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CodeSnippetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snippet: CodeSnippetEntity): Long

    @Query("DELETE FROM code_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM code_snippets")
    suspend fun clearAll()
}

@Dao
interface FriendMessageDao {
    @Query("SELECT * FROM friend_messages ORDER BY timestamp DESC LIMIT 50")
    fun observeAll(): Flow<List<FriendMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: FriendMessageEntity): Long

    @Update
    suspend fun update(message: FriendMessageEntity)

    @Query("DELETE FROM friend_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM friend_messages")
    suspend fun clearAll()
}

@Dao
interface WakeWordDao {
    @Query("SELECT * FROM wake_words ORDER BY id ASC")
    fun observeAll(): Flow<List<WakeWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: WakeWordEntity): Long

    @Update
    suspend fun update(entry: WakeWordEntity)

    @Query("DELETE FROM wake_words WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM wake_words")
    suspend fun count(): Int
}

@Dao
interface HfModelDao {
    @Query("SELECT * FROM hf_models ORDER BY isCustom ASC, displayName ASC")
    fun observeAll(): Flow<List<HfModelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(model: HfModelEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(models: List<HfModelEntity>)

    @Query("DELETE FROM hf_models WHERE repoId = :repoId")
    suspend fun deleteByRepo(repoId: String)

    @Query("SELECT COUNT(*) FROM hf_models")
    suspend fun count(): Int
}
