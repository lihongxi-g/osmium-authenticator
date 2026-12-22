package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.theme.iosPalette

/** Secondary settings page: account sort mode. */
@Composable
fun SortOrderScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val palette = iosPalette

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.sort_mode), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                separatorStartInset = 16.dp,
                rows = listOf(
                    { SortOption(stringResource(R.string.sort_random), stringResource(R.string.sort_random_desc), settings.sortMode == AppSettings.SORT_RANDOM) { vm.setSortMode(AppSettings.SORT_RANDOM) } },
                    { SortOption(stringResource(R.string.sort_alpha), stringResource(R.string.sort_alpha_desc), settings.sortMode == AppSettings.SORT_ALPHA) { vm.setSortMode(AppSettings.SORT_ALPHA) } },
                    { SortOption(stringResource(R.string.sort_added), stringResource(R.string.sort_added_desc), settings.sortMode == AppSettings.SORT_ADDED) { vm.setSortMode(AppSettings.SORT_ADDED) } },
                    { SortOption(stringResource(R.string.sort_copies), stringResource(R.string.sort_copies_desc), settings.sortMode == AppSettings.SORT_COPIES) { vm.setSortMode(AppSettings.SORT_COPIES) } }
                )
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SortOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = palette.label
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel
            )
        }
        if (selected) {
            Icon(
                imageVector = AppIcons.Checkmark,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = palette.accent
            )
        }
    }
}
