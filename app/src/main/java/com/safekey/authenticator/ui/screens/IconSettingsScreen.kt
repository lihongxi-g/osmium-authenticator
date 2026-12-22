package com.safekey.authenticator.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.icons.InstalledIconPack
import com.safekey.authenticator.icons.iconPackDisplayNames
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.OpenNativeDocument
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar

/**
 * Settings → Appearance → Icons.
 *
 * Plain settings rows: the "show icons" switch (off by default), the import
 * row, then one row per installed pack (name, version/icon count, on/off
 * switch, delete). Packs with the same display name get a short UUID suffix
 * so both stay visible and distinguishable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconSettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val packs by vm.iconPacks.collectAsState()
    val packNames = remember(packs) { iconPackDisplayNames(packs) }
    val context = LocalContext.current
    var importing by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<InstalledIconPack?>(null) }

    val importer = rememberLauncherForActivityResult(OpenNativeDocument()) { uri ->
        if (uri != null) {
            importing = true
            vm.installIconPack(uri) { ok, error ->
                importing = false
                if (ok) {
                    vm.showToast(context.getString(R.string.icon_pack_imported))
                } else {
                    vm.showToast(context.getString(R.string.icon_pack_import_failed, error.orEmpty()))
                }
            }
        }
    }

    val palette = com.safekey.authenticator.ui.theme.iosPalette
    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.icon_settings_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
            com.safekey.authenticator.ui.components.IosGroupedList(
                rows = listOf(
                    {
                        SettingRow(
                            icon = AppIcons.ImageIcon,
                            badgeColor = palette.green,
                            title = stringResource(R.string.icon_show_title),
                            description = stringResource(R.string.icon_show_desc),
                            grouped = true,
                            trailing = {
                                com.safekey.authenticator.ui.components.IosSwitch(
                                    checked = settings.showIcons,
                                    onCheckedChange = { vm.setShowIcons(it) }
                                )
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.TextFields,
                            badgeColor = palette.indigo,
                            title = stringResource(R.string.icon_letter_title),
                            description = stringResource(R.string.icon_letter_desc),
                            grouped = true,
                            trailing = {
                                com.safekey.authenticator.ui.components.IosSwitch(
                                    checked = settings.letterIcons,
                                    onCheckedChange = { vm.setLetterIcons(it) }
                                )
                            }
                        )
                    }
                )
            )

            SectionHeader(stringResource(R.string.icon_packs_title))

            if (packs.size > 1) {
                Text(
                    text = stringResource(R.string.icon_packs_multi_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                )
            }

            com.safekey.authenticator.ui.components.IosGroupedList(
                rows = buildList {
                    add {
                        SettingRow(
                            icon = AppIcons.Plus,
                            badgeColor = palette.accent,
                            title = stringResource(R.string.icon_pack_import),
                            description = stringResource(R.string.icon_pack_import_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { if (!importing) importer.launch(Unit) }
                        )
                    }
                    packs.forEach { pack ->
                        val enabled = pack.uuid !in settings.disabledIconPacks
                        add {
                            SettingRow(
                                icon = AppIcons.Palette,
                                badgeColor = palette.orange,
                                title = packNames[pack.uuid] ?: pack.name,
                                description = stringResource(
                                    R.string.icon_pack_version,
                                    pack.version,
                                    pack.iconCount
                                ),
                                grouped = true,
                                trailing = {
                                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        com.safekey.authenticator.ui.components.IosSwitch(
                                            checked = enabled,
                                            onCheckedChange = { vm.setIconPackEnabled(pack.uuid, it) }
                                        )
                                        IconButton(onClick = { pendingDelete = pack }) {
                                            Icon(
                                                imageVector = AppIcons.Delete,
                                                contentDescription = stringResource(R.string.icon_pack_delete),
                                                tint = palette.destructive
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                    if (packs.isNotEmpty()) add {
                        SettingRow(
                            icon = AppIcons.Refresh,
                            badgeColor = palette.teal,
                            title = stringResource(R.string.icon_auto_assign),
                            description = stringResource(R.string.icon_auto_assign_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { vm.autoAssignIcons() }
                        )
                    }
                }
            )

            if (importing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
                Text(
                    text = stringResource(R.string.icon_pack_importing),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }

            if (packs.isEmpty()) {
                Text(
                    text = stringResource(R.string.icon_packs_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 12.dp)
                )
                Text(
                    text = stringResource(R.string.icon_packs_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))
        }
    }

    pendingDelete?.let { pack ->
        com.safekey.authenticator.ui.components.IosAlertDialog(
            title = stringResource(R.string.icon_pack_delete_title),
            actions = listOf(
                com.safekey.authenticator.ui.components.IosDialogAction(
                    label = stringResource(R.string.cancel),
                    onClick = { pendingDelete = null }
                ),
                com.safekey.authenticator.ui.components.IosDialogAction(
                    label = stringResource(R.string.icon_pack_delete),
                    destructive = true,
                    bold = true,
                    onClick = {
                        vm.removeIconPack(pack)
                        pendingDelete = null
                    }
                )
            )
        ) {
            Text(
                text = stringResource(R.string.icon_pack_delete_message),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryLabel,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
