package com.safekey.authenticator

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.os.Build
import com.safekey.authenticator.database.AppDatabase
import com.safekey.authenticator.data.SettingsRepository
import com.safekey.authenticator.integrity.IntegrityEarly
import com.safekey.authenticator.repository.AccountRepository
import com.safekey.authenticator.security.AppLog
import com.safekey.authenticator.security.CryptoManager

class SafeKeyApp : Application() {

    lateinit var accountRepository: AccountRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var accountDao: com.safekey.authenticator.database.AccountDao
        private set
    lateinit var tagRepository: com.safekey.authenticator.repository.TagRepository
        private set
    lateinit var lanBlockRepository: com.safekey.authenticator.data.LanBlockRepository
        private set

    override fun onCreate() {
        super.onCreate()
        // K0 early snapshot on a dedicated thread: capture the earliest
        // observable system state without ever stalling app start (the
        // capture spawns getprop once).
        Thread { IntegrityEarly.capture() }.apply {
            isDaemon = true
            name = "integrity-early"
        }.start()
        AppLog.init(this)
        installCrashHandler()
        // Notification channels must exist before the first notify(); creating
        // them on every start is idempotent and survives a user clearing data.
        runCatching { com.safekey.authenticator.notify.BackupNotifier.ensureChannels(this) }
        AppLog.d("app start v${BuildConfig.VERSION_NAME}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) logPreviousExits()
        val db = AppDatabase.get(this)
        accountDao = db.accountDao()
        val crypto = CryptoManager()
        accountRepository = AccountRepository(accountDao, crypto, db.tagDao(), db)
        tagRepository = com.safekey.authenticator.repository.TagRepository(db.tagDao(), db)
        settingsRepository = SettingsRepository(this, crypto)
        lanBlockRepository = com.safekey.authenticator.data.LanBlockRepository(this, crypto)
    }

    /**
     * Record why the previous process ended. Uncaught Java exceptions already go
     * through the crash handler; native crashes and system kills (OEM freezer,
     * low memory, ANR) leave no Java trace, so read Android's exit history on
     * the next start and persist the reason plus any tombstone stack.
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.R)
    private fun logPreviousExits() {
        Thread {
            runCatching {
                val am = getSystemService(ActivityManager::class.java) ?: return@runCatching
                val prefs = getSharedPreferences("safekey_diag", MODE_PRIVATE)
                val lastLogged = prefs.getLong("last_exit_logged", 0L)
                var newest = lastLogged
                val exits = am.getHistoricalProcessExitReasons(packageName, 0, 8)
                exits.sortedBy { it.timestamp }.forEach { exit ->
                    if (exit.timestamp <= lastLogged) return@forEach
                    newest = maxOf(newest, exit.timestamp)
                    val reason = when (exit.reason) {
                        ApplicationExitInfo.REASON_CRASH -> "CRASH"
                        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
                        ApplicationExitInfo.REASON_ANR -> "ANR"
                        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
                        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
                        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
                        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INIT_FAILURE"
                        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
                        ApplicationExitInfo.REASON_FREEZER -> "FREEZER"
                        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
                        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
                        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
                        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
                        ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
                        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
                        ApplicationExitInfo.REASON_OTHER -> "OTHER"
                        else -> "UNKNOWN(${exit.reason})"
                    }
                    AppLog.d(
                        "previous exit: $reason status=${exit.status} imp=${exit.importance} " +
                            "pss=${exit.pss / 1024}MB rss=${exit.rss / 1024}MB " +
                            "at=${exit.timestamp} desc=${exit.description}"
                    )
                    val trace = runCatching {
                        exit.traceInputStream?.use { stream ->
                            val buffer = ByteArray(12 * 1024)
                            val read = stream.read(buffer)
                            if (read > 0) String(buffer, 0, read) else null
                        }
                    }.getOrNull()
                    if (!trace.isNullOrBlank()) {
                        trace.lines().filter { it.isNotBlank() }.take(30)
                            .forEach { AppLog.d("  exit| $it") }
                    }
                }
                if (newest != lastLogged) {
                    prefs.edit().putLong("last_exit_logged", newest).apply()
                }
            }
        }.apply {
            isDaemon = true
            name = "exit-info"
        }.start()
    }

    private fun installCrashHandler() {
        val default = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLog.d("CRASH on ${thread.name}: ${throwable.javaClass.simpleName}: ${throwable.message}")
            throwable.stackTrace.take(24).forEach { AppLog.d("  at $it") }
            AppLog.persistCrash()
            default?.uncaughtException(thread, throwable)
        }
    }
}
