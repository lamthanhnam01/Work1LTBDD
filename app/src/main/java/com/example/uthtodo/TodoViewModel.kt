package com.example.uthtodo

import android.app.Activity
import android.app.Application
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.uthtodo.data.Account
import com.example.uthtodo.data.AccentColor
import com.example.uthtodo.data.Appearance
import com.example.uthtodo.data.FirebaseSession
import com.example.uthtodo.data.GuestOwner
import com.example.uthtodo.data.MockHttpException
import com.example.uthtodo.data.MockTaskApi
import com.example.uthtodo.data.PreferencesState
import com.example.uthtodo.data.ReminderScheduler
import com.example.uthtodo.data.Task
import com.example.uthtodo.data.TextSize
import com.example.uthtodo.data.TodoStore
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONException
import java.time.DateTimeException

data class SessionState(
    val preferences: PreferencesState = PreferencesState(),
    val account: Account? = null,
    val loading: Boolean = true,
    val error: Boolean = false
)

data class TasksState(
    val owner: String? = null,
    val tasks: List<Task> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false
)

data class MockDetail(val task: Task? = null, val error: String? = null)

private data class MockWrite(val generation: Long, val owner: String, val id: Long, val task: Task?)

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModel(application: Application) : AndroidViewModel(application) {
    private val store = TodoStore(application)
    private val auth = FirebaseSession(application)
    private val api = MockTaskApi()
    private val reminders = ReminderScheduler(application)
    private val reload = MutableStateFlow(0)
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    val messages = messageChannel.receiveAsFlow()
    val emailAvailable get() = auth.emailAvailable
    val googleAvailable get() = auth.googleAvailable

    val session = reload.flatMapLatest {
        combine(store.preferences, auth.currentAccount) { prefs, user ->
            val account = user ?: Account(GuestOwner, "bạn", null, false).takeIf { prefs.guest }
            SessionState(prefs, account, loading = false)
        }.catch { emit(SessionState(loading = false, error = true)) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SessionState())

    val taskState = combine(session, reload) { session, attempt -> session.account?.key to attempt }
        .distinctUntilChanged()
        .flatMapLatest { (owner, _) ->
            if (owner == null) flowOf(TasksState(loading = false))
            else store.tasks(owner).map { TasksState(owner, it, loading = false) }
                .onStart { emit(TasksState(owner)) }
                .catch { emit(TasksState(owner, loading = false, error = true)) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, TasksState())

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _apiConnected = MutableStateFlow(false)
    val apiConnected = _apiConnected.asStateFlow()
    private val _apiBusy = MutableStateFlow(false)
    val apiBusy = _apiBusy.asStateFlow()
    private var apiToken = ""
    private var apiGeneration = 0L
    private val mockWrites = Channel<MockWrite>(Channel.UNLIMITED)

    init {
        // Serialize PATCH and DELETE while keeping local edits responsive during network failures.
        viewModelScope.launch {
            for (write in mockWrites) {
                if (write.generation != apiGeneration || !hasApi(write.owner)) continue
                val token = apiToken
                try {
                    if (write.task == null) api.delete(token, write.id)
                    else api.update(token, write.id, write.task)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    if (write.generation == apiGeneration) {
                        message("Đã lưu trên máy. ${mockError(error, "gửi thay đổi")}")
                    }
                }
            }
        }
    }

    fun retry() = reload.update { it + 1 }

    fun finishOnboarding() = perform("Không lưu được trạng thái giới thiệu.") {
        store.finishOnboarding()
    }

    fun useGuest() = perform("Không mở được chế độ khách.") { store.setGuest(true) }

    fun signInWithGoogle(activity: Activity) = perform(
        "Đăng nhập Google thất bại. Hãy thử lại.", authOperation = true
    ) {
        val signedIn = auth.signInWithGoogle(activity)
        message(if (signedIn) "Đăng nhập thành công." else "Không tìm thấy tài khoản Google trên thiết bị.")
    }

    fun signIn(email: String, password: String, register: Boolean) = perform(
        "Không đăng nhập được. Hãy kiểm tra thông tin và thử lại.", authOperation = true
    ) {
        auth.signIn(email, password, register)
        message(if (register) "Đã tạo tài khoản." else "Đăng nhập thành công.")
    }

    fun resetPassword(email: String) = perform("Không gửi được email đặt lại mật khẩu.", authOperation = true) {
        auth.resetPassword(email)
        message("Nếu email đã đăng ký, hãy kiểm tra thư đặt lại mật khẩu.")
    }

    fun signOut() = perform("Không thể kết thúc phiên.") {
        val account = session.value.account
        val tasks = taskState.value.takeIf { it.owner == account?.key }?.tasks.orEmpty()
        disconnectApi()
        store.setGuest(false)
        if (account?.isGuest == false) auth.signOut()
        if (account != null) tasks.forEach { reminders.cancel(account.key, it.id) }
    }

    fun setAppearance(appearance: Appearance) = perform("Không lưu được giao diện.") {
        store.setAppearance(appearance)
    }

    fun setAccentColor(accentColor: AccentColor) = perform("Không lưu được màu chủ đạo.") {
        store.setAccentColor(accentColor)
    }

    fun setTextSize(textSize: TextSize) = perform("Không lưu được cỡ chữ.") {
        store.setTextSize(textSize)
    }

    fun seed() = withOwner {
        val added = store.seed(it)
        added.forEach { task -> reminders.reconcile(it, task) }
        message(if (added.isEmpty()) "Dữ liệu mẫu đã được nạp trước đó." else "Đã nạp dữ liệu mẫu.")
    }

    fun saveTask(task: Task, editing: Boolean, onSuccess: (String) -> Unit) = withOwner { owner ->
        val saved = if (editing) store.update(owner, task.id) { latest ->
            latest.copy(
                title = task.title, note = task.note, category = task.category, date = task.date,
                time = task.time, priority = task.priority, remind = task.remind
            )
        } else task.also { store.insert(owner, it) }
        reminders.reconcile(owner, saved, changed = true)
        onSuccess(saved.id)
        message(if (editing) "Đã lưu thay đổi." else "Đã thêm công việc.")
        saved.remoteId?.let { queueMockWrite(owner, it, saved) }
    }

    fun setDone(id: String, done: Boolean) = changeTask(id) {
        if (it.done == done) it else it.withCompletion(done)
    }

    fun changeTask(id: String, change: (Task) -> Task) = withOwner { owner ->
        val saved = store.update(owner, id, change)
        reminders.reconcile(owner, saved, changed = true)
        saved.remoteId?.let { queueMockWrite(owner, it, saved) }
    }

    fun delete(id: String, onSuccess: () -> Unit) = withOwner { owner ->
        val removed = store.delete(owner, id)
        reminders.cancel(owner, id)
        onSuccess()
        message("Đã xóa công việc.")
        removed?.remoteId?.let { queueMockWrite(owner, it, null) }
    }

    fun checkReminders(owner: String, tasks: List<Task>) {
        tasks.forEach { reminders.reconcile(owner, it) }
    }

    fun connectApi(token: String) {
        if (token.isBlank() || token.any { it.isWhitespace() || it.code !in 33..126 }) {
            message("Token phải là một chuỗi ký tự ASCII liền nhau.")
            return
        }
        apiToken = token
        apiGeneration++
        _apiConnected.value = true
        _apiBusy.value = false
        refreshMock()
    }

    fun disconnectApi() {
        apiGeneration++
        apiToken = ""
        _apiConnected.value = false
        _apiBusy.value = false
    }

    fun refreshMock(announce: Boolean = true) {
        val owner = session.value.account?.key ?: return
        val token = apiToken
        val generation = apiGeneration
        if (token.isEmpty() || !_apiBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val received = api.list(token)
                if (generation != apiGeneration || !hasApi(owner)) return@launch
                val added = store.importMock(owner, received)
                added.forEach { reminders.reconcile(owner, it) }
                if (announce || added.isNotEmpty()) {
                    message("API mock phản hồi thành công · thêm ${added.size} việc.")
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (generation == apiGeneration) message(mockError(error, "tải danh sách"))
            } finally {
                if (generation == apiGeneration) _apiBusy.value = false
            }
        }
    }

    suspend fun checkMockDetail(owner: String, remoteId: Long): MockDetail? {
        if (!hasApi(owner)) return null
        val generation = apiGeneration
        val result = try {
            MockDetail(task = api.detail(apiToken, remoteId))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            MockDetail(error = mockError(error, "mở chi tiết"))
        }
        return result.takeIf { generation == apiGeneration && hasApi(owner) }
    }

    private fun queueMockWrite(owner: String, id: Long, task: Task?) {
        if (hasApi(owner)) mockWrites.trySend(MockWrite(apiGeneration, owner, id, task))
    }

    private fun hasApi(owner: String) = apiToken.isNotEmpty() && session.value.account?.key == owner

    private fun mockError(error: Exception, operation: String): String = when (error) {
        is MockHttpException -> "API mock không thể $operation (HTTP ${error.statusCode})."
        is JSONException, is DateTimeException, is IllegalArgumentException ->
            "API mock trả về dữ liệu không đúng định dạng."
        else -> "Không thể $operation từ API mock. Kiểm tra mạng và token rồi thử lại."
    }

    private fun withOwner(action: suspend (String) -> Unit) {
        val owner = session.value.account?.key ?: return
        perform("Không lưu được thay đổi. Vui lòng thử lại.") { action(owner) }
    }

    private fun perform(
        failure: String,
        authOperation: Boolean = false,
        action: suspend () -> Unit
    ) {
        if (!_busy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: GetCredentialCancellationException) {
                message("Đã hủy đăng nhập Google.")
            } catch (error: Exception) {
                message(if (authOperation) authenticationError(error, failure) else failure)
            } finally {
                _busy.value = false
            }
        }
    }

    private fun authenticationError(error: Exception, fallback: String): String = when (error) {
        is FirebaseNetworkException -> "Mất kết nối mạng. Vui lòng thử lại."
        is FirebaseAuthException -> when (error.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Email này đã được đăng ký."
            "ERROR_WEAK_PASSWORD" -> "Mật khẩu chưa đáp ứng yêu cầu của Firebase."
            "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" ->
                "Thông tin đăng nhập không hợp lệ."
            else -> fallback
        }
        else -> fallback
    }

    private fun message(text: String) {
        messageChannel.trySend(text)
    }
}
