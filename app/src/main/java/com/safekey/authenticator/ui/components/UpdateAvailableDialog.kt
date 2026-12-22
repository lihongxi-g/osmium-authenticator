package com.safekey.authenticator.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.BuildConfig
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.theme.iosPalette
import com.safekey.authenticator.update.ReleaseNotes

/**
 * "New version available" dialog, shared by the silent startup check and the
 * on-demand check in About.
 */
@Composable
fun UpdateAvailableDialog(
    tag: String,
    notes: String,
    url: String,
    onOpenReleasePage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = iosPalette
    val cleaned = ReleaseNotes.clean(notes)
    IosAlertDialog(
        title = stringResource(R.string.update_available_title),
        actions = listOf(
            IosDialogAction(
                label = stringResource(R.string.update_later),
                onClick = onDismiss
            ),
            IosDialogAction(
                label = stringResource(R.string.update_go_github),
                bold = true,
                onClick = { onOpenReleasePage(url) }
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(
                    R.string.update_available_body, tag, BuildConfig.VERSION_NAME
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (cleaned.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.update_available_notes_title),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.secondaryLabel
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = cleaned,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
            }
        }
    }
}
