package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosSectionFooter
import com.safekey.authenticator.ui.components.IosSwitch
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.iosPalette

private data class VerifyItem(
    val id: String,
    val titleRes: Int,
    val descriptionRes: Int,
    val icon: ImageVector,
    val locked: Boolean = false
)

private val VERIFY_ITEMS: List<VerifyItem> = listOf(
    VerifyItem(AppSettings.VERIFY_EXPORT, R.string.export_vault, R.string.export_vault_desc, AppIcons.FileUpload),
    VerifyItem(AppSettings.VERIFY_EXPORT_OTHER, R.string.export_other_title, R.string.export_other_desc, AppIcons.ImportExport),
    VerifyItem(AppSettings.VERIFY_IMPORT, R.string.import_vault, R.string.import_vault_desc, AppIcons.FileDownload),
    VerifyItem(AppSettings.VERIFY_LAN, R.string.lan_transfer_title, R.string.lan_transfer_desc, AppIcons.Wifi),
    VerifyItem(AppSettings.VERIFY_WEBDAV, R.string.webdav_title, R.string.webdav_desc, AppIcons.Dns),
    VerifyItem(AppSettings.VERIFY_AUTO_BACKUP, R.string.auto_backup_title, R.string.auto_backup_desc, AppIcons.Timer),
    VerifyItem(AppSettings.VERIFY_DEVELOPER, R.string.verify_feature_developer, R.string.verify_developer_locked_desc, AppIcons.Security, locked = true)
)

@Composable
fun VerifySettingsScreen(
    vm: MainViewModel,
    hiddenFeatures: Set<String>,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val rootRestricted by vm.rootRestricted.collectAsState()
    val palette = iosPalette

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = {
            SimpleTopBar(title = stringResource(R.string.verify_settings_title), onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            if (rootRestricted) {
                Text(
                    text = stringResource(R.string.root_section_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.destructive,
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 10.dp)
                )
            } else {
                Spacer(Modifier.height(16.dp))
            }

            IosGroupedList(
                rows = VERIFY_ITEMS.filter { it.id !in hiddenFeatures }.map { item ->
                    val badgeColor = when (item.id) {
                        AppSettings.VERIFY_EXPORT -> palette.accent
                        AppSettings.VERIFY_EXPORT_OTHER -> palette.indigo
                        AppSettings.VERIFY_IMPORT -> palette.green
                        AppSettings.VERIFY_LAN -> palette.teal
                        AppSettings.VERIFY_WEBDAV -> palette.purple
                        AppSettings.VERIFY_AUTO_BACKUP -> palette.orange
                        else -> palette.gray
                    }
                    @Composable {
                        SettingRow(
                            icon = item.icon,
                            badgeColor = badgeColor,
                            title = stringResource(item.titleRes),
                            description = stringResource(item.descriptionRes),
                            grouped = true,
                            trailing = {
                                if (item.locked) {
                                    Text(
                                        text = stringResource(R.string.verify_always),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.secondaryLabel
                                    )
                                } else {
                                    IosSwitch(
                                        checked = item.id !in settings.verifyOptOut,
                                        enabled = !rootRestricted,
                                        onCheckedChange = { required ->
                                            vm.setVerifyRequired(item.id, required)
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            )
            IosSectionFooter(stringResource(R.string.verify_settings_note))
            Spacer(Modifier.height(24.dp))
        }
    }
}
