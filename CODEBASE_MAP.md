# VNotes — Codebase Map (Bản đồ mã nguồn chi tiết)

Tài liệu mô tả toàn diện kiến trúc, luồng dữ liệu, cơ sở dữ liệu, hệ thống cache/hiệu năng, cấu trúc từng file trong cả **7 module** của **VNotes** (`com.an.notes`, **100% offline**, zero `INTERNET` permission).

- **Cập nhật theo kiến trúc mới nhất:** Room Schema **v6** (denormalized summary columns + **FTS4**), R8 Full Mode, ART Baseline Profile rules (`app/src/main/baseline-prof.txt`), `NoteParseCache`, `BitmapMemoryCache`, Settings Hub refactor, locale-synced `DropdownMenu`.
- **Nền tảng:** Kotlin `2.0.20` • AGP `8.5.2` • Gradle `8.7` • Jetpack Compose BOM `2024.09.00` • `minSdk = 26` • `compileSdk / targetSdk = 34`.

---

## 1. Sơ đồ phụ thuộc giữa các module

```text
                    ┌─────────┐
                    │  :app   │  (MainActivity, NavHost, AppContainer, Widgets, Workers, Tile)
                    └────┬────┘
          ┌──────────────┼──────────────┐
          ▼              ▼              ▼
  ┌───────────────┐ ┌───────────────┐ ┌──────────────────┐
  │:feature:notes │ │:feature:editor│ │:feature:settings │
  └───────┬───────┘ └───────┬───────┘ └────────┬─────────┘
          └──────────────┬──┴──────────────────┘
                 ┌───────┴───────┐
                 ▼               ▼
           ┌──────────┐    ┌───────────┐
           │ :core:ui │    │:core:data │  (Room v6, FTS4, Crypto, Biometric, SAF Transfer)
           └────┬─────┘    └─────┬─────┘
                └────────┬───────┘
                         ▼
                  ┌─────────────┐
                  │:core:common │  (Thuần JVM, zero android.*)
                  └─────────────┘
```

Quy tắc kiến trúc:
- Phụ thuộc một chiều từ trên xuống; `:core:common` **không** được import `android.*`.
- Không dùng Hilt/Dagger — sử dụng DI thủ công qua `AppContainer`.
- Không có quyền `INTERNET`; mọi lưu trữ, mã hoá, tìm kiếm và biểu đồ chạy cục bộ trên máy.

---

## 2. Luồng dữ liệu & Tối ưu hiệu năng chính

```text
  [SQLite / Room v6]
    notes (+8 summary cols) ──triggers──▶ notes_fts (FTS4)
          │
          ▼  (1 query duy nhất)
  NotesRepository.observeAll()
          │
          ▼  shareIn(WhileSubscribed(5_000), replay = 1)
  NotesViewModel.allNotesSource
     ├──▶ allNotes (Graph & Command Palette)
     ├──▶ dashboardSummary (0 JSON parse: đọc checklistDone/checklistTotal)
     └──▶ state (combine + query.debounce(120ms) + FTS4 pre-match)
              │
              ├──▶ searchQuery (StateFlow tức thời: 0 ms trễ khi gõ)
              ▼
  NotesScreen ──▶ NoteCard / Kanban / Timeline / Bento / Calendar
                    ├── NoteCard: dùng BitmapMemoryCache (LRU RGB_565) & NoteParseCache
                    ├── Kanban / Timeline / Bento: đọc previewText, checklistDone/Total trực tiếp
                    └── ImageCarouselDialog: produceState(IO) + BitmapMemoryCache (max 2048px)

  NotesApp.onCreate()
    ├── AppContainer(this) (đồng bộ)
    └── appScope (SupervisorJob + Dispatchers.IO):
          ├── syncNotificationChannel()
          ├── AppShortcutsHelper.sync()
          └── MaintenanceWorker.schedule()

  SettingsViewModel.refreshInsights()
    ├── repository.insightsAggregate()   (SQL COUNT/SUM — 0 JSON parse)
    └── repository.activeNoteTimestamps() (chỉ đọc createdAt/updatedAt)
```

---

## 3. Cấu trúc chi tiết từng module

### 3.1. `:core:common` — Logic thuần JVM (zero `android.*`)
Đường dẫn gốc: `core/common/src/main/kotlin/com/an/notes/core/common/`

| Thư mục / File | Trách nhiệm chính |
| --- | --- |
| `cache/NoteParseCache.kt` | Bộ đệm LRU thread-safe cho `RichDocument`, văn bản thuần và `List<ChecklistItem>` theo `(noteId, updatedAt, length, hash)`. |
| `crypto/PasswordCrypto.kt` | Mã hoá/giải mã file sao lưu bằng **PBKDF2-HMAC-SHA256** (210.000 vòng) + **AES-256-GCM** (AAD, kiểm tra allow-list số vòng lặp chống DoS). |
| `model/AppJson.kt` | Instance `Json` cấu hình sẵn và helper encode/decode checklist, bảng, đính kèm, bản vẽ, payload sao lưu. |
| `model/EncryptedEnvelope.kt` | Model JSON phong bì mã hoá (`FORMAT_ID`, `kdf`, `iterations`, `salt`, `iv`, `data`). |
| `model/NoteModels.kt` | Các data model dùng chung: `ChecklistItem`, `NoteAttachment`, `AttachmentType`, `NoteTable`, `SavedDrawingData`, `ExportPayload`, `ExportBackupNote`, `ExportNotebookCover`, `ExportTemplate`. |
| `model/NoteSummaryExtractor.kt` | Tính sẵn 8 trường tóm tắt (`previewText`, `firstAttachmentPath`, `attachmentCount`, `audioCount`, `tableCount`, `checklistDone`, `checklistTotal`, `wordCount`) khi lưu hoặc migrate (bỏ qua body/JSON của ghi chú khoá). |
| `rich/RichDocument.kt` | Model tài liệu rich text (`RichDocument`, `RichSpanStyle`, `RichParagraphStyle`, `RichBlockType`, `RichAlign`, `RichScript`, `InlineStyleMask`) + `RichDocumentCodec` (tiền tố `vnotes-rich:1:`, tự chuyển đổi Markdown cũ). |
| `rich/RichEditorEngine.kt` | Các phép biến đổi văn bản/định dạng (toggle style, đổi block, indent, đổi hoa/thường `Aa`, thụt lề, thống kê từ/ký tự/thời gian đọc). |
| `rich/NoteExportFormatter.kt` | Xuất ghi chú sang Plain Text, Markdown và HTML. |
| `rich/NoteLinksHelper.kt` | Tách liên kết wiki `[[tên ghi chú]]`, tìm khoảng highlight tiếng Việt không dấu. |
| `rich/WebLinksHelper.kt` | Nhận diện đường dẫn web (`http`/`https`) an toàn trong văn bản & checklist. |
| `settings/AppSettings.kt` | Các enum cấu hình: `ThemeMode`, `AppLanguage`, `NoteFont`, `NotesViewMode`, `AppStyle`, `PaperPattern`, `BottomDockStyle`, `AccentTheme`, `CardDensity`, `CardCornerStyle`, `NotebookCoverStyle`, `RepeatMode`. |
| `text/MarkdownEditing.kt` | Hỗ trợ gõ nhanh & thao tác Markdown cũ. |
| `text/Sanitizer.kt` | Làm sạch tiêu đề, nội dung, tag, checklist khi lưu/import (giới hạn kích thước & độ dài). |
| `text/SearchKey.kt` | Chuẩn hoá tiếng Việt không dấu (`NFD`, bỏ dấu tổ hợp, `đ -> d`) để tìm kiếm tức thì. |

### 3.2. `:core:data` — Room DB v6, Repository, Bảo mật, Lưu trữ & Chuyển dữ liệu
Đường dẫn gốc: `core/data/src/main/java/com/an/notes/core/data/`

| Thư mục / File | Trách nhiệm chính |
| --- | --- |
| `db/NoteEntity.kt` | Bảng `notes` (gồm cả 8 cột tóm tắt schema v6), `SearchKeyRow`, `NoteInsightsAggregate`, `NoteTimestampRow`. |
| `db/NoteSearchFtsEntity.kt` | Bảng ảo `@Fts4(contentEntity = NoteEntity::class)` (`notes_fts`) đồng bộ `title`, `searchKey`, `notebook`. |
| `db/TagEntity.kt` | Bảng `tags`, bảng nối `note_tags` (`CASCADE`), quan hệ `NoteWithTags`. |
| `db/NoteExtrasEntities.kt` | Bảng `note_revisions`, `note_templates`, `notebooks` cùng DAO tương ứng (`NoteRevisionDao`, `NoteTemplateDao`, `NotebookDao`). |
| `db/NoteDao.kt` | Truy vấn tĩnh tham số hoá: `observeAll`, `searchFtsIds`, `insightsAggregate`, `allActiveTimestamps`, `updateChecklist` (cập nhật kèm cột tóm tắt), widget queries, dọn thùng rác. |
| `db/TagDao.kt` | Quản lý tag và dọn tag mồ côi (`deleteOrphans`). |
| `db/NotesDatabase.kt` | Singleton Room Database **version 6**, `exportSchema = true`, gắn toàn bộ migration 1→6. |
| `db/NotesMigrations.kt` | Migration tường minh **1→2**, **2→3**, **3→4**, **4→5**, **5→6** (thêm 8 cột tóm tắt, backfill chỉ ghi chú chưa khoá, tạo bảng ảo FTS4 + 4 triggers đồng bộ + `rebuild`). |
| `repository/NotesRepository.kt` | Trung gian duy nhất cho mọi truy cập DB: tính `searchKey` + `NoteSummaryExtractor` khi lưu, lưu lịch sử phiên bản tự động (cooldown 20s, tối đa 15 bản), thao tác hàng loạt, `searchNoteIdsFts`, `insightsAggregate`, `activeNoteTimestamps`. |
| `media/AttachmentStorage.kt` | Lưu/xoá/mã hoá tại chỗ (`AES-256-GCM`) ảnh JPEG (tự xoay EXIF), bản vẽ PNG + `.strokes.json`, ghi âm `.m4a`, tìm & dọn file mồ côi; chống path traversal. |
| `reminder/ReminderScheduler.kt` | Interface lên lịch/huỷ nhắc hẹn (cài đặt cụ thể bằng WorkManager ở `:app`). |
| `security/CryptoManager.kt` | Mã hoá AES-256-GCM với khoá Android Keystore (fail-closed cho ghi chú khoá và bytes đính kèm). |
| `security/BiometricGate.kt` | Kiểm tra khả dụng & xác thực sinh trắc học / khoá màn hình. |
| `settings/SettingsStore.kt` | Lưu cấu hình qua `SharedPreferences` (`vnotes_settings`) và phát `StateFlow`; quản lý PIN dự phòng băm PBKDF2, vị trí cuộn từng ghi chú, thứ tự ghim. |
| `transfer/Transfer.kt` | Xuất/nhập JSON v1 và gói ZIP `.vnotes` v2 (kèm ảnh/bản vẽ/ghi âm/bìa sổ/mẫu), giới hạn kích thước chống Zip bomb, 3 chế độ xử lý trùng (`KEEP_BOTH`, `SKIP_DUPLICATES`, `UPDATE_NEWER`). |
| `schemas/.../2.json – 6.json` | File schema Room được export để kiểm toán thay đổi DB và hỗ trợ migration test. |

### 3.3. `:core:ui` — Theme, Font, Media Cache, Đa ngôn ngữ & Chuyển cảnh
Đường dẫn gốc: `core/ui/src/main/java/com/an/notes/core/ui/`

| Thư mục / File | Trách nhiệm chính |
| --- | --- |
| `media/BitmapMemoryCache.kt` | `LruCache` hợp nhất (`Bitmap` + `ImageBitmap`), ngân sách 1/8 heap (4–32 MB), key theo `path + lastModified + length + targetMaxDim`, decode downsample `inSampleSize` (`RGB_565` cho thumbnail, `ARGB_8888` cho carousel). |
| `locale/AppLocale.kt` | `ProvideAppLocale`, `LocalAppLanguage`, `overrideConfigurationFor` (dùng cho `attachBaseContext` và bọc `DropdownMenu` chống rò rỉ ngôn ngữ). |
| `markdown/Markdown.kt` | Chuyển đổi & render Markdown cơ bản (tương thích ngược). |
| `motion/SharedNoteTransition.kt` | `LocalSharedTransitionScope`, `LocalAnimatedVisibilityScope`, `sharedNoteBounds` cho hiệu ứng Container Transform mở/đóng ghi chú. |
| `rich/FontPickerList.kt` | Danh sách chọn 11 phông chữ tiếng Việt offline. |
| `rich/RichTextRenderer.kt` | Chuyển `RichDocument` sang `AnnotatedString` (hỗ trợ link web, wiki link, callout, heading, màu chữ/highlight). |
| `rich/WebLinkOpener.kt` | Mở URL ngoài an toàn (chỉ cho phép `http`/`https`). |
| `security/SecureScreenEffect.kt` | Bật/tắt `FLAG_SECURE` khi mở ghi chú đang khoá. |
| `text/UiText.kt` | Wrapper string resource id + format args tách khỏi ViewModel để dịch động theo ngôn ngữ chọn. |
| `theme/AppFonts.kt` | Khai báo 11 `FontFamily` tiếng Việt đóng gói cục bộ `.ttf`. |
| `theme/ExtendedThemes.kt` | 6 bảng màu nhấn (Ocean, Forest, Cherry, Amber, Lavender, Default) + AMOLED + Sepia. |
| `theme/NotebookDecorations.kt` | Hoạ tiết sổ tay giấy vẽ bằng `Canvas`: ghim 3D, washi tape, ruy băng đánh dấu trang. |
| `theme/PaperSurface.kt` | Modifier `notebookPaper` vẽ nền giấy (kẻ ngang, ô ly, chấm bi, kraft, cổ điển, bản vẽ). |
| `theme/PaperTextures.kt` | Bìa sổ tay 3D (`NotebookCoverCard`), kệ gỗ (`NotebookShelfLedge`). |
| `theme/Theme.kt` | `NotesTheme`, `CompositionLocal` (`LocalAppStyle`, `LocalPaperPattern`, `LocalDefaultNoteFont`, `LocalCardDensity`, `LocalCardCornerStyle`, `LocalIsDarkTheme`), helper màu thẻ ghi chú. |

### 3.4. `:feature:notes` — Màn hình chính, Đa góc nhìn & Tìm kiếm
Đường dẫn gốc: `feature/notes/src/main/java/com/an/notes/feature/notes/`

| File | Trách nhiệm chính |
| --- | --- |
| `NotesViewModel.kt` | Gộp 1 luồng `allNotesSource` (`shareIn`), `searchQuery` tức thời, `debouncedQuery` (120ms), `ftsMatchIds` (FTS4), lọc/sắp xếp/đa chọn/thao tác hàng loạt. `NotesUiState` gắn `@Immutable`. |
| `NotesDashboardSummary.kt` | Tính dữ liệu Bento Dashboard & số đếm Drawer từ cột tóm tắt tính sẵn (0 JSON parse). `DashboardSummary` gắn `@Immutable`. |
| `NotesScreen.kt` | Màn hình chính: `KeepHeaderBar` (logo VNotes + Text Reveal + Search + menu ⋮), filter chips, tủ sổ tay 3D, 4 chế độ xem (Grid/List/Kanban/Timeline) + Lịch. |
| `NotesHeaderOverflowMenu.kt` | Menu `⋮` bọc `ProvideAppLocale`, chuyển nhanh 4 chế độ xem, Lịch, Command Palette, Knowledge Graph, Sắp xếp, Cài đặt. |
| `NotesDrawerSheet.kt` | Ngăn kéo điều hướng có header logo `img_vnotes_logo` + Text Reveal chậm 1200ms, thống kê số ghi chú theo thư mục/thẻ. |
| `NoteCard.kt` | Thẻ ghi chú tối ưu hiệu năng: dùng cột tóm tắt cho badge & ảnh bìa, `BitmapMemoryCache` cho thumbnail, `NoteParseCache` cho preview rich text & checklist. |
| `BentoDashboardCard.kt` | Thẻ Bento đầu danh sách (Tiếp tục viết dùng `previewText`, chuỗi ngày viết, tiến độ checklist, nhắc hẹn kế tiếp). |
| `KanbanNotesView.kt` | Bảng Kanban theo sổ tay / tiến độ checklist (dùng `checklistDone/Total` & `previewText`, 0 JSON parse). |
| `TimelineNotesView.kt` | Dòng thời gian nhóm theo tháng (hiển thị `previewText` sạch). |
| `CalendarNotesView.kt` | Lưới lịch tháng hiển thị ghi chú & nhắc hẹn theo ngày. |
| `CommandPaletteDialog.kt` | Bảng lệnh nhanh tìm ghi chú, sổ tay, thẻ, mẫu và chạy thao tác hệ thống. |
| `NoteGraphDialog.kt` | Biểu đồ tri thức lực đàn hồi (Fruchterman–Reingold) chạy trên `Dispatchers.Default`, bỏ qua decode với ghi chú không chứa `[[`, dùng `NoteParseCache`. |
| `NotebookCoverDialog.kt` | Hộp thoại tuỳ chỉnh bìa sổ tay 3D (chất liệu, màu bìa, nhãn gáy). |
| `NotesExtras.kt` | `MultiSelectTopBar`, `BatchColorSheet`, `TemplatesPickerSheet`, `MoveToNotebookDialog`, filter chips màu/sổ/tag. |
| `NoteSheet.kt` | Bottom sheet thao tác nhanh cho 1 ghi chú (ghim, thích, lưu trữ, đổi màu, chuyển sổ, chọn nhiều, xoá). |
| `PinnedReorderSheet.kt` | Sắp xếp lại thứ tự ghi chú đã ghim. |
| `FloatingNotesDock.kt` | Thanh công cụ nổi viên thuốc + Speed Dial (văn bản, checklist, vẽ tay, ghi âm). |
| `SortMenu.kt` | Menu sắp xếp bọc `ProvideAppLocale`. |
| `SwipeableNoteRow.kt` | Vuốt trái/phải thẻ ghi chú ở chế độ danh sách kèm Undo Snackbar. |

### 3.5. `:feature:editor` — Trình soạn thảo kiểu Word & Đa phương tiện
Đường dẫn gốc: `feature/editor/src/main/java/com/an/notes/feature/editor/`

| File | Trách nhiệm chính |
| --- | --- |
| `EditorViewModel.kt` | State & autosave, mã hoá/giải mã ghi chú khoá (`AES-256-GCM`), undo/redo, lịch sử phiên bản, mẫu ghi chú, bảng, đính kèm, nhắc hẹn. |
| `EditorScreen.kt` | Giao diện chính của trình soạn thảo, kết hợp toolbar, ribbon, chế độ tập trung Zen, `SecureScreenEffect` cho ghi chú khoá. |
| `EditorToolbars.kt` | Thanh công cụ trên/dưới của trình soạn thảo. |
| `EditorMenu.kt` | Menu `⋮` trình soạn thảo bọc `ProvideAppLocale` (khoá, xuất file, đọc kiểu sách, lịch sử, dàn ý, focus timer, trang trí). |
| `FormatRibbonSheet.kt` | Bảng định dạng đầy đủ kiểu Word + chèn mẫu biên bản họp/kế hoạch ngày/bảng (song ngữ EN/VI). |
| `WordFormatToolbar.kt` | Thanh định dạng nhanh nằm trên bàn phím. |
| `SlashCommandMenu.kt` | Menu lệnh `/` chèn nhanh heading, callout, checklist, bảng, bản vẽ, ghi âm, wiki link. |
| `ChecklistEditor.kt` | Trình sửa danh sách việc cần làm kèm thanh tiến độ & nhận diện link. |
| `TableBlockEditor.kt` | Chỉnh sửa bảng biểu kẻ ô (thêm/xoá hàng/cột). |
| `DrawingDialog.kt` | Canvas vẽ tay nhiều màu/nét/tẩy, lưu PNG + vector `.strokes.json` để sửa lại. |
| `VoiceRecorderComponents.kt` | Ghi âm `.m4a` (`RECORD_AUDIO` runtime permission) & trình phát sóng âm. |
| `AttachmentComponents.kt` | Lưới hiển thị ảnh, bản vẽ, ghi âm đính kèm trong ghi chú. |
| `ImageCarouselDialog.kt` | Carousel xem ảnh toàn màn hình phóng to 2 ngón/chạm đúp, load bất đồng bộ trên `Dispatchers.IO` qua `BitmapMemoryCache` (downsample tối đa `2048px`). |
| `FindReplaceBar.kt` | Tìm & thay thế nội dung trong ghi chú. |
| `OutlineLinksSheet.kt` | Bảng dàn ý heading & backlinks `[[...]]`. |
| `RevisionHistorySheet.kt` | Xem & khôi phục các bản chụp lịch sử chỉnh sửa. |
| `BookReaderDialog.kt` | Chế độ đọc kiểu sách phân trang (Kem, Sepia, Tối, AMOLED). |
| `ZenFocusTimer.kt` | Đồng hồ Pomodoro/tập trung khi viết. |
| `DecorateSheet.kt` | Tuỳ chỉnh màu nền, phông chữ riêng, washi tape, sticker, bookmark ribbon. |
| `EditorDialogs.kt` | Các hộp thoại chọn màu, nhắc hẹn lặp, đặt tên mẫu, thêm thẻ, xác nhận xoá. |
| `NoteExporter.kt` | Lưu/chia sẻ file TXT, Markdown, HTML qua SAF / Intent. |

### 3.6. `:feature:settings` — Cài đặt Hub & Quản lý dữ liệu offline
Đường dẫn gốc: `feature/settings/src/main/java/com/an/notes/feature/settings/`

| File | Trách nhiệm chính |
| --- | --- |
| `SettingsViewModel.kt` | State cài đặt, xuất/nhập JSON & `.vnotes` ZIP (mã hoá mật khẩu), SAF auto-backup, dọn file mồ côi. Cập nhật `message` trước `busy = false` trong `Snapshot.withMutableSnapshot` nguyên tử. `refreshInsights` dùng SQL aggregate (`insightsAggregate` + `activeNoteTimestamps`). |
| `SettingsScreen.kt` | Bộ điều phối Hub + điều hướng các trang con (kèm `BackHandler`). |
| `SettingsHomePage.kt` | Trang Hub 3 nhóm gọn gàng (*Cá nhân hoá*, *Bảo mật & dữ liệu*, *Thông tin*) + thẻ tóm tắt nhanh. |
| `SettingsAppearancePage.kt` | Trang con chủ đề màu (5 chế độ), Dynamic Color, 6 màu nhấn, phông chữ mặc định, ngôn ngữ. |
| `AppearanceExtrasSection.kt` | Phần mở rộng giao diện: phong cách Hiện đại / Sổ tay giấy, hoạ tiết giấy. |
| `SettingsLayoutPage.kt` | Trang con mật độ thẻ, độ bo góc, thanh dock đáy, bật/tắt Bento Dashboard. |
| `SettingsSecurityPage.kt` | Trang con bảo mật & mã hoá ngoại tuyến (khoá toàn ứng dụng đang tạm vô hiệu hoá). |
| `SettingsDataPage.kt` | Trang con sao lưu `.vnotes` ZIP / JSON, tự sao lưu SAF, tự dọn thùng rác, thống kê & dọn file mồ côi. |
| `SettingsComponents.kt` | Các thành phần dùng chung trong Settings (row, section header, dialogs nhập mật khẩu/PIN). |
| `InsightsCard.kt` | Thẻ thống kê viết lách & dung lượng đính kèm (`InsightsSnapshot` gắn `@Immutable`). |
| `ThemeLivePreviewCard.kt` | Thẻ xem trước trực tiếp thay đổi giao diện ngay trong Cài đặt. |
| `AboutScreen.kt` | Màn hình thông tin ứng dụng, phiên bản, tác giả, giấy phép phi thương mại. |

### 3.7. `:app` — Lắp ghép, Khởi động, Widget, Worker & Lối tắt
Đường dẫn gốc: `app/src/main/java/com/an/notes/`

| File | Trách nhiệm chính |
| --- | --- |
| `NotesApp.kt` | `Application`: khởi tạo `AppContainer`, đẩy `syncNotificationChannel()`, `AppShortcutsHelper.sync()`, `MaintenanceWorker.schedule()` sang `Dispatchers.IO`. |
| `MainActivity.kt` | `attachBaseContext` đồng bộ locale, `enableEdgeToEdge()`, bố cục Tablet split-pane, `NavHost` (`notes`, `editor`, `settings`, `about`), nhận `ACTION_SEND`, nối `vm.searchQuery` tức thời vào `NotesScreen` (tạm bỏ qua cổng khoá toàn ứng dụng). |
| `di/AppContainer.kt` | Manual DI: `NotesDatabase`, `NotesRepository`, `SettingsStore`, `CryptoManager`, `ReminderSchedulerImpl`. |
| `quick/AppShortcutsHelper.kt` | Đồng bộ App Shortcuts theo ngôn ngữ. |
| `quick/QuickNoteTileService.kt` | Ô Cài đặt nhanh (Quick Settings Tile) tạo ghi chú tức thì. |
| `reminder/ReminderSchedulerImpl.kt` | Cài đặt `ReminderScheduler` bằng WorkManager. |
| `reminder/ReminderWorker.kt` | Hiển thị thông báo nhắc hẹn & tự lặp lại (`DAILY`/`WEEKLY`/`MONTHLY`). |
| `reminder/ReminderActionReceiver.kt` | Xử lý nút thao tác ngay trên thông báo nhắc hẹn (Hoàn thành / Báo lại). |
| `worker/MaintenanceWorker.kt` | Tác vụ định kỳ dọn thùng rác quá hạn & tự sao lưu `.vnotes` cục bộ qua SAF. |
| `widget/VNotesWidgetProvider.kt` | Widget danh sách ghi chú & nút tạo nhanh. |
| `widget/StickyNoteWidgetProvider.kt` | Widget giấy nhớ dán 1 ghi chú cụ thể. |
| `widget/StickyWidgetConfigActivity.kt` | Activity chọn ghi chú cho Sticky Widget (đồng bộ locale qua `attachBaseContext`). |
| `widget/ChecklistWidgetProvider.kt` | Widget xem & tick hoàn thành checklist trực tiếp. |
| `widget/StreakWidgetProvider.kt` | Widget theo dõi chuỗi ngày viết. |
| `app/src/main/baseline-prof.txt` | Quy tắc ART Baseline Profile cho khởi động lạnh và đường cuộn nóng bản Release. |

---

## 4. Bản đồ nhanh: "Muốn sửa X thì mở file nào?"

| Nhu cầu | File cần mở |
| --- | --- |
| Thêm trường mới vào ghi chú | `NoteEntity.kt` → `NotesDatabase.kt` (tăng version) → `NotesMigrations.kt` → `NoteSummaryExtractor.kt` (nếu là cột tóm tắt) → `NotesRepository.kt` |
| Tối ưu/đổi hành vi tìm kiếm | `SearchKey.kt` → `NoteSearchFtsEntity.kt` → `NotesRepository.searchNoteIdsFts()` → `NotesViewModel.kt` |
| Đổi giao diện thẻ ghi chú | `NoteCard.kt` & `core/ui/theme/PaperSurface.kt` |
| Sửa lỗi ảnh thumbnail / OOM ảnh lớn | `core/ui/media/BitmapMemoryCache.kt`, `NoteCard.kt`, `ImageCarouselDialog.kt` |
| Thêm công cụ định dạng rich text | `RichDocument.kt` → `RichEditorEngine.kt` → `RichTextRenderer.kt` → `FormatRibbonSheet.kt` |
| Đổi giao diện Cài đặt | `SettingsHomePage.kt` hoặc trang con tương ứng trong `feature/settings/` |
| Sửa sao lưu / mã hoá `.vnotes` | `PasswordCrypto.kt`, `Transfer.kt`, `SettingsViewModel.kt` |
| Thêm chuỗi đa ngôn ngữ | `strings.xml` + `values-vi/strings.xml` của module tương ứng (lưu ý `DropdownMenu` luôn bọc `ProvideAppLocale(LocalAppLanguage.current)`) |

---

## 5. Bộ kiểm thử hiện có

- **`:core:common`**: `SanitizerTest`, `MarkdownEditingTest`, `SearchKeyTest`, `WebLinksHelperTest`, `RichDocumentTest`, `PasswordCryptoTest`, `OfflineSuiteTest`, `OfflineSuiteV5Test`.
- **`:core:data`**: `NotesDaoRobolectricTest`, `NotesMigrationRobolectricTest` (kiểm tra cả **v1→v2** và **v1→v6 + FTS4**), `SettingsStoreRobolectricTest`, `TransferTest`, `EncryptedTransferTest`, `OfflineSuiteDataTest`, `OfflineSuiteV5DataTest`.
- **`:core:ui`**: `AppLocaleRobolectricTest`, `MarkdownTest`, `RichTextLinkTest`.
- **`:feature:editor`**: `EditorViewModelRobolectricTest`.
- **`:feature:settings`**: `SettingsViewModelRobolectricTest`.

Lệnh chạy toàn bộ:
```bash
./gradlew :core:common:test :core:data:testDebugUnitTest :core:ui:testDebugUnitTest :feature:notes:testDebugUnitTest :feature:editor:testDebugUnitTest :feature:settings:testDebugUnitTest :app:testDebugUnitTest
```
