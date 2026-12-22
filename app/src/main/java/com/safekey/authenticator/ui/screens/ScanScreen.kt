package com.safekey.authenticator.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import android.graphics.BitmapFactory
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.totp.OtpUriParser
import com.safekey.authenticator.totp.ParsedOtpUri
import com.safekey.authenticator.ui.components.DialogBodyText
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.QrCameraPreview
import com.safekey.authenticator.ui.components.QrDecode
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.theme.iosPalette
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    vm: MainViewModel,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var confirm by remember { mutableStateOf<ParsedOtpUri?>(null) }
    var showPermissionError by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) showPermissionError = true
    }

    // Gallery pick: system SAF picker, no storage permission needed.
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            // A modern gallery photo is tens of MB: reading and decoding it on
            // the main thread froze the UI (and could ANR). Only the zxing pass
            // was offloaded before.
            scope.launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                BitmapFactory.decodeStream(input)
                            }
                        }.getOrNull()
                    }
                    if (bitmap != null) {
                        QrDecode.decodeAsync(bitmap) { raw ->
                            if (raw != null) {
                                val parsed = try {
                                    OtpUriParser.parse(raw)
                                } catch (_: Exception) {
                                    null
                                }
                                if (parsed != null) {
                                    confirm = parsed
                                } else {
                                    vm.showToast(context.getString(R.string.scan_no_uri))
                                }
                            } else {
                                vm.showToast(context.getString(R.string.scan_no_qr))
                            }
                        }
                    } else {
                        vm.showToast(context.getString(R.string.scan_gallery_failed))
                    }
                } catch (_: Exception) {
                    vm.showToast(context.getString(R.string.scan_gallery_failed))
                }
            }
        }
    }

    Scaffold(
        topBar = { SimpleTopBar(title = stringResource(R.string.scan_qr), onBack = onBack) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (hasPermission) {
                Column(modifier = Modifier.fillMaxSize()) {
                    QrCameraPreview(
                        enabled = confirm == null,
                        onRawCode = { raw ->
                            val parsed = try {
                                OtpUriParser.parse(raw)
                            } catch (_: Exception) {
                                null
                            }
                            if (parsed != null) {
                                confirm = parsed
                            } else {
                                if (raw.contains("Steam", ignoreCase = true)) {
                                    vm.showToast(context.getString(R.string.steam_manual_hint))
                                } else {
                                    vm.showToast(context.getString(R.string.scan_no_uri))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.scan_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 16.dp)
                    )
                    TextButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 24.dp)
                    ) {
                        Text(stringResource(R.string.scan_from_gallery))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.camera_permission_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.camera_permission_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text(stringResource(R.string.grant_permission))
                    }
                }
            }
        }
    }

    confirm?.let { parsed ->
        IosAlertDialog(
            title = stringResource(R.string.add_account),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.cancel),
                    onClick = { confirm = null }
                ),
                IosDialogAction(
                    label = stringResource(R.string.save),
                    bold = true,
                    onClick = {
                        vm.addAccount(
                            parsed.issuer, parsed.label, parsed.secret,
                            parsed.algorithm, parsed.digits, parsed.period,
                            parsed.type, parsed.counter
                        )
                        confirm = null
                        onSaved()
                    }
                )
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    parsed.issuer.ifBlank { parsed.label },
                    style = MaterialTheme.typography.titleMedium,
                    color = iosPalette.label
                )
                if (parsed.issuer.isNotBlank()) {
                    Text(
                        parsed.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = iosPalette.secondaryLabel
                    )
                }
                Text(
                    text = stringResource(R.string.totp_params, parsed.algorithm, parsed.digits, parsed.period),
                    style = MaterialTheme.typography.bodySmall,
                    color = iosPalette.secondaryLabel
                )
            }
        }
    }

    if (showPermissionError) {
        IosAlertDialog(
            title = stringResource(R.string.camera_permission_title),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.close),
                    onClick = { showPermissionError = false }
                ),
                IosDialogAction(
                    label = stringResource(R.string.grant_permission),
                    bold = true,
                    onClick = {
                        showPermissionError = false
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                )
            )
        ) {
            DialogBodyText(stringResource(R.string.camera_permission_desc))
        }
    }
}
