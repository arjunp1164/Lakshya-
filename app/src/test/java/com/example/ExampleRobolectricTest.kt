package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.auth.configureAppCheck
import org.junit.Assert.assertFalse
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
  fun `missing Firebase configuration is reported`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertFalse(
      "Firebase should be unavailable without project configuration",
      configureAppCheck(context, Intent())
    )
  }
}
