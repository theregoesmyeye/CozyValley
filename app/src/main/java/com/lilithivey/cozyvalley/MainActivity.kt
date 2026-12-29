package com.lilithivey.cozyvalley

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lilithivey.cozyvalley.data.VillageRepository
import com.lilithivey.cozyvalley.engine.CozyAudioEngine
import com.lilithivey.cozyvalley.ui.screens.AuthScreen
import com.lilithivey.cozyvalley.ui.screens.CozyVillageScreen
import com.lilithivey.cozyvalley.ui.screens.performSignOut
import com.lilithivey.cozyvalley.ui.theme.CozyValleyTheme
import com.lilithivey.cozyvalley.viewmodel.VillageViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CozyValleyTheme {
                CozyValleyAppRoot()
            }
        }
    }
}

@Composable
private fun CozyValleyAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: VillageViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        VillageViewModel(
                            repository = VillageRepository(context),
                            audioEngine = CozyAudioEngine()
                        )
                    }
                }
            )
            CozyVillageScreen(
                viewModel = viewModel,
                onSignOutClick = {
                    performSignOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}
