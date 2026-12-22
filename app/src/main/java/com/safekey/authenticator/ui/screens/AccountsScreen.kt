package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.safekey.authenticator.ui.components.IosActionSheet
import com.safekey.authenticator.ui.components.IosHairline
import com.safekey.authenticator.ui.components.IosPrimaryButton
import com.safekey.authenticator.ui.components.IosSearchBar
import com.safekey.authenticator.ui.components.IosSheetItem
import com.safekey.authenticator.ui.theme.iosPalette

private val ItemSpacingPx = 10.dp
// Bottom breathing room above the home indicator (the + action moved into the iOS top bar).
private val AccountListFabClearance = 24.dp

/** Floor height for account rows; expands cleanly when larger font scaling is enabled. */
private val CardMinHeightPx = 74.dp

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
    val palette = iosPalette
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
        containerColor = palette.groupedBackground,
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
                AccountsHomeHeader(
                    title = stringResource(R.string.app_name),
                    onSearch = { searching = true },
                    onAdd = { showAddSheet = true },
                    onSettings = onOpenSettings
                )
            }
        }
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        // The list draws to the window edge. Its tail scrolls above the
        // navigation bar; the other states stay within the safe area.
        val bodyPadding = PaddingValues(
            start = padding.calculateStartPadding(layoutDirection),
            top = padding.calculateTopPadding(),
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
                        color = palette.secondaryLabel,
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
                            top = if (filterRow == null) 12.dp else 8.dp,
                            bottom = bottomInset + AccountListFabClearance
                        ),
                        state = listState
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        IosActionSheet(
            title = stringResource(R.string.add_account),
            cancelLabel = stringResource(R.string.cancel),
            onDismiss = { showAddSheet = false },
            items = listOf(
                IosSheetItem(
                    label = stringResource(R.string.scan_qr),
                    icon = AppIcons.QrCodeScanner,
                    onClick = {
                        showAddSheet = false
                        onAddScan()
                    }
                ),
                IosSheetItem(
                    label = stringResource(R.string.enter_manually),
                    icon = AppIcons.Keyboard,
                    onClick = {
                        showAddSheet = false
                        onAddManual()
                    }
                ),
                IosSheetItem(
                    label = stringResource(R.string.paste_uri),
                    icon = AppIcons.ContentPaste,
                    onClick = {
                        showAddSheet = false
                        onAddPaste()
                    }
                )
            )
        )
    }
}

@Composable
private fun AccountsHomeHeader(
    title: String,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit
) {
    val palette = iosPalette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.navBarBackground)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButtonCompat(
                icon = AppIcons.MagnifyingGlass,
                contentDescription = stringResource(R.string.search_hint),
                onClick = onSearch,
                tint = palette.accent
            )
            IconButtonCompat(
                icon = AppIcons.Plus,
                contentDescription = stringResource(R.string.add_account),
                onClick = onAdd,
                tint = palette.accent
            )
            IconButtonCompat(
                icon = AppIcons.Settings,
                contentDescription = stringResource(R.string.settings_title),
                onClick = onSettings,
                tint = palette.accent
            )
        }
        IosHairline()
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = iosPalette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.navBarBackground)
            .statusBarsPadding()
    ) {
        IosSearchBar(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.search_hint),
            cancelLabel = stringResource(R.string.cancel),
            onCancel = onClose
        )
        IosHairline()
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val palette = iosPalette
    Column(
        modifier = modifier
            .padding(horizontal = 36.dp, vertical = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = AppIcons.Security,
            contentDescription = null,
            modifier = Modifier.size(52.dp),
            tint = palette.tertiaryLabel
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            color = palette.label,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        IosPrimaryButton(
            text = stringResource(R.string.empty_action),
            icon = AppIcons.Plus,
            onClick = onAdd
        )
    }
}

/** Shown while the account feed is still loading and decrypting (cold start). */
@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    val palette = iosPalette
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.dp,
            color = palette.secondaryLabel
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryLabel
        )
    }
}

/** Plain (non-draggable) account list — ordering comes from the sort mode setting. */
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
