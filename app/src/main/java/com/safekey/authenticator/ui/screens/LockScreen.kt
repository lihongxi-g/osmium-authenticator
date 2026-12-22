package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.CenteredScrollColumn
import com.safekey.authenticator.ui.components.IosPrimaryButton
import com.safekey.authenticator.ui.theme.iosPalette

/**
 * Full-screen lock gate. Rendered instead of the app content while the
 * biometric lock is engaged — no account data exists in this composition.
 */
@Composable
fun LockScreen(
    errorMessage: String?,
    onUnlock: () -> Unit,
    onUsePassword: (() -> Unit)? = null,
    onUsePin: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    CenteredScrollColumn(
        modifier = modifier.background(palette.groupedBackground),
        contentPadding = PaddingValues(32.dp)
    ) {
        Icon(
            imageVector = AppIcons.Security,
            contentDescription = null,
            modifier = Modifier.size(60.dp),
            tint = palette.accent
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.lock_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp
            ),
            color = palette.label,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.lock_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryLabel,
            textAlign = TextAlign.Center
        )
        if (errorMessage != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.destructive,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(32.dp))
        IosPrimaryButton(
            text = stringResource(R.string.unlock),
            onClick = onUnlock,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 280.dp)
        )
        if (onUsePin != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.use_pin),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onUsePin)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
        if (onUsePassword != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.biometric_negative),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.accent,
                modifier = Modifier
                    .clickable(onClick = onUsePassword)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}
