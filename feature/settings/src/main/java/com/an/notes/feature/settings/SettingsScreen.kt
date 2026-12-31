package com.an.notes.feature.settings

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ViewAgenda
import android.widget.Toast
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.data.security.BiometricGate
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.rich.FontPickerList
import com.an.notes.core.ui.text.asString
import com.an.notes.core.ui.theme.AppFonts
import com.an.notes.core.ui.theme.LocalIsDarkTheme
import com.an.notes.core.ui.theme.PaperPatternPreview

/**
 * Màn hình cài đặt hiện đại dạng thẻ nhóm (grouped tonal cards), hỗ trợ chọn
 * phông chữ tiếng Việt mặc định kèm xem trước trực tiếp (gồm 5 phông viết tay).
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
    val isDark = LocalIsDarkTheme.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingPhrase by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) vm.export(context, uri, pendingPhrase) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) vm.import(context, uri, pendingPhrase) }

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

    BackHandler(onBack = onBack)

    val messageText = vm.message?.asString()
    LaunchedEffect(vm.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            vm.clearMessage()
        }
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
                        stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ---------- Giao diện ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.Palette,
                    text = stringResource(R.string.settings_section_appearance),
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_theme_system),
                    selected = themeMode == ThemeMode.SYSTEM,
                    onSelect = { vm.setThemeMode(ThemeMode.SYSTEM) },
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_theme_light),
                    selected = themeMode == ThemeMode.LIGHT,
                    onSelect = { vm.setThemeMode(ThemeMode.LIGHT) },
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_theme_dark),
                    selected = themeMode == ThemeMode.DARK,
                    onSelect = { vm.setThemeMode(ThemeMode.DARK) },
                )
                Spacer(Modifier.height(6.dp))
                val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val dynamicActive = dynamicColor && supportsDynamicColor
                SwitchRow(
                    title = stringResource(R.string.settings_dynamic_color),
                    description = stringResource(
                        if (supportsDynamicColor) {
                            R.string.settings_dynamic_color_desc
                        } else {
                            R.string.settings_dynamic_color_unsupported
                        },
                    ),
                    checked = dynamicActive,
                    enabled = supportsDynamicColor,
                    onCheckedChange = vm::setDynamicColor,
                )
                Spacer(Modifier.height(10.dp))
                AccentThemeSelector(
                    selected = accentTheme,
                    dynamicColorActive = dynamicActive,
                    darkTheme = isDark,
                    onSelect = vm::setAccentTheme,
                )
                Spacer(Modifier.height(12.dp))
                ThemeLivePreviewCard(
                    darkTheme = isDark,
                    appStyle = appStyle,
                    paperPattern = paperPattern,
                    bottomDockStyle = bottomDockStyle,
                    defaultFont = defaultFont,
                )
            }

            // ---------- Phong cách: Hiện đại vs Sổ tay giấy ngoài đời thật ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.MenuBook,
                    text = stringResource(R.string.settings_section_app_style),
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_style_modern),
                    selected = appStyle == AppStyle.MODERN,
                    onSelect = { vm.setAppStyle(AppStyle.MODERN) },
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_style_notebook),
                    selected = appStyle == AppStyle.NOTEBOOK,
                    onSelect = { vm.setAppStyle(AppStyle.NOTEBOOK) },
                )
                if (appStyle == AppStyle.NOTEBOOK) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_paper_pattern_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PaperPattern.entries.forEach { pattern ->
                            val selected = paperPattern == pattern
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { vm.setPaperPattern(pattern) }
                                    .padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                PaperPatternPreview(
                                    pattern = pattern,
                                    darkTheme = isDark,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = when (pattern) {
                                        PaperPattern.RULED -> stringResource(R.string.settings_paper_ruled)
                                        PaperPattern.GRID -> stringResource(R.string.settings_paper_grid)
                                        PaperPattern.DOTTED -> stringResource(R.string.settings_paper_dotted)
                                        PaperPattern.BLANK -> stringResource(R.string.settings_paper_blank)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        title = stringResource(R.string.settings_page_flip_sound),
                        description = stringResource(R.string.settings_page_flip_sound_desc),
                        checked = pageFlipSound,
                        onCheckedChange = vm::setPageFlipSound,
                    )
                }
            }

            // ---------- Thanh công cụ dưới đáy (Mặc định vs Nổi viên thuốc + Speed Dial) ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.ViewAgenda,
                    text = stringResource(R.string.settings_section_bottom_dock),
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_dock_classic),
                    selected = bottomDockStyle == BottomDockStyle.CLASSIC,
                    onSelect = { vm.setBottomDockStyle(BottomDockStyle.CLASSIC) },
                )
                Text(
                    text = stringResource(R.string.settings_dock_classic_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 36.dp, bottom = 8.dp),
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_dock_floating),
                    selected = bottomDockStyle == BottomDockStyle.FLOATING_DOCK,
                    onSelect = { vm.setBottomDockStyle(BottomDockStyle.FLOATING_DOCK) },
                )
                Text(
                    text = stringResource(R.string.settings_dock_floating_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 36.dp),
                )
            }

            // ---------- Khoá ứng dụng ----------
            val lockUnavailableMsg = stringResource(R.string.settings_app_lock_unavailable)
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.Lock,
                    text = stringResource(R.string.settings_section_security),
                )
                SwitchRow(
                    title = stringResource(R.string.settings_app_lock_title),
                    description = stringResource(R.string.settings_app_lock_desc),
                    checked = appLockEnabled,
                    onCheckedChange = { enable ->
                        if (enable && !BiometricGate.isAvailable(context)) {
                            Toast.makeText(context, lockUnavailableMsg, Toast.LENGTH_LONG).show()
                        } else {
                            vm.setAppLockEnabled(enable)
                        }
                    },
                )
            }

            // ---------- Phông chữ tiếng Việt & viết tay ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.FontDownload,
                    text = stringResource(R.string.settings_section_font),
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showFontSheet = true }
                        .testTag("settings_font_picker_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = defaultFont.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(CoreR.string.font_preview_sample),
                                fontFamily = AppFonts.fontFamily(defaultFont),
                                fontSize = (15f * AppFonts.sizeMultiplier(defaultFont)).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ---------- Ngôn ngữ ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.Language,
                    text = stringResource(R.string.settings_section_language),
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_language_system),
                    selected = language == AppLanguage.SYSTEM,
                    onSelect = { vm.setLanguage(AppLanguage.SYSTEM) },
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_language_english),
                    selected = language == AppLanguage.ENGLISH,
                    onSelect = { vm.setLanguage(AppLanguage.ENGLISH) },
                )
                ChoiceRow(
                    label = stringResource(R.string.settings_language_vietnamese),
                    selected = language == AppLanguage.VIETNAMESE,
                    onSelect = { vm.setLanguage(AppLanguage.VIETNAMESE) },
                )
            }

            // ---------- Dữ liệu ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.Shield,
                    text = stringResource(R.string.settings_section_data),
                )
                Text(
                    text = stringResource(R.string.settings_data_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = { showExportDialog = true },
                        enabled = !vm.busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Default.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_export))
                    }
                    FilledTonalButton(
                        onClick = { showImportDialog = true },
                        enabled = !vm.busy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Default.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_import))
                    }
                }
            }

            // ---------- Quyền riêng tư ----------
            SettingsCard {
                SectionTitle(
                    icon = Icons.Default.Shield,
                    text = stringResource(R.string.settings_section_privacy),
                )
                Bullet(stringResource(R.string.settings_privacy_1))
                Bullet(stringResource(R.string.settings_privacy_2))
                Bullet(stringResource(R.string.settings_privacy_3))
                Bullet(stringResource(R.string.settings_privacy_4))
            }

            // ---------- Giới thiệu ----------
            SettingsCard(onClick = onAbout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.settings_about_open),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.settings_about_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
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

@Composable
private fun SettingsCard(
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

private const val EXPORT_FILE_NAME = "vnotes-backup.json"

private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")
