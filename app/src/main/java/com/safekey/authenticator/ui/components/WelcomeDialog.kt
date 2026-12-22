package com.safekey.authenticator.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.R
import com.safekey.authenticator.ui.theme.iosPalette

/**
 * One-time welcome shown the first time a given build is opened.
 */
@Composable
fun WelcomeDialog(
    initialStable: Boolean,
    initialPreview: Boolean,
    onOpenUrl: (String) -> Unit,
    onFinish: (stable: Boolean, preview: Boolean) -> Unit
) {
    val palette = iosPalette
    var stable by remember { mutableStateOf(initialStable) }
    var preview by remember { mutableStateOf(initialPreview) }

    IosAlertDialog(
        title = stringResource(R.string.welcome_title),
        actions = listOf(
            IosDialogAction(
                label = stringResource(R.string.welcome_start),
                bold = true,
                onClick = { onFinish(stable, preview) }
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.welcome_body),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryLabel,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.welcome_links_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.secondaryLabel
            )
            Spacer(Modifier.height(4.dp))
            WelcomeLinkRow(
                icon = AppIcons.Globe,
                badgeColor = palette.accent,
                label = stringResource(R.string.social_website),
                url = WEBSITE_URL,
                onOpenUrl = onOpenUrl
            )
            IosHairline(startInset = 36.dp)
            WelcomeLinkRow(
                icon = AppIcons.Telegram,
                badgeColor = palette.teal,
                label = stringResource(R.string.social_telegram),
                url = TELEGRAM_URL,
                onOpenUrl = onOpenUrl
            )
            IosHairline(startInset = 36.dp)
            WelcomeLinkRow(
                icon = AppIcons.GitHub,
                badgeColor = palette.gray,
                label = stringResource(R.string.social_github),
                url = GITHUB_URL,
                onOpenUrl = onOpenUrl
            )
            IosHairline(startInset = 36.dp)
            WelcomeLinkRow(
                painter = painterResource(R.drawable.fdroid_logo),
                label = "F-Droid",
                url = FDROID_URL,
                onOpenUrl = onOpenUrl
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.welcome_update_title),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.secondaryLabel
            )
            Spacer(Modifier.height(4.dp))
            WelcomeSwitchRow(
                icon = AppIcons.Refresh,
                badgeColor = palette.green,
                title = stringResource(R.string.update_stable_title),
                description = stringResource(R.string.update_stable_desc),
                checked = stable,
                onCheckedChange = { stable = it }
            )
            IosHairline(startInset = 36.dp)
            WelcomeSwitchRow(
                icon = AppIcons.Science,
                badgeColor = palette.orange,
                title = stringResource(R.string.update_preview_title),
                description = stringResource(R.string.update_preview_desc),
                checked = preview,
                onCheckedChange = { preview = it }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.welcome_update_hint),
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondaryLabel
            )
        }
    }
}

@Composable
private fun WelcomeLinkRow(
    label: String,
    url: String,
    onOpenUrl: (String) -> Unit,
    icon: ImageVector? = null,
    badgeColor: Color? = null,
    painter: Painter? = null
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenUrl(url) }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        } else if (icon != null) {
            IosIconBadge(
                icon = icon,
                backgroundColor = badgeColor ?: palette.accent,
                size = 24.dp,
                iconSize = 14.dp
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.label,
            modifier = Modifier.weight(1f)
        )
        IosDisclosureChevron(size = 13.dp)
    }
}

@Composable
private fun WelcomeSwitchRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IosIconBadge(
            icon = icon,
            backgroundColor = badgeColor,
            size = 24.dp,
            iconSize = 14.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.label
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondaryLabel
            )
        }
        IosSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private const val WEBSITE_URL = "https://osmium.im"
private const val TELEGRAM_URL = "https://t.me/osmium2fa"
private const val GITHUB_URL = "https://github.com/lihongxi-g/osmium-authenticator"
private const val FDROID_URL = "https://f-droid.org/packages/com.safekey.authenticator/"