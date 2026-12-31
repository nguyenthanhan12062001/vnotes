package com.an.notes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SyncLock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.transfer.ImportConflictMode
import java.text.DateFormat
import java.util.Date

/** Trang con: Sao lưu đầy đủ (.vnotes), tự sao lưu cục bộ SAF, JSON & tự dọn thùng rác. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDataPage(
    busy: Boolean,
    pendingConflictMode: ImportConflictMode,
    autoBackupTreeUri: String,
    autoBackupLastAt: Long,
    trashAutoPurgeDays: Int,
    onSelectConflictMode: (ImportConflictMode) -> Unit,
    onExportZip: () -> Unit,
    onImportZip: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onPickAutoBackupFolder: () -> Unit,
    onRunAutoBackupNow: () -> Unit,
    onClearAutoBackup: () -> Unit,
    onSelectTrashPurgeDays: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Thẻ 1: Sao lưu đầy đủ (.vnotes ZIP)
        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.FolderZip,
                text = stringResource(R.string.settings_section_data),
            )
            Text(
                text = stringResource(R.string.settings_backup_zip_desc),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onExportZip,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_zip_button"),
                ) {
                    Icon(Icons.Default.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_backup_zip_export),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalButton(
                    onClick = onImportZip,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("import_zip_button"),
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.settings_backup_zip_import),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_backup_conflict_label),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    ImportConflictMode.KEEP_BOTH to R.string.settings_conflict_keep_both,
                    ImportConflictMode.SKIP_DUPLICATES to R.string.settings_conflict_skip,
                    ImportConflictMode.UPDATE_NEWER to R.string.settings_conflict_update,
                ).forEach { (mode, labelRes) ->
                    FilterChip(
                        selected = pendingConflictMode == mode,
                        onClick = { onSelectConflictMode(mode) },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        // Thẻ 2: Tự sao lưu cục bộ hằng ngày (SAF)
        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.SyncLock,
                text = stringResource(R.string.settings_auto_backup_title),
            )
            Text(
                text = stringResource(R.string.settings_auto_backup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            val lastBackupLabel = if (autoBackupLastAt > 0L) {
                stringResource(
                    R.string.settings_auto_backup_last,
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(autoBackupLastAt)),
                )
            } else {
                stringResource(R.string.settings_auto_backup_never)
            }
            Text(
                text = lastBackupLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = scheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilledTonalButton(
                    onClick = onPickAutoBackupFolder,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pick_auto_backup_folder_button"),
                ) {
                    Text(stringResource(R.string.settings_auto_backup_pick))
                }
                if (autoBackupTreeUri.isNotBlank()) {
                    FilledTonalButton(
                        onClick = onRunAutoBackupNow,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("run_auto_backup_now_button"),
                    ) {
                        Text(stringResource(R.string.settings_auto_backup_now))
                    }
                    OutlinedButton(
                        onClick = onClearAutoBackup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.settings_auto_backup_clear))
                    }
                }
            }
        }

        // Thẻ 3: Xuất / nhập JSON thuần
        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.FileUpload,
                text = stringResource(R.string.settings_json_section_title),
            )
            Text(
                text = stringResource(R.string.settings_data_desc),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onExportJson,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_export))
                }
                OutlinedButton(
                    onClick = onImportJson,
                    enabled = !busy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_import))
                }
            }
        }

        // Thẻ 4: Tự động dọn thùng rác
        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.DeleteSweep,
                text = stringResource(R.string.settings_trash_purge_title),
            )
            Text(
                text = stringResource(R.string.settings_trash_purge_desc),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(0, 7, 14, 30, 60).forEach { days ->
                    FilterChip(
                        selected = trashAutoPurgeDays == days,
                        onClick = { onSelectTrashPurgeDays(days) },
                        label = {
                            Text(
                                if (days == 0) {
                                    stringResource(R.string.settings_trash_purge_off)
                                } else {
                                    stringResource(R.string.settings_trash_purge_days, days)
                                },
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}
