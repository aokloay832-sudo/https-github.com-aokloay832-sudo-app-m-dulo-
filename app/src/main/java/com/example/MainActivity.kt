package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.HomeScreen
import com.example.ui.LogsScreen
import com.example.ui.SecurityViewModel
import com.example.ui.SentinelBottomNav
import com.example.ui.SettingsScreen
import com.example.ui.theme.SentinelShieldTheme
import com.example.util.BiometricHelper
import com.example.util.NotificationHelper

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Create notification channel
        NotificationHelper.createNotificationChannel(this)

        setContent {
            SentinelShieldTheme {
                SentinelApp(activity = this)
            }
        }
    }
}

@Composable
fun SentinelApp(
    activity: FragmentActivity,
    viewModel: SecurityViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var currentRoute by remember { mutableStateOf("home") }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Handle toast messages
    LaunchedEffect(uiState.userToast) {
        uiState.userToast?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    // Check if launched via notification intent action
    LaunchedEffect(Unit) {
        val action = activity.intent?.getStringExtra("EXTRA_ACTION")
        if (action == "BIOMETRIC_VALIDATION") {
            BiometricHelper.authenticate(
                activity = activity,
                title = "Autenticação Sentinel Shield",
                subtitle = "Validação biométrica solicitada pela notificação",
                onSuccess = { viewModel.onBiometricAuthSuccess() },
                onError = { }
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            SentinelBottomNav(
                currentRoute = currentRoute,
                onNavigate = { route -> currentRoute = route }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentRoute) {
                "home" -> HomeScreen(viewModel = viewModel)
                "logs" -> LogsScreen(viewModel = viewModel)
                "settings" -> SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
