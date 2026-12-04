# MindJar – Hũ Cảm Xúc

## 1. Giới thiệu dự án

**MindJar** là ứng dụng di động hỗ trợ người dùng theo dõi, ghi nhận và quản lý cảm xúc cá nhân. Ứng dụng cung cấp các chức năng ghi nhật ký cảm xúc, thống kê cảm xúc, tìm kiếm bác sĩ tâm lý, đặt lịch tư vấn và trò chuyện với bác sĩ.

### Công nghệ sử dụng

| Công nghệ | Mục đích |
|---|---|
| Kotlin | Ngôn ngữ lập trình |
| Android Studio | Môi trường phát triển |
| Jetpack Compose | Xây dựng giao diện |
| MVVM | Kiến trúc ứng dụng |
| Firebase Authentication | Xác thực người dùng |
| Firebase Firestore | Lưu trữ dữ liệu |
| Firebase Cloud Messaging | Gửi thông báo |

---

### Kết nối Firebase

- Trong Firebase Console, tạo dự án và thêm app Android với package `com.example.mindjar`. Tải `google-services.json` vào `app/`, bật **Authentication → Sign-in method → Email/Password**, rồi Sync và Run lại. Bản chưa cấu hình Firebase vẫn mở được ở chế độ khách.
- Đăng nhập, đăng ký và đặt lại mật khẩu dùng Firebase Auth. Từng tài khoản và chế độ khách có nhật ký riêng trên thiết bị.
- App đăng ký topic FCM khi người dùng đăng nhập, có VIP và bật loại thông báo tương ứng. Từ server tin cậy, gửi bằng Firebase Admin SDK hoặc FCM HTTP v1 theo mẫu `{"message":{"topic":"mindjar_vip_daily","data":{"kind":"daily_reminder"}}}`. Thông báo lịch hẹn dùng topic `mindjar_vip_bookings` và `kind` là `booking_alert`. Dùng payload chỉ có `data` để app kiểm tra VIP trước khi hiển thị.
- Gói VIP hiện dùng dữ liệu demo trên thiết bị. Nhắc hằng ngày tại máy vẫn hoạt động khoảng 20:00 khi đã bật. Firebase Cloud Messaging bổ sung thông báo đẩy do server gửi.
- Để kiểm thử email/mật khẩu cục bộ, chạy Firebase Auth Emulator cho dự án `demo-mindjar` trên cổng 9099. Chuyển tiếp cổng bằng `adb reverse tcp:9099 tcp:9099` và chạy `FirebaseAuthEmulatorTest` với đối số instrumentation `firebaseAuthEmulator=true`.

## 2. Kiến trúc dự án

Dự án sử dụng mô hình **Feature-first kết hợp MVVM**.

- **Feature-first:** Phân chia source code theo từng chức năng.
- **MVVM:** Tách biệt giao diện, xử lý logic và dữ liệu.
- **Repository Pattern:** Tập trung xử lý việc truy xuất dữ liệu.

Mục tiêu là giúp source code dễ quản lý, dễ bảo trì và thuận tiện mở rộng chức năng.

---

## 3. Cấu trúc thư mục

```text
MindJar/
│
├── app/
│   ├── src/
│   │   └── main/
│   │       │
│   │       ├── java/com/example/mindjar/
│   │       │   │
│   │       │   ├── MainActivity.kt
│   │       │   │
│   │       │   ├── core/
│   │       │   │   ├── common/
│   │       │   │   ├── constants/
│   │       │   │   └── utils/
│   │       │   │
│   │       │   ├── navigation/
│   │       │   │   ├── AppNavigation.kt
│   │       │   │   └── Screen.kt
│   │       │   │
│   │       │   ├── data/
│   │       │   │   ├── model/
│   │       │   │   ├── remote/
│   │       │   │   │   └── firebase/
│   │       │   │   └── repository/
│   │       │   │
│   │       │   ├── domain/
│   │       │   │   ├── model/
│   │       │   │   ├── repository/
│   │       │   │   └── usecase/
│   │       │   │
│   │       │   ├── ui/
│   │       │   │   ├── components/
│   │       │   │   └── theme/
│   │       │   │       ├── Color.kt
│   │       │   │       ├── Theme.kt
│   │       │   │       └── Type.kt
│   │       │   │
│   │       │   └── feature/
│   │       │       │
│   │       │       ├── auth/
│   │       │       │   ├── LoginScreen.kt
│   │       │       │   ├── RegisterScreen.kt
│   │       │       │   └── AuthViewModel.kt
│   │       │       │
│   │       │       ├── home/
│   │       │       │   ├── HomeScreen.kt
│   │       │       │   └── HomeViewModel.kt
│   │       │       │
│   │       │       ├── emotion/
│   │       │       │   ├── EmotionSelectionScreen.kt
│   │       │       │   ├── EmotionJournalScreen.kt
│   │       │       │   ├── EmotionSummaryScreen.kt
│   │       │       │   └── EmotionViewModel.kt
│   │       │       │
│   │       │       ├── doctor/
│   │       │       │   ├── DoctorListScreen.kt
│   │       │       │   ├── DoctorDetailScreen.kt
│   │       │       │   └── DoctorViewModel.kt
│   │       │       │
│   │       │       ├── booking/
│   │       │       │   ├── BookingScreen.kt
│   │       │       │   └── BookingViewModel.kt
│   │       │       │
│   │       │       ├── chat/
│   │       │       │   ├── ChatScreen.kt
│   │       │       │   └── ChatViewModel.kt
│   │       │       │
│   │       │       ├── profile/
│   │       │       │   ├── ProfileScreen.kt
│   │       │       │   └── ProfileViewModel.kt
│   │       │       │
│   │       │       └── vip/
│   │       │           ├── VipScreen.kt
│   │       │           └── VipViewModel.kt
│   │       │
│   │       ├── res/
│   │       │   ├── drawable/
│   │       │   ├── mipmap/
│   │       │   └── values/
│   │       │
│   │       └── AndroidManifest.xml
│   │
│   └── build.gradle.kts
│
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│
└── README.md
```

---

## 4. Chức năng các package

### 4.1. MainActivity
- Là điểm khởi chạy chính của ứng dụng.
- Khởi tạo giao diện Jetpack Compose.
- Gọi hệ thống điều hướng ứng dụng.

### 4.2. core
Chứa các thành phần dùng chung trong toàn bộ ứng dụng:
- `common`: Các thành phần hỗ trợ dùng chung.
- `constants`: Các hằng số của ứng dụng.
- `utils`: Các hàm tiện ích.

### 4.3. navigation
Quản lý việc chuyển đổi giữa các màn hình:
- `AppNavigation.kt`: Khai báo hệ thống điều hướng.
- `Screen.kt`: Định nghĩa các màn hình và route.

### 4.4. data
Quản lý nguồn dữ liệu:
- `model`: Các đối tượng dữ liệu.
- `remote/firebase`: Kết nối và thao tác với Firebase.
- `repository`: Triển khai việc lấy, lưu và cập nhật dữ liệu.

### 4.5. domain
Chứa các thành phần xử lý nghiệp vụ:
- `model`: Các mô hình nghiệp vụ.
- `repository`: Các interface quy định thao tác dữ liệu.
- `usecase`: Các trường hợp sử dụng của ứng dụng.

### 4.6. ui
Chứa các thành phần giao diện dùng chung:
- `components`: Button, TextField, Card và các thành phần tái sử dụng.
- `theme`: Màu sắc, kiểu chữ và giao diện tổng thể.

### 4.7. feature
Chứa các chức năng chính của MindJar:

| Package | Chức năng |
|---|---|
| `auth` | Đăng ký, đăng nhập |
| `home` | Màn hình trang chủ |
| `emotion` | Chọn cảm xúc, nhật ký và thống kê |
| `doctor` | Danh sách và thông tin bác sĩ |
| `booking` | Đặt lịch tư vấn |
| `chat` | Trò chuyện với bác sĩ |
| `profile` | Quản lý thông tin cá nhân |
| `vip` | Quản lý và nâng cấp gói VIP |

---

## 5. Quy tắc tổ chức code

1. Mỗi chức năng nên được đặt trong package riêng.
2. Tên file và tên class cần thể hiện rõ nhiệm vụ.
3. Các màn hình giao diện sử dụng hậu tố `Screen`.
4. Các lớp quản lý trạng thái và logic giao diện sử dụng hậu tố `ViewModel`.
5. Các lớp truy xuất dữ liệu sử dụng hậu tố `Repository`.
6. Không viết toàn bộ logic ứng dụng trong `MainActivity.kt`.
7. Các thành phần giao diện được sử dụng lại nên đặt trong `ui/components`.
8. Không để thông tin nhạy cảm hoặc khóa bí mật trực tiếp trong source code.

---

## 6. Quy trình phát triển

Dự án được triển khai theo các giai đoạn:

| Giai đoạn | Nội dung |
|---|---|
| 1 | Khởi tạo dự án và cấu trúc package |
| 2 | Xây dựng giao diện bằng Jetpack Compose |
| 3 | Xây dựng hệ thống điều hướng |
| 4 | Xây dựng Model và ViewModel |
| 5 | Kết nối Firebase Authentication |
| 6 | Tích hợp Firebase Firestore |
| 7 | Phát triển chức năng đặt lịch và chat |
| 8 | Tích hợp Firebase Cloud Messaging |
| 9 | Kiểm thử và hoàn thiện ứng dụng |

---

## 7. Lưu ý

- Cấu trúc trên là cấu trúc định hướng cho quá trình phát triển MindJar.
- Các file có thể được tạo dần theo tiến độ thực hiện chức năng.
- Không bắt buộc phải tạo tất cả package ngay từ đầu.
- Firebase cần được cấu hình trong dự án trước khi sử dụng các chức năng liên quan.
- Khi bổ sung chức năng mới, cần đặt code vào package tương ứng để đảm bảo tính nhất quán.

---

**MindJar – Hũ Cảm Xúc**

*Theo dõi cảm xúc, chăm sóc sức khỏe tinh thần mỗi ngày.*
