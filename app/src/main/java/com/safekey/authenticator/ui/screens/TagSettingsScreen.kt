package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosSwitch
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.iosPalette

/** Second-level tag settings page: feature switch plus tag management entry. */
@Composable
fun TagSettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onManageTags: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val palette = iosPalette

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(stringResource(R.string.tags_title), onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            SectionHeader(stringResource(R.string.tags_settings_section), topSpacing = 12.dp)
            IosGroupedList(
                rows = buildList {
                    add {
                        SettingRow(
                            icon = AppIcons.Palette,
                            badgeColor = palette.pink,
                            title = stringResource(R.string.tags_feature),
                            description = stringResource(R.string.tags_feature_desc),
                            grouped = true,
                            trailing = {
                                IosSwitch(
                                    checked = settings.tagsEnabled,
                                    onCheckedChange = { enabled -> vm.setTagsEnabled(enabled) }
                                )
                            }
                        )
                    }
                    if (settings.tagsEnabled) add {
                        SettingRow(
                            icon = AppIcons.Palette,
                            badgeColor = palette.orange,
                            title = stringResource(R.string.tags_manage),
                            description = stringResource(R.string.tags_manage_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = onManageTags
                        )
                    }
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
