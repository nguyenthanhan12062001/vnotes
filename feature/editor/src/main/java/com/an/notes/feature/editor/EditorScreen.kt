package com.an.notes.feature.editor

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.text.FormatAction
import com.an.notes.core.common.text.MarkdownEditing
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.security.BiometricGate
import com.an.notes.core.ui.security.SecureScreenEffect
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.locale.LocalHostActivity
import com.an.notes.core.ui.markdown.markdownToAnnotatedString
import com.an.notes.core.ui.text.asString

/**
 * Màn hình soạn thảo.
 *
 * Mọi text hiển thị lấy từ resource để đổi ngôn ngữ runtime; ViewModel chỉ
 * giữ dữ liệu, không giữ chuỗi đã dịch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    vm: EditorViewModel,
    onBack: () -> Unit,
) {
    val state = vm.state
    val context = LocalContext.current
    // LocalContext có thể là ContextImpl đã override locale (không phải Activity),
    // nên không cast được sang FragmentActivity; LocalHostActivity giữ Activity gốc
    // để BiometricPrompt vẫn hoạt động sau khi đổi ngôn ngữ.
    val activity = LocalHostActivity.current

    var showTagDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Vùng chọn của ô nội dung. Chỉ giữ ở lớp UI để thanh định dạng biết chèn
    // vào đâu; ViewModel vẫn chỉ giữ String thuần.
    var bodyField by remember {
        mutableStateOf(TextFieldValue(state.body, TextRange(state.body.length)))
    }
    if (bodyField.text != state.body) {
        bodyField = TextFieldValue(state.body, TextRange(state.body.length))
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Người dùng từ chối vẫn giữ nhắc hẹn, chỉ không có thông báo. */ }

    val messageText = state.message?.asString()
    val unlockTitle = stringResource(R.string.editor_unlock_prompt_title)
    val unlockSubtitle = stringResource(R.string.editor_unlock_prompt_subtitle)
    val authUnavailable = stringResource(R.string.editor_error_auth_unavailable)
    val needLockScreen = stringResource(R.string.editor_error_need_lock_screen)

    BackHandler {
        vm.save()
        onBack()
    }

    // Ghi chú đang khoá vừa được mở khoá: chặn chụp màn hình và ảnh Recents.
    SecureScreenEffect(enabled = state.locked && !state.contentHidden)

    LaunchedEffect(state.message) {
        if (messageText != null) {
            Toast.makeText(context, messageText, Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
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
            onSuccess = { vm.unlockNote() },
            onUnavailable = { authError = authUnavailable },
            onError = { authError = it },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (state.isNew) R.string.editor_title_new else R.string.editor_title_edit,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        vm.save()
                        onBack()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreR.string.action_back),
                        )
                    }
                },
                actions = {
                    EditorTopBarActions(
                        state = state,
                        onTogglePreview = vm::togglePreview,
                        onTogglePin = vm::togglePinned,
                        onToggleFavorite = vm::toggleFavorite,
                        onToggleArchive = vm::toggleArchived,
                        onToggleType = {
                            vm.setType(
                                if (state.isChecklist) {
                                    NoteEntity.TYPE_TEXT
                                } else {
                                    NoteEntity.TYPE_CHECKLIST
                                },
                            )
                        },
                        onAddReminder = { showReminderDialog = true },
                        onLock = {
                            if (BiometricGate.isAvailable(context)) {
                                vm.lockNote()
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
                    )
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (state.contentHidden) {
                LockedPlaceholder(error = authError, onUnlock = { unlockWithAuth() })
                return@Column
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = vm::setTitle,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.editor_title_hint)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            )

            Spacer(Modifier.height(10.dp))
            ColorRow(selected = state.color, onSelect = vm::setColor)
            Spacer(Modifier.height(12.dp))

            if (state.isChecklist) {
                ChecklistEditor(vm)
            } else if (state.preview) {
                MarkdownPreview(body = state.body)
            } else {
                FormatToolbar(
                    onAction = { action: FormatAction ->
                        val current = bodyField
                        val result = MarkdownEditing.apply(
                            text = current.text,
                            selStart = current.selection.start,
                            selEnd = current.selection.end,
                            action = action,
                        )
                        bodyField = TextFieldValue(
                            text = result.text,
                            selection = TextRange(result.selectionStart, result.selectionEnd),
                        )
                        vm.setBody(result.text)
                    },
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bodyField,
                    onValueChange = { new ->
                        bodyField = new
                        vm.setBody(new.text)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.editor_body_hint)) },
                    minLines = 8,
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
            }

            Spacer(Modifier.height(14.dp))
            TagRow(tags = state.tags, onRemove = vm::removeTag, onAdd = { showTagDialog = true })

            val reminderAt = state.reminderAt
            if (reminderAt != null) {
                Spacer(Modifier.height(10.dp))
                ReminderLine(reminderAt = reminderAt)
            }

            Spacer(Modifier.height(48.dp))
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
            onDismiss = { showReminderDialog = false },
            onPick = { millis ->
                vm.setReminder(millis)
                if (millis != null) ensureNotificationPermission(notificationPermission)
                showReminderDialog = false
            },
        )
    }
}

/** Xem trước Markdown: chỉ SpanStyle trên AnnotatedString, không WebView/HTML. */
@Composable
private fun MarkdownPreview(body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = markdownToAnnotatedString(
                source = body,
                codeBackground = MaterialTheme.colorScheme.surface,
            ),
            modifier = Modifier.padding(14.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun ReminderLine(reminderAt: Long) {
    val configuration = LocalConfiguration.current
    val locale = configuration.locales[0]
    val formatted = formatTime(reminderAt, locale)
    val text = if (reminderAt <= System.currentTimeMillis()) {
        stringResource(R.string.editor_reminder_passed, formatted)
    } else {
        formatted
    }
    Text(
        text = stringResource(R.string.editor_reminder_line, text),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

private fun ensureNotificationPermission(
    launcher: androidx.activity.result.ActivityResultLauncher<String>,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
}
