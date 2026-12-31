package com.an.notes.feature.editor

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.an.notes.core.common.rich.NoteExportFormatter
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.RepeatMode
import com.an.notes.core.data.media.AttachmentStorage
import com.an.notes.core.ui.theme.LocalAppStyle
import com.an.notes.core.ui.theme.LocalIsDarkTheme
import com.an.notes.core.ui.theme.LocalPaperPattern
import com.an.notes.core.ui.theme.drawNotebookAlignedLines
import com.an.notes.core.ui.theme.drawNotebookTitleBaseline
import com.an.notes.core.ui.theme.notebookPaper
import com.an.notes.core.ui.theme.notebookSpineAndMargin
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.CloseFullscreen
import com.an.notes.core.common.model.NoteAttachment
import com.an.notes.core.common.model.SavedDrawingData
import com.an.notes.core.common.rich.NoteLinkCandidate
import com.an.notes.core.common.rich.NoteLinksHelper
import com.an.notes.core.ui.theme.NotebookRibbonTab
import com.an.notes.core.ui.theme.PaperSoundEffect
import com.an.notes.core.ui.theme.WashiTapeStrip
import com.an.notes.core.ui.theme.bookmarkRibbonColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichEditorEngine
import com.an.notes.core.common.rich.WebLinksHelper
import com.an.notes.core.common.text.SmartTextAnalyzer
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.security.BiometricGate
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.locale.LocalHostActivity
import com.an.notes.core.ui.motion.sharedNoteBounds
import com.an.notes.core.ui.rich.FontPickerList
import com.an.notes.core.ui.rich.RichDocumentPreview
import com.an.notes.core.ui.rich.RichStylePalette
import com.an.notes.core.ui.rich.RichTextVisualTransformation
import com.an.notes.core.ui.rich.openWebLinkSafely
import com.an.notes.core.ui.security.SecureScreenEffect
import com.an.notes.core.ui.text.asString
import com.an.notes.core.ui.theme.AppFonts
import com.an.notes.core.ui.theme.LocalDefaultNoteFont
import com.an.notes.core.ui.theme.noteBorderColor
import com.an.notes.core.ui.theme.noteContainerColor
import com.an.notes.core.ui.theme.paragraphShadingColor
import com.an.notes.core.ui.theme.richHighlightColor
import com.an.notes.core.ui.theme.richTextColor
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Màn hình soạn thảo kết hợp:
 * - Không gian viết thoáng toàn màn hình tinted màu Google Keep.
 * - Chọn phông chữ riêng cho từng ghi chú hoặc riêng từng đoạn chữ (11 phông Việt gồm 5 phông viết tay!).
 * - Định dạng kiểu Microsoft Word hiển thị **trực tiếp theo từng đoạn** (căn lề, thụt lề, giãn dòng,
 *   tô nền, viền trái, danh sách số/bullet/checkbox thật, x²/x₂, đổi hoa/thường, Format Painter,
 *   Tìm & Thay thế, Ribbon 4 thẻ `Aa`, chèn ngày giờ/mẫu/ký hiệu và Undo/Redo).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    vm: EditorViewModel,
    onBack: () -> Unit,
    initialOpenDrawing: Boolean = false,
    initialStartAudio: Boolean = false,
    onOpenLinkedNote: (Long) -> Unit = {},
    onCreateLinkedNote: (String) -> Unit = {},
    pageFlipSoundEnabled: Boolean = false,
    showBackButton: Boolean = true,
    initialScrollPx: Int = 0,
    onSaveScrollPosition: (Long, Int) -> Unit = { _, _ -> },
    onRegisterSaveAction: ((() -> Unit) -> Unit)? = null,
) {
    val state = vm.state
    val context = LocalContext.current
    val activity = LocalHostActivity.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale("vi", "VN")
    val defaultFont = LocalDefaultNoteFont.current
    val activeFont = state.noteFont ?: defaultFont
    val activeFontFamily = AppFonts.fontFamily(activeFont)
    val activeFontScale = AppFonts.sizeMultiplier(activeFont)
    val appStyle = LocalAppStyle.current
    val paperPattern = LocalPaperPattern.current
    val isNotebookMode = appStyle == AppStyle.NOTEBOOK
    val darkTheme = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()

    val revisions by vm.revisionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val existingNotebooks by vm.notebooksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allNoteRows by vm.allNotesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val allTags by vm.allTagsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    // Hiệu ứng lật trang giấy 3D nhẹ + âm thanh sột soạt tùy chọn khi mở ghi chú ở chế độ Sổ tay
    val flipAnim = remember(state.id) { Animatable(if (isNotebookMode) 1f else 0f) }
    LaunchedEffect(isNotebookMode, state.id) {
        if (isNotebookMode) {
            if (pageFlipSoundEnabled) PaperSoundEffect.playPageFlip(context)
            flipAnim.snapTo(1f)
            flipAnim.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
        } else {
            flipAnim.snapTo(0f)
        }
    }

    var showTagDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showNotebookDialog by remember { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showFormatRibbon by remember { mutableStateOf(false) }
    var showDrawingDialog by remember { mutableStateOf(initialOpenDrawing) }
    var editingDrawingAttachment by remember { mutableStateOf<NoteAttachment?>(null) }
    var editingDrawingData by remember { mutableStateOf<SavedDrawingData?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showDecorateSheet by remember { mutableStateOf(false) }
    var showOutlineLinksSheet by remember { mutableStateOf(false) }
    var peekTarget by remember { mutableStateOf<NoteLinkCandidate?>(null) }
    var dismissedSmartReminder by remember(state.id) { mutableStateOf(false) }
    var zenMode by remember { mutableStateOf(false) }
    var showBookReader by remember { mutableStateOf(false) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var showReplaceField by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }
    var activeMatchIdx by remember { mutableIntStateOf(0) }
    var authError by remember { mutableStateOf<String?>(null) }
    var mediaRevision by remember { mutableIntStateOf(0) }

    val candidates = remember(allNoteRows) {
        allNoteRows.map { row ->
            NoteLinkCandidate(
                id = row.note.id,
                title = row.note.title,
                body = row.note.body,
                locked = row.note.locked,
                trashed = row.note.trashed,
            )
        }
    }
    val knownTags = remember(allTags) { allTags.map { it.name } }
    val plainBodyForAnalysis = if (state.isMarkdownMode) state.body else state.richDoc.text
    val suggestedTags = remember(
        state.title,
        plainBodyForAnalysis,
        state.tags,
        knownTags,
        state.contentHidden,
        state.isChecklist,
    ) {
        if (state.contentHidden || state.isChecklist) {
            emptyList()
        } else {
            SmartTextAnalyzer.suggestTags(
                title = state.title,
                bodyPlainText = plainBodyForAnalysis,
                existingNoteTags = state.tags,
                allKnownTags = knownTags,
                limit = 3,
            )
        }
    }

    val scrollState = rememberScrollState()
    var scrollRestored by remember(state.id) { mutableStateOf(false) }
    val latestState by rememberUpdatedState(state)
    val latestSaveScroll by rememberUpdatedState(onSaveScrollPosition)
    val lifecycleOwner = LocalLifecycleOwner.current

    // Lưu tham chiếu hàm lưu để tablet split-pane chủ động lưu trước khi đổi ghi chú.
    DisposableEffect(vm, onRegisterSaveAction) {
        val action: () -> Unit = {
            if (vm.state.loaded && !vm.state.contentHidden) {
                vm.save()
                if (vm.state.id > 0L) latestSaveScroll(vm.state.id, scrollState.value)
            }
        }
        onRegisterSaveAction?.invoke(action)
        onDispose {
            if (vm.state.id > 0L) latestSaveScroll(vm.state.id, scrollState.value)
        }
    }

    // Lưu tự động khi ứng dụng chuyển xuống nền (ON_STOP).
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && vm.state.loaded && !vm.state.contentHidden) {
                vm.save()
                if (vm.state.id > 0L) latestSaveScroll(vm.state.id, scrollState.value)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Khôi phục vị trí cuộn đã đọc cho ghi chú dài.
    LaunchedEffect(state.loaded, state.id, initialScrollPx) {
        if (state.loaded && !state.contentHidden && !scrollRestored && initialScrollPx > 0) {
            scrollState.scrollTo(initialScrollPx)
            scrollRestored = true
        }
    }

    // Debounce tự lưu 1.5s sau khi người dùng dừng sửa.
    var autoSaveArmed by remember(vm) { mutableStateOf(false) }
    LaunchedEffect(
        state.loaded,
        state.contentHidden,
        state.title,
        state.body,
        state.richDoc,
        state.markdownMode,
        state.items,
        state.tables,
        state.attachments,
        state.color,
        state.fontKey,
        state.notebook,
        state.bookmarkColor,
        state.washiTape,
        state.sticker,
        state.tags,
        state.pinned,
        state.favorite,
        state.archived,
        state.type,
        state.reminderAt,
        state.reminderRepeat,
    ) {
        if (!state.loaded || state.contentHidden) return@LaunchedEffect
        if (!autoSaveArmed) {
            autoSaveArmed = true
            return@LaunchedEffect
        }
        delay(1_500L)
        if (latestState.loaded && !latestState.contentHidden) {
            vm.save()
        }
    }

    val voiceRecorder = remember(context) { VoiceRecorderController(context) }
    DisposableEffect(Unit) {
        onDispose { voiceRecorder.stopAndDiscard() }
    }

    val canvasColor by animateColorAsState(
        targetValue = if (state.color == 0) MaterialTheme.colorScheme.background else noteContainerColor(state.color),
        label = "editor_canvas_color",
    )

    // Đồng bộ selection mượt mà với TextFieldValue; richDoc giữ toàn bộ metadata định dạng.
    var bodyField by remember {
        mutableStateOf(TextFieldValue(state.richDoc.text, TextRange(state.richDoc.text.length)))
    }
    if (bodyField.text != state.richDoc.text) {
        val clampedStart = bodyField.selection.start.coerceIn(0, state.richDoc.text.length)
        val clampedEnd = bodyField.selection.end.coerceIn(clampedStart, state.richDoc.text.length)
        bodyField = TextFieldValue(state.richDoc.text, TextRange(clampedStart, clampedEnd))
    }

    var titleLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var bodyLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val textMeasurer = rememberTextMeasurer()

    // Palette màu đã resolve để VisualTransformation không phải gọi @Composable.
    val textColors = List(RichDocument.TEXT_COLOR_COUNT) { richTextColor(it) }
    val highlightColors = List(RichDocument.HIGHLIGHT_COLOR_COUNT) { richHighlightColor(it) }
    val shadingColors = List(RichDocument.SHADING_COLOR_COUNT) { paragraphShadingColor(it) }
    val stylePalette = RichStylePalette(
        textColors = textColors,
        highlightColors = highlightColors,
        shadingColors = shadingColors,
        codeBackground = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        codeTextColor = MaterialTheme.colorScheme.primary,
        quoteColor = MaterialTheme.colorScheme.onSurfaceVariant,
        dividerColor = MaterialTheme.colorScheme.outlineVariant,
        linkColor = MaterialTheme.colorScheme.primary,
    )

    val activeLinkAtCursor = remember(
        state.richDoc,
        bodyField.selection,
        state.isChecklist,
        state.preview,
        state.contentHidden,
    ) {
        if (state.isChecklist || state.preview || state.contentHidden || !bodyField.selection.collapsed) {
            null
        } else {
            val cursor = bodyField.selection.start.coerceIn(0, state.richDoc.text.length)
            val pIdx = RichEditorEngine.selectedParagraphRange(state.richDoc.text, cursor, cursor).first
            if (state.richDoc.paragraphStyleAt(pIdx).blockType == RichBlockType.CODE_BLOCK) {
                null
            } else {
                WebLinksHelper.findLinkAt(state.richDoc.text, cursor)
            }
        }
    }

    val findMatches = remember(state.richDoc.text, findQuery, showFindBar) {
        if (showFindBar && findQuery.isNotEmpty()) {
            RichEditorEngine.findMatches(state.richDoc.text, findQuery, ignoreCase = true)
        } else {
            emptyList()
        }
    }
    if (findMatches.isEmpty() && activeMatchIdx != 0) {
        activeMatchIdx = 0
    } else if (findMatches.isNotEmpty() && activeMatchIdx >= findMatches.size) {
        activeMatchIdx = 0
    }

    val visualTransformation = remember(
        state.richDoc,
        stylePalette,
        activeFontFamily,
        activeFontScale,
        findMatches,
        activeMatchIdx,
    ) {
        RichTextVisualTransformation(
            document = state.richDoc,
            palette = stylePalette,
            defaultFontFamily = activeFontFamily,
            baseLineHeightSp = 26f * activeFontScale,
            findMatches = findMatches,
            activeMatchIndex = if (findMatches.isNotEmpty()) activeMatchIdx else -1,
        )
    }

    val (selParagraphIdx, _) = remember(state.richDoc.text, bodyField.selection) {
        RichEditorEngine.selectedParagraphRange(
            state.richDoc.text,
            bodyField.selection.start,
            bodyField.selection.end,
        )
    }
    val currentParagraphStyle = state.richDoc.paragraphStyleAt(selParagraphIdx)
    val stats = remember(state.richDoc) { RichEditorEngine.computeStats(state.richDoc) }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val audioErrorMsg = stringResource(R.string.editor_recording_error)
    val audioPermDeniedMsg = stringResource(R.string.editor_recording_perm_denied)
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            if (voiceRecorder.start()) {
                isRecordingAudio = true
            } else {
                Toast.makeText(context, audioErrorMsg, Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, audioPermDeniedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val attachment = withContext(Dispatchers.IO) {
                    AttachmentStorage.importImage(context, uri)
                }
                if (attachment != null) {
                    vm.addAttachment(attachment)
                }
            }
        }
    }

    val mdImportError = stringResource(R.string.editor_md_import_error)
    val mdLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        val fileName = context.contentResolver
                            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { cur ->
                                val idx = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0 && cur.moveToFirst()) cur.getString(idx) else null
                            }
                        val text = context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(StandardCharsets.UTF_8)
                            ?.use { it.readText() }
                        if (text != null) fileName to text else null
                    }.getOrNull()
                }
                if (loaded != null) {
                    vm.importMarkdownContent(loaded.first, loaded.second)
                } else {
                    Toast.makeText(context, mdImportError, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun startAudioRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (voiceRecorder.start()) {
                isRecordingAudio = true
            } else {
                Toast.makeText(context, audioErrorMsg, Toast.LENGTH_SHORT).show()
            }
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val dictationPrompt = stringResource(R.string.editor_dictation_prompt)
    val dictationUnavailable = stringResource(R.string.editor_dictation_unavailable)
    val dictationInserted = stringResource(R.string.editor_dictation_inserted)
    val dictationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty() && !state.contentHidden && !state.isChecklist) {
                val snippet = if (bodyField.selection.start > 0 &&
                    bodyField.text.getOrNull(bodyField.selection.start - 1)?.isWhitespace() == false
                ) {
                    " $text"
                } else {
                    text
                }
                val res = vm.insertSnippet(snippet, bodyField.selection.start, bodyField.selection.end)
                bodyField = TextFieldValue(
                    text = res.document.text,
                    selection = TextRange(res.selStart, res.selEnd),
                )
                Toast.makeText(context, dictationInserted, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun startOfflineDictation() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Toast.makeText(context, dictationUnavailable, Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, dictationPrompt)
        }
        runCatching { dictationLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, dictationUnavailable, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(initialStartAudio) {
        if (initialStartAudio && !state.contentHidden && !isRecordingAudio) {
            startAudioRecording()
        }
    }

    val messageText = state.message?.asString()
    val unlockTitle = stringResource(R.string.editor_unlock_prompt_title)
    val unlockSubtitle = stringResource(R.string.editor_unlock_prompt_subtitle)
    val authUnavailable = stringResource(R.string.editor_error_auth_unavailable)
    val needLockScreen = stringResource(R.string.editor_error_need_lock_screen)

    BackHandler {
        when {
            zenMode -> zenMode = false
            showFindBar -> showFindBar = false
            else -> {
                vm.save()
                onBack()
            }
        }
    }

    SecureScreenEffect(enabled = state.locked && !state.contentHidden)

    LaunchedEffect(state.message) {
        if (messageText != null) {
            Toast.makeText(context, messageText, Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    fun applyEditResult(res: com.an.notes.core.common.rich.RichEditResult) {
        bodyField = TextFieldValue(
            text = res.document.text,
            selection = TextRange(res.selStart, res.selEnd),
        )
    }

    fun jumpToMatch(index: Int) {
        val range = findMatches.getOrNull(index) ?: return
        bodyField = bodyField.copy(
            selection = TextRange(range.first, (range.last + 1).coerceAtMost(bodyField.text.length)),
        )
    }

    fun unlockWithAuth() {
        authError = null
        val act = activity
        if (act == null) {
            authError = authUnavailable
            return
        }
        BiometricGate.authenticate(
            activity = act,
            title = unlockTitle,
            subtitle = unlockSubtitle,
            onSuccess = {
                vm.unlockNote { files ->
                    scope.launch(Dispatchers.IO) {
                        AttachmentStorage.decryptFilesInPlace(context, files, vm.cryptoManager)
                        withContext(Dispatchers.Main) { mediaRevision++ }
                    }
                }
            },
            onUnavailable = { authError = authUnavailable },
            onError = { authError = it },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = canvasColor,
        modifier = Modifier
            .sharedNoteBounds(state.id)
            .graphicsLayer {
                if (isNotebookMode && flipAnim.value > 0.001f) {
                    cameraDistance = 18f * density
                    rotationY = -18f * flipAnim.value
                    alpha = (1f - flipAnim.value * 0.16f).coerceIn(0.84f, 1f)
                    translationX = flipAnim.value * 24f
                }
            },
        topBar = {
            if (!zenMode) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = canvasColor.copy(alpha = 0.94f),
                    ),
                    title = {},
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = {
                                vm.save()
                                onBack()
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(CoreR.string.action_back),
                                )
                            }
                        }
                    },
                    actions = {
                        EditorTopBarActions(
                            state = state,
                            onUndo = vm::undo,
                            onRedo = vm::redo,
                            onTogglePreview = vm::togglePreview,
                            onTogglePin = vm::togglePinned,
                            onToggleFavorite = vm::toggleFavorite,
                            onToggleArchive = vm::toggleArchived,
                            onToggleType = {
                                vm.setType(
                                    if (state.isChecklist) NoteEntity.TYPE_TEXT else NoteEntity.TYPE_CHECKLIST,
                                )
                            },
                            onAddReminder = { showReminderDialog = true },
                            onLock = {
                                if (BiometricGate.isAvailable(context)) {
                                    vm.lockNote { files ->
                                        scope.launch(Dispatchers.IO) {
                                            AttachmentStorage.encryptFilesInPlace(context, files, vm.cryptoManager)
                                        }
                                    }
                                } else {
                                    Toast.makeText(context, needLockScreen, Toast.LENGTH_LONG).show()
                                }
                            },
                            onRemoveLock = vm::removeLock,
                            onAddTag = { showTagDialog = true },
                            onSave = {
                                vm.save()
                                onBack()
                            },
                            onPickNotebook = { showNotebookDialog = true },
                            onAddPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onAddDrawing = {
                                editingDrawingAttachment = null
                                editingDrawingData = null
                                showDrawingDialog = true
                            },
                            onRecordAudio = { startAudioRecording() },
                            onDictate = { startOfflineDictation() },
                            onInsertTable = { vm.addTable() },
                            onOpenHistory = { showHistorySheet = true },
                            onExport = { showExportSheet = true },
                            onSaveTemplate = { showSaveTemplateDialog = true },
                            onDecorate = { showDecorateSheet = true },
                            onOpenOutlineLinks = { showOutlineLinksSheet = true },
                            onToggleZen = { zenMode = true },
                            onOpenReader = { showBookReader = true },
                            onImportMarkdown = {
                                mdLauncher.launch(arrayOf("text/markdown", "text/plain", "application/octet-stream", "*/*"))
                            },
                        )
                    },
                )

                AnimatedVisibility(
                    visible = showFindBar && !state.contentHidden && !state.isChecklist,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    FindReplaceBar(
                        query = findQuery,
                        replaceText = replaceText,
                        showReplace = showReplaceField,
                        matchCount = findMatches.size,
                        activeMatchIndex = activeMatchIdx,
                        onQueryChange = {
                            findQuery = it
                            activeMatchIdx = 0
                        },
                        onReplaceTextChange = { replaceText = it },
                        onToggleReplace = { showReplaceField = !showReplaceField },
                        onPrevMatch = {
                            if (findMatches.isNotEmpty()) {
                                activeMatchIdx = (activeMatchIdx - 1 + findMatches.size) % findMatches.size
                                jumpToMatch(activeMatchIdx)
                            }
                        },
                        onNextMatch = {
                            if (findMatches.isNotEmpty()) {
                                activeMatchIdx = (activeMatchIdx + 1) % findMatches.size
                                jumpToMatch(activeMatchIdx)
                            }
                        },
                        onReplaceCurrent = {
                            val target = findMatches.getOrNull(activeMatchIdx) ?: return@FindReplaceBar
                            applyEditResult(vm.replaceMatch(target, replaceText))
                        },
                        onReplaceAll = {
                            val count = vm.replaceAllMatches(findQuery, replaceText)
                            Toast.makeText(
                                context,
                                context.getString(R.string.editor_replaced_toast, count),
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                        onClose = { showFindBar = false },
                    )
                }
            }
            }
        },
        bottomBar = {
            if (!zenMode && !state.contentHidden && !state.isChecklist && !state.preview) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding(),
                ) {
                    val reminderSuggestion = remember(
                        state.title,
                        plainBodyForAnalysis,
                        state.reminderAt,
                        dismissedSmartReminder,
                    ) {
                        if (state.reminderAt == null && !dismissedSmartReminder) {
                            SmartTextAnalyzer.extractSuggestedReminder("${state.title}\n$plainBodyForAnalysis")
                        } else {
                            null
                        }
                    }
                    AnimatedVisibility(
                        visible = reminderSuggestion != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        val rem = reminderSuggestion
                        if (rem != null) {
                            val formattedRem = formatTime(rem.triggerAtMillis, locale)
                            SmartReminderSuggestionBar(
                                suggestion = rem,
                                formattedTime = formattedRem,
                                onApply = {
                                    vm.setReminder(rem.triggerAtMillis, RepeatMode.NONE)
                                    ensureNotificationPermission(notificationPermission)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.editor_smart_reminder_applied, formattedRem),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                onDismiss = { dismissedSmartReminder = true },
                            )
                        }
                    }

                    if (state.markdownMode != MarkdownViewMode.RENDERED) {
                        val activeAutocomplete = remember(bodyField.text, bodyField.selection) {
                            if (bodyField.selection.collapsed) {
                                SmartTextAnalyzer.detectCursorTrigger(bodyField.text, bodyField.selection.start)
                            } else {
                                null
                            }
                        }
                        if (activeAutocomplete != null) {
                            CursorAutocompletePopup(
                                trigger = activeAutocomplete,
                                candidates = candidates,
                                currentNoteId = state.id,
                                knownTags = knownTags,
                                suggestedTags = suggestedTags,
                                onSelectWikiLink = { repStart, repEnd, targetTitle ->
                                    val inserted = "[[$targetTitle]] "
                                    if (state.isMarkdownMode) {
                                        val cur = state.body
                                        val s = repStart.coerceIn(0, cur.length)
                                        val e = repEnd.coerceIn(s, cur.length)
                                        val next = cur.substring(0, s) + inserted + cur.substring(e)
                                        val nextCursor = (s + inserted.length).coerceIn(0, next.length)
                                        vm.updateMarkdownSource(next)
                                        bodyField = TextFieldValue(next, TextRange(nextCursor))
                                    } else {
                                        applyEditResult(vm.replaceMatch(repStart until repEnd, inserted))
                                    }
                                },
                                onSelectTag = { repStart, repEnd, tag ->
                                    val replacement = "#$tag "
                                    if (state.isMarkdownMode) {
                                        val cur = state.body
                                        val s = repStart.coerceIn(0, cur.length)
                                        val e = repEnd.coerceIn(s, cur.length)
                                        val next = cur.substring(0, s) + replacement + cur.substring(e)
                                        val nextCursor = (s + replacement.length).coerceIn(0, next.length)
                                        vm.updateMarkdownSource(next)
                                        bodyField = TextFieldValue(next, TextRange(nextCursor))
                                    } else {
                                        applyEditResult(vm.replaceMatch(repStart until repEnd, replacement))
                                    }
                                    vm.addTag(tag)
                                },
                            )
                        }
                    }

                    if (!state.isMarkdownMode) {
                    val slashTrigger = remember(bodyField.text, bodyField.selection.start) {
                        detectSlashTrigger(bodyField.text, bodyField.selection.start)
                    }
                    AnimatedVisibility(
                        visible = slashTrigger != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        if (slashTrigger != null) {
                            SlashCommandMenu(
                                trigger = slashTrigger,
                                onSelect = { cmd ->
                                    val cleared = vm.replaceMatch(slashTrigger.startIndex until slashTrigger.endIndex, "")
                                    applyEditResult(cleared)
                                    val pos = cleared.selStart
                                    when (cmd) {
                                        SlashCommand.H1 -> vm.toggleBlockType(RichBlockType.H1, pos, pos)
                                        SlashCommand.H2 -> vm.toggleBlockType(RichBlockType.H2, pos, pos)
                                        SlashCommand.QUOTE -> vm.toggleBlockType(RichBlockType.QUOTE, pos, pos)
                                        SlashCommand.CALLOUT_NOTE -> vm.toggleBlockType(RichBlockType.CALLOUT_NOTE, pos, pos)
                                        SlashCommand.CALLOUT_TIP -> vm.toggleBlockType(RichBlockType.CALLOUT_TIP, pos, pos)
                                        SlashCommand.BULLET -> vm.toggleBlockType(RichBlockType.BULLET, pos, pos)
                                        SlashCommand.NUMBERED -> vm.toggleBlockType(RichBlockType.NUMBERED, pos, pos)
                                        SlashCommand.CHECKLIST -> vm.setType(NoteEntity.TYPE_CHECKLIST)
                                        SlashCommand.DIVIDER -> applyEditResult(vm.insertDivider(pos))
                                        SlashCommand.TABLE -> vm.addTable()
                                        SlashCommand.DRAWING -> {
                                            editingDrawingAttachment = null
                                            editingDrawingData = null
                                            showDrawingDialog = true
                                        }
                                        SlashCommand.VOICE_MEMO -> startAudioRecording()
                                        SlashCommand.WIKI_LINK -> {
                                            val linkRes = vm.insertSnippet("[[]]", pos, pos)
                                            applyEditResult(linkRes)
                                            val inside = (pos + 2).coerceIn(0, linkRes.document.text.length)
                                            bodyField = bodyField.copy(selection = TextRange(inside, inside))
                                        }
                                    }
                                },
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = activeLinkAtCursor != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        val link = activeLinkAtCursor
                        if (link != null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                tonalElevation = 2.dp,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = link.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    FilledTonalButton(
                                        onClick = { openWebLinkSafely(context, link.url) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("editor_open_link_button"),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.editor_open_in_browser))
                                    }
                                }
                            }
                        }
                    }
                    WordFormatToolbar(
                        typingStyle = state.typingStyle,
                        currentParagraph = currentParagraphStyle,
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        hasCopiedFormat = state.copiedStyle != null,
                        findBarVisible = showFindBar,
                        onOpenRibbon = { showFormatRibbon = true },
                        onUndo = vm::undo,
                        onRedo = vm::redo,
                        onBold = { vm.toggleBold(bodyField.selection.start, bodyField.selection.end) },
                        onItalic = { vm.toggleItalic(bodyField.selection.start, bodyField.selection.end) },
                        onUnderline = { vm.toggleUnderline(bodyField.selection.start, bodyField.selection.end) },
                        onStrike = { vm.toggleStrike(bodyField.selection.start, bodyField.selection.end) },
                        onCode = { vm.toggleCode(bodyField.selection.start, bodyField.selection.end) },
                        onSuperscript = { vm.toggleSuperscript(bodyField.selection.start, bodyField.selection.end) },
                        onSubscript = { vm.toggleSubscript(bodyField.selection.start, bodyField.selection.end) },
                        onTextColor = { c -> vm.setTextColor(c, bodyField.selection.start, bodyField.selection.end) },
                        onHighlightColor = { h -> vm.setHighlightColor(h, bodyField.selection.start, bodyField.selection.end) },
                        onSizeScale = { s -> vm.setFontSizeScale(s, bodyField.selection.start, bodyField.selection.end) },
                        onBlockType = { b -> vm.toggleBlockType(b, bodyField.selection.start, bodyField.selection.end) },
                        onAlign = { a -> vm.setAlignment(a, bodyField.selection.start, bodyField.selection.end) },
                        onIndent = { d -> vm.changeIndent(d, bodyField.selection.start, bodyField.selection.end) },
                        onDivider = { applyEditResult(vm.insertDivider(bodyField.selection.start)) },
                        onCopyFormat = { vm.copyFormat(bodyField.selection.start, bodyField.selection.end) },
                        onApplyCopiedFormat = { vm.applyCopiedFormat(bodyField.selection.start, bodyField.selection.end) },
                        onCancelCopiedFormat = vm::clearCopiedFormat,
                        onToggleFind = { showFindBar = !showFindBar },
                        onClearFormat = { vm.clearFormatting(bodyField.selection.start, bodyField.selection.end) },
                    )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .then(
                    if (isNotebookMode) {
                        Modifier.notebookSpineAndMargin(
                            pattern = paperPattern,
                            darkTheme = darkTheme,
                            showMarginLine = true,
                            showBindingHoles = true,
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = if (isNotebookMode) 44.dp else 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = 4.dp,
                ),
        ) {
            if (state.contentHidden) {
                LockedPlaceholder(error = authError, onUnlock = { unlockWithAuth() })
                return@Column
            }

            // Trang trí đầu trang (washi tape & sticker)
            if (state.washiTape > 0 || state.sticker.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state.washiTape > 0) {
                        WashiTapeStrip(styleIndex = state.washiTape)
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    if (state.sticker.isNotBlank()) {
                        Text(
                            text = state.sticker,
                            fontSize = 22.sp,
                            modifier = Modifier.clickable { showDecorateSheet = true },
                        )
                    }
                }
            }

            // Tiêu đề không viền kiểu Google Keep, hiển thị đúng phông chữ của ghi chú
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
            ) {
                if (state.title.isEmpty()) {
                    Text(
                        text = stringResource(R.string.editor_title_hint),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = activeFontFamily,
                            fontSize = (24f * activeFontScale).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                }
                BasicTextField(
                    value = state.title,
                    onValueChange = vm::setTitle,
                    onTextLayout = { titleLayoutResult = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = activeFontFamily,
                        fontSize = (24f * activeFontScale).sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            if (isNotebookMode && paperPattern != PaperPattern.BLANK) {
                                val baselineY = titleLayoutResult?.getLineBaseline(0) ?: 24.dp.toPx()
                                drawNotebookTitleBaseline(
                                    darkTheme = darkTheme,
                                    baselineY = baselineY,
                                    leftExtendPx = 44.dp.toPx(),
                                    rightExtendPx = 20.dp.toPx(),
                                )
                            }
                        }
                        .testTag("editor_title_input"),
                )
            }

            // Thanh chip chọn phông chữ, màu nền, thẻ gắn và nhắc hẹn gọn ở phần đầu ghi chú
            if (!zenMode) {
                EditorQuickMetaRow(
                    fontLabel = activeFont.displayName,
                    notebook = state.notebook,
                    colorIndex = state.color,
                    wordCount = stats.words,
                    showStats = !state.isChecklist,
                    onPickFont = { showFontSheet = true },
                    onPickColor = { showColorSheet = true },
                    onPickNotebook = { showNotebookDialog = true },
                )
                Spacer(Modifier.height(6.dp))
                TagRow(
                    tags = state.tags,
                    onRemove = vm::removeTag,
                    onAdd = { showTagDialog = true },
                    suggestedTags = suggestedTags,
                    onAcceptSuggestedTag = vm::addTag,
                )
                val reminderAt = state.reminderAt
                if (reminderAt != null) {
                    Spacer(Modifier.height(8.dp))
                    ReminderBadge(
                        reminderAt = reminderAt,
                        repeatMode = state.reminderRepeat,
                        onClick = { showReminderDialog = true },
                    )
                }
                if (!state.isChecklist) {
                    Spacer(Modifier.height(6.dp))
                    MarkdownModeBanner(
                        mode = state.markdownMode,
                        detected = state.markdownDetected,
                        onSelectMode = vm::setMarkdownMode,
                        onConvertToRichText = vm::convertMarkdownToRichText,
                    )
                }
            }

            if (isRecordingAudio) {
                ActiveRecordingBanner(
                    recorder = voiceRecorder,
                    onStopSave = {
                        val saved = voiceRecorder.stopAndSave()
                        isRecordingAudio = false
                        if (saved != null) vm.addAttachment(saved)
                    },
                    onCancel = {
                        voiceRecorder.stopAndDiscard()
                        isRecordingAudio = false
                    },
                )
            }

            key(mediaRevision) {
                AttachmentGallery(
                    attachments = state.attachments,
                    onRemove = { item ->
                        vm.removeAttachment(item.id)
                        scope.launch(Dispatchers.IO) { AttachmentStorage.deleteFile(context, item.path) }
                    },
                    onEditDrawing = { item ->
                        scope.launch {
                            val loaded = withContext(Dispatchers.IO) {
                                AttachmentStorage.loadDrawingStrokes(context, item.path)
                            }
                            editingDrawingAttachment = item
                            editingDrawingData = loaded
                            showDrawingDialog = true
                        }
                    },
                )

                AudioAttachmentList(
                    attachments = state.attachments,
                    onRemove = { item ->
                        vm.removeAttachment(item.id)
                        scope.launch(Dispatchers.IO) { AttachmentStorage.deleteFile(context, item.path) }
                    },
                    onInsertTimestamp = if (!state.contentHidden && !state.isChecklist) {
                        { stamp ->
                            val inserted = " $stamp "
                            if (state.isMarkdownMode) {
                                val cur = state.body
                                val pos = bodyField.selection.start.coerceIn(0, cur.length)
                                val next = cur.substring(0, pos) + inserted + cur.substring(pos)
                                val nextCursor = (pos + inserted.length).coerceIn(0, next.length)
                                vm.updateMarkdownSource(next)
                                bodyField = TextFieldValue(next, TextRange(nextCursor))
                            } else {
                                applyEditResult(
                                    vm.insertSnippet(inserted, bodyField.selection.start, bodyField.selection.end),
                                )
                            }
                            Toast.makeText(
                                context,
                                context.getString(R.string.editor_audio_timestamp_added, stamp),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    } else {
                        null
                    },
                )
            }

            Spacer(Modifier.height(14.dp))

            if (state.isChecklist) {
                ChecklistEditor(
                    vm = vm,
                    fontFamily = activeFontFamily,
                    fontScale = activeFontScale,
                )
            } else if (state.markdownMode == MarkdownViewMode.RENDERED) {
                MarkdownPreviewPane(
                    markdown = state.body,
                    fontFamily = activeFontFamily,
                    fontScale = activeFontScale,
                    onToggleTaskLine = vm::toggleMarkdownTaskLine,
                    onSwitchToSource = { vm.setMarkdownMode(MarkdownViewMode.SOURCE) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 420.dp),
                )
            } else if (state.markdownMode == MarkdownViewMode.SOURCE) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    if (bodyField.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.editor_md_source_hint),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 24.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                    }
                    BasicTextField(
                        value = bodyField,
                        onValueChange = { new ->
                            bodyField = new
                            if (new.text != state.body) {
                                vm.updateMarkdownSource(new.text)
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 520.dp)
                            .testTag("editor_markdown_source_input"),
                    )
                }
            } else if (state.preview) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 420.dp)
                        .then(
                            if (isNotebookMode) {
                                Modifier.notebookPaper(
                                    pattern = paperPattern,
                                    darkTheme = darkTheme,
                                    showMarginLine = false,
                                    showBindingHoles = false,
                                    lineSpacingDp = (26f * activeFontScale).dp,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    RichDocumentPreview(
                        document = state.richDoc,
                        fontFamily = activeFontFamily,
                        sizeMultiplier = activeFontScale,
                        palette = stylePalette,
                        onToggleCheckbox = { pIdx -> vm.togglePreviewCheckbox(pIdx) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                // Trình soạn thảo Rich Text trực tiếp (WYSIWYG 1:1 theo từng đoạn văn)
                val accentColor = MaterialTheme.colorScheme.primary
                val quoteBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                val calloutFill = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                val codeBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                val dividerColor = MaterialTheme.colorScheme.outlineVariant
                val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    if (bodyField.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.editor_body_hint),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = activeFontFamily,
                                fontSize = (16f * activeFontScale).sp,
                                lineHeight = (26f * activeFontScale).sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                        )
                    }
                    BasicTextField(
                        value = bodyField,
                        onValueChange = { new ->
                            val prevText = bodyField.text
                            if (new.text != prevText) {
                                val res = vm.onRichTextChanged(
                                    newText = new.text,
                                    newSelStart = new.selection.start,
                                    newSelEnd = new.selection.end,
                                )
                                bodyField = TextFieldValue(
                                    text = res.document.text,
                                    selection = TextRange(res.selStart, res.selEnd),
                                    composition = if (res.document.text == new.text) new.composition else null,
                                )
                            } else {
                                bodyField = new
                                vm.syncTypingStyleFromCursor(new.selection.start, new.selection.end)
                            }
                        },
                        visualTransformation = visualTransformation,
                        onTextLayout = { bodyLayoutResult = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = activeFontFamily,
                            fontSize = (16f * activeFontScale).sp,
                            lineHeight = (26f * activeFontScale).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(accentColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 520.dp)
                            .drawBehind {
                                if (isNotebookMode && paperPattern != PaperPattern.BLANK) {
                                    drawNotebookAlignedLines(
                                        pattern = paperPattern,
                                        darkTheme = darkTheme,
                                        layout = bodyLayoutResult,
                                        lineStepPx = (26f * activeFontScale).sp.toPx(),
                                        leftExtendPx = 44.dp.toPx(),
                                        rightExtendPx = 20.dp.toPx(),
                                    )
                                }
                                val layout = bodyLayoutResult ?: return@drawBehind
                                drawParagraphDecorators(
                                    doc = state.richDoc,
                                    layout = layout,
                                    textMeasurer = textMeasurer,
                                    textColors = textColors,
                                    shadingColors = shadingColors,
                                    quoteBarColor = quoteBarColor,
                                    calloutFill = calloutFill,
                                    codeBg = codeBg,
                                    dividerColor = dividerColor,
                                    accentColor = accentColor,
                                    mutedColor = mutedColor,
                                )
                            }
                            .testTag("editor_body_input"),
                    )
                }
            }

            if (state.tables.isNotEmpty()) {
                TableBlockList(
                    tables = state.tables,
                    fontFamily = activeFontFamily,
                    onCellChange = vm::updateTableCell,
                    onAddRow = vm::addTableRow,
                    onRemoveRow = vm::removeTableRow,
                    onAddCol = vm::addTableColumn,
                    onRemoveCol = vm::removeTableColumn,
                    onToggleHeader = vm::toggleTableHeader,
                    onDeleteTable = vm::removeTable,
                    onInsertRowAt = vm::insertTableRowAt,
                    onInsertColAt = vm::insertTableColumnAt,
                    onSortCol = vm::sortTableByColumn,
                )
            }

            Spacer(Modifier.height(36.dp))
        }
        // Dải ruy băng đánh dấu trang ở góc trên phải
        if (state.bookmarkColor > 0) {
            NotebookRibbonTab(
                color = bookmarkRibbonColor(state.bookmarkColor, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 24.dp),
            )
        }
        // Thanh thoát chế độ tập trung Zen + Đồng hồ Pomodoro nổi kéo thả
        if (zenMode) {
            ZenFocusTimer(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp),
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .clickable { zenMode = false },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.88f),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Default.CloseFullscreen,
                        contentDescription = stringResource(R.string.editor_zen_exit),
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.editor_zen_exit_label, stats.words),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
            }
        }
        }
    }

    if (showFormatRibbon) {
        FormatRibbonSheet(
            typingStyle = state.typingStyle,
            currentParagraph = currentParagraphStyle,
            stats = stats,
            hasCopiedFormat = state.copiedStyle != null,
            onDismiss = { showFormatRibbon = false },
            onBold = { vm.toggleBold(bodyField.selection.start, bodyField.selection.end) },
            onItalic = { vm.toggleItalic(bodyField.selection.start, bodyField.selection.end) },
            onUnderline = { vm.toggleUnderline(bodyField.selection.start, bodyField.selection.end) },
            onStrike = { vm.toggleStrike(bodyField.selection.start, bodyField.selection.end) },
            onCode = { vm.toggleCode(bodyField.selection.start, bodyField.selection.end) },
            onSuperscript = { vm.toggleSuperscript(bodyField.selection.start, bodyField.selection.end) },
            onSubscript = { vm.toggleSubscript(bodyField.selection.start, bodyField.selection.end) },
            onSizeScale = { s -> vm.setFontSizeScale(s, bodyField.selection.start, bodyField.selection.end) },
            onSpanFont = { fk -> vm.setSpanFontKey(fk, bodyField.selection.start, bodyField.selection.end) },
            onLetterSpacing = { ls -> vm.setLetterSpacing(ls, bodyField.selection.start, bodyField.selection.end) },
            onCaseTransform = { mode ->
                applyEditResult(vm.transformCase(mode, bodyField.selection.start, bodyField.selection.end, locale))
            },
            onTextColor = { c -> vm.setTextColor(c, bodyField.selection.start, bodyField.selection.end) },
            onHighlightColor = { h -> vm.setHighlightColor(h, bodyField.selection.start, bodyField.selection.end) },
            onApplyPreset = { block, scale, bold, italic, color ->
                vm.applyQuickStylePreset(
                    blockType = block,
                    sizeScale = scale,
                    bold = bold,
                    italic = italic,
                    textColor = color,
                    selStart = bodyField.selection.start,
                    selEnd = bodyField.selection.end,
                )
            },
            onAlign = { a -> vm.setAlignment(a, bodyField.selection.start, bodyField.selection.end) },
            onIndent = { d -> vm.changeIndent(d, bodyField.selection.start, bodyField.selection.end) },
            onLineSpacing = { sp -> vm.setLineSpacing(sp, bodyField.selection.start, bodyField.selection.end) },
            onBlockType = { b -> vm.toggleBlockType(b, bodyField.selection.start, bodyField.selection.end) },
            onParagraphShading = { sc -> vm.setParagraphShading(sc, bodyField.selection.start, bodyField.selection.end) },
            onParagraphBorder = { bc -> vm.setParagraphLeftBorder(bc, bodyField.selection.start, bodyField.selection.end) },
            onDivider = { applyEditResult(vm.insertDivider(bodyField.selection.start)) },
            onInsertSnippet = { snippet ->
                applyEditResult(vm.insertSnippet(snippet, bodyField.selection.start, bodyField.selection.end))
            },
            onCopyFormat = { vm.copyFormat(bodyField.selection.start, bodyField.selection.end) },
            onOpenFind = { showFindBar = true },
            onClearSelectionFormat = { vm.clearFormatting(bodyField.selection.start, bodyField.selection.end) },
            onClearAllFormat = vm::clearAllFormatting,
        )
    }

    if (showColorSheet) {
        ModalBottomSheet(
            onDismissRequest = { showColorSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            ColorPickerGrid(
                selected = state.color,
                onSelect = { color ->
                    vm.setColor(color)
                    showColorSheet = false
                },
            )
        }
    }

    if (showFontSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.editor_font_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                FontPickerList(
                    selected = state.noteFont,
                    showSystemDefaultOption = true,
                    onSelectDefault = {
                        vm.setFontKey("")
                        showFontSheet = false
                    },
                    onSelect = { font ->
                        vm.setFontKey(font.name)
                        showFontSheet = false
                    },
                    modifier = Modifier.height(420.dp),
                )
            }
        }
    }

    if (showTagDialog) {
        TagDialog(
            onDismiss = { showTagDialog = false },
            onConfirm = { name ->
                vm.addTag(name)
                showTagDialog = false
            },
        )
    }

    if (showReminderDialog) {
        ReminderDialog(
            current = state.reminderAt,
            currentRepeat = state.reminderRepeat,
            onDismiss = { showReminderDialog = false },
            onPick = { millis, repeat ->
                vm.setReminder(millis, repeat)
                if (millis != null) ensureNotificationPermission(notificationPermission)
                showReminderDialog = false
            },
        )
    }

    if (showNotebookDialog) {
        NotebookDialog(
            current = state.notebook,
            existingNotebooks = existingNotebooks,
            onDismiss = { showNotebookDialog = false },
            onSelect = { nb ->
                vm.setNotebook(nb)
                showNotebookDialog = false
            },
        )
    }

    if (showDrawingDialog) {
        val targetEdit = editingDrawingAttachment
        DrawingDialog(
            paperBackground = canvasColor,
            initialDrawing = editingDrawingData,
            onDismiss = {
                showDrawingDialog = false
                editingDrawingAttachment = null
                editingDrawingData = null
            },
            onSave = { bitmap, strokesData ->
                showDrawingDialog = false
                editingDrawingAttachment = null
                editingDrawingData = null
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        val att = AttachmentStorage.saveDrawing(
                            context = context,
                            bitmap = bitmap,
                            strokesData = strokesData,
                            existingId = targetEdit?.id,
                        )
                        bitmap.recycle()
                        att
                    }
                    if (saved != null) {
                        if (targetEdit != null) vm.replaceAttachment(saved)
                        else vm.addAttachment(saved)
                    }
                }
            },
        )
    }

    if (showDecorateSheet) {
        DecorateSheet(
            washiTape = state.washiTape,
            bookmarkColor = state.bookmarkColor,
            sticker = state.sticker,
            onWashiTape = vm::setWashiTape,
            onBookmarkColor = vm::setBookmarkColor,
            onSticker = vm::setSticker,
            onDismiss = { showDecorateSheet = false },
        )
    }

    if (showBookReader) {
        BookReaderDialog(
            title = state.title,
            bodyText = if (state.isMarkdownMode) state.body else state.richDoc.text.ifBlank { bodyField.text },
            onDismiss = { showBookReader = false },
        )
    }

    if (showOutlineLinksSheet) {
        val headings = remember(state.richDoc) { NoteLinksHelper.extractHeadings(state.richDoc) }
        val outgoing = remember(plainBodyForAnalysis) { NoteLinksHelper.extractWikiLinks(plainBodyForAnalysis) }
        val backlinks = remember(state.id, state.title, candidates) {
            NoteLinksHelper.findBacklinks(state.id, state.title, candidates)
        }
        OutlineLinksSheet(
            headings = headings,
            outgoingLinks = outgoing,
            backlinks = backlinks,
            allCandidates = candidates,
            currentNoteId = state.id,
            currentTitle = state.title,
            currentPlainBody = plainBodyForAnalysis,
            onDismiss = { showOutlineLinksSheet = false },
            onJumpToHeading = { offset ->
                val clamped = offset.coerceIn(0, bodyField.text.length)
                bodyField = bodyField.copy(selection = TextRange(clamped, clamped))
            },
            onOpenNote = { targetId ->
                vm.save()
                onOpenLinkedNote(targetId)
            },
            onPeekNote = { target -> peekTarget = target },
            onCreateLinkedNote = { title ->
                vm.save()
                onCreateLinkedNote(title)
            },
            onInsertLinkText = { linkText ->
                if (state.isMarkdownMode) {
                    val cur = state.body
                    val pos = bodyField.selection.start.coerceIn(0, cur.length)
                    val next = cur.substring(0, pos) + linkText + cur.substring(pos)
                    val nextCursor = (pos + linkText.length).coerceIn(0, next.length)
                    vm.updateMarkdownSource(next)
                    bodyField = TextFieldValue(next, TextRange(nextCursor))
                } else {
                    applyEditResult(vm.insertSnippet(linkText, bodyField.selection.start, bodyField.selection.end))
                }
            },
        )
    }

    peekTarget?.let { target ->
        PeekLinkedNoteDialog(
            target = target,
            onDismiss = { peekTarget = null },
            onOpenFullNote = { targetId ->
                vm.save()
                onOpenLinkedNote(targetId)
            },
        )
    }

    if (showHistorySheet) {
        RevisionHistorySheet(
            revisions = revisions,
            currentPlainText = plainBodyForAnalysis,
            onDismiss = { showHistorySheet = false },
            onRestore = { rev ->
                vm.restoreRevision(rev)
                showHistorySheet = false
            },
        )
    }

    if (showSaveTemplateDialog) {
        SaveTemplateDialog(
            initialName = state.title,
            onDismiss = { showSaveTemplateDialog = false },
            onSave = { name ->
                vm.saveAsTemplate(name)
                showSaveTemplateDialog = false
            },
        )
    }

    if (showExportSheet) {
        val shareTitle = stringResource(R.string.editor_export_title)
        val exportErr = stringResource(R.string.editor_export_error)
        val cardBgInt = canvasColor.toArgb()
        val cardFgInt = MaterialTheme.colorScheme.onSurface.toArgb()
        ExportSheet(
            onDismiss = { showExportSheet = false },
            onExportPdf = {
                showExportSheet = false
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        NoteExporter.exportPdf(
                            context, state.title, state.richDoc, state.isChecklist, state.items, state.tables,
                            attachments = state.attachments,
                            noteFont = activeFont,
                        )
                    }
                    if (file != null) NoteExporter.shareFile(context, file, "application/pdf", shareTitle)
                    else Toast.makeText(context, exportErr, Toast.LENGTH_SHORT).show()
                }
            },
            onExportPng = {
                showExportSheet = false
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        NoteExporter.exportPngCard(
                            context, state.title, state.richDoc, state.isChecklist, state.items, state.tables,
                            backgroundColor = cardBgInt, textColor = cardFgInt,
                            attachments = state.attachments,
                            noteFont = activeFont,
                        )
                    }
                    if (file != null) NoteExporter.shareFile(context, file, "image/png", shareTitle)
                    else Toast.makeText(context, exportErr, Toast.LENGTH_SHORT).show()
                }
            },
            onExportMarkdown = {
                showExportSheet = false
                val md = if (state.isMarkdownMode) {
                    val trimmedTitle = state.title.trim()
                    if (trimmedTitle.isNotEmpty() && !state.body.trimStart().startsWith("# ")) {
                        "# $trimmedTitle\n\n${state.body}"
                    } else {
                        state.body
                    }
                } else {
                    NoteExportFormatter.toMarkdown(
                        state.title, state.richDoc, state.isChecklist, state.items, state.tables,
                    )
                }
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        NoteExporter.exportTextFile(context, state.title, md, "md")
                    }
                    if (file != null) NoteExporter.shareFile(context, file, "text/markdown", shareTitle)
                    else NoteExporter.sharePlainText(context, md, shareTitle)
                }
            },
            onExportTxt = {
                showExportSheet = false
                val txt = NoteExportFormatter.toPlainText(
                    state.title, state.richDoc, state.isChecklist, state.items, state.tables,
                )
                NoteExporter.sharePlainText(context, txt, shareTitle)
            },
        )
    }
}

private fun DrawScope.drawParagraphDecorators(
    doc: RichDocument,
    layout: TextLayoutResult,
    textMeasurer: TextMeasurer,
    textColors: List<Color>,
    shadingColors: List<Color>,
    quoteBarColor: Color,
    calloutFill: Color,
    codeBg: Color,
    dividerColor: Color,
    accentColor: Color,
    mutedColor: Color,
) {
    val text = doc.text
    var pIdx = 0
    var pStart = 0
    val markerStyle = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = accentColor,
    )
    while (pStart <= text.length) {
        val nl = text.indexOf('\n', pStart)
        val pEnd = if (nl < 0) text.length else nl
        val pStyle = doc.paragraphStyleAt(pIdx)

        if (pStart <= layout.layoutInput.text.length) {
            val safeStart = pStart.coerceIn(0, layout.layoutInput.text.length)
            val safeEnd = pEnd.coerceIn(safeStart, layout.layoutInput.text.length)
            val lineStartIdx = layout.getLineForOffset(safeStart)
            val lineEndIdx = layout.getLineForOffset(safeEnd)
            val top = layout.getLineTop(lineStartIdx)
            val bottom = layout.getLineBottom(lineEndIdx)
            val height = (bottom - top).coerceAtLeast(18f)
            val indentPx = (pStyle.indent * 20).dp.toPx()

            // 1. Tô nền đoạn (Shading kiểu Paint Bucket của Word)
            if (pStyle.shadingColor > 0) {
                val fill = shadingColors.getOrNull(pStyle.shadingColor) ?: Color.Transparent
                if (fill != Color.Transparent) {
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(indentPx - 4.dp.toPx(), top),
                        size = Size((size.width - indentPx + 8.dp.toPx()).coerceAtLeast(0f), height),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }

            // 2. Viền trái nhấn màu (Borders kiểu Word)
            if (pStyle.leftBorderColor > 0) {
                val border = textColors.getOrNull(pStyle.leftBorderColor)?.takeIf { it != Color.Unspecified }
                    ?: accentColor
                drawRoundRect(
                    color = border,
                    topLeft = Offset(indentPx, top + 2.dp.toPx()),
                    size = Size(3.dp.toPx(), height - 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }

            // 3. Trang trí theo loại khối đoạn văn
            when (pStyle.blockType) {
                RichBlockType.QUOTE -> {
                    drawRoundRect(
                        color = quoteBarColor,
                        topLeft = Offset(indentPx, top + 2.dp.toPx()),
                        size = Size(3.dp.toPx(), height - 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
                RichBlockType.CALLOUT_NOTE,
                RichBlockType.CALLOUT_TIP,
                RichBlockType.CALLOUT_WARN -> {
                    drawRoundRect(
                        color = calloutFill,
                        topLeft = Offset(indentPx - 4.dp.toPx(), top),
                        size = Size((size.width - indentPx + 8.dp.toPx()).coerceAtLeast(0f), height),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(indentPx - 4.dp.toPx(), top + 2.dp.toPx()),
                        size = Size(3.dp.toPx(), height - 4.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
                RichBlockType.CODE_BLOCK -> {
                    drawRoundRect(
                        color = codeBg,
                        topLeft = Offset(indentPx - 4.dp.toPx(), top),
                        size = Size((size.width - indentPx + 8.dp.toPx()).coerceAtLeast(0f), height),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
                RichBlockType.DIVIDER -> {
                    val midY = (top + bottom) / 2f
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                }
                RichBlockType.BULLET -> {
                    val cx = indentPx + 6.dp.toPx()
                    val cy = top + 12.dp.toPx()
                    if (pStyle.indent % 2 == 1) {
                        drawCircle(
                            color = accentColor,
                            radius = 2.6.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.4.dp.toPx()),
                        )
                    } else {
                        drawCircle(
                            color = accentColor,
                            radius = 2.6.dp.toPx(),
                            center = Offset(cx, cy),
                        )
                    }
                }
                RichBlockType.NUMBERED -> {
                    val num = RichEditorEngine.numberedIndexAt(doc, pIdx)
                    val measured = textMeasurer.measure("$num.", style = markerStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(indentPx, top + 3.dp.toPx()),
                    )
                }
                RichBlockType.CHECK_OFF -> {
                    val boxSize = 15.dp.toPx()
                    drawRoundRect(
                        color = mutedColor,
                        topLeft = Offset(indentPx + 2.dp.toPx(), top + 4.dp.toPx()),
                        size = Size(boxSize, boxSize),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
                RichBlockType.CHECK_ON -> {
                    val bx = indentPx + 2.dp.toPx()
                    val by = top + 4.dp.toPx()
                    val boxSize = 15.dp.toPx()
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(bx, by),
                        size = Size(boxSize, boxSize),
                        cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                    )
                    val checkPath = Path().apply {
                        moveTo(bx + boxSize * 0.24f, by + boxSize * 0.52f)
                        lineTo(bx + boxSize * 0.44f, by + boxSize * 0.72f)
                        lineTo(bx + boxSize * 0.78f, by + boxSize * 0.30f)
                    }
                    drawPath(
                        path = checkPath,
                        color = Color.White,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
                RichBlockType.BODY,
                RichBlockType.H1,
                RichBlockType.H2,
                RichBlockType.H3 -> Unit
            }
        }
        if (nl < 0) break
        pStart = nl + 1
        pIdx++
    }
}

@Composable
private fun EditorQuickMetaRow(
    fontLabel: String,
    notebook: String,
    colorIndex: Int,
    wordCount: Int,
    showStats: Boolean,
    onPickFont: () -> Unit,
    onPickColor: () -> Unit,
    onPickNotebook: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onPickFont)
                .testTag("pick_font_button"),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.FontDownload,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = fontLabel,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onPickColor)
                .testTag("pick_color_button"),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(noteContainerColor(colorIndex)),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, noteBorderColor(colorIndex)),
                    ) {}
                }
                Spacer(Modifier.width(5.dp))
                Icon(
                    Icons.Default.Palette,
                    contentDescription = stringResource(R.string.editor_color_sheet_title),
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (notebook.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onPickNotebook),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = notebook,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (showStats) {
            Text(
                text = stringResource(R.string.editor_word_count, wordCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReminderBadge(
    reminderAt: Long,
    repeatMode: RepeatMode = RepeatMode.NONE,
    onClick: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val formatted = formatTime(reminderAt, locale)
    val base = if (reminderAt <= System.currentTimeMillis()) {
        stringResource(R.string.editor_reminder_passed, formatted)
    } else {
        formatted
    }
    val text = if (repeatMode != RepeatMode.NONE) {
        "$base • ${repeatModeLabel(repeatMode)}"
    } else {
        base
    }
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.editor_reminder_line, text),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

private fun ensureNotificationPermission(
    launcher: androidx.activity.result.ActivityResultLauncher<String>,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
}
