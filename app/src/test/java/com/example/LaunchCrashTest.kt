package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.auth.isFirebaseReady
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LaunchCrashTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `main activity launches without crashing`() {
        composeRule.waitForIdle()
        val activity = composeRule.activity
        assertTrue("Activity should be alive", !activity.isFinishing && !activity.isDestroyed)
        // Verify AuthScreen renders (since no signed-in user in test JVM)
        val firebaseReady = isFirebaseReady(activity)
        println("LaunchCrashTest: firebaseReady=$firebaseReady, apps=${FirebaseApp.getApps(activity).size}")
        composeRule.onNodeWithTag("google_sign_in_button").assertExists()
    }
}
