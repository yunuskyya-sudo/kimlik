package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue(appName, appName.startsWith("Kimlik & İz"))
  }

  @Test
  fun `main activity launches directly to Today screen without login gate on fresh install`() {
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      runCatching {
        composeTestRule.onNodeWithTag("nav_today").assertIsDisplayed()
        true
      }.getOrDefault(false)
    }
    composeTestRule.onNodeWithTag("nav_plan_notes").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_me").assertIsDisplayed()
  }

  @Test
  fun `persistent habit notification uses monochrome icon, sound channel, FLAG_NO_CLEAR, and clear-all guard`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    com.example.notification.NotificationHelper.showHabitReminder(
      context = app,
      habitId = 42L,
      habitTitle = "Kitap Oku",
      twoMinuteText = "2 sayfa oku",
      cueHint = "Akşam",
      attemptCount = 1,
      persistent = true
    )

    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    val posted = org.robolectric.Shadows.shadowOf(nm)
      .getNotification(com.example.notification.NotificationHelper.habitNotificationId(42L))

    org.junit.Assert.assertNotNull(posted)
    org.junit.Assert.assertEquals(R.drawable.ic_notif_kimlik_iz, posted.smallIcon.resId)
    org.junit.Assert.assertEquals(com.example.notification.NotificationHelper.CHANNEL_HABITS, posted.channelId)
    org.junit.Assert.assertTrue((posted.flags and android.app.Notification.FLAG_NO_CLEAR) != 0)
    org.junit.Assert.assertTrue((posted.flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0)
    org.junit.Assert.assertNotNull(posted.deleteIntent)
  }
}
