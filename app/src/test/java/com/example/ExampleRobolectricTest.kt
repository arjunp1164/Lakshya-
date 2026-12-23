package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.auth.configureAppCheck
import com.example.data.PracticeQuestion
import com.example.data.PracticeStudyRepository
import com.example.data.parsePracticeQuestionResponse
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
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `Firebase configuration initializes`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue("Firebase project configuration should initialize", configureAppCheck(context, Intent()))
  }

  @Test
  fun `practice response parses choices and worked explanation`() {
    val question = parsePracticeQuestionResponse(
      """{"question":"What is 2+2?","options":["1","2","4","8"],"correctIndex":2,"explanation":"Add two and two."}"""
    )

    assertEquals("What is 2+2?", question.question)
    assertEquals(listOf("1", "2", "4", "8"), question.options)
    assertEquals(2, question.correctIndex)
    assertEquals("Add two and two.", question.explanation)
  }

  @Test(expected = IllegalStateException::class)
  fun `malformed practice response is rejected`() {
    parsePracticeQuestionResponse("No JSON question was returned.")
  }

  @Test
  fun `practice results and mistake reviews persist locally with spaced intervals`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("practice_study_test", Context.MODE_PRIVATE).edit().clear().commit()
    val repository = PracticeStudyRepository(context, "test")
    val question = PracticeQuestion(
      question = "Which number is prime?",
      options = listOf("9", "11", "15", "21"),
      correctIndex = 1,
      explanation = "11 has no positive divisors other than 1 and itself.",
      examTrack = "Test",
      subject = "Math",
      topic = "Number theory",
      difficulty = "Medium"
    )
    val firstAttemptAt = 1_000L

    repository.cacheQuestion(question)
    repository.recordAnswer(question, selectedIndex = 0, isReview = false, nowMillis = firstAttemptAt)

    val restoredRepository = PracticeStudyRepository(context, "test")
    assertEquals(question, restoredRepository.nextCachedQuestion("Test", "Math", "Number theory", "Medium"))
    assertEquals(1, restoredRepository.summary(firstAttemptAt).answered)
    assertEquals(0, restoredRepository.summary(firstAttemptAt).dueReviews)
    assertEquals(
      question,
      restoredRepository.nextDueReview(firstAttemptAt + 24 * 60 * 60 * 1000L)?.question
    )

    restoredRepository.recordAnswer(
      question,
      selectedIndex = question.correctIndex,
      isReview = true,
      nowMillis = firstAttemptAt + 24 * 60 * 60 * 1000L
    )

    assertEquals(1, restoredRepository.summary(firstAttemptAt + 24 * 60 * 60 * 1000L).correct)
    assertEquals(null, restoredRepository.nextDueReview(firstAttemptAt + 24 * 60 * 60 * 1000L))
  }
}
