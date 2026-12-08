package com.example.model

enum class Difficulty(val label: String) {
    FOUNDATION("Foundation"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced"),
}

data class Question(
    val id: String,
    val text: String,
    val options: List<String>,
    val answerIndex: Int,
    val explanation: String,
    val difficulty: Difficulty,
    val topicTag: String,
) {
    init {
        require(options.size == 4) { "Question $id must have exactly 4 options." }
        require(answerIndex in options.indices) { "Question $id answerIndex $answerIndex out of bounds." }
    }
}

data class QuizDeck(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val estimatedMinutes: Int,
    val questions: List<Question>,
) {
    init {
        require(questions.size == 10) { "QuizDeck $id must contain exactly 10 questions." }
    }
}

data class AnswerRecord(
    val questionIndex: Int,
    val question: Question,
    val selectedOptionIndex: Int?,
    val isCorrect: Boolean,
    val timedOut: Boolean,
    val elapsedSeconds: Int,
)

enum class NotificationCategory(val label: String) {
    STREAK("Streak"),
    TIMER("Timer"),
    COMPLETION("Result"),
    PERSONAL_BEST("Personal Best"),
    SYSTEM("System"),
}

data class LiveNotification(
    val id: Long,
    val title: String,
    val body: String,
    val category: NotificationCategory,
    val timestampMillis: Long,
    val isRead: Boolean,
)

data class QuizAttemptSummary(
    val id: Long,
    val deckId: String,
    val deckTitle: String,
    val score: Int,
    val totalQuestions: Int,
    val bestStreak: Int,
    val durationSeconds: Int,
    val completedAtMillis: Long,
) {
    val accuracyPercent: Int
        get() = if (totalQuestions <= 0) 0 else ((score * 100f) / totalQuestions).toInt()
}

data class AppPreferences(
    val isDarkMode: Boolean = true,
    val timedModeEnabled: Boolean = true,
    val osNotificationsEnabled: Boolean = true,
    val streakAlertsEnabled: Boolean = true,
    val timerAlertsEnabled: Boolean = true,
)
