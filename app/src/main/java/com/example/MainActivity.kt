package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.reminders.ReminderConstants
import com.example.ui.MaximumApp
import com.example.ui.MaximumViewModel

class MainActivity : ComponentActivity() {
    private var pendingTargetRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(this, intent)
        pendingTargetRoute = intent?.getStringExtra(ReminderConstants.EXTRA_TARGET_ROUTE)

        enableEdgeToEdge()
        setContent {
            val viewModel: MaximumViewModel = viewModel()
            MaximumApp(
                viewModel = viewModel,
                deepLinkRoute = pendingTargetRoute,
                onDeepLinkConsumed = { pendingTargetRoute = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(ReminderConstants.EXTRA_TARGET_ROUTE)?.let { route ->
            pendingTargetRoute = route
        }
    }
}
