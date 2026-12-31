# VNotes

Ứng dụng ghi chú đa tính năng dành cho Android, xây dựng bằng **Kotlin + Jetpack Compose (Material 3)** theo triết lý **100% offline** (không xin quyền `INTERNET`, không quảng cáo, không theo dõi, mọi dữ liệu nằm trọn trên thiết bị).

- **Tên ứng dụng:** VNotes
- **Tác giả:** Nguyen Thanh An
- **Package / applicationId:** `com.an.notes`
- **Phiên bản:** `1.0.0` (`versionCode = 1`)
- **Nền tảng:** `minSdk = 26` (Android 8.0) • `compileSdk / targetSdk = 34`
- **Công nghệ cốt lõi:** Kotlin `2.0.20`, AGP `8.5.2`, Jetpack Compose BOM `2024.09.00`, Navigation Compose, Room DB (schema `v5` kèm migration 1→5), WorkManager, Kotlinx Serialization, Coroutines/StateFlow, DI thủ công (`AppContainer`)
- **Đa ngôn ngữ:** Tiếng Anh (mặc định) và Tiếng Việt (đồng bộ tức thì trên toàn giao diện, menu xổ xuống, hộp thoại, thông báo, widget và lối tắt)
- **Giấy phép:** Phi thương mại (Non-Commercial License) — xem chi tiết ở cuối tài liệu

---

## Cấu trúc dự án

Kiến trúc đa module tách lớp rõ ràng, phụ thuộc một chiều và giữ mã nguồn mô-đun gọn nhẹ:

```text
VNotes/
├── app/                      # Module lắp ghép: NotesApp, MainActivity, NavHost, AppContainer,
│                             # ReminderWorker, MaintenanceWorker, QuickSettings Tile,
│                             # App Shortcuts & 4 Home Widgets (kèm Streak Widget)
├── core/
│   ├── common/               # Kotlin/JVM thuần (zero android.*): model JSON, RichDocument &
│   │                         # RichEditorEngine, Sanitizer, SearchKey tiếng Việt không dấu,
│   │                         # WebLinksHelper, NoteLinksHelper, NoteExportFormatter, PasswordCrypto
│   ├── data/                 # Room v5 (DAO, Migrations 1->5), NotesRepository, AttachmentStorage,
│   │                         # CryptoManager (Android Keystore), BiometricGate, ReminderScheduler,
│   │                         # SettingsStore, Transfer (JSON / .vnotes ZIP / SAF auto-backup)
│   └── ui/                   # NotesTheme (5 theme mode, 6 Accent presets + Dynamic Color),
│                             # 11 phông chữ tiếng Việt (.ttf), PaperSurface & NotebookDecorations,
│                             # SharedNoteTransition, RichTextRenderer, WebLinkOpener,
│                             # ProvideAppLocale (đồng bộ cả Popup/DropdownMenu), SecureScreenEffect
└── feature/
    ├── notes/                # Màn hình chính tinh gọn (logo VNotes + Tìm kiếm + menu ⋮),
    │                         # NotesDrawerSheet, BentoDashboardCard, CommandPaletteDialog,
    │                         # KnowledgeGraphDialog, NoteCard, Tủ sổ tay 3D, CalendarNotesView,
    │                         # KanbanNotesView, TimelineNotesView, SwipeableNoteRow,
    │                         # PinnedReorderSheet, FloatingNotesDock + Speed Dial
    ├── editor/               # Trình soạn thảo kiểu Word, FormatRibbonSheet, SlashCommandMenu (/),
    │                         # ChecklistEditor, DrawingDialog (vector + PNG), VoiceRecorderComponents,
    │                         # ImageCarouselDialog, TableBlockEditor, FindReplaceBar,
    │                         # OutlineLinksSheet, RevisionHistorySheet, BookReaderDialog,
    │                         # ZenFocusTimer, DecorateSheet, NoteExporter
    └── settings/             # Cài đặt theo kiến trúc Hub 3 nhóm + các trang con chuyên biệt:
                              # Giao diện & màu sắc, Phong cách & bố cục, Bảo mật,
                              # Sao lưu & khôi phục, Dung lượng & thống kê, AboutScreen
```

Chiều phụ thuộc giữa các module:

```text
app -> feature/* -> core/ui, core/data -> core/common
```

---

## Tính năng đầy đủ

### 1. Giao diện, Chủ đề & Cá nhân hoá sâu
- **Thanh tiêu đề tinh gọn:** Giữ nổi bật thương hiệu **VNotes** (logo + hiệu ứng lộ chữ động), nút mở ngăn kéo điều hướng, nút **Tìm kiếm** và menu **⋮** gọn gàng chứa chuyển nhanh 4 chế độ xem, Lịch, Bảng lệnh nhanh, Biểu đồ tri thức, Sắp xếp và Cài đặt.
- **5 chế độ màu:** *Theo hệ thống*, *Sáng*, *Tối*, *Đen tuyền AMOLED* và *Giấy cổ Sepia*.
- **Màu sắc linh hoạt:** Hỗ trợ **Material You (Android 12+)** và **6 bảng màu nhấn** (*Xanh VNotes*, *Đại dương*, *Rừng xanh*, *Anh đào*, *Hổ phách*, *Oải hương*).
- **2 phong cách ứng dụng:**
  - **Hiện đại (Modern):** Thẻ phẳng sạch sẽ, hỗ trợ tuỳ chỉnh **Mật độ thẻ** (*Gọn / Cân đối / Thoáng*) và **Độ bo góc thẻ** (*Nhẹ / Bo tròn / Mềm mại*).
  - **Sổ tay giấy (Notebook):** Vẽ bề mặt giấy trực tiếp bằng Compose `Canvas` với **7 loại giấy** (*Kẻ ngang*, *Ô ly*, *Chấm bi*, *Giấy trơn*, *Kraft*, *Cổ điển*, *Bản vẽ*), lề đỏ, lỗ đục gáy, ghim 3D, washi tape, sticker, ruy băng đánh dấu trang và âm thanh lật trang tổng hợp offline bằng `AudioTrack`.
- **Tủ sổ tay 3D:** Mỗi sổ tay có thẻ bìa nổi khối riêng với tuỳ chỉnh chất liệu (*Da*, *Vải bố*, *Giấy kraft*, *Đá vân*), màu bìa và nhãn gáy sách.
- **Thanh công cụ đáy linh hoạt:** Chọn giữa **Thanh chuẩn** (thanh phẳng + nút `+` đơn) hoặc **Thanh nổi viên thuốc + Speed Dial** (bung nhanh *Ghi chú chữ*, *Danh sách việc*, *Vẽ tay*, *Ghi âm*).
- **Xem trước trực tiếp (`ThemeLivePreviewCard`):** Phản ánh ngay thay đổi màu, chế độ sáng/tối, kiểu giấy, phông chữ và thanh công cụ đáy ngay trong Cài đặt.
- **Chuyển cảnh Container Transform:** Mở/đóng ghi chú mượt mà qua `SharedTransitionLayout`.

### 2. Quản lý ghi chú, Điều hướng & Góc nhìn đa dạng
- **4 chế độ xem ghi chú:**
  - **Lưới so le 2 cột (Grid)** & **Danh sách 1 cột (List)**.
  - **Bảng Kanban (`KanbanNotesView`):** Nhóm theo sổ tay hoặc theo tiến độ công việc (*Cần làm / Đang làm / Hoàn thành*) kèm nút chuyển cột nhanh.
  - **Dòng thời gian (`TimelineNotesView`):** Duyệt ghi chú theo mốc thời gian từng tháng.
- **Chế độ xem Lịch (`CalendarNotesView`):** Xem ghi chú và nhắc hẹn theo từng ngày trong tháng.
- **Bảng tổng quan Bento (`BentoDashboardCard`):** Hiển thị nhanh ghi chú đang viết dở, chuỗi ngày viết (*streak*), tiến độ checklist và lối tắt nhắc hẹn (có thể bật/tắt trong Cài đặt).
- **Ngăn kéo điều hướng (`NotesDrawerSheet`):** Truy cập nhanh thư viện, nhãn (`#tag`), lối tắt, Thùng rác và Cài đặt.
- **Bảng lệnh nhanh (`CommandPaletteDialog`):** Tìm nhanh ghi chú, sổ tay, nhãn, mẫu ghi chú và thực thi thao tác hệ thống ngay tại chỗ.
- **Biểu đồ tri thức (`KnowledgeGraphDialog`):** Trực quan hoá mạng lưới liên kết `[[tên ghi chú]]` giữa các ghi chú hoàn toàn offline.
- **Tương tác nhanh:**
  - Vuốt thẻ ghi chú (**SwipeableNoteRow**) để ghim, lưu trữ hoặc chuyển vào thùng rác kèm thanh **Hoàn tác (Undo)**.
  - Sắp xếp thứ tự ghi chú đã ghim (**PinnedReorderSheet**).
  - Chọn nhiều ghi chú để ghim, đổi màu, chuyển sổ tay, lưu trữ hoặc xoá hàng loạt.
- **Tìm kiếm & lọc đa chiều:** Tìm kiếm tiếng Việt **không dấu** kèm highlight từ khoá; lọc theo *Yêu thích*, *Nhắc hẹn*, *Đã khoá*, *12 màu*, *Sổ tay*, *Thẻ*, *Lưu trữ* và *Thùng rác*; sắp xếp theo 4 tiêu chí.
- **Hỗ trợ máy tính bảng:** Tự động chuyển sang bố cục chia đôi màn hình (**Split-pane**).

### 3. Trình soạn thảo kiểu Word, Đa phương tiện & Tập trung
- **Định dạng văn bản phong phú (`RichDocument`):** In đậm, nghiêng, gạch chân, gạch ngang, `x²` / `x₂`, mã nội tuyến, **12 màu chữ**, **8 màu tô sáng**, tô nền đoạn văn, tiêu đề `H1`/`H2`/`H3`, trích dẫn, hộp ghi chú (*Callout*), khối code, căn lề, thụt lề, giãn dòng, đường phân cách, **Format Painter**, Undo/Redo và **Tìm & Thay thế**.
- **Menu lệnh gạch chéo (`/` — `SlashCommandMenu`):** Gõ `/` để chèn nhanh tiêu đề, trích dẫn, callout, danh sách, checklist, bảng, bản vẽ, ghi âm hoặc liên kết wiki.
- **11 phông chữ tiếng Việt tích hợp offline:** Be Vietnam Pro, Plus Jakarta Sans, Inter, Lora, Playfair Display, JetBrains Mono cùng **5 phông chữ viết tay** (*Patrick Hand, Mali, Dancing Script, Pangolin, Sriracha*), tuỳ chọn mặc định toàn app hoặc riêng từng ghi chú.
- **Checklist nâng cao:** Chuyển đổi qua lại với ghi chú văn bản, thanh tiến độ hoàn thành, tự nhận diện link web trong từng mục.
- **Đa phương tiện 100% cục bộ:**
  - Chèn ảnh qua **Android Photo Picker** (không xin quyền đọc bộ nhớ rộng) và xem phóng to trượt ngang bằng **ImageCarouselDialog**.
  - Vẽ tay nhiều màu/nét/tẩy, lưu ảnh PNG kèm dữ liệu nét vẽ `.strokes.json` để chỉnh lại bất cứ lúc nào.
  - Ghi âm `.m4a` kèm trình phát sóng âm gọn nhẹ (`VoiceRecorderComponents`).
  - Bảng biểu (`TableBlockEditor`) chỉnh sửa trực quan.
- **Đọc & Tập trung:**
  - **Chế độ đọc kiểu sách (`BookReaderDialog`):** Hỗ trợ nền Kem, Sepia, Tối, AMOLED và phân trang.
  - **Chế độ tập trung Zen + Đồng hồ đếm giờ (`ZenFocusTimer`).**
- **Năng suất:** Liên kết nội bộ `[[tên ghi chú]]`, bảng dàn ý & backlinks (`OutlineLinksSheet`), **Lịch sử chỉnh sửa** (`RevisionHistorySheet`), **Mẫu ghi chú** (kèm mẫu song ngữ EN/VI cho Biên bản họp, Kế hoạch ngày, Bảng), **Đọc thành chữ offline** (khi thiết bị hỗ trợ), và **Xuất** sang Văn bản thuần / Markdown / HTML.

### 4. Màn hình Cài đặt Hub & Quản lý dữ liệu offline
- **Kiến trúc Hub 3 nhóm rõ ràng** (*Cá nhân hoá*, *Bảo mật & dữ liệu*, *Thông tin*) kèm thẻ tóm tắt nhanh số ghi chú, tổng số từ và chuỗi ngày viết.
- **Các trang con chuyên biệt:** Giao diện & màu sắc, Phong cách & bố cục, Bảo mật, Sao lưu & khôi phục, Dung lượng & thống kê.
- **Sao lưu & Khôi phục toàn diện:**
  - **Sao lưu đầy đủ (`.vnotes` ZIP):** Bao gồm cả ảnh, bản vẽ, ghi âm, bìa sổ tay và mẫu ghi chú; hỗ trợ **mã hoá mật khẩu** tuỳ chọn và **3 chế độ xử lý trùng lặp** (*Giữ cả hai / Bỏ qua / Cập nhật bản mới*).
  - **Tự động sao lưu cục bộ (SAF):** Chọn một thư mục trên máy để tự động lưu bản sao lưu hằng ngày mà không cần đám mây.
  - **Xuất / Nhập JSON thuần** (hỗ trợ mã hoá mật khẩu tuỳ chọn).
  - **Tự dọn thùng rác** (*Tắt / 7 / 14 / 30 / 60 ngày*).
  - **Thống kê viết lách & Dọn tệp đính kèm dư thừa (orphan cleanup).**

### 5. Nhắc hẹn, 4 Widget màn hình chính & Truy cập nhanh
- **Nhắc hẹn thông báo:** Đặt lịch một lần, tuỳ chọn ngày giờ hoặc lặp lại (*Hàng ngày / Hàng tuần / Hàng tháng*) qua `WorkManager`; nhấn thông báo để mở thẳng ghi chú.
- **4 Widget màn hình chính:**
  - `VNotesWidgetProvider`: Danh sách ghi chú và nút tạo nhanh.
  - `StickyNoteWidgetProvider`: Ghim một ghi chú bất kỳ như giấy nhớ dán (kèm `StickyWidgetConfigActivity`).
  - `ChecklistWidgetProvider`: Xem và tick hoàn thành việc ngay trên màn hình chính.
  - `StreakWidgetProvider`: Theo dõi chuỗi ngày viết và mở nhanh ghi chú.
- **Quick Settings Tile (`QuickNoteTileService`), App Shortcuts (`AppShortcutsHelper`)** và **Nhận chia sẻ (`ACTION_SEND`)** từ ứng dụng khác.

---

## Bảo mật & Quyền riêng tư

VNotes chỉ khai báo **3 quyền tối thiểu** trong `AndroidManifest.xml` (`POST_NOTIFICATIONS`, `USE_BIOMETRIC`, `RECORD_AUDIO`) và **tuyệt đối không xin quyền `INTERNET`**.

| Rủi ro | Biện pháp bảo vệ trong VNotes |
| --- | --- |
| Truy cập trái phép toàn app | **Khoá ứng dụng** (`AppLockOverlay`) yêu cầu sinh trắc học / khoá màn hình hoặc **mã PIN dự phòng** (4–12 chữ số, băm PBKDF2-HMAC-SHA256) |
| Lộ nội dung ghi chú nhạy cảm | Mã hoá từng ghi chú bằng **AES-256-GCM** với khoá lưu trong Android Keystore (`CryptoManager`); fail-closed khi máy không có khoá màn hình; ẩn nội dung khỏi danh sách/tìm kiếm/widget/bản sao lưu |
| Chụp lén màn hình ghi chú khoá | `SecureScreenEffect` bật `FLAG_SECURE` chặn chụp màn hình và ảnh thu nhỏ đa nhiệm khi mở ghi chú khoá |
| Rò rỉ qua sao lưu hệ thống | `allowBackup="false"`, `fullBackupContent="false"`, `usesCleartextTraffic="false"` |
| Rủi ro tệp sao lưu ngoài | Dùng Storage Access Framework (SAF), bỏ qua ghi chú đang khoá, tuỳ chọn mã hoá **PBKDF2-HMAC-SHA256 + AES-256-GCM** |
| Tấn công payload lớn khi Import | Giới hạn dung lượng/số bản ghi khi đọc stream, xác thực header `app`/`version` và làm sạch dữ liệu qua `Sanitizer` |
| SQL Injection / XSS | Room ORM dùng truy vấn tham số hoá; không dùng `WebView`; mở URL ngoài qua `WebLinkOpener` chỉ chấp nhận `http`/`https` |

---

## Build & Kiểm thử

Yêu cầu môi trường: **JDK 17**, **Android SDK 34**, Gradle **8.7** (hoặc Android Studio Koala trở lên).

```bash
# Build bản Debug APK
./gradlew assembleDebug

# Build bản Release APK & AAB (unsigned, cần signing để cài đặt)
./gradlew :app:assembleRelease :app:bundleRelease

# Chạy toàn bộ unit test & Robolectric test trên cả 7 module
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

---

## Giấy phép (Non-Commercial License)

**Copyright © Nguyen Thanh An. Bảo lưu mọi quyền (All rights reserved).**

Mã nguồn và ứng dụng **VNotes** được phát hành theo **Giấy phép Phi thương mại (Non-Commercial License)**:
- **Được phép:** Xem, học tập, nghiên cứu, sao chép, chỉnh sửa và sử dụng cá nhân / giáo dục hoàn toàn cho mục đích **phi thương mại**, với điều kiện giữ nguyên thông báo bản quyền và ghi rõ tác giả gốc (**Nguyen Thanh An**).
- **Không được phép:** Sử dụng mã nguồn, tài nguyên, bản dựng (APK/AAB) hoặc bất kỳ phiên bản phái sinh nào cho mục đích **thương mại**, bán lại, phân phối kiếm tiền, tích hợp quảng cáo/thu phí, hoặc tái phát hành dưới thương hiệu riêng mà chưa có sự cho phép bằng văn bản của tác giả.
- Phần mềm được cung cấp **"nguyên trạng" (AS IS)**, không kèm bất kỳ bảo đảm rõ ràng hay ngụ ý nào. Tác giả không chịu trách nhiệm đối với bất kỳ tổn thất hoặc mất mát dữ liệu nào phát sinh từ việc sử dụng phần mềm.
