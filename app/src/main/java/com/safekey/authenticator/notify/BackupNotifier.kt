package com.safekey.authenticator.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.safekey.authenticator.MainActivity
import com.safekey.authenticator.R
import com.safekey.authenticator.backup.AutoBackupRunner
import com.safekey.authenticator.data.LanguagePrefs
import com.safekey.authenticator.security.AppLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Result notifications for the automatic backup.
 *
 * Two channels on purpose (a channel's importance can only be changed by the
 * user once it exists): success is silent and low-priority so a 03:00 backup
 * cannot wake anyone up, failure is normal priority because a backup that did
 * not happen is something the user has to see.
 *
 * This is an authenticator, so the lock screen only ever gets the generic
 * [R.string.notify_backup_private] line: the real content (time, destination,
 * reason) is behind [NotificationCompat.VISIBILITY_PRIVATE]. No account
 * counts or secrets are ever put in a notification.
 */
object BackupNotifier {

    /**
     * v2 on purpose. A channel's importance is frozen once it exists, and
     * IMPORTANCE_LOW is folded into the system's "silent notifications" group on
     * several OEM builds (seen on ColorOS) — "backup finished" never showed up
     * in the shade at all. v2 is IMPORTANCE_DEFAULT with the sound removed, so a
     * 03:00 run still cannot wake anyone but the notification is a real one.
     */
    const val CHANNEL_SUCCESS = "osmium_backup_success_v2"

    /** Dead predecessor: its importance cannot be changed, so it is removed. */
    private const val CHANNEL_SUCCESS_V1 = "osmium_backup_success"
    const val CHANNEL_FAILURE = "osmium_backup_failure"

    /** Understood by MainActivity: which screen to open after unlocking. */
    const val EXTRA_OPEN_SCREEN = "com.safekey.authenticator.extra.OPEN_SCREEN"
    const val SCREEN_AUTO_BACKUP = "auto_backup"

    private const val ID_SUCCESS = 4711
    private const val ID_FAILURE = 4712
    private const val REQUEST_CONTENT = 4713

    /**
     * Skip codes that describe the scheduler, not the backup: the other trigger
     * already wrote this slot's file, or the trigger was armed for a time the
     * user has since changed. Neither is a reason to buzz the phone.
     */
    private val SILENT_SKIP_REASONS = setOf("SLOT_DONE", "STALE_SLOT")

    /** Created on every app start: cheap, idempotent, survives channel edits. */
    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val strings = LanguagePrefs.localizedContext(context)
        val success = NotificationChannel(
            CHANNEL_SUCCESS,
            strings.getString(R.string.notify_backup_success_title),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = strings.getString(R.string.notify_channel_success_desc)
            // Quiet but listed like a normal notification: no sound, no badge,
            // no lights, no vibration — a successful 03:00 backup must not wake
            // anyone, yet the user has to be able to find it in the shade.
            setSound(null, null)
            setShowBadge(false)
            enableVibration(false)
            enableLights(false)
        }
        val failure = NotificationChannel(
            CHANNEL_FAILURE,
            strings.getString(R.string.notify_backup_failed_title),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = strings.getString(R.string.notify_channel_failure_desc)
        }
        manager.createNotificationChannels(listOf(success, failure))
        // Do not leave two "backup finished" channels behind in system settings.
        runCatching { manager.deleteNotificationChannel(CHANNEL_SUCCESS_V1) }
    }

    /** True when the system will actually show our notifications. */
    fun canNotify(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Post the outcome of one unattended run. [AutoBackupRunner.Outcome.Skipped]
     * with a duplicate/stale-trigger [AutoBackupRunner.Outcome.Skipped.reason]
     * ("SLOT_DONE", "STALE_SLOT") is an internal scheduling signal and stays
     * silent.
     */
    fun notifyOutcome(context: Context, outcome: AutoBackupRunner.Outcome) {
        if (outcome is AutoBackupRunner.Outcome.Skipped &&
            outcome.reason in SILENT_SKIP_REASONS
        ) return
        if (!canNotify(context)) {
            AppLog.d("backup notification skipped: notifications disabled")
            return
        }
        ensureChannels(context)
        val strings = LanguagePrefs.localizedContext(context)

        val success = outcome is AutoBackupRunner.Outcome.Success
        val channel = if (success) CHANNEL_SUCCESS else CHANNEL_FAILURE
        val title = if (success) {
            strings.getString(R.string.notify_backup_success_title)
        } else if (outcome is AutoBackupRunner.Outcome.Skipped) {
            strings.getString(R.string.notify_backup_skipped_title)
        } else {
            strings.getString(R.string.notify_backup_failed_title)
        }
        val text = when (outcome) {
            is AutoBackupRunner.Outcome.Success ->
                if (outcome.serverUrl == null) {
                    strings.getString(R.string.auto_backup_saved_local, outcome.fileName)
                } else {
                    strings.getString(
                        R.string.auto_backup_saved_webdav, outcome.serverUrl, outcome.fileName
                    )
                }
            is AutoBackupRunner.Outcome.Skipped -> reasonText(strings, outcome.reason)
            is AutoBackupRunner.Outcome.Failed -> outcome.reason
        }
        val locale = strings.resources.configuration.locales[0] ?: Locale.getDefault()
        val now = SimpleDateFormat("HH:mm", locale).format(Date())

        // Lock-screen variant: no version, no destination, no reason.
        val publicVersion = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_osmium)
            .setContentTitle(strings.getString(R.string.notify_backup_private))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_osmium)
            .setContentTitle("$title · $now")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setContentIntent(contentIntent(context))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(
                if (success) NotificationCompat.PRIORITY_LOW
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()

        val id = if (success) ID_SUCCESS else ID_FAILURE
        NotificationManagerCompat.from(context).notify(id, notification)
        AppLog.d("backup notification posted: ${if (success) "success" else "failure/skip"}")
    }

    /**
     * Tap target: the auto-backup page. MainActivity honours the extra only
     * after its own gate (biometric / PIN) has been passed, so a notification
     * can never be used to skip authentication.
     */
    private fun contentIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_CONTENT,
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .putExtra(EXTRA_OPEN_SCREEN, SCREEN_AUTO_BACKUP)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Localised label for a runner skip/error code. */
    fun reasonText(context: Context, reason: String): String = when {
        reason == "NO_PASSWORD" -> context.getString(R.string.auto_backup_need_password)
        reason == "NO_SERVER" -> context.getString(R.string.auto_backup_webdav_not_configured)
        reason == "LOCAL_NETWORK_PERMISSION" ->
            context.getString(R.string.local_network_permission_desc)
        reason.startsWith("EXPORT_INCOMPLETE") -> reason
        else -> reason
    }

    /** Deep link to the app's notification settings (used by the UI). */
    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
