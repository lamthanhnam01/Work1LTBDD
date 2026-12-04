package com.example.mindjar.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.mindjar.core.common.MindJarNotifications
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.core.firebase.FirebaseAccountState
import com.example.mindjar.features.auth.presentation.AuthScreen
import com.example.mindjar.features.chat.presentation.ChatScreen
import com.example.mindjar.features.doctor.presentation.DoctorDetailScreen
import com.example.mindjar.features.doctor.presentation.DoctorListScreen
import com.example.mindjar.features.doctor.presentation.sampleDoctors
import com.example.mindjar.features.emotion.domain.model.EmotionHistory
import com.example.mindjar.features.emotion.domain.model.summarizeDay
import com.example.mindjar.features.emotion.domain.model.weeklyInsight
import com.example.mindjar.features.emotion.presentation.EmotionSummaryScreen
import com.example.mindjar.features.emotion.presentation.JournalScreen
import com.example.mindjar.features.emotion.presentation.WeeklyInsightScreen
import com.example.mindjar.features.home.presentation.HomeScreen
import com.example.mindjar.features.home.presentation.HomeViewModel
import com.example.mindjar.features.profile.presentation.ProfileScreen
import com.example.mindjar.features.vip.presentation.VipScreen
import com.example.mindjar.ui.components.MainBottomBar
import com.example.mindjar.ui.theme.JarBackground

private enum class MainTab { Home, Journal, Doctors, Profile }

@Composable
internal fun AppNavGraph(
    viewModel: HomeViewModel,
    onShareSummary: (String) -> Unit,
    session: LocalUserState,
    auth: FirebaseAccountState? = null
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(MainTab.Home) }
    var showSummary by rememberSaveable { mutableStateOf(false) }
    var showVip by rememberSaveable { mutableStateOf(false) }
    var showInsight by rememberSaveable { mutableStateOf(false) }
    var showAuth by rememberSaveable { mutableStateOf(false) }
    var chatDoctorName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDoctorName by rememberSaveable { mutableStateOf<String?>(null) }
    var openBookingOnEntry by rememberSaveable { mutableStateOf(false) }
    val saveableState = rememberSaveableStateHolder()
    val selectedDoctor = sampleDoctors.find { it.name == selectedDoctorName }
    val chatDoctor = sampleDoctors.find { it.name == chatDoctorName }
    val history = EmotionHistory(viewModel.records)
    val dailySummary = summarizeDay(viewModel.records)
    val hasVip = session.profile.hasVip

    fun closeDoctor() {
        selectedDoctorName = null
        openBookingOnEntry = false
    }

    BackHandler(enabled = showAuth || showVip || showInsight || chatDoctor != null || showSummary || selectedDoctor != null || tab != MainTab.Home) {
        when {
            showAuth -> if (auth?.busy != true) showAuth = false
            showVip -> showVip = false
            showInsight -> showInsight = false
            chatDoctor != null -> chatDoctorName = null
            showSummary -> showSummary = false
            selectedDoctor != null -> closeDoctor()
            else -> tab = MainTab.Home
        }
    }

    when {
        showAuth -> AuthScreen(auth, onClose = { showAuth = false })
        showVip -> VipScreen(
            activePlan = session.profile.vipPlan,
            onUpdatePlan = { session.saveProfile(session.profile.copy(vipPlan = it)) },
            onClose = { showVip = false }
        )
        showInsight && hasVip -> WeeklyInsightScreen(weeklyInsight(history), onClose = { showInsight = false })
        chatDoctor != null -> saveableState.SaveableStateProvider("chat:" + chatDoctor.name) {
            ChatScreen(
                doctor = chatDoctor,
                state = session,
                history = history,
                onBack = { chatDoctorName = null }
            )
        }
        showSummary -> EmotionSummaryScreen(
            summary = dailySummary,
            onShare = { onShareSummary(dailySummary.shareText()) },
            onClose = { showSummary = false }
        )
        selectedDoctor != null -> saveableState.SaveableStateProvider(selectedDoctor.name) {
            DoctorDetailScreen(
                doctor = selectedDoctor,
                openBookingOnEntry = openBookingOnEntry,
                onBookingOpened = { openBookingOnEntry = false },
                appointment = session.appointments.find { it.doctorName == selectedDoctor.name },
                hasReport = history.weekCount > 0,
                onBook = { appointment, includeReport ->
                    session.book(appointment)
                    if (includeReport) session.send(appointment.doctorName, history.weekReport(), isReport = true)
                    if (session.profile.notifications.booking) MindJarNotifications.showBooking(context)
                },
                onOpenChat = { chatDoctorName = selectedDoctor.name },
                onBack = ::closeDoctor
            )
        }
        else -> Scaffold(
            containerColor = JarBackground,
            bottomBar = {
                MainBottomBar(
                    currentTab = tab.ordinal,
                    onSelect = { tab = MainTab.entries[it] }
                )
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                saveableState.SaveableStateProvider(tab.name) {
                    when (tab) {
                        MainTab.Home -> HomeScreen(
                            viewModel = viewModel,
                            todayCount = dailySummary.total,
                            displayName = session.profile.name.takeIf { session.profile.active },
                            onSummaryClick = { showSummary = true }
                        )
                        MainTab.Journal -> JournalScreen(viewModel, history, hasVip) {
                            if (hasVip) showInsight = true else showVip = true
                        }
                        MainTab.Doctors -> DoctorListScreen(
                            onDoctorSelected = { selectedDoctorName = it.name },
                            onBookDoctor = {
                                openBookingOnEntry = true
                                selectedDoctorName = it.name
                            }
                        )
                        MainTab.Profile -> ProfileScreen(
                            state = session,
                            history = history,
                            account = auth?.account,
                            onOpenAuth = { showAuth = true },
                            onFirebaseSignOut = { auth?.signOut() },
                            onOpenVip = { showVip = true },
                            onOpenChat = { chatDoctorName = it }
                        )
                    }
                }
            }
        }
    }
}
