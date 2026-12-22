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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.ui.theme.iosPalette

/**
 * Centered iOS navigation bar wrapper. Keeps `expandedHeight = 48.dp` and
 * delegates window insets directly to Material's bar so edge-to-edge padding
 * is never doubled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    showDivider: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = iosPalette
    Column(modifier = Modifier.fillMaxWidth()) {
        CenterAlignedTopAppBar(
            title = {
                Text(
                    text = title,
                    style = titleStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButtonCompat(
                        icon = AppIcons.ChevronLeft,
                        contentDescription = "Back",
                        onClick = onBack,
                        tint = palette.accent
                    )
                }
            },
            actions = actions,
            expandedHeight = 48.dp,
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = palette.navBarBackground,
                scrolledContainerColor = palette.navBarBackground,
                titleContentColor = palette.label,
                navigationIconContentColor = palette.accent,
                actionIconContentColor = palette.accent
            )
        )
        if (showDivider) {
            IosHairline()
        }
    }
}

/** Keep the top bar clear, but let the last row scroll above the navigation bar. */
@Composable
fun Modifier.scrollBelowTopBar(
    padding: PaddingValues,
    state: ScrollState = rememberScrollState()
): Modifier {
    // Keep these reads in layout: Scaffold updates its padding during measurement.
    val fixedPadding = object : PaddingValues by padding {
        override fun calculateBottomPadding() = 0.dp
    }
    val scrollPadding = object : PaddingValues by PaddingValues(0.dp) {
        override fun calculateBottomPadding() = padding.calculateBottomPadding()
    }
    return this.padding(fixedPadding)
        .consumeWindowInsets(fixedPadding)
        .verticalScroll(state)
        .padding(scrollPadding)
        .consumeWindowInsets(scrollPadding)
}

/** Minimal icon-button wrapper with a 48dp touch target, tinted iOS accent by default. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconButtonCompat(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = iosPalette.accent
) {
    Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(10.dp),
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

/** Muted iOS grouped-table section header aligned with inset card text. */
@Composable
fun SectionHeader(text: String, topSpacing: Dp = 20.dp, horizontalPadding: Dp = 32.dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
        color = iosPalette.secondaryLabel,
        modifier = Modifier.padding(start = horizontalPadding, end = horizontalPadding, top = topSpacing, bottom = 6.dp)
    )
}

/**
 * iOS settings row. Supports both standalone rounded-12dp white/dark cards
 * (default, for backward compatibility) and flush cells inside [IosGroupedList]
 * when [grouped] is true. Passing [badgeColor] draws the classic 29dp iOS
 * squircle icon badge; [showChevron] appends a muted disclosure arrow.
 */
@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    badgeColor: Color? = null,
    showChevron: Boolean = false,
    grouped: Boolean = false,
    destructive: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = iosPalette
    val resolvedBadge = badgeColor ?: if (destructive) palette.destructive else palette.gray
    val customTrailing = trailing

    val rowContent: @Composable () -> Unit = {
        val trailing: (@Composable () -> Unit)? = when {
            customTrailing != null && showChevron -> {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customTrailing()
                        IosDisclosureChevron()
                    }
                }
            }
            customTrailing != null -> customTrailing
            showChevron -> { { IosDisclosureChevron() } }
            else -> null
        }
        AdaptiveTrailingRow(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            leading = {
                IosIconBadge(
                    icon = icon,
                    backgroundColor = resolvedBadge
                )
            },
            trailing = trailing
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (destructive) palette.destructive else palette.label
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryLabel
                    )
                }
            }
        }
    }

    if (grouped) {
        rowContent()
    } else {
        Surface(
            color = palette.cardBackground,
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            rowContent()
        }
    }
}

/**
 * Full-screen column that centres its content when it fits and scrolls when it
 * does not.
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
 * Body text for dialogs. Scrolls once the text is taller than [maxHeight].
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
        color = iosPalette.label,
        modifier = Modifier
            .heightIn(max = maxHeight)
            .verticalScroll(rememberScrollState())
    )
}

/**
 * Plain "opens another page" row with label, optional value, and disclosure chevron.
 */
@Composable
fun SettingLinkRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosIconBadge(icon = icon, backgroundColor = palette.accent)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.label,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotEmpty()) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryLabel
            )
        }
        IosDisclosureChevron()
    }
}

/**
 * One left-aligned option inside a dialog's text slot.
 */
@Composable
fun DialogChoiceRow(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    style: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = style,
            color = if (enabled) palette.accent else palette.tertiaryLabel,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}
