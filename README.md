# UTH Todo

Ứng dụng Android quản lý công việc Học tập và Cuộc sống, thực hiện theo các luồng UTH Todo trong bài thực hành trên lớp. Dự án dùng Kotlin, Jetpack Compose Material 3, Navigation Compose, Preferences DataStore và WorkManager.

## Màn hình và luồng demo

| Màn hình | Thao tác kiểm tra |
| --- | --- |
| Khởi động và giới thiệu | Đi qua ba bước giới thiệu hoặc chọn **Bỏ qua**. Ứng dụng ghi nhớ lựa chọn. |
| Đăng nhập | Chọn **Dùng thử không cần tài khoản** để demo ngay. Trong chế độ khách, mở **Cài đặt → Đăng nhập** hoặc **Hồ sơ → Đăng nhập** để quay lại màn hình này. Bản đã cấu hình Firebase hỗ trợ Google, email/mật khẩu và gửi email đặt lại mật khẩu. |
| Trang chủ | Xem việc đến hạn hôm nay, tỷ lệ hoàn thành và số việc còn lại theo nhóm. Chạm avatar để mở Hồ sơ. |
| Danh sách | Tìm theo tên, ghi chú và việc nhỏ bằng từ khóa có dấu hoặc không dấu. Lọc theo nhóm và trạng thái. Chạm ô kiểm để cập nhật tiến độ, chạm thẻ để mở Chi tiết. |
| Thêm và sửa | Nhập tên, ghi chú, nhóm, mức ưu tiên, ngày/giờ và tùy chọn nhắc. Tên là bắt buộc. Lời nhắc cần cả ngày và giờ. |
| Chi tiết | Xem hạn chót, ghi chú và tiến độ việc nhỏ. Thêm, sửa, xóa hoặc đánh dấu việc nhỏ. Hoàn thành, mở lại, sửa hoặc xác nhận xóa công việc. |
| Thông báo | Xem các công việc đã bật nhắc, kể cả việc quá hạn. Cấp quyền Android để nhận thông báo khoảng 15 phút trước hạn. |
| Cài đặt | Chọn Sáng, Tối hoặc Tự động, màu chủ đạo và cỡ chữ. Nạp dữ liệu mẫu và kết nối API thực hành. |
| Hồ sơ | Xem tài khoản, tỷ lệ hoàn thành, số việc hoàn thành từng ngày trong tuần và đăng xuất. |

Danh sách dùng `LazyColumn`. Từ Chi tiết có thể quay lại màn hình trước hoặc về thẳng Trang chủ. Cửa sổ rộng dùng thanh điều hướng bên. Giao diện có trạng thái tải, lỗi đọc dữ liệu với nút thử lại, danh sách trống và tìm kiếm rỗng.

## Mở và chạy

1. Giải nén source rồi mở thư mục chứa `settings.gradle.kts` trong Android Studio có hỗ trợ AGP 9.4.1.
2. Chọn **JDK 21** đầy đủ làm Gradle JDK. Cài **Android SDK Platform 37** và **Android SDK Platform-Tools** qua SDK Manager.
3. Sync Gradle, chọn cấu hình `app` và bấm **Run** với emulator hoặc thiết bị Android 7.0 (API 24) trở lên.
4. Vào chế độ khách, chọn **Nạp dữ liệu mẫu** ở Trang chủ hoặc Cài đặt. Tạo một việc, thử tìm bằng từ khóa không dấu, chỉnh sửa, thêm việc nhỏ và đánh dấu hoàn thành. Đóng rồi mở lại ứng dụng để kiểm tra dữ liệu.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

Trên macOS/Linux, dùng `./gradlew` hoặc `bash gradlew`. APK debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Lệnh `connectedDebugAndroidTest` cần thiết bị hoặc emulator đang chạy.

WorkManager lên lịch nhắc theo giờ thiết bị. Android có thể chạy thông báo muộn khi hoãn tác vụ nền. Để thử nhắc, cho phép thông báo và chọn hạn cách thời điểm hiện tại hơn 15 phút.

## API mock của lớp

Các slide Trang chủ, Danh sách và Chi tiết đặt API dưới `https://share.tryapps.store/mock/teach/tasks`. Mở **Cài đặt → Kết nối API** và nhập bearer token do giảng viên cung cấp. Token nằm trong bộ nhớ của phiên hiện tại.

| Thao tác | HTTP |
| --- | --- |
| Kết nối, mở Trang chủ hoặc Danh sách khi đã kết nối, hoặc bấm tải | `GET /mock/teach/tasks` |
| Mở chi tiết công việc đã nhập từ API | `GET /mock/teach/tasks/{id}` |
| Sửa hoặc đánh dấu công việc đã nhập từ API | `PATCH /mock/teach/tasks/{id}` |
| Xóa công việc đã nhập từ API | `DELETE /mock/teach/tasks/{id}` |

Mock trả mẫu cố định theo slide. DataStore lưu thay đổi cục bộ và giữ bản chỉnh sửa khi tải lại mẫu. Công việc tạo trên thiết bị được lưu vào DataStore. Sử dụng dữ liệu thử cho những công việc nhập từ mock vì ứng dụng gửi các thay đổi của chúng đến dịch vụ thực hành.

## Bật Firebase Authentication

1. Trong Firebase Console, đăng ký ứng dụng Android với package `com.example.uthtodo`.
2. Bật các phương thức Google và Email/Password trong **Authentication → Sign-in method**.
3. Chạy `.\gradlew.bat signingReport` và thêm SHA-1 của bản debug vào dự án Firebase để dùng Google. Dùng emulator có Google Play hoặc thiết bị có Google Play services khi thử Google.
4. Tải lại `google-services.json` sau khi bật các phương thức và đặt vào `app/`. Sync và build lại. Bản tải từ GitHub có thể chạy ở chế độ khách trước khi cấu hình.

Firebase xác thực người dùng. Công việc lưu theo từng tài khoản trên thiết bị và Firebase gửi đường dẫn khi đặt lại mật khẩu. Phần Firebase trong bản UTH Todo này triển khai Authentication. [Thiết lập Firebase](https://firebase.google.com/docs/android/setup) · [Đăng nhập Google](https://firebase.google.com/docs/auth/android/google-signin) · [Đăng nhập email](https://firebase.google.com/docs/auth/android/password-auth)

## Cấu trúc mã nguồn

- `MainActivity.kt` mở ứng dụng, áp dụng giao diện và xử lý khi bấm thông báo.
- `TodoViewModel.kt` điều phối trạng thái phiên, trạng thái công việc và thao tác lưu.
- `data/Task.kt`, `TaskJson.kt` và `TodoStore.kt` quản lý mô hình, tìm kiếm và dữ liệu bền vững.
- `data/MockTaskApi.kt`, `FirebaseSession.kt` và `Reminders.kt` xử lý API, đăng nhập và nhắc hạn.
- `ui/TodoApp.kt`, `Components.kt`, `EntryScreens.kt`, `TaskOverview.kt`, `TaskEditor.kt`, `TaskDetail.kt` và `AccountScreens.kt` chứa điều hướng và các màn hình Compose. `ui/theme/Theme.kt` định nghĩa giao diện sáng/tối và thay bảng màu mẫu `Color.kt`.
- `app/src/main/AndroidManifest.xml` và các drawable `ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_reminder.xml` khai báo quyền và biểu tượng.
- `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml` và `gradle/gradle-daemon-jvm.properties` cấu hình Gradle và các thư viện. `.gitignore` loại tệp cục bộ khỏi Git.
- `TaskTest.kt`, `TodoStoreTest.kt` và `GuestFlowTest.kt` thay kiểm thử mẫu `ExampleUnitTest.kt` và `ExampleInstrumentedTest.kt`.

## Đưa source lên GitHub và nộp bài

1. Tạo repository trống tên `UTH-Todo` trên GitHub, chọn **Public**.
2. Mở Terminal ở thư mục dự án. Thay `TEN_GITHUB` bằng tên tài khoản GitHub.

```powershell
git init -b main
git add .
git update-index --chmod=+x gradlew
git status --short
git commit -m "Hoan thien du an UTH Todo"
git remote add origin https://github.com/TEN_GITHUB/UTH-Todo.git
git push -u origin main
```

Nếu thư mục đã được quản lý bằng Git, dùng nhánh và remote hiện có khi thực hiện các lệnh tương ứng. `.gitignore` loại cấu hình máy, cấu hình Firebase, khóa ký, thư mục build và ZIP xuất riêng. [Hướng dẫn GitHub](https://docs.github.com/en/migrations/importing-source-code/using-the-command-line-to-import-source-code/adding-locally-hosted-code-to-github)

3. Kiểm tra địa chỉ `https://github.com/TEN_GITHUB/UTH-Todo` trong cửa sổ ẩn danh. Nộp ZIP mã nguồn và link repository công khai vào bài nộp dành cho nhóm không báo cáo online.
