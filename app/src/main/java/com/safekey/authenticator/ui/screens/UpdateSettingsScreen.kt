package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.BuildConfig
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosSwitch
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.iosPalette

/** Secondary settings page: which update channels to check. */
@Composable
fun UpdateSettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val palette = iosPalette

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = {
            SimpleTopBar(title = stringResource(R.string.update_settings_title), onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                rows = listOf(
                    {
                        SettingRow(
                            icon = AppIcons.Refresh,
                            badgeColor = palette.green,
                            title = stringResource(R.string.update_stable_title),
                            description = stringResource(R.string.update_stable_desc),
                            grouped = true,
                            trailing = {
                                IosSwitch(
                                    checked = settings.autoCheckUpdates,
                                    onCheckedChange = { vm.setAutoCheckUpdates(it) }
                                )
                            }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.Science,
                            badgeColor = palette.orange,
                            title = stringResource(R.string.update_preview_title),
                            description = stringResource(R.string.update_preview_desc),
                            grouped = true,
                            trailing = {
                                IosSwitch(
                                    checked = settings.checkPreviewUpdates,
                                    onCheckedChange = { vm.setCheckPreviewUpdates(it) }
                                )
                            }
                        )
                    }
                )
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }
    }
}
