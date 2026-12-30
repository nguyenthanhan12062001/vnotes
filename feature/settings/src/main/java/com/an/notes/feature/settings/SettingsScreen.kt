package com.an.notes.feature.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.text.asString

/**
 * Màn hình cài đặt.
 *
 * Lưu ý bảo mật:
 *  - Xuất dữ liệu dùng SAF (CreateDocument) nên app không cần quyền ghi bộ nhớ.
 *  - Nhập dữ liệu dùng SAF (OpenDocument) và mọi field được làm sạch trong
 *    Transfer trước khi ghi database.
 *  - Tên tệp xuất là hằng số, không lấy từ dữ liệu người dùng.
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
    val snackbarHostState = remember { SnackbarHostState() }

    // Cụm mật khẩu người dùng nhập trong hộp thoại; null = xuất/nhập JSON thuần.
    var pendingPhrase by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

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
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
        ) {
            // ---------- Giao diện ----------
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
            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = stringResource(R.string.settings_dynamic_color),
                description = stringResource(R.string.settings_dynamic_color_desc),
                checked = dynamicColor,
                onCheckedChange = vm::setDynamicColor,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // ---------- Ngôn ngữ ----------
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

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // ---------- Dữ liệu ----------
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { exportLauncher.launch(EXPORT_FILE_NAME) },
                    enabled = !vm.busy,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.Default.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.settings_export))
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(IMPORT_MIME_TYPES) },
                    enabled = !vm.busy,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        Icons.Default.FileDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.settings_import))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // ---------- Quyền riêng tư ----------
            SectionTitle(
                icon = Icons.Default.Info,
                text = stringResource(R.string.settings_section_privacy),
            )
            Bullet(stringResource(R.string.settings_privacy_1))
            Bullet(stringResource(R.string.settings_privacy_2))
            Bullet(stringResource(R.string.settings_privacy_3))
            Bullet(stringResource(R.string.settings_privacy_4))

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // ---------- Giới thiệu ----------
            SectionTitle(
                icon = Icons.Default.Info,
                text = stringResource(R.string.settings_section_about),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.settings_about_open),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_about_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onAbout) {
                    Text(stringResource(CoreR.string.action_more))
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Tên tệp xuất: hằng số, không bao giờ lấy từ dữ liệu người dùng. */
private const val EXPORT_FILE_NAME = "vnotes-backup.json"

private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")
