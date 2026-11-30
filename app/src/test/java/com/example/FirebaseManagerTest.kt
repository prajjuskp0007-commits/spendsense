package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.FirebaseInitResult
import com.example.data.remote.FirebaseManager
import com.google.firebase.FirebaseApp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseManagerTest {

    @Before
    fun setUp() {
        FirebaseManager.resetForTesting()
    }

    @After
    fun tearDown() {
        FirebaseManager.resetForTesting()
    }

    @Test
    fun `isFirebaseReady starts false before initialization`() {
        assertFalse(FirebaseManager.isFirebaseReady.value)
    }

    @Test
    fun `initialize checks getApps safely and aligns isFirebaseReady with result`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val firstResult = FirebaseManager.initialize(context)
        when (firstResult) {
            is FirebaseInitResult.Ready -> {
                assertTrue(FirebaseManager.isFirebaseReady.value)
                assertFalse(FirebaseApp.getApps(context).isEmpty())
            }
            is FirebaseInitResult.Unavailable -> {
                assertFalse(FirebaseManager.isFirebaseReady.value)
            }
        }

        // Calling initialize a second time must not crash when FirebaseApp is already registered
        val secondResult = FirebaseManager.initialize(context)
        assertEquals(firstResult is FirebaseInitResult.Ready, secondResult is FirebaseInitResult.Ready)
        assertEquals(secondResult is FirebaseInitResult.Ready, FirebaseManager.isFirebaseReady.value)
    }
}
