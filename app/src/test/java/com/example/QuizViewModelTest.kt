package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.PreferencesRepository
import com.example.data.QuizCatalog
import com.example.data.QuizPulseDatabase
import com.example.data.QuizRepository
import com.example.model.NotificationCategory
import com.example.notifications.NotificationDispatcher
import com.example.viewmodel.QuizFlowState
import com.example.viewmodel.QuizViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuizViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var database: QuizPulseDatabase
    private lateinit var repository: QuizRepository
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var fakeDispatcher: RecordingNotificationDispatcher
    private lateinit var viewModel: QuizViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("quizpulse_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, QuizPulseDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
        repository = QuizRepository(database.quizAttemptDao(), database.notificationDao())
        preferencesRepository = PreferencesRepository(context)
        fakeDispatcher = RecordingNotificationDispatcher()
        viewModel = QuizViewModel(
            repository = repository,
            preferencesRepository = preferencesRepository,
            notificationDispatcher = fakeDispatcher,
            enableRealtimeTimerLoop = false,
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `dark mode defaults to enabled and toggles cleanly`() {
        assertTrue(viewModel.preferences.value.isDarkMode)
        viewModel.setDarkMode(false)
        assertFalse(viewModel.preferences.value.isDarkMode)
        viewModel.setDarkMode(true)
        assertTrue(viewModel.preferences.value.isDarkMode)
    }

    @Test
    fun `prevent double scoring and ignore next before selection`() = runTest(testDispatcher) {
        viewModel.startQuiz("app_dev")
        val initial = viewModel.quizState.value as QuizFlowState.ActiveQuiz
        assertNull(initial.selectedOptionIndex)

        // Calling next before selecting should do nothing
        viewModel.nextQuestion()
        assertEquals(0, (viewModel.quizState.value as QuizFlowState.ActiveQuiz).currentIndex)

        val correctIdx = initial.currentQuestion.answerIndex
        val wrongIdx = (correctIdx + 1) % 4

        viewModel.selectOption(correctIdx)
        // Attempt double tap on same option and on another option
        viewModel.selectOption(correctIdx)
        viewModel.selectOption(wrongIdx)

        val afterTap = viewModel.quizState.value as QuizFlowState.ActiveQuiz
        assertEquals(1, afterTap.score)
        assertEquals(correctIdx, afterTap.selectedOptionIndex)
        assertEquals(1, afterTap.answers.size)
        advanceUntilIdle()
    }

    @Test
    fun `playthrough all right scores 10 of 10 triggers streak and completion notifications and restarts cleanly`() =
        runTest(testDispatcher) {
            val deck = QuizCatalog.deckById("app_dev")
            viewModel.startQuiz(deck.id)

            deck.questions.forEach { q ->
                viewModel.selectOption(q.answerIndex)
                runCurrent()
                viewModel.nextQuestion()
                runCurrent()
            }
            advanceUntilIdle()

            val results = viewModel.quizState.value as QuizFlowState.Results
            assertEquals(10, results.score)
            assertEquals(10, results.totalQuestions)
            assertEquals(100, results.accuracyPercent)
            assertEquals(10, results.bestStreak)
            assertEquals(10, results.answers.size)

            // Verify real-time streak & completion alerts were dispatched
            assertTrue(fakeDispatcher.postedCategories.contains(NotificationCategory.STREAK))
            assertTrue(fakeDispatcher.postedCategories.contains(NotificationCategory.COMPLETION))

            // Restart resets state back to question 0 with 0 score and null selection
            viewModel.restartQuiz()
            val restarted = viewModel.quizState.value as QuizFlowState.ActiveQuiz
            assertEquals(0, restarted.currentIndex)
            assertEquals(0, restarted.score)
            assertNull(restarted.selectedOptionIndex)
            assertEquals(0, restarted.streak)
            assertTrue(restarted.answers.isEmpty())
            advanceUntilIdle()
        }

    @Test
    fun `playthrough all wrong scores 0 of 10`() = runTest(testDispatcher) {
        val deck = QuizCatalog.deckById("cs_algo")
        viewModel.startQuiz(deck.id)

        deck.questions.forEach { q ->
            val wrongIdx = (q.answerIndex + 1) % 4
            viewModel.selectOption(wrongIdx)
            viewModel.nextQuestion()
            runCurrent()
        }
        advanceUntilIdle()

        val results = viewModel.quizState.value as QuizFlowState.Results
        assertEquals(0, results.score)
        assertEquals(0, results.accuracyPercent)
        assertEquals(0, results.bestStreak)
    }

    @Test
    fun `playthrough mix of right and wrong calculates accurate score and streak`() = runTest(testDispatcher) {
        val deck = QuizCatalog.deckById("sys_ai")
        viewModel.startQuiz(deck.id)

        // 6 right (indices 0,1,2,3,5,8), 4 wrong -> best streak = 4
        val rightIndices = setOf(0, 1, 2, 3, 5, 8)
        deck.questions.forEachIndexed { idx, q ->
            val choice = if (idx in rightIndices) q.answerIndex else (q.answerIndex + 1) % 4
            viewModel.selectOption(choice)
            viewModel.nextQuestion()
            runCurrent()
        }
        advanceUntilIdle()

        val results = viewModel.quizState.value as QuizFlowState.Results
        assertEquals(6, results.score)
        assertEquals(60, results.accuracyPercent)
        assertEquals(4, results.bestStreak)
    }

    @Test
    fun `timeout locks question records unanswered record and shows live banner`() = runTest(testDispatcher) {
        viewModel.startQuiz("app_dev")
        val state = viewModel.quizState.value as QuizFlowState.ActiveQuiz

        viewModel.handleQuestionTimeout(state)
        runCurrent()

        val afterTimeout = viewModel.quizState.value as QuizFlowState.ActiveQuiz
        assertTrue(afterTimeout.timedOutCurrent)
        assertTrue(afterTimeout.isAnswered)
        assertNull(afterTimeout.selectedOptionIndex)
        assertEquals(0, afterTimeout.score)
        assertEquals(1, afterTimeout.answers.size)
        assertTrue(afterTimeout.answers.first().timedOut)
        assertNotNull(viewModel.activeBanner.value)
        assertEquals(NotificationCategory.TIMER, viewModel.activeBanner.value?.category)

        // Auto-dismisses after timeout window
        advanceTimeBy(4000L)
        runCurrent()
        assertNull(viewModel.activeBanner.value)
    }

    @Test
    fun `send live test alert dispatches system notification and auto-dismissing banner`() = runTest(testDispatcher) {
        viewModel.sendLiveTestAlert()
        runCurrent()

        assertNotNull(viewModel.activeBanner.value)
        assertEquals(NotificationCategory.SYSTEM, viewModel.activeBanner.value?.category)
        assertTrue(fakeDispatcher.postedCategories.contains(NotificationCategory.SYSTEM))

        advanceTimeBy(4000L)
        runCurrent()
        assertNull(viewModel.activeBanner.value)
    }

    private class RecordingNotificationDispatcher : NotificationDispatcher {
        val postedCategories = mutableListOf<NotificationCategory>()

        override fun hasSystemPermission(): Boolean = true

        override fun postSystemNotification(
            notificationId: Int,
            title: String,
            body: String,
            category: NotificationCategory,
        ): Boolean {
            postedCategories.add(category)
            return true
        }
    }
}
