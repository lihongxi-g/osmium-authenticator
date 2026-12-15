package com.safekey.authenticator.ui.components

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract

/**
 * Opens the AOSP/Google DocumentsUI picker directly when it is installed.
 *
 * A plain ACTION_OPEN_DOCUMENT is resolved by the ROM; on ColorOS/OriginOS/
 * MIUI the OEM file manager is often the default handler, which hides SVG and
 * other non-media files. DocumentsUI is still present on those ROMs, so ask
 * the PackageManager for the native activity first and fall back to the
 * normal system picker only when it is genuinely unavailable.
 *
 * The picker accepts any MIME type rather than image-only: SVG is an icon
 * format, and DocumentsUI reports it under several MIME types. The caller
 * validates the picked bytes (SVG sniff or raster bounds) before accepting
 * them.
 */
class OpenNativeDocument : ActivityResultContract<Unit, Uri?>() {

    override fun createIntent(context: Context, input: Unit): Intent =
        nativeDocumentIntent(context)

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

private val DOCUMENT_UI_PACKAGES = setOf(
    "com.android.documentsui",
    "com.google.android.documentsui"
)

internal fun nativeDocumentIntent(context: Context): Intent {
    val base = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val candidates = runCatching {
        context.packageManager.queryIntentActivities(
            Intent(base),
            PackageManager.MATCH_DEFAULT_ONLY
        )
    }.getOrElse { emptyList() }
    val activity = candidates.firstOrNull {
        it.activityInfo.packageName in DOCUMENT_UI_PACKAGES
    } ?: candidates.firstOrNull {
        it.activityInfo.packageName.contains("documentsui", ignoreCase = true)
    }
    return if (activity != null) {
        Intent(base).setComponent(
            ComponentName(activity.activityInfo.packageName, activity.activityInfo.name)
        )
    } else {
        base
    }
}
