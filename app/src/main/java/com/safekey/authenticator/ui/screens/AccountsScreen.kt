package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import com.safekey.authenticator.ui.components.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.safekey.authenticator.AccountUi
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.model.Account
import com.safekey.authenticator.security.ClipboardHelper
import com.safekey.authenticator.tags.TagPresentation
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.CodeCard
import com.safekey.authenticator.ui.components.FilterChipRow
import com.safekey.authenticator.ui.components.IconButtonCompat
import com.safekey.authenticator.ui.components.SimpleTopBar

private val ItemSpacingPx = 8.dp
// Clears the standard 56dp FAB, Scaffold's 16dp offset, and 16dp above it.
private val AccountListFabClearance = 88.dp

/**
 * Floor, not a fixed height: the text-size setting can grow the title block
 * (title + subtitle + tag row) past what 96dp holds, and a fixed height would
 * clip it. At the default step the content is shorter than this, so the floor
 * wins and the card looks exactly as before.
 */
private val CardMinHeightPx = 96.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    vm: MainViewModel,
    listState: LazyListState,
    tagRowState: ScrollState,
    onAddScan: () -> Unit,
    onAddManual: () -> Unit,
    onAddPaste: () -> Unit,
    onOpenDetail: (Account) -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiList by vm.filteredSortedAccountUiList.collectAsState()
    val allUiList by vm.sortedAccountUiList.collectAsState()
    val accountsLoaded by vm.accountsLoaded.collectAsState()
    val tags by vm.tags.collectAsState()
    val selectedTagIds by vm.selectedTagIds.collectAsState()
    val settings by vm.settings.collectAsState()
    val search by vm.searchQuery.collectAsState()
    // Saveable: the query lives in the ViewModel, so losing this flag across a
    // gate round-trip left the list filtered with no visible search bar.
    var searching by rememberSaveable { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val showAccountList = accountsLoaded && allUiList.isNotEmpty() && uiList.isNotEmpty()
    val filterRow: (@Composable () -> Unit)? =
        if (TagPresentation.shouldShowFilterRow(settings.tagsEnabled, tags)) {
            @Composable { FilterChipRow(tags, selectedTagIds, vm, tagRowState) }
        } else null

    Scaffold(
        topBar = {
            if (searching) {
                SearchTopBar(
                    query = search,
                    onQueryChange = vm::setSearchQuery,
                    onClose = {
                        vm.setSearchQuery("")
                        searching = false
                    }
                )
            } else {
                SimpleTopBar(
                    title = stringResource(R.string.app_name),
                    actions = {
                        IconButtonCompat(
                            icon = AppIcons.Search,
                            contentDescription = stringResource(R.string.search_hint),
                            onClick = { searching = true }
                        )
                        IconButtonCompat(
                            icon = AppIcons.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            onClick = onOpenSettings
                        )
                    }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(AppIcons.Add, contentDescription = stringResource(R.string.add_account))
            }
        }
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        val topInset = padding.calculateTopPadding()
        // The list draws to the window edge and slides under the translucent top
        // bar, so its top inset is carried as list content padding instead. The
        // other states stay within the safe area as before.
        val bodyPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection),
            top = if (showAccountList) 0.dp else topInset,
            end = padding.calculateEndPadding(layoutDirection),
            bottom = if (showAccountList) 0.dp else bottomInset
        )
        Column(
            Modifier.fillMaxSize().padding(bodyPadding).consumeWindowInsets(bodyPadding)
        ) {
            if (!showAccountList) filterRow?.invoke()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    !accountsLoaded -> LoadingState(
                        modifier = Modifier.align(Alignment.Center)
                    )
                    allUiList.isEmpty() -> EmptyState(
                        onAdd = { showAddSheet = true },
                        modifier = Modifier.align(Alignment.Center)
                    )
                    !showAccountList -> Text(
                        text = stringResource(R.string.no_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    else -> AccountList(
                        items = uiList,
                        hideCodes = settings.hideCodes,
                        showTags = settings.tagsEnabled,
                        showIcons = settings.showIcons,
                        letterIcons = settings.letterIcons,
                        onCopyCode = { ui ->
                            ClipboardHelper.copy(context, ui.code)
                            vm.incrementCopyCount(ui.account.id)
                            vm.showToast(context.getString(R.string.code_copied))
                        },
                        onOpen = onOpenDetail,
                        filterRow = filterRow,
                        contentPadding = PaddingValues(
                            top = topInset + if (filterRow == null) 4.dp else 0.dp,
                            bottom = bottomInset + AccountListFabClearance
                        ),
                        state = listState
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddAccountSheet(
            onScan = {
                showAddSheet = false
                onAddScan()
            },
            onManual = {
                showAddSheet = false
                onAddManual()
            },
            onPaste = {
                showAddSheet = false
                onAddPaste()
            },
            onDismiss = { showAddSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp)
        )
        IconButtonCompat(
            icon = AppIcons.Close,
            contentDescription = stringResource(R.string.close),
            onClick = onClose
        )
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = AppIcons.Security,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        ExtendedFloatingActionButton(
            onClick = onAdd,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = { Icon(AppIcons.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.empty_action)) }
        )
    }
}

/** Shown while the account feed is still loading and decrypting (cold
 *  start). Replaces the empty-state flash; the real empty state only
 *  renders after the feed has actually delivered a batch. */
@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAccountSheet(
    onScan: () -> Unit,
    onManual: () -> Unit,
    onPaste: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.add_account),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            )
            AddSheetRow(
                icon = AppIcons.QrCodeScanner,
                title = stringResource(R.string.scan_qr),
                onClick = onScan
            )
            AddSheetRow(
                icon = AppIcons.Keyboard,
                title = stringResource(R.string.enter_manually),
                onClick = onManual
            )
            AddSheetRow(
                icon = AppIcons.ContentPaste,
                title = stringResource(R.string.paste_uri),
                onClick = onPaste
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddSheetRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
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
            modifier = Modifier.padding(start = 16.dp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Plain (non-draggable) account list — ordering comes from the sort mode
 *  setting instead of drag gestures. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AccountList(
    items: List<AccountUi>,
    hideCodes: Boolean,
    showTags: Boolean,
    showIcons: Boolean,
    letterIcons: Boolean,
    onCopyCode: (AccountUi) -> Unit,
    onOpen: (Account) -> Unit,
    filterRow: (@Composable () -> Unit)?,
    contentPadding: PaddingValues,
    state: LazyListState
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = state,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(ItemSpacingPx)
    ) {
        // Account keys are strings; a numeric key cannot collide with imported accounts.
        if (filterRow != null) item(key = 0) { filterRow() }
        items(items, key = { it.account.id }) { ui ->
            CodeCard(
                ui = ui,
                hideCode = hideCodes,
                showTags = showTags,
                showIcons = showIcons,
                letterIcons = letterIcons,
                onCopyCode = { onCopyCode(ui) },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .heightIn(min = CardMinHeightPx)
                    .combinedClickable(
                        onClick = { onOpen(ui.account) },
                        onLongClick = null,
                        onLongClickLabel = null
                    )
            )
        }
    }
}
