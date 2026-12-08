package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.QuizCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches QuizPulse`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("QuizPulse", appName)
    }

    @Test
    fun `every quiz deck has ten valid verified questions`() {
        assertTrue(QuizCatalog.decks.isNotEmpty())
        QuizCatalog.decks.forEach { deck ->
            assertEquals("Deck ${deck.id} must have 10 questions", 10, deck.questions.size)
            val uniqueIds = deck.questions.map { it.id }.toSet()
            assertEquals(10, uniqueIds.size)
            deck.questions.forEach { q ->
                assertEquals(4, q.options.size)
                assertTrue(q.answerIndex in 0..3)
                assertTrue(q.text.isNotBlank())
                assertTrue(q.explanation.isNotBlank())
            }
        }
    }
}
