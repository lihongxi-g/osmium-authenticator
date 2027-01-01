package com.safekey.authenticator.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.R

/**
 * Single M3 TopAppBar wrapper so every screen gets a consistent bar
 * and all experimental OptIns live in one place.
 *
 * [titleStyle] lets long titles (e.g. the integrity report) use a slightly
 * smaller style so the full text fits instead of being clipped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        // TopAppBar already applies TopAppBarDefaults.windowInsets (system bars,
        // top + horizontal). Adding statusBarsPadding() here doubled the inset:
        // a status-bar-tall blank band above the title, and every screen's
        // content pushed down by that much.
        title = {
            Text(
                text = title,
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButtonCompat(
                    icon = AppIcons.ArrowBack,
                    contentDescription = stringResource(R.string.navigate_back),
                    onClick = onBack
                )
            }
        },
        actions = actions,
        // M3 uses the larger of this height and the measured title height.
        expandedHeight = 48.dp,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        )
    )
}

/**
 * Keeps the last row scrollable above the navigation bar while the first row
 * still rests below the translucent top bar.
 *
 * The scroll viewport runs all the way to the top of the screen (behind the
 * bar) so rows slide under the bar's blur; the top inset is therefore applied
 * as scrolling content padding instead of viewport padding.
 */
@Composable
fun Modifier.scrollBelowTopBar(
    padding: PaddingValues,
    state: ScrollState = rememberScrollState()
): Modifier {
    // Keep these reads in layout: Scaffold updates its padding during measurement.
    val fixedPadding = object : PaddingValues by padding {
        override fun calculateTopPadding() = 0.dp
        override fun calculateBottomPadding() = 0.dp
    }
    val scrollPadding = object : PaddingValues by PaddingValues(0.dp) {
        override fun calculateTopPadding() = padding.calculateTopPadding()
        override fun calculateBottomPadding() = padding.calculateBottomPadding()
    }
    return this.padding(fixedPadding)
        .consumeWindowInsets(fixedPadding)
        .verticalScroll(state)
        .padding(scrollPadding)
        .consumeWindowInsets(scrollPadding)
}

/** Minimal icon-button wrapper with a 48dp touch target. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconButtonCompat(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = Modifier.size(48.dp),
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        onClick = onClick
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.padding(12.dp),
            tint = tint
        )
    }
}

@Composable
fun SectionHeader(text: String, topSpacing: Dp = 20.dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = topSpacing, bottom = 8.dp)
    )
}

/**
 * Settings row inside a grouped card: leading icon, label + description,
 * trailing content (switch / chevron / value). Explicit onSurface colors —
 * never rely on LocalContentColor inside custom containers.
 */
@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        AdaptiveTrailingRow(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            leading = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailing = trailing
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Full-screen column that centres its content when it fits and scrolls when it
 * does not.
 *
 * The lock screen and the PIN pad are centred columns with no scroll: a long
 * English or German translation at a large text size pushed the keypad or the
 * buttons off-screen, and there was no way to reach them.
 */
@Composable
fun CenteredScrollColumn(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(contentPadding),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Body text for dialogs.
 *
 * Material 3 gives the text slot a bounded height but no scroll, so a long
 * English or German paragraph was simply cut off with no way to reach the
 * rest. This scrolls once the text is taller than [maxHeight].
 */
@Composable
fun DialogBodyText(
    text: String,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    maxHeight: Dp = 360.dp
) {
    Text(
        text = text,
        style = style,
        modifier = Modifier
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
    )
}

/**
 * Plain "opens another page" row: label on the left, the current value on the
 * right, no card.
 *
 * The transfer pages already sit inside a padded, scrollable column, so a
 * [SettingRow] card there would be inset twice and read as a separate block.
 * This row is deliberately borderless: it is a footer link to the
 * security-level page, not a setting of its own.
 */
@Composable
fun SettingLinkRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * One left-aligned option inside a dialog's text slot. A plain filled-width
 * TextButton centres its label, which made picker dialogs look misaligned
 * against the left-aligned title and description; this fills the width and
 * pins the label to the slot's start instead.
 */
@Composable
fun DialogChoiceRow(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: TextStyle = MaterialTheme.typography.bodyLarge
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = style,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}
