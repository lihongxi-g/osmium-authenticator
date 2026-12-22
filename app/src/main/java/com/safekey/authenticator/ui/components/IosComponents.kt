package com.safekey.authenticator.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.safekey.authenticator.ui.theme.iosPalette

/**
 * Crisp 0.5dp iOS hairline separator.
 */
@Composable
fun IosHairline(
    modifier: Modifier = Modifier,
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startInset, end = endInset)
            .height(0.5.dp)
            .background(iosPalette.separator.copy(alpha = if (iosPalette.isDark) 0.9f else 0.7f))
    )
}

/**
 * Classic iOS Settings squircle icon badge (29x29dp, 7dp radius, flat solid fill).
 */
@Composable
fun IosIconBadge(
    icon: ImageVector,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 29.dp,
    iconSize: Dp = 17.dp,
    tint: Color = Color.White
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(7.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = tint
        )
    }
}

/**
 * Muted right-pointing iOS disclosure chevron (`>`).
 */
@Composable
fun IosDisclosureChevron(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = iosPalette.chevron
) {
    Icon(
        imageVector = AppIcons.ChevronRight,
        contentDescription = null,
        modifier = modifier.size(size),
        tint = tint
    )
}

/**
 * Authentic iOS toggle switch (51x31dp capsule, green ON track, pure white thumb
 * with subtle elevation, zero border stroke or inner dot).
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = iosPalette
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.switchOn else palette.switchOff,
        animationSpec = tween(durationMillis = 180),
        label = "ios_switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ios_switch_thumb"
    )

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(
                    elevation = 2.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.25f)
                )
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/**
 * Inset grouped card container: white surface on light grouped background,
 * elevated `#1C1C1E` surface on OLED dark background. Automatically omits the
 * hairline after the final item and renders nothing when [rows] is empty.
 */
@Composable
fun IosGroupedList(
    rows: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    separatorStartInset: Dp = 60.dp,
    horizontalPadding: Dp = 16.dp
) {
    if (rows.isEmpty()) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        shape = RoundedCornerShape(12.dp),
        color = iosPalette.cardBackground,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { index, row ->
                row()
                if (index < rows.lastIndex) {
                    IosHairline(startInset = separatorStartInset)
                }
            }
        }
    }
}

/**
 * Single inset grouped surface card wrapping free-form content.
 */
@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    cornerRadius: Dp = 12.dp,
    backgroundColor: Color = iosPalette.cardBackground,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Clean muted footer note beneath an inset grouped section.
 */
@Composable
fun IosSectionFooter(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = iosPalette.secondaryLabel
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = modifier.padding(start = 32.dp, end = 32.dp, top = 6.dp, bottom = 4.dp)
    )
}

/**
 * Minimal circular countdown arc for TOTP codes.
 * Turns orange at <=10s and iOS red at <=5s.
 */
@Composable
fun IosCountdownRing(
    remainingFraction: Float,
    remainingSeconds: Int,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    strokeWidth: Dp = 2.dp
) {
    val palette = iosPalette
    val targetProgress = remainingFraction.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 300),
        label = "countdown_sweep"
    )
    val arcColor by animateColorAsState(
        targetValue = when {
            remainingSeconds <= 5 -> palette.destructive
            remainingSeconds <= 10 -> palette.orange
            else -> palette.accent
        },
        animationSpec = tween(durationMillis = 200),
        label = "countdown_color"
    )
    val trackColor = palette.fill

    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val diameter = this.size.minDimension - strokePx
        val topLeft = Offset(inset, inset)
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = arcColor,
            startAngle = -90f,
            sweepAngle = animatedProgress * 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

/**
 * iOS primary solid action button (12dp rounded rect, 48dp min height).
 */
@Composable
fun IosPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = iosPalette.accent,
    contentColor: Color = Color.White,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.4f),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        enabled = enabled,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = contentColor
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * iOS soft-tinted secondary button (12dp rounded rect, subtle accent fill).
 */
@Composable
fun IosTintedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = iosPalette.accent,
    backgroundColor: Color = iosPalette.accentTint,
    icon: ImageVector? = null
) {
    IosPrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        backgroundColor = backgroundColor,
        contentColor = accentColor,
        icon = icon
    )
}

/**
 * Authentic iOS rounded-10dp search field with leading magnifying glass,
 * placeholder, clear button, and trailing blue cancel text button.
 */
@Composable
fun IosSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    cancelLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.fill)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = AppIcons.MagnifyingGlass,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = palette.secondaryLabel
                )
                Spacer(Modifier.width(6.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.secondaryLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.label),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = AppIcons.ClearCircle,
                        contentDescription = cancelLabel,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onQueryChange("") },
                        tint = palette.secondaryLabel
                    )
                }
            }
        }
        Text(
            text = cancelLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.accent,
            maxLines = 1,
            modifier = Modifier
                .clickable(onClick = onCancel)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        )
    }
}

/**
 * Clean iOS text field without Material floating outline cutout.
 */
@Composable
fun IosTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = iosPalette
    val borderColor = if (isError) palette.destructive else Color.Transparent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.fill)
            .then(
                if (isError) Modifier.border(1.dp, borderColor, RoundedCornerShape(10.dp))
                else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.secondaryLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.label),
                cursorBrush = SolidColor(palette.accent),
                visualTransformation = visualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Authentic iOS segmented control (muted track with elevated white/dark pill thumb).
 */
@Composable
fun <T> IosSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(palette.fill)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(
                                    elevation = if (palette.isDark) 0.dp else 1.dp,
                                    shape = RoundedCornerShape(7.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.14f),
                                    spotColor = Color.Black.copy(alpha = 0.14f)
                                )
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (palette.isDark) Color(0xFF636366)
                                    else Color.White
                                )
                        } else {
                            Modifier.clip(RoundedCornerShape(7.dp))
                        }
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = palette.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * One action item inside an [IosAlertDialog] or [IosActionSheet].
 */
data class IosDialogAction(
    val label: String,
    val onClick: () -> Unit,
    val destructive: Boolean = false,
    val bold: Boolean = false,
    val enabled: Boolean = true
)

/**
 * Authentic iOS alert dialog: 14dp rounded card, centered bold title,
 * hairline-divided 44dp actions. Keeps `dismissOnClickOutside = false` by
 * default so accidental taps never discard confirmations.
 */
@Composable
fun IosAlertDialog(
    title: String?,
    actions: List<IosDialogAction>,
    onDismissRequest: () -> Unit = {},
    dismissOnClickOutside: Boolean = false,
    dismissOnBackPress: Boolean = false,
    maxWidth: Dp = 310.dp,
    contentHorizontalPadding: Dp = 20.dp,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val palette = iosPalette
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            shape = RoundedCornerShape(14.dp),
            color = palette.alertBackground,
            tonalElevation = 0.dp,
            shadowElevation = if (palette.isDark) 0.dp else 12.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = contentHorizontalPadding, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            ),
                            color = palette.label,
                            textAlign = TextAlign.Center
                        )
                        if (content != null) Spacer(Modifier.height(8.dp))
                    }
                    if (content != null) {
                        CompositionLocalProvider(LocalContentColor provides palette.label) {
                            content()
                        }
                    }
                }
                if (actions.isNotEmpty()) {
                    IosHairline()
                    val visualWidth: (String) -> Int = { label ->
                        label.sumOf { ch -> if (ch.code > 0x2E7F) 2 else 1 }
                    }
                    val horizontalPair = actions.size == 2 &&
                        actions.all { visualWidth(it.label) <= 12 }
                    if (horizontalPair) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                                .heightIn(min = 44.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IosAlertButton(
                                action = actions[0],
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .fillMaxHeight()
                                    .background(palette.separator.copy(alpha = if (palette.isDark) 0.9f else 0.7f))
                            )
                            IosAlertButton(
                                action = actions[1],
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            actions.forEachIndexed { index, action ->
                                IosAlertButton(
                                    action = action,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (index < actions.lastIndex) {
                                    IosHairline()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosAlertButton(
    action: IosDialogAction,
    modifier: Modifier = Modifier
) {
    val palette = iosPalette
    val color = when {
        !action.enabled -> palette.tertiaryLabel
        action.destructive -> palette.destructive
        else -> palette.accent
    }
    Box(
        modifier = modifier
            .heightIn(min = 46.dp)
            .clickable(enabled = action.enabled, onClick = action.onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = action.label,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = if (action.bold) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 17.sp
            ),
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Detached iOS action sheet item.
 */
data class IosSheetItem(
    val label: String,
    val icon: ImageVector? = null,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Authentic iOS bottom action sheet: detached rounded-14dp action group plus
 * a separate rounded-14dp Cancel card floating above the navigation bar inset.
 */
@Composable
fun IosActionSheet(
    title: String?,
    items: List<IosSheetItem>,
    cancelLabel: String,
    onDismiss: () -> Unit
) {
    val palette = iosPalette
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.alertBackground,
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (title != null) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = palette.secondaryLabel,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                            )
                            IosHairline()
                        }
                        items.forEachIndexed { index, item ->
                            val tint = if (item.destructive) palette.destructive else palette.accent
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable(onClick = item.onClick)
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (item.icon != null) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(21.dp),
                                        tint = tint
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 18.sp
                                    ),
                                    color = tint,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (index < items.lastIndex) {
                                IosHairline()
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBackground,
                    tonalElevation = 0.dp,
                    onClick = onDismiss
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(PaddingValues(horizontal = 20.dp, vertical = 14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cancelLabel,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp
                            ),
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
