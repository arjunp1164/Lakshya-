package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.auth.configureAppCheck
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
}
