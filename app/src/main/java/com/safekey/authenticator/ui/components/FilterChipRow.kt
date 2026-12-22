package com.safekey.authenticator.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.Tag
import com.safekey.authenticator.tags.TagColor
import com.safekey.authenticator.ui.theme.iosPalette

@Composable
fun FilterChipRow(
    tags: List<Tag>,
    selected: Set<String>,
    vm: MainViewModel,
    scrollState: ScrollState = rememberScrollState()
) {
    if (tags.isEmpty()) return
    Row(
        Modifier
            .horizontalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosTagPill(
            label = stringResource(R.string.filter_all),
            selected = selected.isEmpty(),
            onClick = { vm.clearTagFilter() }
        )
        tags.forEach { tag ->
            IosTagPill(
                label = tag.name,
                selected = tag.id in selected,
                dotColor = TagColor.toComposeColor(tag.color),
                onClick = { vm.toggleTagFilter(tag.id) }
            )
        }
    }
}

@Composable
fun IosTagPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dotColor: Color? = null
) {
    val palette = iosPalette
    val bg = if (selected) palette.accent else palette.cardBackground
    val fg = when {
        !enabled -> palette.tertiaryLabel
        selected -> Color.White
        else -> palette.label
    }
    Row(
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (dotColor != null) {
            Spacer(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else dotColor)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TagColorDot(color: String, modifier: Modifier = Modifier.size(10.dp)) {
    Spacer(
        modifier
            .clip(CircleShape)
            .background(TagColor.toComposeColor(color))
    )
}
