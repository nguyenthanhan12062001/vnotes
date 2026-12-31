# VNotes

Ứng dụng ghi chú đa tính năng dành cho Android, xây dựng bằng **Kotlin + Jetpack Compose (Material 3)** theo triết lý **offline-first 100%** (không xin quyền `INTERNET`, không theo dõi, mọi dữ liệu nằm trọn trên thiết bị).

- **Tên ứng dụng:** VNotes
- **Tác giả:** Nguyen Thanh An
- **Package / applicationId:** `com.an.notes`
- **Phiên bản:** `1.0.0` (`versionCode = 1`)
- **Nền tảng:** `minSdk = 26` (Android 8.0) • `compileSdk / targetSdk = 34`
- **Công nghệ cốt lõi:** Kotlin `2.0.20`, AGP `8.5.2`, Jetpack Compose BOM `2024.09.00`, Navigation Compose, Room DB (schema `v5` kèm migration 1→5), WorkManager, Kotlinx Serialization, Coroutines/StateFlow, DI thủ công (`AppContainer`)
- **Đa ngôn ngữ:** Tiếng Anh (mặc định) và Tiếng Việt (hỗ trợ đổi ngôn ngữ tức thì trong runtime không khởi động lại Activity)

---

## Cấu trúc dự án

Kiến trúc đa module tách lớp rõ ràng, phụ thuộc một chiều và không vòng lặp:

```
VNotes/
├── app/                      # Module lắp ghép: NotesApp, MainActivity, NavHost, AppContainer,
│                             # ReminderWorker, QuickSettings Tile, App Shortcuts & 3 Home Widgets
├── core/
│   ├── common/               # Kotlin/JVM thuần (zero android.*): model JSON, RichDocument & RichEditorEngine,
│   │                         # Sanitizer, SearchKey tiếng Việt không dấu, WebLinksHelper, PasswordCrypto
│   ├── data/                 # Room v5 (DAO, Migrations 1->5), NotesRepository, AttachmentStorage,
│   │                         # CryptoManager (Android Keystore), BiometricGate, ReminderScheduler,
│   │                         # SettingsStore, Transfer (Import/Export JSON & bản sao lưu mã hoá)
│   └── ui/                   # NotesTheme (6 Accent presets + Dynamic Color), 11 phông chữ tiếng Việt (.ttf),
│                             # PaperSurface & NotebookDecorations (Canvas), SharedNoteTransition,
│                             # RichTextRenderer, WebLinkOpener, ProvideAppLocale, SecureScreenEffect
└── feature/
    ├── notes/                # Danh sách ghi chú, NoteCard (xem trước ảnh/vẽ, pin 3D, washi tape),
│   │                         # FloatingNotesDock + Speed Dial, Tủ sổ tay 3D, CalendarNotesView, SortMenu
    ├── editor/               # Trình soạn thảo kiểu Word, Ribbon định dạng, Checklist, Vẽ tay vector/PNG,
    │                         # Ghi âm .m4a, Bảng biểu, Tìm & Thay thế, Liên kết [[ghi chú]], Lịch sử sửa
    └── settings/             # Cài đặt giao diện + ThemeLivePreviewCard, chọn màu nhấn, chọn thanh đáy,
                              # sao lưu JSON (mã hoá tuỳ chọn) và màn hình About
```

Chiều phụ thuộc giữa các module:

```
app -> feature/* -> core/ui, core/data -> core/common
```

---

## Tính năng nổi bật

### 1. Hai phong cách giao diện & Cá nhân hoá sâu
- **Hiện đại (kiểu Google Keep)** vs **Sổ tay giấy ngoài đời thật**:
  - Chế độ Sổ tay dùng bề mặt giấy vẽ trực tiếp bằng Compose `Canvas` với 4 loại giấy (**Kẻ ngang**, **Ô ly**, **Chấm bi**, **Giấy trơn**), đường kẻ căn khớp 1:1 với baseline chữ trong trình soạn thảo, lề đỏ, lỗ đục gáy lò xo và âm thanh lật trang nhẹ tổng hợp offline bằng `AudioTrack`.
  - **Tủ sổ tay 3D:** Mỗi sổ tay có thẻ bìa riêng với mép trang nổi khối, gờ kệ 3D bên dưới và hộp thoại tuỳ chỉnh chất liệu (**Da**, **Vải bố**, **Giấy kraft**, **Đá vân**), màu bìa và nhãn gáy sách.
  - Trang trí từng ghi chú với ruy băng đánh dấu trang, băng dính **washi tape**, sticker và **ghim 3D** khi ghim trong chế độ Sổ tay.
- **Chủ đề & Màu sắc:**
  - Chế độ **Theo hệ thống / Sáng / Tối**.
  - Hỗ trợ **Màu theo hệ thống (Material You)** trên Android 12+.
  - **6 bảng màu nhấn chủ đạo** chọn sẵn (`Xanh VNotes`, `Đại dương`, `Rừng xanh`, `Anh đào`, `Hổ phách`, `Oải hương`).
  - **Xem trước trực tiếp (Live Preview)** ngay trong Cài đặt phản ánh tức thì màu sắc, phông chữ, kiểu giấy và thanh công cụ đáy.
- **Thanh công cụ đáy linh hoạt:** Cho phép chọn giữa **Mặc định** (thanh phẳng + nút `+` đơn) hoặc **Thanh nổi viên thuốc + nút `+` Speed Dial** bung nhanh 4 thao tác: *Ghi chú chữ*, *Danh sách việc*, *Vẽ tay* và *Ghi âm*.
- **Chuyển cảnh Container Transform:** Hiệu ứng mở/đóng mượt mà từ thẻ ghi chú vào thẳng trình soạn thảo thông qua `SharedTransitionLayout`.

### 2. Quản lý ghi chú thông minh & Giao diện thích ứng
- Hiển thị dạng **Lưới so le 2 cột** hoặc **Danh sách 1 cột**, tách rõ khu vực *Đã ghim* và *Khác*, hỗ trợ bố cục chia đôi màn hình (**Split-pane**) trên máy tính bảng.
- **Thẻ ghi chú Magazine / Polaroid:** Tự động giải mã ảnh thu nhỏ ngoài luồng chính để hiển thị ảnh hoặc bản vẽ đính kèm ở đầu thẻ (với ghi chú không khoá).
- **Tìm kiếm & Lọc đa chiều:** Tìm kiếm tiếng Việt **không cần gõ dấu** kèm highlight từ khoá; lọc theo *Yêu thích*, *Nhắc hẹn*, *Đã khoá*, *12 màu thẻ*, *Sổ tay*, *Thẻ (#tag)*, *Lưu trữ* và *Thùng rác*.
- **Chế độ xem Lịch (`CalendarNotesView`):** Theo dõi ghi chú và nhắc hẹn theo từng ngày trong tháng.
- **Chọn nhiều & Thao tác hàng loạt:** Nhấn giữ để ghim, đổi màu, chuyển sổ tay, lưu trữ hoặc xoá hàng loạt.
- **Sắp xếp:** Sửa gần đây, sửa lâu nhất, tạo gần đây, tiêu đề A–Z.

### 3. Trình soạn thảo kiểu Word & Đa phương tiện
- **Định dạng văn bản phong phú (`RichDocument`):** In đậm, nghiêng, gạch chân, gạch ngang, `x²` / `x₂`, mã nội tuyến, **12 màu chữ**, **8 màu tô sáng (Highlight)**, tô nền đoạn văn, tiêu đề `H1`/`H2`/`H3`, trích dẫn, hộp ghi chú (*Callout*), khối code, căn lề, thụt lề, giãn dòng, đường phân cách, **Format Painter**, Undo/Redo, **Tìm & Thay thế**, và chế độ tập trung (**Zen mode**).
- **11 phông chữ tiếng Việt tích hợp offline:** Be Vietnam Pro, Plus Jakarta Sans, Inter, Lora, Playfair Display, JetBrains Mono cùng **5 phông chữ viết tay** (*Patrick Hand, Mali, Dancing Script, Pangolin, Sriracha*), tuỳ chọn riêng cho từng ghi chú hoặc mặc định toàn app.
- **Danh sách việc làm (Checklist):** Chuyển đổi qua lại với ghi chú văn bản, kéo/tick hoàn thành trực quan kèm thanh tiến độ.
- **Đa phương tiện 100% cục bộ:**
  - Chèn ảnh qua **Android Photo Picker** (không cần quyền đọc bộ nhớ rộng).
  - Bảng vẽ tay nhiều nét/màu/cục tẩy, lưu ảnh PNG kèm dữ liệu nét vẽ `.strokes.json` để chỉnh sửa lại bất kỳ lúc nào.
  - Ghi âm giọng nói `.m4a` (yêu cầu quyền `RECORD_AUDIO` tại thời điểm bấm ghi âm) và phát lại trực tiếp trong ghi chú.
  - Chèn và chỉnh sửa bảng biểu (**Tables**).
- **Liên kết thông minh & Năng suất:**
  - Tự động nhận diện **liên kết web** trong nội dung ghi chú/checklist và mở bằng trình duyệt hệ thống qua `WebLinkOpener`.
  - Hỗ trợ **liên kết nội bộ kiểu Wiki (`[[tên ghi chú]]`)** và bảng dàn ý / backlinks (`OutlineLinksSheet`).
  - **Lịch sử chỉnh sửa (Revisions)**, **Mẫu ghi chú (Templates)**, và xuất nội dung sang văn bản thuần, Markdown hoặc HTML.

### 4. Nhắc hẹn, Widget & Truy cập nhanh
- **Nhắc hẹn thông báo:** Đặt lịch một lần hoặc lặp lại (*Hàng ngày / Hàng tuần / Hàng tháng*) qua `WorkManager`; nhấn vào thông báo để mở thẳng ghi chú tương ứng.
- **3 Widget màn hình chính:**
  - `VNotesWidgetProvider`: Hiển thị danh sách ghi chú và các nút tạo nhanh (Ghi chú, Checklist, Vẽ, Tìm kiếm).
  - `StickyNoteWidgetProvider`: Ghim một ghi chú bất kỳ ra màn hình chính như giấy nhớ dán (kèm `StickyWidgetConfigActivity`).
  - `ChecklistWidgetProvider`: Xem và tick hoàn thành từng mục checklist ngay trên màn hình chính.
- **Quick Settings Tile & App Shortcuts:** Ô cài đặt nhanh trên thanh trạng thái (`QuickNoteTileService`) và lối tắt giữ biểu tượng app (`AppShortcutsHelper`).
- **Nhận chia sẻ (`ACTION_SEND`):** Tạo nhanh ghi chú mới khi chia sẻ văn bản hoặc liên kết từ ứng dụng khác sang VNotes.

---

## Bảo mật & Quyền riêng tư

VNotes chỉ khai báo 3 quyền tối thiểu trên `AndroidManifest.xml` (`POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECORD_AUDIO`) và **tuyệt đối không xin quyền `INTERNET`**.

| Rủi ro | Biện pháp xử lý trong VNotes |
| --- | --- |
| Truy cập trái phép toàn app | Tuỳ chọn **Khoá ứng dụng** (`AppLockOverlay`) yêu cầu sinh trắc học hoặc khoá màn hình khi mở app |
| Lộ nội dung ghi chú nhạy cảm | Khoá từng ghi chú bằng **AES-256-GCM** với khoá lưu trong Android Keystore (`CryptoManager`); fail-closed khi máy không có khoá màn hình; ẩn nội dung khỏi danh sách/tìm kiếm/widget/sao lưu |
| Chụp lén màn hình ghi chú khoá | `SecureScreenEffect` bật `FLAG_SECURE` để chặn ảnh chụp màn hình và ảnh thu nhỏ ở màn hình gần đây khi đang mở ghi chú khoá |
| Rò rỉ qua sao lưu hệ thống | `allowBackup="false"`, `fullBackupContent="false"`, `usesCleartextTraffic="false"` |
| Sao lưu JSON ra bộ nhớ chung | Dùng Storage Access Framework (`CreateDocument` / `OpenDocument`), bỏ qua ghi chú đang khoá, tuỳ chọn mã hoá tệp xuất bằng **PBKDF2-HMAC-SHA256 + AES-256-GCM** |
| Tấn công payload lớn khi Import | Đọc stream giới hạn tối đa **5 MB**, tối đa **5000 ghi chú**, xác thực header `app`/`version` và làm sạch từng trường qua `Sanitizer` |
| SQL Injection / XSS | Room ORM dùng truy vấn tham số hoá; không dùng `WebView`; mở URL ngoài qua `WebLinkOpener` chỉ cho phép scheme `http`/`https` hợp lệ |

---

## Build & Kiểm thử

Yêu cầu môi trường: **JDK 17**, **Android SDK 34**, Gradle **8.7** (hoặc mở trực tiếp bằng Android Studio Koala trở lên).

```bash
# Build bản Debug APK
./gradlew assembleDebug

# Build bản Release APK & AAB (unsigned, cần signing để cài đặt)
./gradlew :app:assembleRelease :app:bundleRelease

# Chạy toàn bộ unit test & Robolectric test trên cả 7 module (giống cấu hình CI)
./gradlew :core:common:test :core:data:testDebugUnitTest :core:ui:testDebugUnitTest :feature:notes:testDebugUnitTest :feature:editor:testDebugUnitTest :feature:settings:testDebugUnitTest :app:testDebugUnitTest
```

### Bộ kiểm thử hiện có (JVM & Robolectric)
- **`:core:common`**: `SanitizerTest`, `MarkdownEditingTest`, `SearchKeyTest`, `WebLinksHelperTest`, `RichDocumentTest`, `PasswordCryptoTest`, `OfflineSuiteTest`, `OfflineSuiteV5Test`.
- **`:core:data`**: `NotesDaoRobolectricTest`, `NotesMigrationRobolectricTest`, `SettingsStoreRobolectricTest`, `TransferTest`, `EncryptedTransferTest`, `OfflineSuiteDataTest`, `OfflineSuiteV5DataTest`.
- **`:core:ui`**: `AppLocaleRobolectricTest`, `MarkdownTest`, `RichTextLinkTest`.
- **`:feature:editor`**: `EditorViewModelRobolectricTest`.
- **`:feature:settings`**: `SettingsViewModelRobolectricTest`.

### CI/CD (`.github/workflows/android.yml`)
- Tự động chạy toàn bộ unit test & Robolectric test trên JDK 17 khi push/PR lên nhánh `main`/`master` hoặc tag `v*`.
- Tự động ký APK & AAB (nếu cấu hình secrets keystore), tạo checksum SHA-256 và phát hành GitHub Release.
