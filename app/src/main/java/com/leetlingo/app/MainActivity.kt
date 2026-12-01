package com.leetlingo.app

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.firebase.auth.FirebaseAuth
import com.leetlingo.app.ui.screens.LeetLingoMainScreen
import com.leetlingo.app.ui.screens.OnboardingScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        @Suppress("DEPRECATION")
        window.statusBarColor = Color.BLACK
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        com.leetlingo.app.notifications.StreakReminderReceiver.scheduleDailyReminder(this)
        val prefs = getSharedPreferences("leetlingo_prefs", Context.MODE_PRIVATE)
        val alreadyOnboarded = prefs.getBoolean("has_completed_onboarding", false) ||
            FirebaseAuth.getInstance().currentUser != null

        setContent {
            var hasCompletedOnboarding by remember { mutableStateOf(alreadyOnboarded) }

            if (!hasCompletedOnboarding) {
                OnboardingScreen(
                    onComplete = { leetCodeUrl, _, _, _ ->
                        prefs.edit()
                            .putBoolean("has_completed_onboarding", true)
                            .putString("leetcode_url", leetCodeUrl)
                            .apply()
                        hasCompletedOnboarding = true
                    }
                )
            } else {
                LeetLingoMainScreen()
            }
        }
    }
}
