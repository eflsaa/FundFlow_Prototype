package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ForecastAiRepository
import com.example.data.configureAppCheck
import com.example.repository.FundFlowDatabase
import com.example.ui.FundFlowApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.FundFlowTheme
import com.example.ui.viewmodel.FundFlowViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge layout
        enableEdgeToEdge()

        // STEP 3: Render Compose UI gated behind Google Sign-In
        setContent {
            FundFlowTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    if (currentUser == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        val context = LocalContext.current.applicationContext
        key(uid) {
            val viewModel: FundFlowViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        FundFlowViewModel(
                            db = FundFlowDatabase(context),
                            forecastAiRepository = ForecastAiRepository()
                        )
                    }
                }
            )
            FundFlowApp(
                currentUserUid = uid,
                viewModel = viewModel
            )
        }
    }
}
