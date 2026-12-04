package com.example.mindjar.features.doctor.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindjar.core.data.SampleAppointment
import java.util.Calendar

private val DetailCanvas = Color(0xFFF4F6F5)
private val DetailInk = Color(0xFF26332F)
private val DetailMuted = Color(0xFF7E8985)
private val DetailGreen = Color(0xFF80A18C)
private val DetailLine = Color(0xFFE7EBE9)

private data class SampleSlot(val category: String, val hour: Int, val minute: Int) {
    val label: String get() = "$category · " + hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')

    fun scheduledAt(): Long = Calendar.getInstance().apply {
        val now = timeInMillis
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        when (category) {
            "Ngày mai" -> add(Calendar.DAY_OF_YEAR, 1)
            "Cuối tuần" -> {
                val days = (Calendar.SATURDAY - get(Calendar.DAY_OF_WEEK) + 7) % 7
                add(Calendar.DAY_OF_YEAR, if (days == 0 && timeInMillis < now) 7 else days)
            }
        }
    }.timeInMillis
}

private val sampleSlots = listOf(
    SampleSlot("Hôm nay", 16, 0),
    SampleSlot("Ngày mai", 9, 30),
    SampleSlot("Ngày mai", 14, 0),
    SampleSlot("Cuối tuần", 10, 0),
    SampleSlot("Cuối tuần", 15, 0)
)

@Composable
internal fun DoctorDetailScreen(
    doctor: DoctorProfile,
    openBookingOnEntry: Boolean,
    onBookingOpened: () -> Unit,
    appointment: SampleAppointment?,
    hasReport: Boolean,
    onBook: (SampleAppointment, Boolean) -> Unit,
    onOpenChat: () -> Unit,
    onBack: () -> Unit
) {
    val slots = remember(doctor) { sampleSlots.filter { it.category in doctor.availableTimes } }
    var selectedTab by rememberSaveable { mutableStateOf("Bằng cấp") }
    var consultationType by rememberSaveable { mutableStateOf("Chat 1:1") }
    var sendEmotionReport by rememberSaveable { mutableStateOf(false) }
    var showBookingDialog by rememberSaveable { mutableStateOf(false) }
    var selectedSlot by rememberSaveable { mutableStateOf(appointment?.slot ?: slots.firstOrNull()?.label) }
    LaunchedEffect(openBookingOnEntry) {
        if (openBookingOnEntry) {
            showBookingDialog = true
            onBookingOpened()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailCanvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(46.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(28.dp)
                    .semantics { contentDescription = "Quay lại" }
                    .clickable(onClick = onBack),
                shape = CircleShape,
                color = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("‹", color = DetailInk, fontSize = 23.sp, lineHeight = 23.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("Hồ sơ & Đặt lịch", color = DetailInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        DetailPrimaryButton(
            text = appointment?.let { "Đã chọn lịch mẫu · ${it.slot}" } ?: "Chọn khung giờ & Đặt lịch",
            onClick = { showBookingDialog = true }
        )
        TextButton(onClick = onOpenChat, modifier = Modifier.align(Alignment.End)) { Text("Nhắn tin") }

        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DoctorProfileCard(doctor)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("Chứng chỉ", "Bằng cấp", "Công tác").forEach { tab ->
                        DetailTab(tab, selectedTab == tab, modifier = Modifier.weight(1f)) { selectedTab = tab }
                    }
                }
            }
            DoctorCredentialsCard(doctor, selectedTab)
            Text("Hình thức tư vấn", color = DetailInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, DetailLine),
                shadowElevation = 1.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ConsultationOption(
                        title = "Chat 1:1",
                        icon = "chat",
                        selected = consultationType == "Chat 1:1",
                        modifier = Modifier.weight(1f)
                    ) { consultationType = "Chat 1:1" }
                    Box(Modifier.width(1.dp).height(56.dp).background(DetailLine))
                    ConsultationOption(
                        title = "Khám tại phòng khám",
                        icon = "clinic",
                        selected = consultationType == "Khám tại phòng khám",
                        modifier = Modifier.weight(1f)
                    ) { consultationType = "Khám tại phòng khám" }
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth().clickable(enabled = hasReport) { sendEmotionReport = !sendEmotionReport },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = hasReport && sendEmotionReport,
                        enabled = hasReport,
                        onCheckedChange = { sendEmotionReport = it },
                        colors = CheckboxDefaults.colors(checkedColor = DetailGreen)
                    )
                    Text(
                        if (hasReport) "Đính kèm báo cáo 7 ngày vào cuộc trò chuyện mẫu"
                        else "Bạn có thể đính kèm báo cáo khi đã ghi nhận cảm xúc trong 7 ngày qua.",
                        color = DetailInk,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }

    if (showBookingDialog) {
        AlertDialog(
            onDismissRequest = { showBookingDialog = false },
            title = { Text("Chọn khung giờ", color = DetailInk, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (slots.isEmpty()) "Chưa có khung giờ mẫu." else "Lịch hẹn mẫu để kiểm thử.",
                        color = DetailMuted,
                        fontSize = 12.sp
                    )
                    slots.forEach { slot ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { selectedSlot = slot.label },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedSlot == slot.label) Color(0xFFEAF2ED) else Color.White,
                            border = BorderStroke(1.dp, if (selectedSlot == slot.label) DetailGreen else DetailLine)
                        ) {
                            Text(slot.label, color = if (selectedSlot == slot.label) DetailGreen else DetailInk, fontSize = 12.sp, modifier = Modifier.padding(11.dp))
                        }
                    }
                }
            },
            confirmButton = {
                val slot = slots.find { it.label == selectedSlot }
                TextButton(
                    enabled = slot != null,
                    onClick = {
                        if (slot != null) {
                            onBook(
                                SampleAppointment(doctor.name, slot.label, consultationType, slot.scheduledAt()),
                                hasReport && sendEmotionReport
                            )
                            sendEmotionReport = false
                            showBookingDialog = false
                        }
                    }
                ) { Text("Xác nhận") }
            },
            dismissButton = {
                TextButton(onClick = { showBookingDialog = false }) { Text("Để sau", color = DetailMuted) }
            },
            containerColor = Color.White
        )
    }
}

@Composable
private fun DetailPrimaryButton(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(46.dp).clickable(onClick = onClick),
        shape = CircleShape,
        color = DetailGreen,
        shadowElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DoctorProfileCard(doctor: DoctorProfile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            DoctorAvatar(doctor, 48.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(doctor.name, color = DetailInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(doctor.specialty, color = DetailMuted, fontSize = 10.sp, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("★", color = Color(0xFFFFC447), fontSize = 12.sp)
                    Text("${doctor.rating} (${doctor.reviews})", color = DetailInk, fontSize = 10.sp)
                    Text("•", color = DetailMuted, fontSize = 10.sp)
                    Text(doctor.price, color = DetailGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DetailTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(34.dp).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) DetailGreen else Color.White,
        border = if (selected) null else BorderStroke(1.dp, DetailLine)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) Color.White else DetailMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DoctorCredentialsCard(doctor: DoctorProfile, tab: String) {
    val items = when (tab) {
        "Chứng chỉ" -> listOf("Chứng chỉ tham vấn và trị liệu tâm lý", "Đào tạo chuyên sâu về sức khỏe tinh thần", "Tham gia các hội thảo chuyên môn")
        "Bằng cấp" -> listOf("Thạc sĩ Tâm lý học lâm sàng", "Cử nhân Tâm lý học", "Đồng hành cùng hơn ${doctor.reviews} khách hàng")
        "Công tác" -> listOf("Phòng khám Tâm lý An Yên", "Bệnh viện Tâm thần TP. Hồ Chí Minh", "Tư vấn trực tuyến MindJar")
        else -> listOf("Thạc sĩ Tâm lý học lâm sàng", "Cử nhân Tâm lý học", "Đồng hành cùng hơn ${doctor.reviews} khách hàng")
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { item ->
                Row(verticalAlignment = Alignment.Top) {
                    Text("•", color = DetailGreen, fontSize = 15.sp, lineHeight = 15.sp)
                    Spacer(Modifier.width(5.dp))
                    Text(item, color = DetailInk, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
            Text("Sở trường: ${doctor.experience}", color = DetailMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ConsultationOption(
    title: String,
    icon: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier.height(94.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            RadioDot(selected)
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFF3F5F4)),
                contentAlignment = Alignment.Center
            ) {
                ConsultationIcon(icon, DetailGreen, Modifier.size(16.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(title, color = DetailInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RadioDot(selected: Boolean) {
    Surface(
        modifier = Modifier.size(18.dp),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, if (selected) DetailGreen else DetailMuted.copy(alpha = .55f))
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(DetailGreen))
            }
        }
    }
}

@Composable
private fun ConsultationIcon(type: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 1.3.dp.toPx()
        if (type == "chat") {
            drawRoundRect(
                color = color,
                topLeft = Offset(size.width * .12f, size.height * .12f),
                size = Size(size.width * .76f, size.height * .62f),
                cornerRadius = CornerRadius(3.dp.toPx()),
                style = Stroke(stroke)
            )
            val tail = Path().apply {
                moveTo(size.width * .3f, size.height * .72f)
                lineTo(size.width * .22f, size.height * .9f)
                lineTo(size.width * .5f, size.height * .74f)
            }
            drawPath(tail, color, style = Stroke(stroke))
            for (dotX in listOf(.35f, .5f, .65f)) {
                drawCircle(color, radius = stroke * 1.1f, center = Offset(size.width * dotX, size.height * .42f))
            }
        } else {
            drawRoundRect(
                color = color,
                topLeft = Offset(size.width * .16f, size.height * .14f),
                size = Size(size.width * .68f, size.height * .74f),
                cornerRadius = CornerRadius(2.dp.toPx()),
                style = Stroke(stroke)
            )
            drawLine(color, Offset(size.width * .5f, size.height * .28f), Offset(size.width * .5f, size.height * .56f), stroke)
            drawLine(color, Offset(size.width * .36f, size.height * .42f), Offset(size.width * .64f, size.height * .42f), stroke)
            drawLine(color, Offset(size.width * .35f, size.height * .7f), Offset(size.width * .65f, size.height * .7f), stroke)
        }
    }
}
