package com.safekey.authenticator.ui.screens

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.security.BackupEncryptionLevel
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.IosSectionFooter
import com.safekey.authenticator.ui.components.SettingLinkRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.iosPalette
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Settings → Security → Security level.
 *
 * One slider per write path, because the right trade-off differs: a scheduled
 * backup is restored on whatever phone is at hand, while a one-off file export
 * can be deliberately written for a stronger phone. Restoring never reads
 * these settings — the parameters stored in the file are the only input.
 *
 * Every level is selectable regardless of this phone's heap. The warning at
 * the top states the risk; a level that cannot allocate fails with the normal
 * memory error instead of being hidden from the user.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityLevelScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val highest = BackupEncryptionLevel.HIGH
    val palette = iosPalette
    var showMemoryDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SimpleTopBar(title = stringResource(R.string.security_level_title), onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.security_level_memory_warning),
                style = MaterialTheme.typography.bodySmall,
                color = palette.destructive,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
            )

            LevelSection(
                title = stringResource(R.string.security_level_export),
                stored = BackupEncryptionLevel.fromId(settings.backupKdfExportLevel),
                highest = highest,
                onChange = { vm.setBackupExportLevel(it.id) }
            )
            LevelSection(
                title = stringResource(R.string.security_level_webdav),
                stored = BackupEncryptionLevel.fromId(settings.backupKdfWebDavLevel),
                highest = highest,
                onChange = { vm.setBackupWebDavLevel(it.id) }
            )
            LevelSection(
                title = stringResource(R.string.security_level_autobackup),
                stored = BackupEncryptionLevel.fromId(settings.backupKdfAutoLevel),
                highest = highest,
                onChange = { vm.setBackupAutoLevel(it.id) }
            )

            IosGroupedCard {
                SettingLinkRow(
                    icon = AppIcons.Info,
                    title = stringResource(R.string.security_level_memory_link),
                    value = "",
                    onClick = { showMemoryDialog = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            IosSectionFooter(text = stringResource(R.string.backup_kdf_note))
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showMemoryDialog) {
        MemoryUsageDialog(onDismiss = { showMemoryDialog = false })
    }
}

/**
 * Fallback when the OEM build has no reachable Running-services screen:
 * the same numbers, read from ActivityManager once a second.
 */
@Composable
private fun MemoryUsageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val snapshot by produceState(initialValue = readMemory(context), context) {
        while (true) {
            value = readMemory(context)
            delay(1_000)
        }
    }
    IosAlertDialog(
        title = stringResource(R.string.memory_dialog_title),
        onDismissRequest = onDismiss,
        dismissOnClickOutside = true,
        dismissOnBackPress = true,
        actions = listOf(
            IosDialogAction(
                label = stringResource(R.string.close),
                bold = true,
                onClick = onDismiss
            )
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                stringResource(R.string.memory_total, formatBytes(snapshot.totalBytes)),
                style = MaterialTheme.typography.bodyMedium,
                color = iosPalette.secondaryLabel
            )
            Text(
                stringResource(R.string.memory_available, formatBytes(snapshot.availableBytes)),
                style = MaterialTheme.typography.bodyMedium,
                color = iosPalette.secondaryLabel
            )
            Text(
                stringResource(
                    R.string.memory_app_heap,
                    formatBytes(snapshot.heapUsedBytes),
                    formatBytes(snapshot.heapLimitBytes)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = iosPalette.secondaryLabel
            )
        }
    }
}

private data class MemorySnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val heapUsedBytes: Long,
    val heapLimitBytes: Long
)

private fun readMemory(context: Context): MemorySnapshot {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val info = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(info)
    val runtime = Runtime.getRuntime()
    return MemorySnapshot(
        totalBytes = info.totalMem,
        availableBytes = info.availMem,
        heapUsedBytes = runtime.totalMemory() - runtime.freeMemory(),
        heapLimitBytes = runtime.maxMemory()
    )
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> String.format(Locale.US, "%.1f GB", bytes / 1024.0 / 1024 / 1024)
    else -> String.format(Locale.US, "%.0f MB", bytes / 1024.0 / 1024)
}

@Composable
private fun LevelSection(
    title: String,
    stored: BackupEncryptionLevel,
    highest: BackupEncryptionLevel,
    onChange: (BackupEncryptionLevel) -> Unit
) {
    // Stored values are always one of the enum entries; no clamping by RAM.
    val selected = stored
    val palette = iosPalette

    IosGroupedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.label)
                Text(
                    text = backupLevelName(selected),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
            }
            if (highest.ordinal > 0) {
                Slider(
                    value = selected.ordinal.toFloat(),
                    onValueChange = { raw ->
                        val level = BackupEncryptionLevel.entries[
                            raw.roundToInt().coerceIn(0, highest.ordinal)
                        ]
                        if (level != stored) onChange(level)
                    },
                    valueRange = 0f..highest.ordinal.toFloat(),
                    steps = (highest.ordinal - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.fill
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BackupEncryptionLevel.entries.take(highest.ordinal + 1).forEach { level ->
                        Text(
                            text = backupLevelName(level),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (level == selected) palette.accent
                            else palette.secondaryLabel
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.security_level_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
            }
        }
    }
}

/** Localised tier name, shared by every screen that shows a level. */
@Composable
fun backupLevelName(level: BackupEncryptionLevel): String = stringResource(
    when (level) {
        BackupEncryptionLevel.STANDARD -> R.string.backup_kdf_level_standard
        BackupEncryptionLevel.MEDIUM -> R.string.backup_kdf_level_medium
        BackupEncryptionLevel.HIGH -> R.string.backup_kdf_level_high
    }
)
