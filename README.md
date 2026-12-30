# VNotes

Ứng dụng ghi chú đa tính năng cho Android, viết bằng Kotlin + Jetpack Compose, lưu dữ liệu
hoàn toàn trên thiết bị (offline-first, không có quyền INTERNET).

- Tên app: **VNotes**
- Package / applicationId: `com.an.notes`
- minSdk 26 (Android 8.0), targetSdk / compileSdk 34
- Kiến trúc: **đa module** (app + core + feature), MVVM + Repository + Room + Coroutines/Flow,
  DI thủ công (`AppContainer`)
- Đa ngôn ngữ: Tiếng Anh (mặc định), Tiếng Việt, hoặc theo hệ thống
- Giới hạn: mỗi file `.kt` dưới 500 dòng

## Cấu trúc module

```
VNotes/
├── app/                      # Module lắp ghép: Application, MainActivity, NavHost, Worker
├── core/
│   ├── common/               # Kotlin/JVM thuần, không phụ thuộc Android (có unit test nhanh)
│   │   └── model/ text/ settings/   # DTO JSON, Sanitizer, MarkdownEditing, ThemeMode, AppLanguage
│   ├── data/                 # Room, Repository, Keystore, WorkManager, SettingsStore, Transfer
│   │   └── db/ repository/ security/ reminder/ settings/ transfer/
│   └── ui/                   # Thành phần UI dùng chung + tài nguyên chuỗi dùng chung
│       └── locale/ theme/ markdown/ text/   # ProvideAppLocale, NotesTheme, Markdown, UiText
└── feature/
    ├── notes/                # Màn hình danh sách ghi chú (NotesScreen, NoteCard, NoteSheet, SortMenu)
    ├── editor/               # Màn hình soạn thảo (EditorScreen + toolbar + dialog + checklist)
    └── settings/             # Cài đặt (theme, ngôn ngữ, xuất/nhập) + màn hình About
```

Chiều phụ thuộc một chiều, không có vòng lặp:

```
app -> feature/* -> core/ui, core/data -> core/common
```

- `core:common` là module Kotlin/JVM thuần nên logic nghiệp vụ (làm sạch dữ liệu, định dạng
  Markdown, schema JSON) không thể vô tình gọi API Android, và test chạy rất nhanh.
- `core:data` không phụ thuộc `core:ui`, nên không kéo Compose vào lớp dữ liệu.
- `ReminderWorker` nằm ở `:app` (vì cần resource chuỗi của app); `ReminderScheduler` nhận
  `Class<out Worker>` qua constructor để giữ chiều phụ thuộc một chiều.
- Chuỗi dùng chung (`app_name`, `action_*`, `note_*`) nằm ở `core/ui`, các feature đọc qua
  `import com.an.notes.core.ui.R as CoreR`. Chuỗi riêng của từng màn hình nằm trong module đó.
- Nhãn launcher `app_name` được khai báo tường minh ở `:app` để app sở hữu tên hiển thị.

## Tính năng

Ghi chú
- Ghi chú văn bản và ghi chú dạng danh sách công việc (checklist), chuyển đổi qua lại giữa hai dạng.
- Ghim lên đầu, đánh dấu yêu thích, lưu trữ, thùng rác có khôi phục và xoá vĩnh viễn.
- 8 nhãn màu cho ghi chú.
- Thẻ (tag) nhiều cấp, lọc theo thẻ, lọc yêu thích, chỉnh bộ lọc theo trạng thái.
- Tìm kiếm theo tiêu đề và nội dung (bỏ qua ciphertext của ghi chú đang khoá).
- Sắp xếp: sửa gần đây, sửa lâu nhất, tạo gần đây, tiêu đề A-Z.

Soạn thảo
- Thanh công cụ định dạng ngay trên ô soạn thảo (`FormatToolbar`), chèn/bỏ định dạng tại
  vị trí con trỏ hoặc vùng đang chọn: H1/H2/H3, đậm, nghiêng, gạch ngang, code,
  trích dẫn, danh sách, danh sách số, mục cần làm, đường kẻ. Bấm lại lần nữa để bỏ định dạng.
- Xem trước Markdown: `#` tiêu đề, `**đậm**`, `*nghiêng*`, `~~gạch~~`, `` `code` ``,
  khối code ` ``` `, danh sách `- `, danh sách số `1. `, checkbox `- [ ]` / `- [x]`,
  trích dẫn `> `, đường kẻ `---`.
- Không hỗ trợ link (cố ý): không auto-link, không clickable span nên không thể bị lợi dụng
  để mở URL/Intent ngoài ý muốn.

Bảo mật
- Khoá từng ghi chú: mã hoá AES-256-GCM bằng khoá sinh trong Android Keystore
  (`CryptoManager`), mở khoá bằng sinh trắc học hoặc khoá màn hình (`BiometricGate`).
- Ghi chú đã khoá không hiển thị nội dung trong danh sách, không bị tìm kiếm, không xuất ra tệp backup.
- Không xin quyền INTERNET, `allowBackup=false`, `usesCleartextTraffic=false`.
- Chỉ có một Activity exported duy nhất (MAIN/LAUNCHER), không có deep link,
  không có WebView, không thực thi shell hay mở URL từ dữ liệu người dùng.

Nhắc hẹn
- Đặt nhắc hẹn cho từng ghi chú (WorkManager, `ReminderScheduler`), thông báo qua
  notification channel riêng với nội dung đã cắt ngắn và làm sạch.
- Bấm vào thông báo sẽ mở thẳng ghi chú tương ứng: `ReminderWorker` gửi
  `EXTRA_NOTE_ID` trong `PendingIntent`, `MainActivity` chỉ đọc giá trị này như một
  note id (> 0), xoá extra khỏi Intent sau khi đọc và để `EditorViewModel` xử lý
  trường hợp ghi chú đã bị xoá.

Dữ liệu
- Xuất ra tệp JSON qua Storage Access Framework (`CreateDocument`), không cần quyền bộ nhớ.
- Nhập lại từ JSON (`OpenDocument`) có kiểm tra: giới hạn 5 MB, tối đa 5000 ghi chú,
  xác thực `app`/`version`, bỏ field lạ, làm sạch từng trường.

Cài đặt
- Giao diện: Theo hệ thống / Sáng / Tối.
- Ngôn ngữ: Theo hệ thống / Tiếng Anh / Tiếng Việt (đổi ngay lập tức, không cần khởi
  động lại Activity).
- Material You (dynamic color) trên Android 12+.
- Xuất / nhập dữ liệu JSON.
- **About**: màn hình giới thiệu app (tên, phiên bản, mô tả tính năng, tuyên bố quyền
  riêng tư, thông tin build).

## Đa ngôn ngữ

- Mặc định là tiếng Anh: `*/src/main/res/values/strings.xml`.
- Tiếng Việt: `*/src/main/res/values-vi/strings.xml`.
- `app/build.gradle.kts` giới hạn `resourceConfigurations = ["en", "vi"]` để bỏ các ngôn ngữ
  không dùng của thư viện.
- Đổi ngôn ngữ runtime: `ProvideAppLocale` (`core/ui/locale/AppLocale.kt`) tạo một `Context`
  đã override locale rồi cung cấp lại qua `LocalContext` + `LocalConfiguration`. Vì
  `stringResource()` đọc từ hai composition local này, toàn bộ cây Compose đổi ngôn ngữ ngay,
  không cần `AppCompatDelegate` và không làm Activity bị recreate.
- Vì `LocalContext` có thể là `ContextImpl` (không phải Activity), Activity gốc được giữ ở
  `LocalHostActivity` để code cần Activity (BiometricPrompt) vẫn hoạt động sau khi đổi ngôn ngữ.
- Thành phần ngoài Compose (notification channel, Worker) dùng
  `AppLocale.string(context, language, R.string.x)`.
- ViewModel **không giữ chuỗi đã dịch**: thông báo/lỗi được biểu diễn bằng `UiText`
  (`UiText.Res(id)` hoặc `UiText.Raw(text)` cho chuỗi do hệ thống trả về) và chỉ dịch ở lớp UI.
  `Transfer.kt` trả về `enum ImportError`, không trả chuỗi.
- Mọi resource đều có đủ cặp `values/` và `values-vi/` (kiểm tra bằng script, xem bên dưới).

## Build

Yêu cầu: JDK 17, Android SDK 34 (Android Studio Koala hoặc mới hơn).

```bash
# Mở bằng Android Studio: File > Open > thư mục project, đợi Gradle sync, rồi Run 'app'.
```

Hoặc dùng dòng lệnh (cần Android SDK đã cài và biến môi trường `ANDROID_HOME`):

```bash
gradle wrapper            # nếu chưa có gradle/wrapper/gradle-wrapper.jar
./gradlew assembleDebug   # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew :core:common:test :core:data:testDebugUnitTest :app:testDebugUnitTest
./gradlew test            # chạy toàn bộ unit test của mọi module
./gradlew assembleRelease # cần cấu hình signingConfigs nếu muốn ký bản release
```

Ghi chú: repo chỉ chứa `gradle-wrapper.properties` (không chứa `gradle-wrapper.jar` dạng binary).
Android Studio sẽ tự tạo wrapper khi sync, hoặc chạy `gradle wrapper` nếu máy đã có Gradle.

CI: `.github/workflows/android.yml` chạy unit test của cả ba module có test
(`:core:common:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`) rồi
`assembleDebug` trên JDK 17, upload báo cáo test và APK debug làm artifact.

## Kiểm thử

Unit test JVM (không cần thiết bị/emulator):

- `core/common` — `SanitizerTest`: loại ký tự điều khiển, zero-width, cắt độ dài, dedupe thẻ.
- `core/common` — `MarkdownEditingTest`: bọc/bỏ định dạng inline, tiêu đề thay cấp thay vì xếp chồng,
  danh sách số đánh lại 1..n, checkbox chuyển từ bullet, đường kẻ, và các biên an toàn
  (vùng chọn đảo ngược, vượt độ dài, số âm, văn bản rỗng, cắt theo `MAX_BODY`).
- `core/data` — `TransferTest`: chặn file không phải JSON, JSON hỏng, payload quá 5 MB, file của
  app khác, version tương lai, danh sách rỗng; làm sạch field khi nhập; không xuất ghi chú đang khoá;
  lỗi trả về dưới dạng `ImportError`.

## Ghi chú thiết kế bảo mật

| Rủi ro | Cách xử lý |
| --- | --- |
| SQL injection | Room, câu SQL tĩnh + tham số bind, không nối chuỗi |
| XSS / HTML injection | Không WebView, Markdown render thành AnnotatedString |
| Rò rỉ dữ liệu qua backup | `allowBackup=false`, export chủ động qua SAF, bỏ ghi chú đang khoá |
| Payload khổng lồ khi import | Giới hạn 5 MB khi đọc stream + giới hạn số ghi chú, cắt theo field |
| Lưu khoá bí mật sai chỗ | Khoá AES trong Android Keystore (không exportable), không hardcode |
| Bypass xác thực mở khoá | Fail-closed: thiết bị không có khoá màn hình thì từ chối mở |
| Mất Activity sau khi override Context | `LocalHostActivity` giữ Activity gốc, không cast `LocalContext` |
| Intent injection | Chỉ 1 Activity exported, không có intent-filter ngoài MAIN/LAUNCHER; Intent nội bộ chỉ dùng extra note id đã kiểm tra (> 0) |
| Log rò rỉ nội dung | Không log nội dung ghi chú; release build strip `Log.v/d/i` |
