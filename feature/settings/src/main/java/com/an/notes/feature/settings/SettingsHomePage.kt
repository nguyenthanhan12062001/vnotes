package com.an.notes.feature.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.AppFonts

private data class SettingsSearchEntry(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val keywords: String,
    val badgeText: String? = null,
    val testTag: String? = null,
    val onClick: () -> Unit,
)

/** Trang chính (Hub) của Cài đặt với 3 nhóm rõ ràng và thẻ tóm tắt nhanh. */
@Composable
fun SettingsHomePage(
    insights: InsightsSnapshot,
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    accentTheme: AccentTheme,
    appStyle: AppStyle,
    paperPattern: PaperPattern,
    bottomDockStyle: BottomDockStyle,
    defaultFont: NoteFont,
    language: AppLanguage,
    appLockEnabled: Boolean,
    hasAppPin: Boolean,
    autoBackupTreeUri: String,
    onOpenAppearance: () -> Unit,
    onOpenLayout: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onOpenLanguageDialog: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenPrivacyDialog: () -> Unit,
    onAbout: () -> Unit,
) {
    val themeLabel = when (themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_short_system)
        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_short_light)
        ThemeMode.DARK -> stringResource(R.string.settings_theme_short_dark)
        ThemeMode.AMOLED -> stringResource(R.string.settings_theme_short_amoled)
        ThemeMode.SEPIA -> stringResource(R.string.settings_theme_short_sepia)
    }
    val accentLabel = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        stringResource(R.string.settings_dynamic_color)
    } else {
        when (accentTheme) {
            AccentTheme.DEFAULT -> stringResource(R.string.settings_accent_default)
            AccentTheme.OCEAN -> stringResource(R.string.settings_accent_ocean)
            AccentTheme.FOREST -> stringResource(R.string.settings_accent_forest)
            AccentTheme.CHERRY -> stringResource(R.string.settings_accent_cherry)
            AccentTheme.AMBER -> stringResource(R.string.settings_accent_amber)
            AccentTheme.LAVENDER -> stringResource(R.string.settings_accent_lavender)
        }
    }
    val styleLabel = if (appStyle == AppStyle.NOTEBOOK) {
        "${stringResource(R.string.settings_style_short_notebook)} • ${paperPatternLabel(paperPattern)}"
    } else {
        stringResource(R.string.settings_style_short_modern)
    }
    val dockLabel = if (bottomDockStyle == BottomDockStyle.FLOATING_DOCK) {
        stringResource(R.string.settings_dock_short_floating)
    } else {
        stringResource(R.string.settings_dock_short_classic)
    }
    val languageLabel = when (language) {
        AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
        AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
        AppLanguage.VIETNAMESE -> stringResource(R.string.settings_language_vietnamese)
    }
    val backupSummary = stringResource(
        if (autoBackupTreeUri.isNotBlank()) R.string.settings_backup_summary_auto else R.string.settings_backup_summary_manual,
    )
    val storageSummary = if (insights.orphanCount > 0) {
        stringResource(
            R.string.settings_storage_summary_orphans,
            formatBytes(insights.attachmentSizeBytes),
            insights.orphanCount,
        )
    } else {
        stringResource(
            R.string.settings_storage_summary_clean,
            formatBytes(insights.attachmentSizeBytes),
        )
    }

    var searchQuery by remember { mutableStateOf("") }
    val appearanceTitle = stringResource(R.string.settings_nav_appearance)
    val layoutTitle = stringResource(R.string.settings_nav_layout)
    val fontTitle = stringResource(R.string.settings_nav_font)
    val languageTitle = stringResource(R.string.settings_section_language)
    val securityTitle = stringResource(R.string.settings_section_security)
    val securitySub = stringResource(R.string.settings_security_temp_disabled_summary)
    val securityBadge = stringResource(R.string.settings_security_temp_disabled_badge)
    val backupTitle = stringResource(R.string.settings_nav_backup)
    val storageTitle = stringResource(R.string.settings_nav_storage)
    val privacyTitle = stringResource(R.string.settings_section_privacy)
    val privacySub = stringResource(R.string.settings_nav_privacy_summary)
    val aboutTitle = stringResource(R.string.settings_about_open)
    val aboutSub = stringResource(R.string.settings_about_desc)

    val allEntries = remember(
        themeLabel,
        accentLabel,
        styleLabel,
        dockLabel,
        defaultFont,
        languageLabel,
        backupSummary,
        storageSummary,
    ) {
        listOf(
            SettingsSearchEntry(
                icon = Icons.Default.Palette,
                title = appearanceTitle,
                subtitle = "$themeLabel • $accentLabel",
                keywords = "theme dark light amoled sepia accent dynamic color mau sac giao dien sang toi",
                testTag = "settings_nav_appearance",
                onClick = onOpenAppearance,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.DashboardCustomize,
                title = layoutTitle,
                subtitle = "$styleLabel • $dockLabel",
                keywords = "layout notebook paper pattern kraft vintage dock floating bento dashboard corner density bo cuc so tay giay",
                testTag = "settings_nav_layout",
                onClick = onOpenLayout,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.FontDownload,
                title = fontTitle,
                subtitle = defaultFont.displayName,
                keywords = "font typography text chu phong chu",
                testTag = "settings_font_picker_button",
                onClick = onOpenFontPicker,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.Language,
                title = languageTitle,
                subtitle = languageLabel,
                keywords = "language vietnamese english tieng viet anh ngon ngu",
                testTag = "settings_nav_language",
                onClick = onOpenLanguageDialog,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.Lock,
                title = securityTitle,
                subtitle = securitySub,
                keywords = "security lock pin biometric aes bao mat khoa ma pin",
                badgeText = securityBadge,
                testTag = "settings_nav_security",
                onClick = onOpenSecurity,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.CloudDone,
                title = backupTitle,
                subtitle = backupSummary,
                keywords = "backup restore export import zip json vnotes trash purge saf sao luu khoi phuc thung rac",
                testTag = "settings_nav_backup",
                onClick = onOpenBackup,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.PieChart,
                title = storageTitle,
                subtitle = storageSummary,
                keywords = "storage insights orphan clean words notes streak dung luong thong ke don rac",
                testTag = "settings_nav_storage",
                onClick = onOpenStorage,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.Shield,
                title = privacyTitle,
                subtitle = privacySub,
                keywords = "privacy offline permissions quyen rieng tu ngoai tuyen",
                testTag = "settings_nav_privacy",
                onClick = onOpenPrivacyDialog,
            ),
            SettingsSearchEntry(
                icon = Icons.Default.Info,
                title = aboutTitle,
                subtitle = aboutSub,
                keywords = "about version license opensource gioi thieu phien ban",
                testTag = "settings_nav_about",
                onClick = onAbout,
            ),
        )
    }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(stringResource(R.string.settings_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(CoreR.string.action_close))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_search_input"),
    )

    val normQuery = SearchKey.normalize(searchQuery)
    if (normQuery.isNotEmpty()) {
        val matched = allEntries.filter { entry ->
            SearchKey.normalize("${entry.title} ${entry.subtitle} ${entry.keywords}").contains(normQuery)
        }
        if (matched.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
            )
        } else {
            SettingsGroupCard(innerPaddingVertical = true) {
                matched.forEachIndexed { idx, entry ->
                    SettingsNavRow(
                        icon = entry.icon,
                        title = entry.title,
                        subtitle = entry.subtitle,
                        badgeText = entry.badgeText,
                        onClick = entry.onClick,
                        testTag = entry.testTag,
                    )
                    if (idx < matched.lastIndex) SettingsInsetDivider()
                }
            }
        }
        return
    }

    QuickPulseCard(insights = insights, onClick = onOpenStorage)

    SettingsGroupHeader(stringResource(R.string.settings_group_personalize))
    SettingsGroupCard(innerPaddingVertical = true) {
        SettingsNavRow(
            icon = Icons.Default.Palette,
            title = stringResource(R.string.settings_nav_appearance),
            subtitle = "$themeLabel • $accentLabel",
            onClick = onOpenAppearance,
            testTag = "settings_nav_appearance",
        )
        SettingsInsetDivider()
        SettingsNavRow(
            icon = Icons.Default.DashboardCustomize,
            title = stringResource(R.string.settings_nav_layout),
            subtitle = "$styleLabel • $dockLabel",
            onClick = onOpenLayout,
            testTag = "settings_nav_layout",
        )
        SettingsInsetDivider()
        SettingsNavRow(
            icon = Icons.Default.FontDownload,
            title = stringResource(R.string.settings_nav_font),
            subtitle = defaultFont.displayName,
            subtitleFontFamily = AppFonts.fontFamily(defaultFont),
            onClick = onOpenFontPicker,
            testTag = "settings_font_picker_button",
        )
        SettingsInsetDivider()
        SettingsNavRow(
            icon = Icons.Default.Language,
            title = stringResource(R.string.settings_section_language),
            subtitle = languageLabel,
            onClick = onOpenLanguageDialog,
            testTag = "settings_nav_language",
        )
    }

    SettingsGroupHeader(stringResource(R.string.settings_group_security_data))
    SettingsGroupCard(innerPaddingVertical = true) {
        SettingsNavRow(
            icon = Icons.Default.Lock,
            title = stringResource(R.string.settings_section_security),
            subtitle = stringResource(R.string.settings_security_temp_disabled_summary),
            badgeText = stringResource(R.string.settings_security_temp_disabled_badge),
            onClick = onOpenSecurity,
            testTag = "settings_nav_security",
        )
        SettingsInsetDivider()
        SettingsNavRow(
            icon = Icons.Default.CloudDone,
            title = stringResource(R.string.settings_nav_backup),
            subtitle = backupSummary,
            onClick = onOpenBackup,
            testTag = "settings_nav_backup",
        )
        SettingsInsetDivider()
        SettingsNavRow(
            icon = Icons.Default.PieChart,
            title = stringResource(R.string.settings_nav_storage),
            subtitle = storageSummary,
            onClick = onOpenStorage,
            testTag = "settings_nav_storage",
        )
    }

    SettingsGroupHeader(stringResource(R.string.settings_group_info))
    SettingsGroupCard(innerPaddingVertical = true) {
        SettingsNavRow(
            icon = Icons.Default.Shield,
            title = stringResource(R.string.settings_section_privacy),
            subtitle = stringResource(R.string.settings_nav_privacy_summary),
            onClick = onOpenPrivacyDialog,
            testTag = "settings_nav_privacy",
        )
        SettingsInsetDivider()
        SettingsNavRow(
            icon = Icons.Default.Info,
            title = stringResource(R.string.settings_about_open),
            subtitle = stringResource(R.string.settings_about_desc),
            onClick = onAbout,
            testTag = "settings_nav_about",
        )
    }
}

@Composable
private fun QuickPulseCard(
    insights: InsightsSnapshot,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = scheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.2f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PulseStat(value = insights.totalNotes.toString(), label = stringResource(R.string.settings_insights_notes))
            PulseDivider()
            PulseStat(value = insights.totalWords.toString(), label = stringResource(R.string.settings_insights_words))
            PulseDivider()
            PulseStat(
                value = stringResource(R.string.settings_insights_streak_days, insights.writingStreakDays),
                label = stringResource(R.string.settings_insights_streak),
            )
        }
    }
}

@Composable
private fun PulseStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun PulseDivider() {
    Surface(
        modifier = Modifier
            .width(1.dp)
            .height(28.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    ) {}
}

@Composable
internal fun AppPinSetupDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Boolean,
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_app_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_app_pin_desc),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it.isDigit() }.take(12)
                        pinError = false
                    },
                    label = { Text(stringResource(R.string.settings_app_pin_label)) },
                    singleLine = true,
                    isError = pinError,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.testTag("settings_pin_input"),
                )
                if (pinError) {
                    Text(
                        text = stringResource(R.string.settings_app_pin_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (onSave(pinInput)) onDismiss() else pinError = true
                },
                modifier = Modifier.testTag("settings_pin_save_button"),
            ) {
                Text(stringResource(CoreR.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreR.string.action_cancel))
            }
        },
    )
}
