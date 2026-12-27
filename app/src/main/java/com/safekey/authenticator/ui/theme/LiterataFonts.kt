package com.safekey.authenticator.ui.theme

import android.content.Context
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Resolves every bundled Literata weight on a background thread so the first
 * frame that needs one never waits for the font file.
 *
 * A resource face declared as `Font(R.font.x, weight = ...)` uses Compose's
 * default FontLoadingStrategy.Blocking: the TTF is read and parsed on the
 * thread that first resolves that weight — the main thread during composition —
 * stalling that frame. The six static files are 0.5-0.95 MB each, so the stall
 * drops frames and makes a running page transition jerk.
 *
 * Resolving the same weights here fills the process-wide typeface caches the
 * composition reads later (they are shared by every resolver and survive an
 * Activity recreate), so no frame ever loads a Literata file on demand.
 */
object LiterataFonts {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)
    private val _ready = MutableStateFlow(false)

    /** True once every weight has been resolved, or the attempt has finished. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val weights = listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
        FontWeight.Black
    )

    /** Idempotent: only the first call starts the background loading. */
    fun preload(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        scope.launch {
            try {
                val resolver = createFontFamilyResolver(appContext)
                for (weight in weights) {
                    resolver.resolve(LiterataFamily, weight, FontStyle.Normal)
                }
            } catch (_: Throwable) {
                // On-demand loading stays as the fallback path.
            } finally {
                _ready.value = true
            }
        }
    }
}
