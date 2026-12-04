package com.example.uthtodo

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.uthtodo.data.AccentColor
import com.example.uthtodo.data.TextSize
import com.example.uthtodo.data.TodoStore
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GuestFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun guestCreatesFindsCompletesAndDeletesTask() {
        val title = "Kiểm thử UTH ${System.nanoTime()}"
        enterGuest()
        compose.onNodeWithTag("add-task").performClick()
        compose.onNodeWithText("Tên công việc *").performTextInput(title)
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Thêm công việc"))
        compose.onNode(hasText("Thêm công việc") and hasClickAction()).performClick()

        compose.waitUntil(10_000) {
            compose.onAllNodes(hasTestTag("tasks")).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("tasks").performClick()
        compose.onNodeWithText("Tìm công việc").performTextInput(title.substringAfterLast(' '))
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(title))
        compose.onNodeWithText(title).performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Đánh dấu hoàn thành"))
        compose.onNodeWithText("Đánh dấu hoàn thành").performClick()
        compose.onNodeWithText("Đánh dấu chưa hoàn thành").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Xóa công việc"))
        compose.onNodeWithText("Xóa công việc", substring = false).performClick()
        compose.onNodeWithText("Xóa", substring = false).performClick()
        compose.waitUntil(10_000) { hasVisibleText("Không tìm thấy công việc") }
    }

    @Test
    fun guestCanOpenSignInFromSettingsAndReturn() {
        enterGuest()
        compose.onNodeWithTag("settings").performClick()
        compose.onNodeWithText("Đăng nhập").performClick()
        compose.onNodeWithText("Tiếp tục với Google").assertIsDisplayed()
        compose.onNodeWithText("Đăng nhập bằng email").assertIsDisplayed()

        if (FirebaseApp.getApps(compose.activity).isEmpty()) {
            compose.onNodeWithText("Đăng nhập bằng email").performClick()
            compose.onNodeWithText("Cần thiết lập Firebase").assertIsDisplayed()
            compose.onNodeWithText("Đóng").performClick()
        }

        compose.onNodeWithText("Quay lại chế độ khách").performClick()
        compose.onNodeWithText("Chế độ khách").assertIsDisplayed()
    }

    @Test
    fun appearanceControlsSaveAccentAndTextSize() {
        enterGuest()
        compose.onNodeWithTag("settings").performClick()
        val store = TodoStore(compose.activity)
        val original = runBlocking { store.preferences.first() }
        val accent = if (original.accentColor == AccentColor.Orange) AccentColor.Purple else AccentColor.Orange
        val size = if (original.textSize == TextSize.Large) TextSize.Small else TextSize.Large
        try {
            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Màu chủ đạo"))
            compose.onNodeWithContentDescription(accent.label).performClick()
            compose.waitUntil(10_000) { runBlocking { store.preferences.first().accentColor == accent } }
            compose.onNodeWithContentDescription(accent.label).assertIsSelected()

            compose.onNode(hasScrollAction()).performScrollToNode(hasText("Cỡ chữ"))
            compose.onNodeWithContentDescription("Cỡ chữ").performSemanticsAction(SemanticsActions.SetProgress) {
                it(size.ordinal.toFloat())
            }
            compose.waitUntil(10_000) { runBlocking { store.preferences.first().textSize == size } }
            compose.onNode(hasScrollAction()).performScrollToNode(hasText(size.label))
            compose.onNodeWithText(size.label).assertIsDisplayed()
        } finally {
            runBlocking {
                store.setAccentColor(original.accentColor)
                store.setTextSize(original.textSize)
            }
        }
    }

    private fun enterGuest() {
        val guest = "Dùng thử không cần tài khoản"
        compose.waitUntil(10_000) {
            listOf("Bỏ qua", guest, "Việc hôm nay").any(::hasVisibleText)
        }
        if (hasVisibleText("Bỏ qua")) compose.onNodeWithText("Bỏ qua").performClick()
        compose.waitUntil(10_000) { hasVisibleText(guest) || hasVisibleText("Việc hôm nay") }
        if (hasVisibleText(guest)) {
            compose.onNodeWithText("Tiếp tục với Google").assertIsDisplayed()
            compose.onNodeWithText("Đăng nhập bằng email").assertIsDisplayed()
            compose.onNodeWithText(guest).performClick()
        }
        compose.waitUntil(10_000) { hasVisibleText("Việc hôm nay") }
    }

    private fun hasVisibleText(text: String) =
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
}
