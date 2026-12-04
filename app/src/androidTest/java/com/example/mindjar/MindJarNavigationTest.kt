package com.example.mindjar

import android.content.Context
import android.content.ContextWrapper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mindjar.core.navigation.AppNavGraph
import com.example.mindjar.core.data.LocalUserState
import com.example.mindjar.features.home.presentation.HomeViewModel
import com.example.mindjar.ui.theme.MindJarTheme
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MindJarNavigationTest {
    @get:Rule val compose = createComposeRule()

    private val targetContext get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val testPreferences = "mindjar_navigation_test_${UUID.randomUUID()}"

    @After
    fun removeTestData() {
        targetContext.deleteSharedPreferences(testPreferences)
    }

    @Test
    fun savedEmotionAppearsInSummaryAndJournal() {
        var sharedSummary = ""
        openApp { sharedSummary = it }
        compose.onNodeWithContentDescription("Hũ cảm xúc")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Hũ trống"))
        compose.onNodeWithText("0").performClick()
        compose.onNodeWithText("Chưa có ghi nhận").assertIsDisplayed()
        compose.onNodeWithContentDescription("Đóng").performClick()

        compose.onNodeWithText("Vui vẻ").performClick()
        compose.onNodeWithText("Lưu cảm xúc").performClick()
        compose.onNodeWithContentDescription("Hũ cảm xúc")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 viên bi"))
        compose.onNodeWithText("1").performClick()
        compose.onNodeWithText("Vui vẻ 100%").assertIsDisplayed()
        compose.onNodeWithContentDescription("Chia sẻ").performClick()
        compose.runOnIdle { assertTrue(sharedSummary.contains("Vui vẻ: 1 lần (100%)")) }

        Espresso.pressBack()
        compose.onNodeWithContentDescription("Hũ cảm xúc").assertIsDisplayed().performClick()
        compose.onNodeWithText("Nhật ký hũ").performClick()
        compose.onNodeWithContentDescription("Ghi nhận Vui vẻ").assertIsDisplayed()
        compose.onNodeWithText("Bình yên").performClick()
        compose.onNodeWithText("Không có ghi nhận với bộ lọc này.").assertIsDisplayed()
        compose.onNodeWithText("Tất cả").performClick()
        compose.onNodeWithText("Mọi ngày").performClick()
        compose.onNodeWithText("Hôm nay").performClick()
        compose.onNodeWithContentDescription("Ghi nhận Vui vẻ").assertIsDisplayed()
        val restored = HomeViewModel().apply { initialize(isolatedContext()) }
        assertEquals(1, restored.records.size)
    }

    @Test
    fun doctorSearchAndBookingReturnToTheSameList() {
        openApp()
        compose.onNodeWithText("Tư vấn bác sĩ").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("nguyen minh anh")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("ThS. Nguyễn Minh Anh").assertIsDisplayed()
        compose.onNodeWithText("BS CKI. Trần Quốc Bảo").assertDoesNotExist()
        compose.onNodeWithText("Xem hồ sơ").performClick()
        compose.onNodeWithText("Hồ sơ & Đặt lịch").assertIsDisplayed()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("nguyen minh anh").assertIsDisplayed()

        compose.onNodeWithText("Đặt lịch").performClick()
        compose.onNodeWithText("Chọn khung giờ").assertIsDisplayed()
        compose.onNodeWithText("Ngày mai · 09:30").performClick()
        compose.onNodeWithText("Xác nhận").performClick()
        compose.onNodeWithText("Đã chọn lịch mẫu · Ngày mai · 09:30").assertIsDisplayed()
        Espresso.pressBack()
        compose.onNodeWithText("Trang chủ").performClick()
        compose.onNodeWithContentDescription("Hũ cảm xúc").assertIsDisplayed()
    }

    @Test
    fun profileEditsAndVipPlanPersist() {
        openApp()
        compose.onNodeWithText("Cá nhân").performClick()
        compose.onNodeWithText("Sửa").performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("Minh Nam")
        compose.onNodeWithText("Lưu hồ sơ").performClick()
        compose.onNodeWithText("Minh Nam").assertIsDisplayed()
        compose.onNodeWithText("Nâng cấp VIP").performScrollTo().performClick()
        compose.onNodeWithText("1 tháng").performScrollTo().performClick()
        compose.onNodeWithText("Thử gói 1 tháng · 25.000đ").performClick()
        compose.onNodeWithText("Xác nhận").performClick()
        compose.onNodeWithText("MindJar VIP · 1 tháng").assertExists()

        val restored = LocalUserState(isolatedContext())
        assertEquals("Minh Nam", restored.profile.name)
        assertEquals(1, restored.profile.vipPlan)
        compose.onNodeWithText("Trang chủ").performClick()
        compose.onNodeWithText("Chào Minh Nam 👋").assertIsDisplayed()
    }

    @Test
    fun chatAndWeeklyReportAreSavedForTheSelectedDoctor() {
        openApp()
        compose.onNodeWithText("Vui vẻ").performClick()
        compose.onNodeWithText("Lưu cảm xúc").performClick()
        compose.onNodeWithText("Tư vấn bác sĩ").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("nguyen minh anh")
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Đặt lịch").performClick()
        compose.onNodeWithText("Ngày mai · 09:30").performClick()
        compose.onNodeWithText("Xác nhận").performClick()
        compose.onNodeWithText("Nhắn tin").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Chào bác sĩ")
        compose.onNodeWithContentDescription("Gửi tin nhắn").performClick()
        Espresso.closeSoftKeyboard()
        compose.onNodeWithText("Chào bác sĩ").assertIsDisplayed()
        compose.onNodeWithContentDescription("Đính kèm báo cáo").performClick()
        compose.onNodeWithText("Đính kèm").performClick()
        compose.onNodeWithText("Hũ cảm xúc 7 ngày", substring = true).assertIsDisplayed()

        val restored = LocalUserState(isolatedContext())
        val doctor = "ThS. Nguyễn Minh Anh"
        assertEquals(doctor, restored.appointments.single().doctorName)
        val messages = restored.conversation(doctor)
        assertEquals("Chào bác sĩ", messages.first().text)
        assertTrue(messages.last().isReport)
        assertTrue(restored.conversation("BS CKI. Trần Quốc Bảo").isEmpty())

        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Cá nhân").performClick()
        compose.onNodeWithText("Lịch hẹn của tôi").performScrollTo().performClick()
        compose.onNodeWithText(doctor).assertIsDisplayed()
    }

    @Test
    fun vipUnlocksNotificationSettingsAndWeeklyInsightAndRevocationLocksBothAgain() {
        val localState = openApp()
        compose.onNodeWithText("Vui vẻ").performClick()
        compose.onNodeWithText("Lưu cảm xúc").performClick()
        compose.onNodeWithText("Cá nhân").performClick()
        compose.onNodeWithContentDescription("Nhắc nhở hằng ngày").assertDoesNotExist()
        compose.onNodeWithText("Nhắc nhở hằng ngày · VIP").performScrollTo().performClick()
        compose.onNodeWithText("MindJar VIP").assertIsDisplayed()
        compose.onNodeWithContentDescription("Đóng").performClick()
        compose.onNodeWithText("Nhật ký hũ").performClick()
        compose.onNodeWithText("Tổng kết & đánh giá").performClick()
        compose.onNodeWithText("4 tuần gần nhất").assertDoesNotExist()
        compose.onNodeWithText("Thử gói 12 tháng · 150.000đ").performClick()
        compose.onNodeWithText("Xác nhận").performClick()

        compose.onNodeWithText("Tổng kết & đánh giá").performClick()
        compose.onNodeWithText("4 tuần gần nhất").assertIsDisplayed()
        compose.onNodeWithText("Vui vẻ được ghi nhiều nhất, 1 trong 1 lần.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Cá nhân").performClick()
        compose.onNodeWithContentDescription("Nhắc nhở hằng ngày").assertIsOff()
        compose.runOnIdle {
            localState.saveProfile(localState.profile.copy(dailyReminder = true, bookingAlerts = true))
        }
        compose.onNodeWithContentDescription("Nhắc nhở hằng ngày").assertIsOn()
        compose.onNodeWithText("MindJar VIP · 12 tháng").performScrollTo().performClick()
        compose.onNodeWithText("Hủy gói thử").performClick()
        compose.onNodeWithText("Xác nhận").performClick()
        compose.onNodeWithText("Nhắc nhở hằng ngày · VIP").assertExists()
        val restored = LocalUserState(isolatedContext())
        assertEquals(0, restored.profile.vipPlan)
        assertTrue(!restored.profile.notifications.daily && !restored.profile.notifications.booking)
    }

    private fun openApp(onShareSummary: (String) -> Unit = {}): LocalUserState {
        val context = isolatedContext()
        val viewModel = HomeViewModel().apply { initialize(context) }
        val localState = LocalUserState(context)
        compose.setContent {
            MindJarTheme {
                AppNavGraph(viewModel, onShareSummary, localState)
            }
        }
        return localState
    }

    private fun isolatedContext(): Context = object : ContextWrapper(targetContext) {
        override fun getApplicationContext(): Context = this

        override fun getSharedPreferences(name: String, mode: Int) =
            baseContext.getSharedPreferences(testPreferences, mode)
    }
}
