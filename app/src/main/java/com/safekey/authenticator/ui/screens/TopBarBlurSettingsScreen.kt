package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.ui.components.Scaffold
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.TopBarBlurPreview
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.components.supportsTopBarBlur
import kotlin.math.roundToInt

@Composable
fun TopBarBlurSettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    val supported = supportsTopBarBlur()
    val enabled = supported && settings.topBarBlur
    val defaultRadius = AppSettings.TOP_BAR_BLUR_RADIUS_DEFAULT_DP
    // Preview the draft while dragging without writing to DataStore on every frame.
    var draftRadius by remember { mutableStateOf<Int?>(null) }
    val radius = draftRadius ?: settings.topBarBlurRadiusDp

    Scaffold(
        topBar = { SimpleTopBar(title = stringResource(R.string.top_bar_blur_title), onBack = onBack) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().scrollBelowTopBar(padding).padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = enabled,
                        enabled = supported,
                        role = Role.Switch,
                        onValueChange = { vm.setTopBarBlur(it) }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.top_bar_blur_enabled),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 16.dp)
                )
                Switch(checked = enabled, enabled = supported, onCheckedChange = null)
            }
            HorizontalDivider()

            if (!supported) {
                Text(
                    text = stringResource(R.string.top_bar_blur_unsupported),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                return@Column
            }

            val radiusTitle = stringResource(R.string.top_bar_blur_radius)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(radiusTitle, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.top_bar_blur_radius_value, radius),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Slider(
                value = radius.toFloat(),
                onValueChange = { draftRadius = it.roundToInt() },
                onValueChangeFinished = { draftRadius?.let { vm.setTopBarBlurRadiusDp(it) } },
                valueRange = AppSettings.TOP_BAR_BLUR_RADIUS_MIN_DP.toFloat()..
                    AppSettings.TOP_BAR_BLUR_RADIUS_MAX_DP.toFloat(),
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = radiusTitle }
            )
            TextButton(
                onClick = {
                    draftRadius = defaultRadius
                    vm.setTopBarBlurRadiusDp(defaultRadius)
                },
                enabled = enabled && radius != defaultRadius,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.top_bar_blur_reset))
            }

            TopBarBlurPreview(
                label = stringResource(R.string.top_bar_blur_preview),
                enabled = enabled,
                radiusDp = radius,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
            )
        }
    }
}
