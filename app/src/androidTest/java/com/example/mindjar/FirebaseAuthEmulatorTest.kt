package com.example.mindjar

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mindjar.core.firebase.FirebaseAccountState
import com.example.mindjar.features.auth.presentation.AuthScreen
import com.example.mindjar.ui.theme.MindJarTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class FirebaseAuthEmulatorTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun registerSignOutAndSignBackInWithEmail() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(
            "Start the demo Auth emulator, forward port 9099 with adb reverse and pass -e firebaseAuthEmulator true",
            InstrumentationRegistry.getArguments().getString("firebaseAuthEmulator") == "true"
        )
        val project = FirebaseApp.initializeApp(
            instrumentation.targetContext,
            FirebaseOptions.Builder()
                .setApplicationId("1:1234567890:android:0123456789abcdef")
                .setProjectId("demo-mindjar")
                .setApiKey("fake-api-key")
                .build(),
            "mindjar-auth-test"
        )
        val client = FirebaseAuth.getInstance(project).apply { useEmulator("127.0.0.1", 9099) }
        val auth = FirebaseAccountState(client)
        val email = "mindjar-${UUID.randomUUID()}@example.test"
        val password = "MindJarTest!42"
        try {
            compose.setContent {
                DisposableEffect(auth) {
                    auth.observe()
                    onDispose { auth.stopObserving() }
                }
                MindJarTheme {
                    val account = auth.account
                    if (account == null) {
                        AuthScreen(auth, onClose = {})
                    } else {
                        Column {
                            Text("Đã vào ${account.email}")
                            TextButton(onClick = auth::signOut) { Text("Đăng xuất") }
                        }
                    }
                }
            }
            compose.onNodeWithText("Tạo tài khoản").performClick()
            enterCredentials(email, password)
            compose.onNode(hasText("Tạo tài khoản") and hasClickAction()).performClick()
            waitForSignedIn(email)
            val uid = auth.account?.uid

            compose.onNodeWithText("Đăng xuất").performClick()
            enterCredentials(email, password)
            compose.onNode(hasText("Đăng nhập") and hasClickAction()).performClick()
            waitForSignedIn(email)
            assertEquals(uid, auth.account?.uid)
        } finally {
            auth.signOut()
            project.delete()
        }
    }

    private fun enterCredentials(email: String, password: String) {
        val fields = compose.onAllNodes(hasSetTextAction())
        fields[0].performTextInput(email)
        fields[1].performTextInput(password)
        Espresso.closeSoftKeyboard()
    }

    private fun waitForSignedIn(email: String) {
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Đã vào $email").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
