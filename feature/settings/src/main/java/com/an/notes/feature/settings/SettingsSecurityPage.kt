package com.an.notes.feature.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.security.BiometricGate

/** Trang con: Bảo mật, khoá ứng dụng, mã PIN dự phòng & cam kết mã hoá ngoại tuyến. */
@Composable
fun SettingsSecurityPage(
    appLockEnabled: Boolean,
    hasAppPin: Boolean,
    onToggleAppLock: (Boolean) -> Unit,
    onOpenPinDialog: () -> Unit,
    onClearAppPin: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val lockUnavailableMsg = stringResource(R.string.settings_app_lock_unavailable)
    val isProtected = appLockEnabled || hasAppPin

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Thẻ trạng thái bảo vệ nổi bật
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = if (isProtected) scheme.primaryContainer.copy(alpha = 0.55f) else scheme.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = if (isProtected) scheme.primary.copy(alpha = 0.4f) else scheme.outlineVariant.copy(alpha = 0.6f),
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isProtected) scheme.primary else scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isProtected) Icons.Default.VerifiedUser else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isProtected) scheme.onPrimary else scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (appLockEnabled) R.string.settings_security_status_on else R.string.settings_security_status_off,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (appLockEnabled) R.string.settings_security_status_on_desc else R.string.settings_security_status_off_desc,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }

        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.Lock,
                text = stringResource(R.string.settings_section_security),
            )
            SwitchRow(
                title = stringResource(R.string.settings_app_lock_title),
                description = stringResource(R.string.settings_app_lock_desc),
                checked = appLockEnabled,
                onCheckedChange = { enable ->
                    if (enable && !BiometricGate.isAvailable(context) && !hasAppPin) {
                        Toast.makeText(context, lockUnavailableMsg, Toast.LENGTH_LONG).show()
                    } else {
                        onToggleAppLock(enable)
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Default.Pin,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_app_pin_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(R.string.settings_app_pin_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onOpenPinDialog,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_set_pin_button"),
                ) {
                    Text(
                        stringResource(
                            if (hasAppPin) R.string.settings_app_pin_change else R.string.settings_app_pin_set,
                        ),
                    )
                }
                if (hasAppPin) {
                    OutlinedButton(
                        onClick = onClearAppPin,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_clear_pin_button"),
                    ) {
                        Text(stringResource(R.string.settings_app_pin_remove))
                    }
                }
            }
        }

        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.Shield,
                text = stringResource(R.string.settings_section_privacy),
            )
            Bullet(stringResource(R.string.settings_privacy_2))
            Bullet(stringResource(R.string.settings_privacy_3))
        }
    }
}
