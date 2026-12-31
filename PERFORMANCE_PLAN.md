# Kế hoạch tối ưu hiệu năng VNotes

Tài liệu tổng hợp các điểm nghẽn thực tế đã phát hiện trong mã nguồn **VNotes** và lộ trình tối ưu theo mức độ tác động cao nhất (giữ nguyên **100% offline**, không thêm thư viện nặng).

> Ghi chú kỹ thuật: Tối ưu không biến mọi tác vụ đều nhanh 100× một cách chung chung, nhưng với các **đường chạy nóng** (cuộn danh sách, tìm kiếm, tính thống kê Dashboard, mở ghi chú nhiều ảnh), loại bỏ việc parse JSON / decode bitmap lặp lại trên luồng UI có thể giúp giảm từ **hàng chục–trăm ms xuống < 1–3 ms** (**~20×–100× nhanh hơn**).

---

## Giai đoạn 1 — Quick Wins (An toàn, không đổi schema DB)

### 1.1. Gộp 3 luồng `repository.observeAll()` trùng lặp
- **Vị trí hiện tại:** `feature/notes/src/main/java/com/an/notes/feature/notes/NotesViewModel.kt` (dòng `106`, `109`, `115`).
- **Vấn đề:** `allNotes`, `dashboardSummary` và `state` đều đăng ký riêng `repository.observeAll()` (`@Transaction SELECT * FROM notes`). Mỗi lần thêm/sửa/ghim/xoá 1 ghi chú, Room thực thi truy vấn toàn bảng **3 lần liên tiếp** kèm toàn bộ JSON nặng (`body`, `attachmentsJson`, `tablesJson`, `checklist`).
- **Cách khắc phục:** Dùng 1 nguồn duy nhất `private val allNotesSource = repository.observeAll().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)` rồi dẫn xuất `allNotes`, `dashboardSummary` và `state` từ đó.
- **Tác động dự kiến:** Giảm **~3×** truy vấn SQL và áp lực cấp phát bộ nhớ khi cập nhật dữ liệu.

### 1.2. Debounce tìm kiếm & lọc thông minh
- **Vị trí hiện tại:** `NotesViewModel.kt` (dòng `114`, `125`).
- **Vấn đề:** Mỗi phím gõ lập tức gọi `buildState()` duyệt và sắp xếp lại toàn bộ kho ghi chú.
- **Cách khắc phục:** Áp dụng `query.debounce(120).distinctUntilChanged()` trên `Dispatchers.Default` trước khi lọc.
- **Tác động dự kiến:** Hết khựng khi gõ nhanh với kho 500–2.000+ ghi chú.

### 1.3. `LruCache` cho ảnh thu nhỏ & downsample trong `ImageCarouselDialog`
- **Vị trí hiện tại:**
  - `feature/notes/src/main/java/com/an/notes/feature/notes/NoteCard.kt` (dòng `505`, `513`): decode lại từ ổ cứng mỗi khi thẻ ra/vào viewport.
  - `feature/editor/src/main/java/com/an/notes/feature/editor/ImageCarouselDialog.kt` (dòng `79`): `BitmapFactory.decodeFile(item.path)` decode **full độ phân giải** (1 ảnh 12MP ≈ 48 MB RAM).
- **Cách khắc phục:**
  - Tạo `ThumbnailMemoryCache` dùng `LruCache<String, ImageBitmap>` (~1/8 heap, key theo `path + lastModified + reqSize`).
  - Trong `ImageCarouselDialog`, đọc bounds bằng `inJustDecodeBounds = true` và tính `inSampleSize` khớp kích thước hiển thị (tối đa ~2048px).
  - Trong `AttachmentStorage`, cân nhắc sinh sẵn thumbnail nhỏ khi lưu ảnh mới.
- **Tác động dự kiến:** Giảm **5×–20×** giật khung hình / GC pause khi cuộn danh sách có ảnh và xem ảnh toàn màn hình.

### 1.4. Loại bỏ parse JSON trùng lặp
- **Vị trí hiện tại:**
  - `feature/notes/src/main/java/com/an/notes/feature/notes/KanbanNotesView.kt` (dòng `101`, `241`): gọi `AppJson.decodeChecklist(row.note.checklist)` **2 lần** cho mỗi ghi chú trong cùng lượt vẽ.
  - `feature/notes/src/main/java/com/an/notes/feature/notes/NoteGraphDialog.kt` (dòng `435`): decode toàn bộ `RichDocument` chỉ để lấy `text` dựng graph.
  - `feature/notes/src/main/java/com/an/notes/feature/notes/NotesDashboardSummary.kt` (dòng `50`): decode toàn bộ checklist mỗi khi DB phát dữ liệu mới.
- **Cách khắc phục:** Cache `LruCache` cho `RichDocument` / `List<ChecklistItem>` theo `(noteId, updatedAt)` và gom parse 1 lần duy nhất ở `NotesViewModel` / background dispatcher.

### 1.5. Giải phóng Main Thread lúc khởi động (`NotesApp.onCreate`)
- **Vị trí hiện tại:** `app/src/main/java/com/an/notes/NotesApp.kt`.
- **Vấn đề:** `syncNotificationChannel()`, `AppShortcutsHelper.sync()`, `MaintenanceWorker.schedule()` chạy đồng bộ trên Main Thread ngay khi mở app.
- **Cách khắc phục:** Chuyển 3 tác vụ này sang coroutine chạy trên `Dispatchers.IO` (SupervisorJob).

---

## Giai đoạn 2 — Tối ưu Schema DB v6 (Bước nhảy tốc độ lớn nhất: 20×–100×)

### 2.1. Lưu sẵn cột dẫn xuất (`denormalized summary columns`)
- Thêm vào `NoteEntity` (migration `5 -> 6`):
  - `previewText: String` (tối đa ~200 ký tự, đã loại markup)
  - `firstAttachmentPath: String` (ảnh/bản vẽ đầu tiên để vẽ `NoteCard` ngay)
  - `tableCount: Int`
  - `checklistDone: Int`, `checklistTotal: Int`
  - `wordCount: Int`
- Tính toán **1 lần duy nhất** lúc lưu ghi chú trong `NotesRepository` / `EditorViewModel`.
- Tạo `NoteSummaryRow` (projection query chỉ chọn cột nhẹ, **bỏ qua** `body`, `attachmentsJson`, `tablesJson`, `checklist`).
- **Kết quả:** Cuộn lưới ghi chú, Kanban, Timeline, Bento Dashboard và thống kê Settings đạt gần như **0 lần parse JSON**.

### 2.2. Chỉ mục tìm kiếm toàn văn SQLite FTS4
- Tạo bảng ảo `@Fts4(contentEntity = NoteEntity::class)` hoặc bảng FTS4 riêng cho `title`, `searchKey`, `notebook`.
- Truy vấn tìm kiếm tiếng Việt không dấu giảm từ **O(N)** trên Kotlin xuống **O(log N)** trong SQLite (**< 1 ms** với hàng nghìn ghi chú).

### 2.3. Tối ưu `SettingsViewModel.refreshInsights`
- Thay vì đọc toàn bộ bảng rồi decode từng `RichDocument` + checklist để đếm từ/việc, truy vấn tổng hợp trực tiếp bằng SQL (`SELECT COUNT(*), SUM(wordCount), SUM(checklistDone), SUM(checklistTotal) FROM notes WHERE trashed = 0`).

---

## Giai đoạn 3 — Tối ưu Compose, Build & Release

### 3.1. Ổn định Compose (`@Immutable` & Giảm Recomposition)
- Rà soát và đánh dấu `@Immutable` cho `NotesUiState`, `DashboardSummary`, `InsightsSnapshot`, `NoteSummaryRow`.
- Đưa các `remember` / `derivedStateOf` ra đúng phạm vi trong `NoteCard`, `NotesScreen` và kiểm tra bằng Compose Compiler Metrics.

### 3.2. R8 Full Mode & Baseline Profile
- Thêm `android.enableR8.fullMode=true` trong `gradle.properties` cho bản Release (`isMinifyEnabled = true`, `isShrinkResources = true` đã bật sẵn).
- Thêm `androidx.profileinstaller` và sinh **Baseline Profile** cho các luồng nóng: khởi động lạnh → màn hình danh sách → cuộn lưới → mở trình soạn thảo.
- **Tác động dự kiến:** Giảm **20%–40%** thời gian khởi động lạnh và giảm hẳn giật frame đầu tiên trên thiết bị thật.

---

## Thứ tự ưu tiên đề xuất

| Ưu tiên | Hạng mục | Độ khó | Tác động |
| --- | --- | --- | --- |
| P0 | Gộp 1 `observeAll()` + Debounce tìm kiếm | Thấp | Cao |
| P0 | `LruCache` ảnh + Downsample `ImageCarouselDialog` | Thấp | Rất cao (khi có ảnh) |
| P1 | Đẩy `NotesApp.onCreate` phụ sang `Dispatchers.IO` | Thấp | Trung bình (cold start) |
| P1 | Schema v6 (`previewText`, `wordCount`, `checklistDone/Total`) + FTS4 | Trung bình | **Rất cao (20×–100×)** |
| P2 | `@Immutable` audit + R8 Full Mode + Baseline Profile | Trung bình | Cao (bản Release) |
