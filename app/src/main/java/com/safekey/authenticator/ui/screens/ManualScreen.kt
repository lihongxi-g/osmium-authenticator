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
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.SectionHeader
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.iosPalette

/** In-app manual: feature guide and important notes, bilingual. */
@Composable
fun ManualScreen(onBack: () -> Unit) {
    val palette = iosPalette
    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = {
            SimpleTopBar(
                title = stringResource(R.string.manual_title),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            ManualSection(R.string.manual_add_title, R.string.manual_add_body, topSpacing = 12.dp)
            ManualSection(R.string.manual_naming_title, R.string.manual_naming_body)
            ManualSection(R.string.manual_codes_title, R.string.manual_codes_body)
            ManualSection(R.string.manual_sort_title, R.string.manual_sort_body)
            ManualSection(R.string.manual_steam_title, R.string.manual_steam_body)
            ManualSection(R.string.manual_hotp_title, R.string.manual_hotp_body)
            ManualSection(R.string.manual_security_title, R.string.manual_security_body)
            ManualSection(R.string.manual_tester_title, R.string.manual_tester_body)
            ManualSection(R.string.manual_backup_title, R.string.manual_backup_body)
            ManualSection(R.string.manual_webdav_title, R.string.manual_webdav_body)
            ManualSection(R.string.manual_auto_backup_title, R.string.manual_auto_backup_body)
            ManualSection(R.string.manual_updates_title, R.string.manual_updates_body)
            ManualSection(R.string.manual_notes_title, R.string.manual_notes_body)
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ManualSection(
    titleRes: Int,
    bodyRes: Int,
    topSpacing: androidx.compose.ui.unit.Dp = 20.dp
) {
    val palette = iosPalette
    SectionHeader(stringResource(titleRes), topSpacing = topSpacing)
    IosGroupedCard {
        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
    }
}
