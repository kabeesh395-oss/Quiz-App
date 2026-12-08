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
import com.example.model.LiveNotification
import com.example.model.NotificationCategory
import com.example.model.QuizAttemptSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: String,
    val deckTitle: String,
    val score: Int,
    val totalQuestions: Int,
    val bestStreak: Int,
    val durationSeconds: Int,
    val completedAtMillis: Long,
)

@Entity(tableName = "live_notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val categoryName: String,
    val timestampMillis: Long,
    val isRead: Boolean = false,
)

@Dao
interface QuizAttemptDao {
    @Query("SELECT * FROM quiz_attempts ORDER BY completedAtMillis DESC")
    fun observeAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT MAX(score) FROM quiz_attempts WHERE deckId = :deckId")
    suspend fun getBestScoreForDeck(deckId: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: QuizAttemptEntity): Long

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearAttempts()
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM live_notifications ORDER BY timestampMillis DESC LIMIT 60")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE live_notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("DELETE FROM live_notifications")
    suspend fun clearNotifications()
}

@Database(
    entities = [QuizAttemptEntity::class, NotificationEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class QuizPulseDatabase : RoomDatabase() {
    abstract fun quizAttemptDao(): QuizAttemptDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var instance: QuizPulseDatabase? = null

        fun getInstance(context: Context): QuizPulseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuizPulseDatabase::class.java,
                    "quizpulse_local.db",
                ).build().also { instance = it }
            }
        }
    }
}

class QuizRepository(
    private val attemptDao: QuizAttemptDao,
    private val notificationDao: NotificationDao,
) {
    val attempts: Flow<List<QuizAttemptSummary>> = attemptDao.observeAttempts().map { rows ->
        rows.map { row ->
            QuizAttemptSummary(
                id = row.id,
                deckId = row.deckId,
                deckTitle = row.deckTitle,
                score = row.score,
                totalQuestions = row.totalQuestions,
                bestStreak = row.bestStreak,
                durationSeconds = row.durationSeconds,
                completedAtMillis = row.completedAtMillis,
            )
        }
    }

    val notifications: Flow<List<LiveNotification>> = notificationDao.observeNotifications().map { rows ->
        rows.map { row ->
            val category = runCatching { NotificationCategory.valueOf(row.categoryName) }
                .getOrDefault(NotificationCategory.SYSTEM)
            LiveNotification(
                id = row.id,
                title = row.title,
                body = row.body,
                category = category,
                timestampMillis = row.timestampMillis,
                isRead = row.isRead,
            )
        }
    }

    suspend fun getBestScoreForDeck(deckId: String): Int? = attemptDao.getBestScoreForDeck(deckId)

    suspend fun recordAttempt(
        deckId: String,
        deckTitle: String,
        score: Int,
        totalQuestions: Int,
        bestStreak: Int,
        durationSeconds: Int,
        completedAtMillis: Long = System.currentTimeMillis(),
    ): Long {
        return attemptDao.insertAttempt(
            QuizAttemptEntity(
                deckId = deckId,
                deckTitle = deckTitle,
                score = score,
                totalQuestions = totalQuestions,
                bestStreak = bestStreak,
                durationSeconds = durationSeconds,
                completedAtMillis = completedAtMillis,
            ),
        )
    }

    suspend fun clearAttempts() = attemptDao.clearAttempts()

    suspend fun recordNotification(
        title: String,
        body: String,
        category: NotificationCategory,
        timestampMillis: Long = System.currentTimeMillis(),
    ): LiveNotification {
        val id = notificationDao.insertNotification(
            NotificationEntity(
                title = title,
                body = body,
                categoryName = category.name,
                timestampMillis = timestampMillis,
                isRead = false,
            ),
        )
        return LiveNotification(
            id = id,
            title = title,
            body = body,
            category = category,
            timestampMillis = timestampMillis,
            isRead = false,
        )
    }

    suspend fun markAllNotificationsRead() = notificationDao.markAllRead()

    suspend fun clearNotifications() = notificationDao.clearNotifications()
}
