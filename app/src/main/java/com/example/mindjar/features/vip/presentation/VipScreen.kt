package com.example.mindjar.features.vip.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.ui.theme.*

private data class VipPlan(val months: Int, val price: String, val description: String)

private val plans = listOf(
    VipPlan(1, "25.000đ", "Trải nghiệm trong 1 tháng"),
    VipPlan(6, "100.000đ", "Tiết kiệm 33%"),
    VipPlan(12, "150.000đ", "Tiết kiệm 50%")
)

@Composable
internal fun VipScreen(activePlan: Int, onUpdatePlan: (Int) -> Unit, onClose: () -> Unit) {
    var selectedMonths by rememberSaveable { mutableIntStateOf(if (activePlan > 0) activePlan else 12) }
    var confirmation by rememberSaveable { mutableStateOf<Int?>(null) }
    val selected = plans.firstOrNull { it.months == selectedMonths } ?: plans.last()
    Column(Modifier.fillMaxSize().background(JarBackground).safeDrawingPadding().padding(horizontal = 18.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            IconButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = "Đóng" }) {
                Text("×", fontSize = 26.sp, color = JarInk)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(64.dp).background(JarSageLight, CircleShape), contentAlignment = Alignment.Center) {
                Text("💎", fontSize = 35.sp)
            }
            Text("MindJar VIP", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = JarInk)
            Text(
                "Một góc riêng để chăm sóc cảm xúc mỗi ngày.",
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                color = JarMuted
            )
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VipBenefit("Thông báo VIP", "Bật nhắc ghi cảm xúc và thông báo lịch hẹn.")
                    VipBenefit("Tổng kết & đánh giá", "Xem xu hướng và gợi ý từ nhật ký 4 tuần gần nhất.")
                }
            }
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                plans.forEach { plan ->
                    val isSelected = selected.months == plan.months
                    Surface(
                        color = if (isSelected) JarSageLight else Color.White,
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, if (isSelected) JarSage else JarLine),
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { selectedMonths = plan.months }
                        )
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = isSelected, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${plan.months} tháng", fontWeight = FontWeight.Bold, color = JarInk)
                                Text(
                                    if (activePlan == plan.months) "Gói thử đang dùng" else plan.description,
                                    fontSize = 11.sp,
                                    color = JarSageDark
                                )
                            }
                            Text(plan.price, fontWeight = FontWeight.Bold, color = JarInk)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = activePlan != selected.months,
            onClick = { confirmation = selected.months }
        ) {
            Text(if (activePlan == selected.months) "Đang dùng gói thử" else "Thử gói ${selected.months} tháng · ${selected.price}")
        }
        if (activePlan > 0) {
            TextButton(onClick = { confirmation = 0 }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Hủy gói thử")
            }
        }
        Text(
            "Giá minh họa · bản thử dùng trên thiết bị",
            Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp),
            color = JarMuted,
            fontSize = 11.sp
        )
    }
    confirmation?.let { months ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text(if (months == 0) "Hủy gói thử?" else "Dùng thử gói $months tháng?") },
            text = { Text(if (months == 0) "Hồ sơ sẽ trở về gói thường." else "Gói thử được kích hoạt trên thiết bị này.") },
            confirmButton = {
                TextButton(onClick = {
                    onUpdatePlan(months)
                    confirmation = null
                    onClose()
                }) { Text("Xác nhận") }
            },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Quay lại") } }
        )
    }
}

@Composable
private fun VipBenefit(title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).background(JarSage, CircleShape), contentAlignment = Alignment.Center) {
            Text("✓", color = Color.White, fontSize = 13.sp)
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = JarInk, fontSize = 13.sp)
            Text(description, fontSize = 11.sp, color = JarMuted)
        }
    }
}
