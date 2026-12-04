package com.example.uthtodo.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.uthtodo.SessionState
import com.example.uthtodo.TasksState
import com.example.uthtodo.TodoViewModel
import com.example.uthtodo.data.Account
import com.example.uthtodo.data.Category
import java.time.LocalDate
import kotlinx.coroutines.delay

private enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Trang chủ", Icons.Default.Home),
    List("tasks", "Danh sách", Icons.AutoMirrored.Filled.List),
    Notifications("notifications", "Thông báo", Icons.Default.Notifications),
    Settings("settings", "Cài đặt", Icons.Default.Settings)
}

private const val NewTask = "new"
private const val Detail = "detail"
private const val Edit = "edit"
private const val Profile = "profile"
private const val Login = "login"
private const val IdArg = "taskId"

@Composable
fun TodoApp(
    model: TodoViewModel,
    session: SessionState,
    taskFromReminder: String?,
    consumeReminder: () -> Unit
) {
    val snackbar = remember { SnackbarHostState() }
    val busy by model.busy.collectAsStateWithLifecycle()
    LaunchedEffect(model) { model.messages.collect { snackbar.showSnackbar(it) } }

    when {
        session.loading || session.error || session.account == null -> Scaffold(
            snackbarHost = { SnackbarHost(snackbar) }, containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { insets ->
            val content = Modifier.padding(insets).imePadding()
            when {
                session.loading -> LaunchScreen(content)
                session.error -> ScreenMessage(
                    "Không mở được UTH Todo", "Không đọc được cài đặt trên thiết bị.",
                    "Thử lại", model::retry, content
                )
                !session.preferences.onboarded -> OnboardingScreen(content, busy, model::finishOnboarding)
                else -> LoginScreen(content, busy, model)
            }
        }
        else -> key(session.account.key) {
            Workspace(model, session, session.account, snackbar, busy, taskFromReminder, consumeReminder)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Workspace(
    model: TodoViewModel,
    session: SessionState,
    account: Account,
    snackbar: SnackbarHostState,
    busy: Boolean,
    taskFromReminder: String?,
    consumeReminder: () -> Unit
) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val state by model.taskState.collectAsStateWithLifecycle()
    val apiConnected by model.apiConnected.collectAsStateWithLifecycle()
    val apiBusy by model.apiBusy.collectAsStateWithLifecycle()
    val ownerState = state.takeIf { it.owner == account.key } ?: TasksState()
    val tasks = ownerState.tasks
    val route = entry?.destination?.route ?: Destination.Home.route
    val tab = Destination.entries.find { it.route == route }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            today = LocalDate.now()
        }
    }
    LaunchedEffect(account.key, ownerState.loading, ownerState.error) {
        if (!ownerState.loading && !ownerState.error) model.checkReminders(account.key, tasks)
    }
    LaunchedEffect(tab, apiConnected) {
        if (apiConnected && (tab == Destination.Home || tab == Destination.List)) {
            model.refreshMock(announce = false)
        }
    }
    LaunchedEffect(taskFromReminder, ownerState.loading, ownerState.error) {
        if (taskFromReminder != null && !ownerState.loading && !ownerState.error) {
            if (tasks.any { it.id == taskFromReminder }) {
                nav.navigate("$Detail/$taskFromReminder") { launchSingleTop = true }
            }
            consumeReminder()
        }
    }

    fun goTo(destination: Destination) {
        nav.navigate(destination.route) {
            popUpTo(Destination.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openTask(id: String) {
        nav.navigate("$Detail/$id") { launchSingleTop = true }
    }

    val openNew: () -> Unit = {
        nav.navigate(NewTask) { launchSingleTop = true }
    }
    val back: () -> Unit = { nav.popBackStack() }
    val hasTasks = !ownerState.loading && !ownerState.error

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 700.dp && maxHeight >= 420.dp
        val small = maxWidth / LocalDensity.current.fontScale < 385.dp
        Row(Modifier.fillMaxSize()) {
            if (wide && tab != null) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = {
                        SmallFloatingActionButton(onClick = openNew, modifier = Modifier.testTag("add-task")) {
                            Icon(Icons.Default.Add, "Thêm công việc")
                        }
                    }
                ) {
                    Destination.entries.forEach { destination ->
                        NavigationRailItem(
                            selected = tab == destination, onClick = { goTo(destination) },
                            modifier = Modifier.testTag(destination.route),
                            icon = { Icon(destination.icon, null) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                when (route) {
                                    NewTask -> "Thêm công việc"
                                    "$Detail/{$IdArg}" -> "Chi tiết"
                                    "$Edit/{$IdArg}" -> "Sửa công việc"
                                    Profile -> "Hồ sơ"
                                    Login -> "Đăng nhập"
                                    Destination.Home.route -> "UTH Todo"
                                    else -> tab?.label.orEmpty()
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (tab == null) IconButton(onClick = back) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại")
                            } else if (tab == Destination.Home) {
                                BrandMark(Modifier.padding(start = 18.dp, end = 5.dp).size(32.dp))
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!wide && tab != null) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            Destination.entries.forEachIndexed { index, destination ->
                                if (index == 2) {
                                    NavigationBarItem(
                                        selected = false, onClick = openNew,
                                        modifier = Modifier.testTag("add-task"),
                                        icon = { Icon(Icons.Default.Add, "Thêm công việc") },
                                        label = { Text("Thêm") }
                                    )
                                }
                                NavigationBarItem(
                                    selected = tab == destination, onClick = { goTo(destination) },
                                    modifier = Modifier.testTag(destination.route),
                                    icon = { Icon(destination.icon, if (small) destination.label else null) },
                                    label = { Text(destination.label, maxLines = 1) },
                                    alwaysShowLabel = !small
                                )
                            }
                        }
                    }
                }
            ) { insets ->
                NavHost(
                    nav, startDestination = Destination.Home.route,
                    modifier = Modifier.padding(insets).imePadding().fillMaxSize()
                ) {
                    composable(Destination.Home.route) {
                        TaskContent(ownerState, model::retry) {
                            HomeScreen(
                                account, tasks, today, busy, apiConnected, apiBusy,
                                openProfile = { nav.navigate(Profile) },
                                allTasks = { category = null; goTo(Destination.List) },
                                pickCategory = { category = it; goTo(Destination.List) },
                                openTask = ::openTask, setDone = model::setDone,
                                add = openNew, seed = model::seed, refresh = { model.refreshMock() }
                            )
                        }
                    }
                    composable(Destination.List.route) {
                        TaskContent(ownerState, model::retry) {
                            TaskListScreen(
                                tasks, category, { category = it }, busy, apiConnected, apiBusy,
                                ::openTask, model::setDone, openNew, { model.refreshMock() }
                            )
                        }
                    }
                    composable(Destination.Notifications.route) {
                        TaskContent(ownerState, model::retry) {
                            NotificationScreen(tasks, ::openTask)
                        }
                    }
                    composable(Destination.Settings.route) {
                        SettingsScreen(
                            account, session.preferences, busy, apiConnected, apiBusy,
                            openProfile = { nav.navigate(Profile) },
                            openLogin = { nav.navigate(Login) { launchSingleTop = true } },
                            changeAppearance = model::setAppearance,
                            changeAccentColor = model::setAccentColor, changeTextSize = model::setTextSize,
                            seed = model::seed,
                            connect = model::connectApi, disconnect = model::disconnectApi,
                            refresh = { model.refreshMock() }
                        )
                    }
                    composable(Profile) {
                        ProfileScreen(
                            account, tasks, today, busy, model::signOut, hasTasks,
                            openLogin = { nav.navigate(Login) { launchSingleTop = true } }
                        )
                    }
                    composable(Login) {
                        LoginScreen(Modifier, busy, model, returnToGuest = back)
                    }
                    composable(NewTask) {
                        TaskContent(ownerState, model::retry) {
                            TaskEditor(null, busy, back) { model.saveTask(it, false) { back() } }
                        }
                    }
                    composable("$Detail/{$IdArg}", arguments = listOf(navArgument(IdArg) { type = NavType.StringType })) {
                        val id = it.arguments?.getString(IdArg)
                        TaskContent(ownerState, model::retry) {
                            val task = tasks.find { task -> task.id == id }
                            if (task == null) MissingTask(back)
                            else TaskDetailScreen(
                                task, busy, apiConnected,
                                backHome = { nav.popBackStack(Destination.Home.route, inclusive = false) },
                                edit = { nav.navigate("$Edit/${task.id}") },
                                complete = { model.setDone(task.id, !task.done) },
                                delete = { model.delete(task.id, back) },
                                change = { model.changeTask(task.id, it) },
                                checkRemote = { remoteId -> model.checkMockDetail(account.key, remoteId) }
                            )
                        }
                    }
                    composable("$Edit/{$IdArg}", arguments = listOf(navArgument(IdArg) { type = NavType.StringType })) {
                        val id = it.arguments?.getString(IdArg)
                        TaskContent(ownerState, model::retry) {
                            val task = tasks.find { task -> task.id == id }
                            if (task == null) MissingTask(back)
                            else TaskEditor(task, busy, back) { draft ->
                                model.saveTask(draft, true) { back() }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskContent(state: TasksState, retry: () -> Unit, content: @Composable () -> Unit) {
    when {
        state.loading -> LoadingPanel()
        state.error -> ScreenMessage(
            "Không tải được công việc", "Dữ liệu trên thiết bị chưa đọc được.",
            "Thử lại", retry
        )
        else -> content()
    }
}

@Composable
private fun MissingTask(back: () -> Unit) = ScreenMessage(
    "Công việc không còn tồn tại", "Công việc có thể đã được xóa.", "Quay lại", back
)
