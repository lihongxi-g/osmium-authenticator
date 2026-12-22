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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosSectionFooter
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.navigation.Screen
import com.safekey.authenticator.ui.theme.iosPalette

/** Migration entry (second-level page). */
@Composable
fun ThirdPartyImportScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val palette = iosPalette
    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.thirdparty_import_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            IosSectionFooter(
                text = stringResource(R.string.thirdparty_intro),
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
            )
            IosGroupedList(
                rows = listOf(
                    {
                        SettingRow(
                            icon = AppIcons.FileDownload,
                            badgeColor = palette.green,
                            title = stringResource(R.string.thirdparty_file_row_title),
                            description = stringResource(R.string.thirdparty_file_row_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { vm.nav.push(Screen.FileImport) }
                        )
                    },
                    {
                        SettingRow(
                            icon = AppIcons.QrCodeScanner,
                            badgeColor = palette.accent,
                            title = "Google Authenticator",
                            description = stringResource(R.string.migration_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { vm.nav.push(Screen.GoogleImport) }
                        )
                    }
                )
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.thirdparty_notice),
                style = MaterialTheme.typography.bodySmall,
                color = palette.destructive,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
