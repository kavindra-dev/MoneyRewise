package com.developer.yunay.moneyrewise

import android.content.Intent
import com.developer.yunay.moneyrewise.navigation.PendingOpen
import com.developer.yunay.moneyrewise.navigation.Routes
import com.developer.yunay.moneyrewise.reminders.Reminders
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import com.developer.yunay.moneyrewise.navigation.AppNavHost
import com.developer.yunay.moneyrewise.ui.theme.MoneyRewiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Light background everywhere, so keep dark system-bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        openFrom(intent)
        setContent {
            MoneyRewiseTheme {
                AppNavHost()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    /** A reminder notification names the screen to open (see Reminders.EXTRA_OPEN). */
    private fun openFrom(intent: Intent?) {
        val route = intent?.getStringExtra(Reminders.EXTRA_OPEN) ?: return
        // Only our own screens, never anything else passed in the intent
        if (route == Routes.UPCOMING_BILLS || route.startsWith("report")) PendingOpen.route.value = route
        intent.removeExtra(Reminders.EXTRA_OPEN)
    }
}
