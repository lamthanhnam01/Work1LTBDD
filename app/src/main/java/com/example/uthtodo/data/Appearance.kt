package com.example.uthtodo.data

enum class Appearance(val label: String) {
    System("Tự động"), Light("Sáng"), Dark("Tối")
}

enum class AccentColor(val label: String) {
    Blue("Xanh dương"), Teal("Xanh ngọc"), Orange("Cam"), Purple("Tím")
}

enum class TextSize(val label: String, val scale: Float) {
    Small("Nhỏ", 0.90f), Default("Mặc định", 1f), Large("Lớn", 1.15f)
}
