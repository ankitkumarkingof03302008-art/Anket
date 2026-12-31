package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val agentId: String,
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long,
    val actionTag: String? = null,
    val isError: Boolean = false
)

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE agentId = :agentId ORDER BY timestampMs ASC")
    fun observeByAgent(agentId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages")
    fun observeTotalCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MessageEntity): Long

    @Query("DELETE FROM messages WHERE agentId = :agentId")
    suspend fun clearAgent(agentId: String)

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}

@Database(entities = [MessageEntity::class], version = 1, exportSchema = false)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var instance: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_ai_history.db"
                ).build().also { instance = it }
            }
        }
    }
}

fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    agentType = AgentType.fromId(agentId),
    isUser = isUser,
    text = text,
    timestampMs = timestampMs,
    actionTag = actionTag,
    isError = isError
)
