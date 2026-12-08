package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PreferencesRepository
import com.example.data.QuizPulseDatabase
import com.example.data.QuizRepository
import com.example.notifications.AndroidQuizNotificationDispatcher
import com.example.ui.QuizPulseApp
import com.example.ui.theme.QuizPulseTheme
import com.example.viewmodel.QuizViewModel

class MainActivity : ComponentActivity() {

    private val database by lazy { QuizPulseDatabase.getInstance(applicationContext) }
    private val quizRepository by lazy {
        QuizRepository(
            attemptDao = database.quizAttemptDao(),
            notificationDao = database.notificationDao(),
        )
    }
    private val preferencesRepository by lazy { PreferencesRepository(applicationContext) }
    private val notificationDispatcher by lazy { AndroidQuizNotificationDispatcher(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val viewModel: QuizViewModel = viewModel(
                factory = QuizViewModel.Factory(
                    repository = quizRepository,
                    preferencesRepository = preferencesRepository,
                    notificationDispatcher = notificationDispatcher,
                ),
            )
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.isDarkMode) {
                val barStyle = if (preferences.isDarkMode) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            QuizPulseTheme(darkTheme = preferences.isDarkMode) {
                QuizPulseApp(viewModel = viewModel)
            }
        }
    }
}
