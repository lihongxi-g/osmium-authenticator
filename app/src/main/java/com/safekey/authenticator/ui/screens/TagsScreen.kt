package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.Tag
import com.safekey.authenticator.tags.TagColor
import com.safekey.authenticator.tags.TagRules
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosAlertDialog
import com.safekey.authenticator.ui.components.IosDialogAction
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosPrimaryButton
import com.safekey.authenticator.ui.components.IosTextField
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.TagColorDot
import com.safekey.authenticator.ui.theme.iosPalette

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TagsScreen(vm: MainViewModel, onBack: () -> Unit, onManageAccounts: (Tag) -> Unit) {
    val tags by vm.tags.collectAsState()
    val accounts by vm.accounts.collectAsState()
    val palette = iosPalette
    var editing by remember { mutableStateOf<Tag?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Tag?>(null) }

    Scaffold(topBar = { SimpleTopBar(stringResource(R.string.tags_title), onBack) }) { padding ->
        val headerPadding = object : PaddingValues by padding {
            override fun calculateBottomPadding() = 0.dp
        }
        Column(
            Modifier.fillMaxSize().padding(headerPadding).padding(start = 16.dp, top = 12.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosPrimaryButton(
                text = stringResource(R.string.tags_create),
                onClick = { creating = true }
            )
            if (tags.isEmpty()) {
                Text(
                    stringResource(R.string.tags_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 20.dp)
                ) {
                    item(key = "tags_card") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.cardBackground,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                tags.forEachIndexed { index, tag ->
                                    val count = accounts.count { account -> account.tags.any { it.id == tag.id } }
                                    // Tapping the row (not the two icon buttons) opens the
                                    // account picker for this tag — that is where accounts
                                    // get classified, so it stays off the account list.
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onManageAccounts(tag) }
                                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TagColorDot(tag.color, Modifier.size(12.dp))
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(tag.name, style = MaterialTheme.typography.bodyLarge, color = palette.label)
                                            Text(
                                                stringResource(R.string.tag_account_count, count),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.secondaryLabel
                                            )
                                        }
                                        IconButton(onClick = { editing = tag }) {
                                            Icon(AppIcons.Edit, stringResource(R.string.tags_edit), tint = palette.accent)
                                        }
                                        IconButton(onClick = { deleting = tag }) {
                                            Icon(AppIcons.Delete, stringResource(R.string.tags_delete), tint = palette.destructive)
                                        }
                                    }
                                    if (index < tags.lastIndex) {
                                        IosHairline(startInset = 40.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val draft = editing ?: if (creating) Tag("", "", TagColor.BLUE, 0, 0) else null
    TagEditorDialog(
        tag = draft,
        // Names taken by the *other* tags. The editor rejects a duplicate here,
        // before the repository's require() guard can throw.
        takenNames = tags.filter { it.id != draft?.id }.map { it.name },
        onDismiss = { editing = null; creating = false },
        onSave = { tag, name, color ->
            if (tag.id.isEmpty()) vm.createTag(name, color) else vm.updateTag(tag, name, color)
            editing = null; creating = false
        }
    )

    deleting?.let { tag ->
        val count = accounts.count { account -> account.tags.any { it.id == tag.id } }
        IosAlertDialog(
            title = stringResource(R.string.tags_delete_title),
            actions = listOf(
                IosDialogAction(
                    label = stringResource(R.string.cancel),
                    onClick = { deleting = null }
                ),
                IosDialogAction(
                    label = stringResource(R.string.tags_delete),
                    destructive = true,
                    bold = true,
                    onClick = { vm.deleteTag(tag); deleting = null }
                )
            )
        ) {
            Text(
                stringResource(R.string.tags_delete_message, tag.name, count),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryLabel
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun TagEditorDialog(
    tag: Tag?,
    takenNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (Tag, String, String) -> Unit
) {
    if (tag == null) return
    val palette = iosPalette
    // Presets stored before the swatch grid existed (e.g. "blue") are shown as
    // their hex value so the grid always has a visible selection.
    var name by remember(tag.id) { mutableStateOf(tag.name) }
    var color by remember(tag.id) { mutableStateOf(TagColor.hexFor(tag.color)) }
    var nameErrorRes by remember(tag.id) { mutableStateOf<Int?>(null) }
    var colorError by remember(tag.id) { mutableStateOf(false) }
    val selectedSwatch = TagColor.paletteEntryFor(color)
    val previewHex = if (TagColor.isValid(color)) TagColor.hexFor(color) else TagColor.hexFor(TagColor.BLUE)

    fun validate(): Boolean {
        val clean = TagRules.normalizeName(name)
        nameErrorRes = when {
            !TagRules.isValidName(clean) -> R.string.tag_name_invalid
            TagRules.isDuplicate(clean, takenNames) -> R.string.tag_name_duplicate
            else -> null
        }
        colorError = !TagColor.isValid(color)
        return nameErrorRes == null && !colorError
    }

    IosAlertDialog(
        title = if (tag.id.isEmpty()) stringResource(R.string.tags_create) else stringResource(R.string.tags_edit),
        actions = listOf(
            IosDialogAction(
                label = stringResource(R.string.cancel),
                onClick = onDismiss
            ),
            IosDialogAction(
                label = stringResource(R.string.save),
                bold = true,
                onClick = {
                    if (validate()) onSave(tag, TagRules.normalizeName(name), color)
                }
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live preview of the row this tag will get in the account list.
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagColorDot(previewHex, Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = name.trim().ifBlank { "—" },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.label,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = previewHex,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = palette.secondaryLabel
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                IosTextField(
                    value = name,
                    onValueChange = { name = it; nameErrorRes = null },
                    placeholder = stringResource(R.string.tag_name),
                    singleLine = true,
                    isError = nameErrorRes != null
                )
                nameErrorRes?.let { res ->
                    Text(
                        stringResource(res),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.destructive
                    )
                }
            }
            Text(stringResource(R.string.tag_color), style = MaterialTheme.typography.labelLarge, color = palette.secondaryLabel)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TagColor.PALETTE.forEach { value ->
                    PaletteSwatch(
                        value = value,
                        selected = value.equals(selectedSwatch, ignoreCase = true),
                        onClick = { color = value; colorError = false }
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                IosTextField(
                    value = color,
                    onValueChange = { raw ->
                        // Hex digits only, so a single stray character cannot
                        // leave the field invalid halfway through typing.
                        val filtered = raw.uppercase().filter { it == '#' || it in "0123456789ABCDEF" }.take(7)
                        color = if (filtered.isEmpty() || filtered.startsWith("#")) filtered else "#$filtered"
                        colorError = false
                    },
                    placeholder = "#3F51B5",
                    singleLine = true,
                    isError = colorError
                )
                Text(
                    stringResource(
                        if (colorError) R.string.tag_custom_color_invalid else R.string.tag_custom_color_hint
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (colorError) palette.destructive else palette.secondaryLabel
                )
            }
        }
    }
}

/** One preset swatch: a 34dp circle, ringed with the accent color when picked. */
@Composable
private fun PaletteSwatch(value: String, selected: Boolean, onClick: () -> Unit) {
    val fill = TagColor.toComposeColor(value)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(fill)
            .then(
                if (selected) {
                    Modifier.border(2.5.dp, iosPalette.accent, CircleShape)
                } else {
                    Modifier.border(1.dp, iosPalette.separator, CircleShape)
                }
            )
            .clickable { onClick() }
            .semantics { contentDescription = value },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                AppIcons.Checkmark,
                contentDescription = null,
                tint = if (fill.luminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
