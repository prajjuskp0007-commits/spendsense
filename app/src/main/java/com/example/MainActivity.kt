package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.FirebaseInitResult
import com.example.data.remote.FirebaseManager
import com.example.data.remote.FirebaseRepository
import com.example.data.remote.authStateFlow
import com.example.ui.SpendSenseViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.createCredentialManagerOrNull
import com.example.ui.auth.signOut
import com.example.ui.components.ObsidianCard
import com.example.ui.navigation.SpendSenseApp
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseVivid
import com.example.ui.theme.SpendSenseTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            )
        }

        setContent {
            SpendSenseTheme {
                val context = LocalContext.current
                var initResult by remember {
                    mutableStateOf(FirebaseManager.initialize(context))
                }
                val isFirebaseReady by FirebaseManager.isFirebaseReady.collectAsStateWithLifecycle()

                when (val result = initResult) {
                    is FirebaseInitResult.Ready -> {
                        if (isFirebaseReady) {
                            SpendSenseRoot(
                                firestore = result.firestore,
                                auth = result.auth
                            )
                        } else {
                            FirebaseUnavailableScreen(
                                reason = "Firebase is not ready yet. Please retry initialization.",
                                onRetry = { initResult = FirebaseManager.initialize(context) }
                            )
                        }
                    }
                    is FirebaseInitResult.Unavailable -> {
                        FirebaseUnavailableScreen(
                            reason = result.message,
                            onRetry = { initResult = FirebaseManager.initialize(context) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpendSenseRoot(
    firestore: com.google.firebase.firestore.FirebaseFirestore,
    auth: com.google.firebase.auth.FirebaseAuth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val rootScope = rememberCoroutineScope()
    val credentialManager = remember(context) { createCredentialManagerOrNull(context) }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        key(uid) {
            val repository = remember(firestore, auth) {
                FirebaseRepository(db = firestore, auth = auth)
            }
            val parentalRepository = remember(firestore, auth) {
                com.example.data.remote.ParentalControlRepository(db = firestore, auth = auth)
            }
            val viewModel: SpendSenseViewModel = viewModel(
                key = uid,
                factory = SpendSenseViewModel.Factory(
                    repository = repository,
                    parentalRepository = parentalRepository,
                    userId = uid,
                    userEmail = user.email,
                    isFirebaseReadyFlow = FirebaseManager.isFirebaseReady
                )
            )
            SpendSenseApp(
                viewModel = viewModel,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = rootScope
                    )
                }
            )
        }
    }
}

@Composable
private fun FirebaseUnavailableScreen(
    reason: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        ObsidianCard(
            modifier = Modifier.widthIn(max = 440.dp),
            highlighted = true
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = RoseVivid,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = "Firebase Configuration Required",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry Connection",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
