# MindJar — Page 1: Hũ Cảm Xúc

Đây là phiên bản hoàn thiện **màn hình đầu tiên** dựa trên ảnh giao diện MindJar được cung cấp, phát triển tiếp trên project Android Studio Kotlin gốc của nhóm.

## Đã hoạt động

- Giao diện Trang chủ theo bố cục thiết kế: lời chào, badge tổng kết ngày, hũ thủy tinh xanh pastel, các viên bi nhiều màu, bảng chọn cảm xúc và nguyên nhân, 4 mục điều hướng.
- Nhấn 1 trong 5 cảm xúc để mở hộp thoại nhập ghi chú (không bắt buộc), chọn nguyên nhân và nhấn **Lưu cảm xúc**.
- Các bản ghi được lưu cục bộ bằng Android SharedPreferences (JSON) và vẫn tồn tại khi đóng/mở ứng dụng.
- Badge góc phải phía trên mở tổng kết số lần ghi nhận trong ngày theo từng cảm xúc.
- Tab **Nhật ký hũ** hiển thị các bản ghi đã lưu, có thể xóa toàn bộ sau khi xác nhận.
- Tab **Tư vấn bác sĩ** và **Cá nhân** có trang chờ để tránh điều hướng vào màn hình chưa được triển khai.

## Chú ý về dữ liệu mẫu

- Chiếc hũ có **9 viên bi trang trí mặc định** nhằm bám sát hình mẫu. Chúng **không phải** bản ghi cảm xúc và không được tính vào thống kê.
- Các viên bi mới được thêm khi lưu cảm xúc. Badge và Nhật ký chỉ đếm bản ghi **thật**.
- Vì phiên bản này chỉ hoàn thiện Page 1, lưu trữ dùng **SharedPreferences**. Khi triển khai toàn bộ ứng dụng, nên chuyển sang **Room** và bổ sung Firebase cho dữ liệu đồng bộ.

## Mở bằng Android Studio

1. Giải nén file ZIP.
2. Android Studio → **File → Open** → chọn thư mục **MindJar** (chứa `settings.gradle.kts`).
3. Để Android Studio tự tạo `local.properties` theo Android SDK trên máy bạn.
4. Chờ **Gradle Sync**. Dùng đúng SDK/AGP theo cấu hình gốc của bạn (`compileSdk 37`).
5. Nhấn **Run 'app'** trên thiết bị hoặc máy ảo.

## Source code quan trọng

```
app/src/main/java/com/example/mindjar/
├── MainActivity.kt
├── features/home/
│   ├── domain/model/
│   │   ├── EmotionType.kt
│   │   └── EmotionRecord.kt
│   ├── data/datasource/EmotionLocalDataSource.kt
│   └── presentation/
│       ├── HomeScreen.kt
│       ├── HomeViewModel.kt
│       └── components/
│           ├── EmotionJar.kt
│           ├── EmotionPicker.kt
│           └── CauseSelector.kt
└── ui/
    ├── components/MainBottomBar.kt
    └── theme/{Color.kt,Theme.kt,Type.kt}
```

## Chưa triển khai trong bản Page 1

- Đăng ký / đăng nhập bằng Firebase.
- Chọn bác sĩ, đặt lịch, chat, profile và mua VIP.
- Nhật ký đầy đủ với bộ lọc, báo cáo thống kê theo ngày và Room Database.
- Kéo-thả và hiệu ứng vật lý rơi của viên bi (hiện tại chạm để chọn).

Lưu ý: bản source được kiểm tra cấu trúc tĩnh; chưa chạy build APK trong môi trường tạo ZIP vì không có Android SDK. Nếu Android Studio báo lỗi phiên bản SDK hoặc Gradle, giữ nguyên cấu hình đã hoạt động trong project gốc và gửi lỗi để điều chỉnh.
