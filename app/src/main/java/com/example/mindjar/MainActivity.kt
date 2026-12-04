package com.example.mindjar

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import com.example.mindjar.core.common.MindJarNotifications
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.core.firebase.FirebaseAccountState
import com.example.mindjar.core.firebase.MindJarPush
import com.example.mindjar.core.navigation.AppNavGraph
import com.example.mindjar.features.home.presentation.HomeViewModel
import com.example.mindjar.ui.theme.MindJarTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val accountState = FirebaseAccountState(applicationContext)
        setContent {
            DisposableEffect(accountState) {
                accountState.observe()
                onDispose { accountState.stopObserving() }
            }
            val account = accountState.account
            key(account?.uid) {
                val homeViewModel = remember {
                    val modelKey = account?.let { "home:user:" + it.uid } ?: "home:guest"
                    ViewModelProvider(this)[modelKey, HomeViewModel::class.java].apply {
                        initialize(applicationContext, account?.uid)
                    }
                }
                val localState = remember {
                    val name = account?.email?.substringBefore('@')?.take(40) ?: "Nam"
                    LocalUserState(applicationContext, account?.uid, name)
                }
                val access = localState.profile.notifications
                LaunchedEffect(account?.uid, access) {
                    MindJarNotifications.update(applicationContext, access)
                    MindJarPush.sync(applicationContext)
                }
                MindJarTheme {
                    AppNavGraph(
                        viewModel = homeViewModel,
                        session = localState,
                        auth = accountState,
                        onShareSummary = { text ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            startActivity(Intent.createChooser(intent, "Chia sẻ tổng kết"))
                        }
                    )
                }
            }
        }
    }
}
