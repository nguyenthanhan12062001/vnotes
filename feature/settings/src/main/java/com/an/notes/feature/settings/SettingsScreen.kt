package com.an.notes.feature.settings

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.data.transfer.ImportConflictMode
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.rich.FontPickerList
import com.an.notes.core.ui.text.asString
import com.an.notes.core.ui.theme.LocalIsDarkTheme
import java.text.DateFormat
import java.util.Date

private enum class SettingsRoute {
    HOME,
    APPEARANCE,
    LAYOUT,
    SECURITY,
    DATA,
    STORAGE,
}

/**
 * Màn hình Cài đặt gọn gàng theo kiến trúc Hub + trang con (M3 grouped cards).
 * Tránh dồn toàn bộ tuỳ chọn thành một danh sách cuộn dài rối mắt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: SettingsViewModel,
    onBack: () -> Unit,
    onAbout: () -> Unit,
) {
    val context = LocalContext.current
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by vm.dynamicColor.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val defaultFont by vm.defaultFont.collectAsStateWithLifecycle()
    val appStyle by vm.appStyle.collectAsStateWithLifecycle()
    val paperPattern by vm.paperPattern.collectAsStateWithLifecycle()
    val appLockEnabled by vm.appLockEnabled.collectAsStateWithLifecycle()
    val pageFlipSound by vm.pageFlipSound.collectAsStateWithLifecycle()
    val bottomDockStyle by vm.bottomDockStyle.collectAsStateWithLifecycle()
    val accentTheme by vm.accentTheme.collectAsStateWithLifecycle()
    val trashAutoPurgeDays by vm.trashAutoPurgeDays.collectAsStateWithLifecycle()
    val autoBackupTreeUri by vm.autoBackupTreeUri.collectAsStateWithLifecycle()
    val autoBackupLastAt by vm.autoBackupLastAt.collectAsStateWithLifecycle()
    val hasAppPin by vm.hasAppPin.collectAsStateWithLifecycle()
    val cardDensity by vm.cardDensity.collectAsStateWithLifecycle()
    val cardCornerStyle by vm.cardCornerStyle.collectAsStateWithLifecycle()
    val showDashboard by vm.showDashboard.collectAsStateWithLifecycle()
    val insights by vm.insights.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.refreshInsights(context) }

    var currentRoute by remember { mutableStateOf(SettingsRoute.HOME) }
    var pendingPhrase by remember { mutableStateOf<String?>(null) }
    var pendingConflictMode by remember { mutableStateOf(ImportConflictMode.KEEP_BOTH) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showZipExportDialog by remember { mutableStateOf(false) }
    var showZipImportDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val navigateBack: () -> Unit = {
        if (currentRoute == SettingsRoute.HOME) onBack() else currentRoute = SettingsRoute.HOME
    }
    BackHandler(onBack = navigateBack)

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) vm.export(context, uri, pendingPhrase) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) vm.inspectBackup(context, uri, isZip = false, phrase = pendingPhrase) }
    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> if (uri != null) vm.exportZip(context, uri, pendingPhrase) }
    val importZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) vm.inspectBackup(context, uri, isZip = true, phrase = pendingPhrase) }
    val autoBackupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            vm.setAutoBackupTreeUri(uri.toString())
        }
    }

    val messageText = vm.message?.asString()
    LaunchedEffect(vm.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            vm.clearMessage()
        }
    }

    if (showExportDialog) {
        PassphraseDialog(
            title = stringResource(R.string.settings_passphrase_export_title),
            description = stringResource(R.string.settings_passphrase_export_desc),
            confirmLabel = stringResource(R.string.settings_passphrase_continue),
            onDismiss = { showExportDialog = false },
            onConfirm = { value ->
                pendingPhrase = value.ifEmpty { null }
                showExportDialog = false
                exportLauncher.launch(EXPORT_FILE_NAME)
            },
        )
    }
    if (showImportDialog) {
        PassphraseDialog(
            title = stringResource(R.string.settings_passphrase_import_title),
            description = stringResource(R.string.settings_passphrase_import_desc),
            confirmLabel = stringResource(R.string.settings_passphrase_continue),
            onDismiss = { showImportDialog = false },
            onConfirm = { value ->
                pendingPhrase = value.ifEmpty { null }
                showImportDialog = false
                importLauncher.launch(IMPORT_MIME_TYPES)
            },
        )
    }
    if (showZipExportDialog) {
        PassphraseDialog(
            title = stringResource(R.string.settings_passphrase_export_title),
            description = stringResource(R.string.settings_backup_zip_desc),
            confirmLabel = stringResource(R.string.settings_passphrase_continue),
            onDismiss = { showZipExportDialog = false },
            onConfirm = { value ->
                pendingPhrase = value.ifEmpty { null }
                showZipExportDialog = false
                exportZipLauncher.launch(EXPORT_ZIP_FILE_NAME)
            },
        )
    }
    if (showZipImportDialog) {
        PassphraseDialog(
            title = stringResource(R.string.settings_passphrase_import_title),
            description = stringResource(R.string.settings_passphrase_import_desc),
            confirmLabel = stringResource(R.string.settings_passphrase_continue),
            onDismiss = { showZipImportDialog = false },
            onConfirm = { value ->
                pendingPhrase = value.ifEmpty { null }
                showZipImportDialog = false
                importZipLauncher.launch(IMPORT_ZIP_MIME_TYPES)
            },
        )
    }
    vm.pendingBackupPreview?.let { preview ->
        val summary = preview.summary
        AlertDialog(
            onDismissRequest = vm::dismissBackupPreview,
            title = { Text(stringResource(R.string.settings_backup_preview_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.settings_backup_preview_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Bullet(
                        stringResource(
                            R.string.settings_backup_preview_format,
                            if (summary.isZipBundle) ".vnotes (ZIP)" else "JSON",
                        ),
                    )
                    Bullet(stringResource(R.string.settings_backup_preview_notes, summary.noteCount))
                    if (summary.isZipBundle || summary.notebookCount > 0 || summary.templateCount > 0 || summary.attachmentCount > 0) {
                        Bullet(
                            stringResource(
                                R.string.settings_backup_preview_notebooks,
                                summary.notebookCount,
                                summary.templateCount,
                                summary.attachmentCount,
                            ),
                        )
                    }
                    if (summary.exportedAt > 0L) {
                        val dateStr = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(summary.exportedAt))
                        Bullet(stringResource(R.string.settings_backup_preview_updated, dateStr))
                    }
                    if (summary.isEncrypted) {
                        Bullet(stringResource(R.string.settings_backup_preview_encrypted))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val phrase = pendingPhrase
                    vm.dismissBackupPreview()
                    if (preview.isZip) {
                        vm.importBackup(context, preview.uri, phrase, pendingConflictMode)
                    } else {
                        vm.import(context, preview.uri, phrase, pendingConflictMode)
                    }
                    pendingPhrase = null
                }) {
                    Text(stringResource(R.string.settings_backup_preview_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    vm.dismissBackupPreview()
                    pendingPhrase = null
                }) {
                    Text(stringResource(CoreR.string.action_cancel))
                }
            },
        )
    }
    if (showPinDialog) {
        AppPinSetupDialog(
            onDismiss = { showPinDialog = false },
            onSave = { pin -> vm.setAppPin(pin) },
        )
    }
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.settings_language_picker_title)) },
            text = {
                Column {
                    listOf(
                        AppLanguage.SYSTEM to R.string.settings_language_system,
                        AppLanguage.ENGLISH to R.string.settings_language_english,
                        AppLanguage.VIETNAMESE to R.string.settings_language_vietnamese,
                    ).forEach { (lang, labelRes) ->
                        ChoiceRow(
                            label = stringResource(labelRes),
                            selected = language == lang,
                            onSelect = {
                                vm.setLanguage(lang)
                                showLanguageDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(stringResource(CoreR.string.action_cancel))
                }
            },
        )
    }
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            icon = { Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.settings_privacy_dialog_title)) },
            text = {
                Column {
                    Bullet(stringResource(R.string.settings_privacy_1))
                    Bullet(stringResource(R.string.settings_privacy_2))
                    Bullet(stringResource(R.string.settings_privacy_3))
                    Bullet(stringResource(R.string.settings_privacy_4))
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.settings_privacy_close))
                }
            },
        )
    }

    val topTitle = when (currentRoute) {
        SettingsRoute.HOME -> stringResource(R.string.settings_title)
        SettingsRoute.APPEARANCE -> stringResource(R.string.settings_nav_appearance)
        SettingsRoute.LAYOUT -> stringResource(R.string.settings_nav_layout)
        SettingsRoute.SECURITY -> stringResource(R.string.settings_section_security)
        SettingsRoute.DATA -> stringResource(R.string.settings_nav_backup)
        SettingsRoute.STORAGE -> stringResource(R.string.settings_nav_storage)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = topTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(CoreR.string.action_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val offset = { full: Int -> if (forward) full / 6 else -full / 6 }
                    (fadeIn(tween(200)) + slideInHorizontally(tween(220), offset)) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { full -> if (forward) -full / 8 else full / 8 })
                },
                label = "settings_route",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
            ) { route ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (route) {
                        SettingsRoute.HOME -> SettingsHomePage(
                            insights = insights,
                            themeMode = themeMode,
                            dynamicColor = dynamicColor,
                            accentTheme = accentTheme,
                            appStyle = appStyle,
                            paperPattern = paperPattern,
                            bottomDockStyle = bottomDockStyle,
                            defaultFont = defaultFont,
                            language = language,
                            appLockEnabled = appLockEnabled,
                            hasAppPin = hasAppPin,
                            autoBackupTreeUri = autoBackupTreeUri,
                            onOpenAppearance = { currentRoute = SettingsRoute.APPEARANCE },
                            onOpenLayout = { currentRoute = SettingsRoute.LAYOUT },
                            onOpenFontPicker = { showFontSheet = true },
                            onOpenLanguageDialog = { showLanguageDialog = true },
                            onOpenSecurity = { currentRoute = SettingsRoute.SECURITY },
                            onOpenBackup = { currentRoute = SettingsRoute.DATA },
                            onOpenStorage = { currentRoute = SettingsRoute.STORAGE },
                            onOpenPrivacyDialog = { showPrivacyDialog = true },
                            onAbout = onAbout,
                        )
                        SettingsRoute.APPEARANCE -> SettingsAppearancePage(
                            themeMode = themeMode,
                            dynamicColor = dynamicColor,
                            accentTheme = accentTheme,
                            isDark = isDark,
                            appStyle = appStyle,
                            paperPattern = paperPattern,
                            bottomDockStyle = bottomDockStyle,
                            defaultFont = defaultFont,
                            onSelectThemeMode = vm::setThemeMode,
                            onToggleDynamicColor = vm::setDynamicColor,
                            onSelectAccentTheme = vm::setAccentTheme,
                        )
                        SettingsRoute.LAYOUT -> SettingsLayoutPage(
                            appStyle = appStyle,
                            paperPattern = paperPattern,
                            pageFlipSound = pageFlipSound,
                            cardDensity = cardDensity,
                            cardCornerStyle = cardCornerStyle,
                            showDashboard = showDashboard,
                            bottomDockStyle = bottomDockStyle,
                            defaultFont = defaultFont,
                            isDark = isDark,
                            onSelectAppStyle = vm::setAppStyle,
                            onSelectPaperPattern = vm::setPaperPattern,
                            onTogglePageFlipSound = vm::setPageFlipSound,
                            onSelectDensity = vm::setCardDensity,
                            onSelectCorner = vm::setCardCornerStyle,
                            onToggleDashboard = vm::setShowDashboard,
                            onSelectBottomDockStyle = vm::setBottomDockStyle,
                        )
                        SettingsRoute.SECURITY -> SettingsSecurityPage(
                            appLockEnabled = appLockEnabled,
                            hasAppPin = hasAppPin,
                            onToggleAppLock = vm::setAppLockEnabled,
                            onOpenPinDialog = { showPinDialog = true },
                            onClearAppPin = vm::clearAppPin,
                        )
                        SettingsRoute.DATA -> SettingsDataPage(
                            busy = vm.busy,
                            pendingConflictMode = pendingConflictMode,
                            autoBackupTreeUri = autoBackupTreeUri,
                            autoBackupLastAt = autoBackupLastAt,
                            trashAutoPurgeDays = trashAutoPurgeDays,
                            onSelectConflictMode = { pendingConflictMode = it },
                            onExportZip = { showZipExportDialog = true },
                            onImportZip = { showZipImportDialog = true },
                            onExportJson = { showExportDialog = true },
                            onImportJson = { showImportDialog = true },
                            onPickAutoBackupFolder = { autoBackupFolderLauncher.launch(null) },
                            onRunAutoBackupNow = { vm.runAutoBackupNow(context) },
                            onClearAutoBackup = { vm.setAutoBackupTreeUri("") },
                            onSelectTrashPurgeDays = vm::setTrashAutoPurgeDays,
                        )
                        SettingsRoute.STORAGE -> SettingsGroupCard {
                            InsightsCardContent(
                                insights = insights,
                                busy = vm.busy,
                                onCleanOrphans = { vm.cleanOrphanFiles(context) },
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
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
                    text = stringResource(R.string.settings_section_font),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                FontPickerList(
                    selected = defaultFont,
                    onSelect = { font ->
                        vm.setDefaultFont(font)
                        showFontSheet = false
                    },
                    modifier = Modifier.height(440.dp),
                )
            }
        }
    }
}

private const val EXPORT_FILE_NAME = "vnotes-backup.json"
private const val EXPORT_ZIP_FILE_NAME = "vnotes-backup.vnotes"

private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")
private val IMPORT_ZIP_MIME_TYPES = arrayOf("application/zip", "application/octet-stream", "application/json", "text/plain", "*/*")
