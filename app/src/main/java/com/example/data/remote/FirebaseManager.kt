package com.example.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow

sealed interface FirebaseInitResult {
    data class Ready(
        val firestore: FirebaseFirestore,
        val auth: FirebaseAuth
    ) : FirebaseInitResult

    data class Unavailable(val message: String) : FirebaseInitResult
}

object FirebaseManager {
    private const val TAG = "FirebaseManager"

    @Volatile
    private var settingsApplied = false

    private val _isFirebaseReady = MutableStateFlow(false)
    val isFirebaseReady: StateFlow<Boolean> = _isFirebaseReady.asStateFlow()

    private fun resolveFirebaseApp(appContext: Context): FirebaseApp? {
        val existingApps = FirebaseApp.getApps(appContext)
        return if (existingApps.isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        } else {
            runCatching { FirebaseApp.getInstance() }.getOrElse { existingApps.firstOrNull() }
        }
    }

    fun initialize(context: Context): FirebaseInitResult {
        return synchronized(this) {
            try {
                val appContext = context.applicationContext ?: context
                val app = resolveFirebaseApp(appContext)
                if (app == null) {
                    _isFirebaseReady.value = false
                    return@synchronized FirebaseInitResult.Unavailable(
                        "Firebase configuration is missing. Verify app/google-services.json is present."
                    )
                }

                val options = app.options
                val projectId = options.projectId.orEmpty().trim()
                val apiKey = options.apiKey.trim()
                if (
                    projectId.isEmpty() ||
                    projectId.equals("remixed-project-id", ignoreCase = true) ||
                    projectId.contains("placeholder", ignoreCase = true) ||
                    apiKey.isEmpty() ||
                    apiKey.startsWith("YOUR_", ignoreCase = true) ||
                    apiKey.contains("placeholder", ignoreCase = true)
                ) {
                    _isFirebaseReady.value = false
                    return@synchronized FirebaseInitResult.Unavailable(
                        "Firebase configuration uses placeholder values. Provision Firebase or update app/google-services.json."
                    )
                }

                val databaseId = resolveDatabaseId(appContext)
                if (databaseId.isEmpty()) {
                    _isFirebaseReady.value = false
                    return@synchronized FirebaseInitResult.Unavailable(
                        "Missing firestore_database_id configuration in firebase_applet_config.xml."
                    )
                }

                val db = getFirestoreInternal(app, databaseId)
                val firebaseAuth = FirebaseAuth.getInstance(app)
                _isFirebaseReady.value = true
                FirebaseInitResult.Ready(firestore = db, auth = firebaseAuth)
            } catch (t: Throwable) {
                if (t is CancellationException || t is OutOfMemoryError) throw t
                Log.e(TAG, "Firebase initialization failed", t)
                _isFirebaseReady.value = false
                FirebaseInitResult.Unavailable(
                    t.localizedMessage ?: t.message ?: "Failed to initialize Firebase."
                )
            }
        }
    }

    @SuppressLint("DiscouragedApi")
    private fun resolveDatabaseId(appContext: Context): String {
        val resId = runCatching {
            appContext.resources.getIdentifier(
                "firestore_database_id",
                "string",
                appContext.packageName
            )
        }.getOrDefault(0)
        if (resId == 0) return ""
        return runCatching { appContext.getString(resId).trim() }.getOrDefault("")
    }

    fun getAuthOrNull(context: Context): FirebaseAuth? {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            val result = initialize(appContext)
            if (result !is FirebaseInitResult.Ready) return null
        }
        val app = resolveFirebaseApp(appContext) ?: return null
        return runCatching { FirebaseAuth.getInstance(app) }.getOrNull()
    }

    fun getFirestore(context: Context): FirebaseFirestore {
        val appContext = context.applicationContext ?: context
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            initialize(appContext)
        }
        val app = resolveFirebaseApp(appContext)
        val databaseId = resolveDatabaseId(appContext)
        return if (app != null && databaseId.isNotEmpty()) {
            getFirestoreInternal(app, databaseId)
        } else if (databaseId.isNotEmpty()) {
            FirebaseFirestore.getInstance(databaseId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }

    private fun getFirestoreInternal(app: FirebaseApp, databaseId: String): FirebaseFirestore {
        val db = FirebaseFirestore.getInstance(app, databaseId)
        if (!settingsApplied) {
            synchronized(this) {
                if (!settingsApplied) {
                    try {
                        db.firestoreSettings = firestoreSettings {
                            setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                        }
                    } catch (t: Throwable) {
                        if (t is CancellationException || t is OutOfMemoryError) throw t
                        Log.w(TAG, "Firestore settings skipped or already initialized: ${t.message}")
                    }
                    settingsApplied = true
                }
            }
        }
        return db
    }

    @VisibleForTesting
    internal fun resetForTesting() {
        settingsApplied = false
        _isFirebaseReady.value = false
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(runCatching { auth.currentUser }.getOrNull())
    }
    runCatching { addAuthStateListener(listener) }
        .onFailure { close(it) }
    awaitClose { runCatching { removeAuthStateListener(listener) } }
}
