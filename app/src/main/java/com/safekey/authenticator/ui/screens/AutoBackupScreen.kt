package com.safekey.authenticator.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.backup.AutoBackupRunner
import com.safekey.authenticator.backup.AutoBackupScheduler
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.network.LocalNetworkAccess
import com.safekey.authenticator.notify.BackupNotifier
import com.safekey.authenticator.network.LocalNetworkPermissionException
import com.safekey.authenticator.ui.components.AdaptiveTrailingRow
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.LocalNetworkPermissionGate
import com.safekey.authenticator.ui.components.rememberLocalNetworkPermissionRequest
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Scheduled automatic backup: pick a target (WebDAV server or the phone's
 * Download/Osmium folder), an interval in days and a time of day. The time of
 * day is wall-clock time on this device, and the next run plus the last result
 * are shown with the device's own timezone label (see
 * [com.safekey.authenticator.backup.AutoBackupScheduler.zoneLabel]).
 *
 * The backup itself runs unattended in [com.safekey.authenticator.backup.AutoBackupWorker]
 * — the export password is stored encrypted with the Android Keystore key
 * when the user enables this feature.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoBackupScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val webDavConfig by vm.webDavConfig.collectAsState()
    val backupRunning by vm.autoBackupRunning.collectAsState()
    val backupOutcome by vm.autoBackupOutcome.collectAsState()
    val scope = rememberCoroutineScope()
    val requestLocalNetwork = rememberLocalNetworkPermissionRequest {
        vm.showToast(LocalNetworkAccess.deniedMessage(context))
    }

    fun withWebDavPermission(action: () -> Unit) {
        val config = webDavConfig ?: return
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    LocalNetworkAccess.checkWebDav(context, config.baseUrl)
                }
                action()
            } catch (_: LocalNetworkPermissionException) {
                requestLocalNetwork(action)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                vm.showToast(e.message ?: context.getString(R.string.webdav_error_url))
            }
        }
    }

    var showTargetDialog by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showKeepDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var pendingEnableAfterPassword by remember { mutableStateOf(false) }

    // Arm a schedule on entry without replacing a run that is already in
    // flight. Only a real change to the schedule (the user moved the time,
    // interval or switch) is allowed to reschedule with REPLACE; the old
    // unconditional call cancelled an in-flight worker the moment this page
    // was opened, leaving its attempt marker behind as a phantom "未完成".
    var scheduleArmed by remember { mutableStateOf(false) }
    LaunchedEffect(
        settings.autoBackupEnabled,
        settings.autoBackupHour,
        settings.autoBackupMinute,
        settings.autoBackupIntervalDays
    ) {
        if (scheduleArmed) {
            AutoBackupScheduler.schedule(context, settings)
        } else {
            scheduleArmed = true
            AutoBackupScheduler.ensureScheduled(context, settings)
        }
    }

    // Android 8/9 needs WRITE_EXTERNAL_STORAGE for the public folder.
    // The permission result arrives asynchronously, so the "enable auto-backup"
    // intent started before the request has to be resumed from the callback —
    // without it the switch just snapped back on Android 8/9 and nothing ran.
    var enableAfterPermission by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = enableAfterPermission
        enableAfterPermission = false
        if (granted && pending) vm.setAutoBackupEnabled(true)
    }

    fun hasLegacyPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED

    fun needsLegacyPermission(): Boolean =
        Build.VERSION.SDK_INT <= 28 &&
            settings.autoBackupTarget == AppSettings.AUTO_BACKUP_TARGET_LOCAL

    fun continueEnable() {
        var target = settings.autoBackupTarget
        if (target == AppSettings.AUTO_BACKUP_TARGET_WEBDAV && webDavConfig == null) {
            // No WebDAV server configured — fall back to local backups instead
            // of blocking the user (the target picker greys WebDAV out anyway).
            vm.setAutoBackupTarget(AppSettings.AUTO_BACKUP_TARGET_LOCAL)
            vm.showToast(context.getString(R.string.auto_backup_fallback_local))
            target = AppSettings.AUTO_BACKUP_TARGET_LOCAL
        }
        if (Build.VERSION.SDK_INT <= 28 &&
            target == AppSettings.AUTO_BACKUP_TARGET_LOCAL &&
            !hasLegacyPermission()
        ) {
            enableAfterPermission = true
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        if (target == AppSettings.AUTO_BACKUP_TARGET_WEBDAV) {
            withWebDavPermission { vm.setAutoBackupEnabled(true) }
        } else {
            vm.setAutoBackupEnabled(true)
        }
    }

    fun onToggleEnable(enable: Boolean) {
        if (!enable) {
            vm.setAutoBackupEnabled(false)
            return
        }
        if (!settings.autoBackupPasswordSet) {
            pendingEnableAfterPassword = true
            showPasswordDialog = true
            return
        }
        continueEnable()
    }

    fun onRunNow() {
        if (!settings.autoBackupPasswordSet) {
            vm.showToast(context.getString(R.string.auto_backup_need_password))
            showPasswordDialog = true
            return
        }
        if (settings.autoBackupTarget == AppSettings.AUTO_BACKUP_TARGET_WEBDAV &&
            webDavConfig == null
        ) {
            vm.setAutoBackupTarget(AppSettings.AUTO_BACKUP_TARGET_LOCAL)
            vm.showToast(context.getString(R.string.auto_backup_fallback_local))
        }
        if (backupRunning) return
        // Runs the backup in this process (not through WorkManager): the
        // outcome — file name on success, the real reason on failure — comes
        // back to the screen instead of vanishing into a scheduler queue.
        val start = { vm.runAutoBackupNow() }
        if (settings.autoBackupTarget == AppSettings.AUTO_BACKUP_TARGET_WEBDAV && webDavConfig != null) {
            withWebDavPermission(start)
        } else {
            start()
        }
    }

    /** Human-readable label for a skip/error code recorded by the runner. */
    fun reasonLabel(reason: String): String = when (reason) {
        "NO_PASSWORD" -> context.getString(R.string.auto_backup_password_missing)
        "NO_SERVER" -> context.getString(R.string.auto_backup_webdav_not_configured)
        "LOCAL_NETWORK_PERMISSION" ->
            context.getString(R.string.local_network_permission_desc)
        else -> reason
    }

    fun outcomeText(outcome: AutoBackupRunner.Outcome): String = when (outcome) {
        is AutoBackupRunner.Outcome.Success ->
            if (outcome.serverUrl == null) {
                context.getString(R.string.auto_backup_saved_local, outcome.fileName)
            } else {
                context.getString(
                    R.string.auto_backup_saved_webdav, outcome.serverUrl, outcome.fileName
                )
            }
        is AutoBackupRunner.Outcome.Skipped ->
            context.getString(R.string.auto_backup_skipped_toast, reasonLabel(outcome.reason))
        is AutoBackupRunner.Outcome.Failed ->
            context.getString(R.string.auto_backup_failed_toast, outcome.reason)
    }

    // Announce the finished run once — the screen may already be gone, so the
    // toast (app-level, shown by MainActivity) is the reliable channel.
    LaunchedEffect(backupOutcome) {
        backupOutcome?.let { vm.showToast(outcomeText(it)) }
    }

    fun formatDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        fmt.timeZone = TimeZone.getTimeZone(ZoneId.systemDefault())
        return fmt.format(Date(millis))
    }

    // ---- background-activity status (battery optimization exemption)
    fun isBgAllowed(): Boolean {
        val pm = context.getSystemService(PowerManager::class.java)
        return pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    var bgAllowed by remember { mutableStateOf(isBgAllowed()) }
    // Mirrors the *system* state: the preference can be on while Android still
    // refuses to show anything, which must never look like "notifications on".
    fun notificationsAllowed(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context, "android.permission.POST_NOTIFICATIONS"
            ) == PackageManager.PERMISSION_GRANTED)
    var notifyAllowed by remember { mutableStateOf(notificationsAllowed()) }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifyAllowed = notificationsAllowed()
        if (granted) {
            vm.setAutoBackupNotify(true)
        } else {
            vm.showToast(context.getString(R.string.auto_backup_notify_blocked))
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Refresh after the user returns from the system dialog.
                bgAllowed = isBgAllowed()
                notifyAllowed = notificationsAllowed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestBackgroundActivity() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        intent.data = Uri.parse("package:${context.packageName}")
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Some ROMs hide the direct dialog — fall back to the settings list
            try {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
                vm.showToast(context.getString(R.string.auto_backup_bg_denied))
            }
        }
    }

    val nextRun = if (settings.autoBackupEnabled) {
        AutoBackupScheduler.nextRunMillis(
            now = System.currentTimeMillis(),
            hour = settings.autoBackupHour,
            minute = settings.autoBackupMinute,
            intervalDays = settings.autoBackupIntervalDays
        )
    } else null

    val timePickerState = remember(
        settings.autoBackupHour, settings.autoBackupMinute
    ) {
        TimePickerState(
            initialHour = settings.autoBackupHour,
            initialMinute = settings.autoBackupMinute,
            is24Hour = true
        )
    }

    Scaffold(
        topBar = { SimpleTopBar(title = stringResource(R.string.auto_backup_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            // Beta badge + mandatory system-permission warning. Scheduled
            // backups rely on the system scheduler, which OEM battery
            // policies may freeze unless the user whitelists the app.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, top = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.auto_backup_beta_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.auto_backup_permission_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
            )

            AdaptiveTrailingRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                trailing = {
                    if (!bgAllowed) {
                        TextButton(onClick = { requestBackgroundActivity() }) {
                            Text(stringResource(R.string.auto_backup_grant_button))
                        }
                    }
                }
            ) {
                Text(
                    text = stringResource(
                        if (bgAllowed) R.string.auto_backup_bg_granted
                        else R.string.auto_backup_bg_denied
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bgAllowed) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SettingRow(
                icon = AppIcons.Timer,
                title = stringResource(R.string.auto_backup_title),
                description = stringResource(R.string.auto_backup_desc),
                trailing = {
                    Switch(
                        checked = settings.autoBackupEnabled,
                        onCheckedChange = { onToggleEnable(it) }
                    )
                }
            )

            if (settings.autoBackupEnabled) {
                SettingRow(
                    icon = AppIcons.Dns,
                    title = stringResource(R.string.auto_backup_target_label),
                    trailing = {
                        Text(
                            text = when (settings.autoBackupTarget) {
                                AppSettings.AUTO_BACKUP_TARGET_LOCAL ->
                                    stringResource(R.string.auto_backup_target_local)
                                else ->
                                    stringResource(R.string.auto_backup_target_webdav)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showTargetDialog = true }
                )

                SettingRow(
                    icon = AppIcons.Timer,
                    title = stringResource(R.string.auto_backup_interval_label),
                    trailing = {
                        Text(
                            text = if (settings.autoBackupIntervalDays <= 1)
                                stringResource(R.string.auto_backup_interval_day)
                            else
                                stringResource(
                                    R.string.auto_backup_interval_every_days,
                                    settings.autoBackupIntervalDays
                                ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showIntervalDialog = true }
                )

                SettingRow(
                    icon = AppIcons.Timer,
                    title = stringResource(R.string.auto_backup_time_label),
                    trailing = {
                        Text(
                            text = String.format(
                                Locale.getDefault(), "%02d:%02d",
                                settings.autoBackupHour, settings.autoBackupMinute
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showTimeDialog = true }
                )

                SettingRow(
                    icon = AppIcons.VpnKey,
                    title = stringResource(R.string.auto_backup_password_label),
                    description = stringResource(R.string.auto_backup_password_desc),
                    trailing = {
                        Text(
                            text = if (settings.autoBackupPasswordSet)
                                stringResource(R.string.auto_backup_password_set)
                            else
                                stringResource(R.string.auto_backup_password_missing),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showPasswordDialog = true }
                )

                SettingRow(
                    icon = AppIcons.FileUpload,
                    title = stringResource(R.string.auto_backup_keep_label),
                    description = stringResource(R.string.auto_backup_keep_desc),
                    trailing = {
                        Text(
                            text = settings.autoBackupKeepCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showKeepDialog = true }
                )

                SettingRow(
                    icon = AppIcons.Notifications,
                    title = stringResource(R.string.auto_backup_notify_title),
                    description = stringResource(R.string.auto_backup_notify_desc),
                    trailing = {
                        Switch(
                            checked = settings.autoBackupNotify,
                            onCheckedChange = { enabled ->
                                when {
                                    !enabled -> vm.setAutoBackupNotify(false)
                                    // Ask the system first: the pref alone shows
                                    // nothing on API 33+ without the permission.
                                    Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                                        context, "android.permission.POST_NOTIFICATIONS"
                                    ) != PackageManager.PERMISSION_GRANTED ->
                                        notificationLauncher.launch(
                                            "android.permission.POST_NOTIFICATIONS"
                                        )
                                    !notifyAllowed -> {
                                        vm.showToast(
                                            context.getString(R.string.auto_backup_notify_blocked)
                                        )
                                        BackupNotifier.openNotificationSettings(context)
                                    }
                                    else -> vm.setAutoBackupNotify(true)
                                }
                            }
                        )
                    }
                )

                SettingRow(
                    icon = AppIcons.Fingerprint,
                    title = stringResource(R.string.auto_backup_notify_auth_title),
                    description = stringResource(R.string.auto_backup_notify_auth_desc),
                    trailing = {
                        Switch(
                            checked = settings.autoBackupNotifyRequireAuth,
                            onCheckedChange = { vm.setAutoBackupNotifyRequireAuth(it) }
                        )
                    }
                )

                if (settings.autoBackupNotify && !notifyAllowed) {
                    Text(
                        text = stringResource(R.string.auto_backup_notify_blocked),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .clickable { BackupNotifier.openNotificationSettings(context) }
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // ---- status block: one aligned card, one latest result line.
                // Time zone is shown once under the rows instead of inside
                // every sentence; repeating "(Asia/Singapore)" made each
                // translation wrap at a different point and look misaligned.

                val failedReason = if (settings.autoBackupLastError == "LOCAL_NETWORK_PERMISSION")
                    stringResource(R.string.local_network_permission_desc)
                else settings.autoBackupLastError

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        nextRun?.let { millis ->
                            BackupStatusRow(
                                label = stringResource(R.string.auto_backup_next_run_label),
                                value = formatDateTime(millis),
                                valueColor = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (settings.autoBackupPending) {
                            val state = if (backupRunning) {
                                stringResource(R.string.auto_backup_running)
                            } else {
                                stringResource(R.string.auto_backup_status_unfinished)
                            }
                            BackupStatusRow(
                                label = stringResource(R.string.auto_backup_last_attempt_label),
                                value = formatDateTime(settings.autoBackupLastAttempt) + " · " + state,
                                valueColor = if (backupRunning) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error
                            )
                        } else if (settings.autoBackupLastTime == 0L) {
                            Text(
                                text = stringResource(R.string.auto_backup_never_run),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val state = if (settings.autoBackupLastError.isEmpty()) {
                                stringResource(R.string.auto_backup_status_success)
                            } else {
                                stringResource(R.string.auto_backup_status_failed, failedReason)
                            }
                            BackupStatusRow(
                                label = stringResource(R.string.auto_backup_last_backup_label),
                                value = formatDateTime(settings.autoBackupLastTime) + " · " + state,
                                valueColor = if (settings.autoBackupLastError.isNotEmpty())
                                    MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = stringResource(
                                R.string.auto_backup_timezone_note,
                                AutoBackupScheduler.zoneLabel()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (settings.autoBackupTarget == AppSettings.AUTO_BACKUP_TARGET_LOCAL) {
                            Text(
                                text = stringResource(R.string.auto_backup_local_dir_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (needsLegacyPermission() && !hasLegacyPermission()) {
                                Text(
                                    text = stringResource(R.string.auto_backup_local_permission_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .clickable {
                                            permissionLauncher.launch(
                                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                                            )
                                        }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // The schedule is overdue: the system has not executed the
                // scheduled run. Say so instead of looking like a silent no-op.
                val lastSignal = if (settings.autoBackupPending)
                    maxOf(settings.autoBackupLastTime, settings.autoBackupLastAttempt)
                else settings.autoBackupLastTime
                // Success-only semantics: this line means "the schedule has not
                // produced a backup yet", not "the last attempt failed" (that
                // reason is shown right above it).
                if (AutoBackupScheduler.isDue(
                        System.currentTimeMillis(),
                        lastSignal,
                        "",
                        settings.autoBackupIntervalDays,
                        settings.autoBackupHour,
                        settings.autoBackupMinute,
                        settings.autoBackupConfigChangedAt
                    )
                ) {
                    Text(
                        text = stringResource(R.string.auto_backup_overdue_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                if (settings.autoBackupLastError == "LOCAL_NETWORK_PERMISSION") {
                    LocalNetworkPermissionGate { }
                }
                Button(
                    onClick = { onRunNow() },
                    enabled = !backupRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        if (backupRunning) stringResource(R.string.auto_backup_running)
                        else stringResource(R.string.auto_backup_run_now)
                    )
                }
                // Result of the run that was started from this screen: the toast
                // is transient, this line stays until the next run.
                backupOutcome?.let { outcome ->
                    Text(
                        text = outcomeText(outcome),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (outcome is AutoBackupRunner.Outcome.Success)
                            MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    // ------------------------------------------------------------ dialogs

    if (showTargetDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.auto_backup_target_label)) },
            text = {
                Column {
                    TextButton(
                        enabled = webDavConfig != null,
                        onClick = {
                            showTargetDialog = false
                            withWebDavPermission {
                                vm.setAutoBackupTarget(AppSettings.AUTO_BACKUP_TARGET_WEBDAV)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.auto_backup_target_webdav)) }
                    if (webDavConfig == null) {
                        Text(
                            text = stringResource(
                                R.string.auto_backup_webdav_not_configured
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
                        )
                    }
                    TextButton(
                        onClick = {
                            showTargetDialog = false
                            vm.setAutoBackupTarget(AppSettings.AUTO_BACKUP_TARGET_LOCAL)
                            if (needsLegacyPermission() && !hasLegacyPermission() &&
                                settings.autoBackupEnabled
                            ) {
                                permissionLauncher.launch(
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.auto_backup_target_local)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTargetDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showIntervalDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.auto_backup_interval_picker_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    listOf(1, 2, 3, 7, 14, 30).forEach { days ->
                        TextButton(
                            onClick = {
                                showIntervalDialog = false
                                vm.setAutoBackupIntervalDays(days)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (days == 1)
                                    stringResource(R.string.auto_backup_interval_day)
                                else
                                    stringResource(
                                        R.string.auto_backup_interval_every_days, days
                                    )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntervalDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showKeepDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.auto_backup_keep_picker_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    (1..AppSettings.AUTO_BACKUP_KEEP_MAX).forEach { count ->
                        TextButton(
                            onClick = {
                                showKeepDialog = false
                                vm.setAutoBackupKeepCount(count)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(count.toString()) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKeepDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showTimeDialog) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.auto_backup_time_picker_title)) },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTimeDialog = false
                        vm.setAutoBackupTime(
                            timePickerState.hour,
                            timePickerState.minute
                        )
                    }
                ) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimeDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showPasswordDialog) {
        AutoBackupPasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onConfirm = { password ->
                showPasswordDialog = false
                vm.setAutoBackupPassword(password)
                vm.showToast(context.getString(R.string.auto_backup_password_saved))
                if (pendingEnableAfterPassword) {
                    pendingEnableAfterPassword = false
                    continueEnable()
                }
            }
        )
    }
}

// ------------------------------------------------------------------ status card

/** Label on the left, value right-aligned in a fixed second column. */
@Composable
private fun BackupStatusRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.36f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.64f)
        )
    }
}

// ------------------------------------------------------------------ dialogs

@Composable
private fun AutoBackupPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val emptyError = stringResource(R.string.error_password_empty)
    val mismatchError = stringResource(R.string.error_password_mismatch)

    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.auto_backup_password_label)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.auto_backup_password_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.export_password_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text(stringResource(R.string.export_confirm_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        password.isEmpty() -> error = emptyError
                        password != confirm -> error = mismatchError
                        else -> onConfirm(password)
                    }
                }
            ) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
