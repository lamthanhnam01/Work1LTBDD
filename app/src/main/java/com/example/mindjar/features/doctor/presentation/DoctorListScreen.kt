package com.example.mindjar.features.doctor.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DoctorCanvas = Color(0xFFF4F6F5)
private val DoctorInk = Color(0xFF26332F)
private val DoctorMuted = Color(0xFF7E8985)
private val DoctorGreen = Color(0xFF80A18C)
private val DoctorLine = Color(0xFFE8ECEA)

private fun String.normalizedForSearch(): String =
    java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace('đ', 'd')
        .replace('Đ', 'D')
        .lowercase()

private fun String.priceValue(): Int = filter(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE

data class DoctorProfile(
    val initials: String,
    val name: String,
    val specialty: String,
    val experience: String,
    val rating: String,
    val reviews: String,
    val price: String,
    val tags: List<String>,
    val color: Color,
    val specialtyCategory: String = "Tâm lý học",
    val availableTimes: Set<String> = emptySet()
)

internal val sampleDoctors = listOf(
    DoctorProfile(
        initials = "MA",
        name = "ThS. Nguyễn Minh Anh",
        specialty = "Thạc sĩ Tâm lý học · 9 năm kinh nghiệm",
        experience = "Tâm lý học lâm sàng, lo âu",
        rating = "4.9",
        reviews = "128",
        price = "400.000đ/giờ",
        tags = listOf("Căng thẳng học đường", "Lo âu"),
        color = Color(0xFFA8D9D9),
        specialtyCategory = "Tâm lý học",
        availableTimes = setOf("Hôm nay", "Ngày mai")
    ),
    DoctorProfile(
        initials = "OB",
        name = "BS CKI. Trần Quốc Bảo",
        specialty = "Bác sĩ Tâm thần · 12 năm kinh nghiệm",
        experience = "Trầm cảm, rối loạn lo âu",
        rating = "4.9",
        reviews = "211",
        price = "550.000đ/giờ",
        tags = listOf("Trầm cảm", "Rối loạn lo âu"),
        color = Color(0xFF4C91E8),
        specialtyCategory = "Tâm thần",
        availableTimes = setOf("Ngày mai", "Cuối tuần")
    ),
    DoctorProfile(
        initials = "TH",
        name = "ThS. Lê Thu Hà",
        specialty = "Thạc sĩ Tâm lý học · 8 năm kinh nghiệm",
        experience = "Tư vấn cặp đôi, gia đình",
        rating = "4.8",
        reviews = "96",
        price = "450.000đ/giờ",
        tags = listOf("Tư vấn cặp đôi", "Gia đình"),
        color = Color(0xFF9950D5),
        specialtyCategory = "Tham vấn",
        availableTimes = setOf("Hôm nay", "Cuối tuần")
    ),
    DoctorProfile(
        initials = "HT",
        name = "ThS. Phạm Hoàng Thư",
        specialty = "Thạc sĩ Tâm lý học · 7 năm kinh nghiệm",
        experience = "Sức khỏe tinh thần, mất ngủ",
        rating = "4.9",
        reviews = "84",
        price = "420.000đ/giờ",
        tags = listOf("Mất ngủ", "Căng thẳng"),
        color = Color(0xFFE79B6B),
        specialtyCategory = "Tâm lý học",
        availableTimes = setOf("Ngày mai")
    ),
    DoctorProfile(
        initials = "VA",
        name = "BS. Vũ Anh Tuấn",
        specialty = "Bác sĩ Tâm thần · 10 năm kinh nghiệm",
        experience = "Lo âu, sức khỏe tinh thần",
        rating = "4.8",
        reviews = "173",
        price = "500.000đ/giờ",
        tags = listOf("Lo âu", "Tham vấn cá nhân"),
        color = Color(0xFF648E7A),
        specialtyCategory = "Tâm thần",
        availableTimes = setOf("Hôm nay")
    ),
    DoctorProfile(
        initials = "LN",
        name = "ThS. Nguyễn Lan Nhi",
        specialty = "Thạc sĩ Tham vấn · 6 năm kinh nghiệm",
        experience = "Tâm lý thanh thiếu niên",
        rating = "4.9",
        reviews = "67",
        price = "380.000đ/giờ",
        tags = listOf("Tuổi teen", "Gia đình"),
        color = Color(0xFFDE7890),
        specialtyCategory = "Tham vấn",
        availableTimes = setOf("Cuối tuần")
    )
)

@Composable
fun DoctorListScreen(
    onDoctorSelected: (DoctorProfile) -> Unit,
    onBookDoctor: (DoctorProfile) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var specialtyFilter by rememberSaveable { mutableStateOf("Tất cả") }
    var availabilityFilter by rememberSaveable { mutableStateOf("Tất cả") }
    var priceOrder by rememberSaveable { mutableStateOf("Mặc định") }
    var ratingOrder by rememberSaveable { mutableStateOf("Mặc định") }
    val resetFilters = {
        searchQuery = ""
        specialtyFilter = "Tất cả"
        availabilityFilter = "Tất cả"
        priceOrder = "Mặc định"
        ratingOrder = "Mặc định"
    }

    val normalizedQuery = searchQuery.normalizedForSearch()
    val visibleDoctors = sampleDoctors
        .filter { doctor ->
            val searchableText = listOf(doctor.name, doctor.specialty, doctor.experience, doctor.tags.joinToString(" "))
                .joinToString(" ")
                .normalizedForSearch()
            (normalizedQuery.isBlank() || searchableText.contains(normalizedQuery)) &&
                (specialtyFilter == "Tất cả" || doctor.specialtyCategory == specialtyFilter) &&
                (availabilityFilter == "Tất cả" || availabilityFilter in doctor.availableTimes) &&
                (ratingOrder != "Từ 4.9 sao" || doctor.rating.toFloatOrNull()?.let { it >= 4.9f } == true)
        }
        .let { doctors ->
            when (priceOrder) {
                "Giá thấp đến cao" -> doctors.sortedBy { it.price.priceValue() }
                "Giá cao đến thấp" -> doctors.sortedByDescending { it.price.priceValue() }
                else -> when (ratingOrder) {
                    "Đánh giá cao nhất" -> doctors.sortedByDescending { it.rating.toFloatOrNull() ?: 0f }
                    else -> doctors
                }
            }
        }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DoctorCanvas)
            .imePadding()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(38.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text("⌕", color = DoctorMuted, fontSize = 18.sp)
                    Spacer(Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Tìm bác sĩ, chuyên khoa...", color = DoctorMuted, fontSize = 11.sp, maxLines = 1)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = DoctorInk, fontSize = 11.sp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Text(
                            "×",
                            color = DoctorMuted,
                            fontSize = 18.sp,
                            modifier = Modifier.clickable { searchQuery = "" }.padding(start = 5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Surface(
                shape = CircleShape,
                color = DoctorGreen,
                modifier = Modifier
                    .size(34.dp)
                    .semantics { contentDescription = "Xóa bộ lọc" }
                    .clickable(onClick = resetFilters)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("↺", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            FilterMenuChip(
                title = "Chuyên khoa",
                value = specialtyFilter,
                options = listOf("Tất cả", "Tâm lý học", "Tâm thần", "Tham vấn"),
                onSelect = { specialtyFilter = it }
            )
            FilterMenuChip(
                title = "Mức giá",
                value = priceOrder,
                options = listOf("Mặc định", "Giá thấp đến cao", "Giá cao đến thấp"),
                onSelect = { priceOrder = it }
            )
            FilterMenuChip(
                title = "Khung giờ rảnh",
                value = availabilityFilter,
                options = listOf("Tất cả", "Hôm nay", "Ngày mai", "Cuối tuần"),
                onSelect = { availabilityFilter = it }
            )
            FilterMenuChip(
                title = "Đánh giá",
                value = ratingOrder,
                options = listOf("Mặc định", "Đánh giá cao nhất", "Từ 4.9 sao"),
                onSelect = { ratingOrder = it }
            )
        }
        Spacer(Modifier.height(7.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0E8)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✦", color = Color(0xFFF39A58), fontSize = 17.sp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Bạn đang trải qua chuỗi ngày căng thẳng?", color = DoctorInk, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text("Kết nối ngay với chuyên gia tâm lý của chúng tôi", color = Color(0xFFDA8750), fontSize = 9.sp)
                }
            }
        }
        Spacer(Modifier.height(7.dp))

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            visibleDoctors.forEach { doctor ->
                DoctorListCard(
                    doctor = doctor,
                    onProfile = { onDoctorSelected(doctor) },
                    onBook = { onBookDoctor(doctor) }
                )
            }
            if (visibleDoctors.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Không tìm thấy bác sĩ phù hợp", color = DoctorMuted, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Xóa bộ lọc",
                            color = DoctorGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = resetFilters)
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun FilterMenuChip(
    title: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val defaultValue = if (title == "Chuyên khoa" || title == "Khung giờ rảnh") "Tất cả" else "Mặc định"
    val active = value != defaultValue

    Box {
        Surface(
            modifier = Modifier.height(30.dp).clickable { expanded = true },
            shape = CircleShape,
            color = if (active) Color(0xFFE8F1EC) else Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, if (active) DoctorGreen.copy(alpha = .45f) else DoctorLine)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(title, color = if (active) DoctorGreen else DoctorMuted, fontSize = 11.sp, maxLines = 1)
                Text("⌄", color = DoctorMuted, fontSize = 10.sp)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (option == value) "✓  $option" else option,
                            color = if (option == value) DoctorGreen else DoctorInk,
                            fontSize = 12.sp
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DoctorListCard(doctor: DoctorProfile, onProfile: () -> Unit, onBook: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DoctorAvatar(doctor, 38.dp)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(doctor.name, color = DoctorInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(doctor.specialty, color = DoctorMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("★", color = Color(0xFFFFC447), fontSize = 10.sp)
                        Spacer(Modifier.width(3.dp))
                        Text("${doctor.rating} (${doctor.reviews})", color = DoctorInk, fontSize = 9.sp)
                    }
                }
                Spacer(Modifier.width(4.dp))
                Text(doctor.price, color = DoctorGreen, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                doctor.tags.forEach { Tag(it) }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                SmallAction("Xem hồ sơ", filled = false, modifier = Modifier.weight(1f), onClick = onProfile)
                SmallAction("Đặt lịch", filled = true, modifier = Modifier.weight(1f), onClick = onBook)
            }
        }
    }
}

@Composable
internal fun DoctorAvatar(doctor: DoctorProfile, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(doctor.color),
        contentAlignment = Alignment.Center
    ) {
        Text(doctor.initials, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Tag(label: String) {
    Surface(color = Color(0xFFEAF2ED), shape = CircleShape) {
    Text(label, color = DoctorGreen, fontSize = 8.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
    }
}

@Composable
private fun SmallAction(label: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(25.dp).clickable(onClick = onClick),
        shape = CircleShape,
        color = if (filled) DoctorGreen else Color.White,
        border = if (filled) null else androidx.compose.foundation.BorderStroke(1.dp, DoctorGreen.copy(alpha = .7f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (filled) Color.White else DoctorGreen, fontSize = 9.sp, fontWeight = FontWeight.Medium)
        }
    }
}
