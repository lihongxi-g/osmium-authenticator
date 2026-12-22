package com.safekey.authenticator.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safekey.authenticator.MainViewModel
import com.safekey.authenticator.R
import com.safekey.authenticator.data.AppSettings
import com.safekey.authenticator.data.LanguagePrefs
import com.safekey.authenticator.ui.components.AppIcons
import com.safekey.authenticator.ui.components.IosCountdownRing
import com.safekey.authenticator.ui.components.IosDisclosureChevron
import com.safekey.authenticator.ui.components.IosGroupedCard
import com.safekey.authenticator.ui.components.IosGroupedList
import com.safekey.authenticator.ui.components.IosSectionFooter
import com.safekey.authenticator.ui.components.IosSwitch
import com.safekey.authenticator.ui.components.IosTagPill
import com.safekey.authenticator.ui.components.SettingRow
import com.safekey.authenticator.ui.components.SimpleTopBar
import com.safekey.authenticator.ui.components.scrollBelowTopBar
import com.safekey.authenticator.ui.navigation.Screen
import com.safekey.authenticator.ui.theme.AppTypography
import com.safekey.authenticator.ui.theme.LocalFontScale
import com.safekey.authenticator.ui.theme.interfaceFontFamily
import com.safekey.authenticator.ui.theme.iosPalette
import com.safekey.authenticator.ui.theme.monospaceFamily
import com.safekey.authenticator.ui.theme.previewHaptic
import com.safekey.authenticator.ui.theme.scaledTo
import kotlin.math.roundToInt

/** Second-level settings page: appearance. */
@Composable
fun AppearanceSettingsScreen(
    vm: MainViewModel,
    hiddenFeatures: Set<String>,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val context = LocalContext.current
    val palette = iosPalette

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.settings_appearance), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                rows = buildList {
                    if ("theme" !in hiddenFeatures) add {
                        SettingRow(
                            icon = if (settings.themeMode == AppSettings.THEME_DARK) AppIcons.DarkMode else AppIcons.LightMode,
                            badgeColor = palette.accent,
                            title = stringResource(R.string.theme_mode),
                            grouped = true,
                            showChevron = true,
                            trailing = {
                                Text(
                                    text = when (settings.themeMode) {
                                        AppSettings.THEME_LIGHT -> stringResource(R.string.theme_light)
                                        AppSettings.THEME_DARK -> stringResource(R.string.theme_dark)
                                        else -> stringResource(R.string.theme_system)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLabel
                                )
                            },
                            onClick = { vm.nav.push(Screen.ThemeSettings) }
                        )
                    }
                    if ("fontFamily" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.TextFields,
                            badgeColor = palette.indigo,
                            title = stringResource(R.string.font_family_title),
                            description = stringResource(R.string.font_family_desc),
                            grouped = true,
                            showChevron = true,
                            trailing = {
                                Text(
                                    text = stringResource(fontFamilyLabelRes(settings.fontFamily)),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLabel
                                )
                            },
                            onClick = { vm.nav.push(Screen.FontFamilySettings) }
                        )
                    }
                    if ("fontSize" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.FormatSize,
                            badgeColor = palette.gray,
                            title = stringResource(R.string.font_size_title),
                            description = stringResource(R.string.font_size_desc),
                            grouped = true,
                            showChevron = true,
                            trailing = {
                                Text(
                                    text = if (settings.fontScaleEnabled) "${settings.fontScalePercent}%"
                                    else stringResource(R.string.font_size_off),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLabel
                                )
                            },
                            onClick = { vm.nav.push(Screen.FontSettings) }
                        )
                    }
                    if ("haptic" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.Vibration,
                            badgeColor = palette.orange,
                            title = stringResource(R.string.haptic_title),
                            grouped = true,
                            showChevron = true,
                            trailing = {
                                Text(
                                    text = if (settings.hapticEnabled) "${settings.hapticIntensityPercent}%"
                                    else stringResource(R.string.haptic_off),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLabel
                                )
                            },
                            onClick = { vm.nav.push(Screen.HapticSettings) }
                        )
                    }
                    if ("icons" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.ImageIcon,
                            badgeColor = palette.green,
                            title = stringResource(R.string.icon_settings_title),
                            description = stringResource(R.string.icon_settings_desc),
                            grouped = true,
                            showChevron = true,
                            trailing = {
                                Text(
                                    text = stringResource(
                                        if (settings.showIcons) R.string.icon_show_on else R.string.icon_show_off
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLabel
                                )
                            },
                            onClick = { vm.nav.push(Screen.IconSettings) }
                        )
                    }
                    if ("predictiveBack" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.ChevronLeft,
                            badgeColor = palette.teal,
                            title = stringResource(R.string.predictive_back_title),
                            description = stringResource(R.string.predictive_back_desc),
                            grouped = true,
                            trailing = {
                                IosSwitch(
                                    checked = settings.predictiveBackAnimation,
                                    onCheckedChange = { vm.setPredictiveBackAnimation(it) }
                                )
                            }
                        )
                    }
                    if ("sort" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.SwapVert,
                            badgeColor = palette.purple,
                            title = stringResource(R.string.sort_mode),
                            description = stringResource(R.string.sort_mode_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { vm.nav.push(Screen.SortOrder) }
                        )
                    }
                    if ("tags" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.Palette,
                            badgeColor = palette.pink,
                            title = stringResource(R.string.tags_title),
                            description = stringResource(R.string.tags_settings_desc),
                            grouped = true,
                            showChevron = true,
                            onClick = { vm.nav.push(Screen.TagSettings) }
                        )
                    }
                    if ("language" !in hiddenFeatures) add {
                        SettingRow(
                            icon = AppIcons.Language,
                            badgeColor = palette.accent,
                            title = stringResource(R.string.language),
                            grouped = true,
                            showChevron = true,
                            trailing = {
                                Text(
                                    text = when (LanguagePrefs.get(context)) {
                                        "zh" -> stringResource(R.string.lang_zh)
                                        "zh-TW", "zh-Hant" -> stringResource(R.string.lang_zh_tw)
                                        "en" -> stringResource(R.string.lang_en)
                                        "es" -> stringResource(R.string.lang_es)
                                        "ja" -> stringResource(R.string.lang_ja)
                                        "ko" -> stringResource(R.string.lang_ko)
                                        "de" -> stringResource(R.string.lang_de)
                                        "ru" -> stringResource(R.string.lang_ru)
                                        "fr" -> stringResource(R.string.lang_fr)
                                        "hi" -> stringResource(R.string.lang_hi)
                                        else -> stringResource(R.string.lang_system)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.secondaryLabel
                                )
                            },
                            onClick = { vm.nav.push(Screen.LanguageSettings) }
                        )
                    }
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Third-level settings page: interface typeface. */
@Composable
fun FontFamilySettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val context = LocalContext.current
    val palette = iosPalette
    val sample = stringResource(R.string.font_family_sample)

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.font_family_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            if (isChineseUi(context)) {
                IosGroupedCard {
                    FontUnavailableNotice(onOpenLanguage = { vm.nav.push(Screen.LanguageSettings) })
                }
                return@Column
            }

            IosGroupedList(
                separatorStartInset = 16.dp,
                rows = FONT_CHOICES.map { choice ->
                    @Composable {
                        val preview = remember(choice.key) { interfaceFontFamily(choice.key) }
                        FontChoiceRow(
                            title = stringResource(choice.nameRes),
                            sample = sample,
                            selected = settings.fontFamily == choice.key,
                            family = preview,
                            onClick = { vm.setFontFamily(choice.key) }
                        )
                    }
                }
            )

            Spacer(Modifier.height(16.dp))
            IosGroupedCard {
                FontWeightRow(
                    body = settings.fontWeightBody,
                    fontKey = settings.fontFamily,
                    enabled = settings.fontFamily != AppSettings.FONT_FAMILY_SYSTEM,
                    onChange = { vm.setFontWeightBody(it) }
                )
            }

            Spacer(Modifier.height(16.dp))
            IosGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.nav.push(Screen.FontNotes) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.font_notes_title),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.label
                        )
                        Text(
                            text = stringResource(R.string.font_notes_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryLabel
                        )
                    }
                    IosDisclosureChevron()
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun isChineseUi(context: android.content.Context): Boolean =
    LanguagePrefs.isChinese(context)

@Composable
private fun FontUnavailableNotice(onOpenLanguage: () -> Unit) {
    val context = LocalContext.current
    val palette = iosPalette
    val languageWord = stringResource(R.string.language)
    val linkColor = palette.accent
    val body = stringResource(R.string.font_unavailable_body, languageWord)
    val linkStart = body.indexOf(languageWord)
    val linkEnabled = LanguagePrefs.get(context) != null

    val annotated = remember(body, languageWord, linkColor, linkEnabled) {
        buildAnnotatedString {
            append(body)
            if (linkEnabled && linkStart >= 0) {
                addStyle(
                    SpanStyle(
                        color = linkColor,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline
                    ),
                    linkStart,
                    linkStart + languageWord.length
                )
            }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
        Text(
            text = stringResource(R.string.font_unavailable_title),
            style = MaterialTheme.typography.titleMedium,
            color = palette.label
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = annotated,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryLabel,
            onTextLayout = { layout = it },
            modifier = if (linkEnabled) {
                Modifier.pointerInput(body) {
                    detectTapGestures { position ->
                        val result = layout ?: return@detectTapGestures
                        val offset = result.getOffsetForPosition(position)
                        if (linkStart >= 0 && offset in linkStart until (linkStart + languageWord.length)) {
                            onOpenLanguage()
                        }
                    }
                }
            } else {
                Modifier
            }
        )
    }
}

@Composable
private fun FontWeightRow(
    body: Int,
    fontKey: String,
    enabled: Boolean,
    onChange: (Int) -> Unit
) {
    val palette = iosPalette
    val stops = remember(fontKey) { AppSettings.fontWeightStops(fontKey) }
    val current = remember(body, stops) { AppSettings.snapFontWeightBody(body, fontKey) }
    var draft by remember(current) { mutableFloatStateOf(current.toFloat()) }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.font_weight_title),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.label,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${draft.roundToInt()}",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = palette.secondaryLabel
            )
        }
        Slider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = {
                onChange(AppSettings.snapFontWeightBody(draft.roundToInt(), fontKey))
            },
            valueRange = stops.first().toFloat()..stops.last().toFloat(),
            steps = (stops.size - 2).coerceAtLeast(0),
            enabled = enabled && stops.size > 1,
            colors = SliderDefaults.colors(
                thumbColor = palette.cardBackground,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.fill
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = stringResource(
                if (enabled) R.string.font_weight_desc else R.string.font_weight_system_hint
            ),
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryLabel
        )
    }
}

@Composable
fun FontNotesScreen(onBack: () -> Unit) {
    val palette = iosPalette
    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.font_notes_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            IosSectionFooter(
                text = stringResource(R.string.font_notes_intro),
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
            )
            IosGroupedList(
                separatorStartInset = 16.dp,
                rows = FONT_NOTES.map { note ->
                    @Composable {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = stringResource(note.nameRes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.label
                            )
                            val scriptLabels = mutableListOf<String>()
                            for (res in note.scripts) scriptLabels.add(stringResource(res))
                            Text(
                                text = FONT_LICENSE + " · " + scriptLabels.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryLabel
                            )
                        }
                    }
                }
            )
            IosSectionFooter(
                text = stringResource(R.string.font_family_note),
                modifier = Modifier.padding(top = 6.dp, bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun FontChoiceRow(
    title: String,
    sample: String,
    selected: Boolean,
    family: FontFamily,
    onClick: () -> Unit
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = family,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = palette.label
            )
            Text(
                text = sample,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = family),
                color = palette.secondaryLabel
            )
        }
        if (selected) {
            Icon(
                imageVector = AppIcons.Checkmark,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = palette.accent
            )
        }
    }
}

private fun fontFamilyLabelRes(key: String): Int = when (key) {
    AppSettings.FONT_FAMILY_LORA, AppSettings.FONT_FAMILY_LITERATA -> R.string.font_family_literata
    else -> R.string.font_family_system
}

private class FontChoice(val key: String, val nameRes: Int)

private val FONT_CHOICES: List<FontChoice> = listOf(
    FontChoice(AppSettings.FONT_FAMILY_SYSTEM, R.string.font_family_system),
    FontChoice(AppSettings.FONT_FAMILY_LITERATA, R.string.font_family_literata)
)

private class FontNote(val nameRes: Int, val scripts: List<Int>)

private const val FONT_LICENSE = "SIL OFL 1.1"

private val FONT_NOTES: List<FontNote> = listOf(
    FontNote(
        R.string.font_family_literata,
        listOf(
            R.string.font_cover_latin,
            R.string.font_cover_cyrillic,
            R.string.font_cover_greek,
            R.string.font_cover_vietnamese
        )
    )
)

@Composable
fun ThemeSettingsScreen(
    vm: MainViewModel,
    hiddenFeatures: Set<String>,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val palette = iosPalette

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.theme_mode), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                separatorStartInset = 16.dp,
                rows = listOf(
                    {
                        SettingsChoiceRow(
                            title = stringResource(R.string.theme_system),
                            selected = settings.themeMode == AppSettings.THEME_SYSTEM,
                            onClick = { vm.setThemeMode(AppSettings.THEME_SYSTEM) }
                        )
                    },
                    {
                        SettingsChoiceRow(
                            title = stringResource(R.string.theme_light),
                            selected = settings.themeMode == AppSettings.THEME_LIGHT,
                            onClick = { vm.setThemeMode(AppSettings.THEME_LIGHT) }
                        )
                    },
                    {
                        SettingsChoiceRow(
                            title = stringResource(R.string.theme_dark),
                            selected = settings.themeMode == AppSettings.THEME_DARK,
                            onClick = { vm.setThemeMode(AppSettings.THEME_DARK) }
                        )
                    }
                )
            )

            if ("dynamicColor" !in hiddenFeatures) {
                Spacer(Modifier.height(20.dp))
                IosGroupedList(
                    rows = listOf {
                        SettingRow(
                            icon = AppIcons.Palette,
                            badgeColor = palette.indigo,
                            title = stringResource(R.string.dynamic_color),
                            description = stringResource(R.string.dynamic_color_desc),
                            grouped = true,
                            trailing = {
                                IosSwitch(
                                    checked = settings.dynamicColor,
                                    onCheckedChange = { vm.setDynamicColor(it) }
                                )
                            }
                        )
                    }
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun LanguageSettingsScreen(
    onBack: () -> Unit,
    onLanguageChanged: ((String?) -> Unit)? = null
) {
    val context = LocalContext.current
    val palette = iosPalette
    val current = LanguagePrefs.get(context) ?: LANGUAGE_SYSTEM

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.language), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                separatorStartInset = 16.dp,
                rows = LANGUAGE_CHOICES.map { (tag, labelRes) ->
                    @Composable {
                        SettingsChoiceRow(
                            title = stringResource(labelRes),
                            selected = current == tag,
                            onClick = {
                                if (tag != current) {
                                    onLanguageChanged?.invoke(tag.takeIf { it != LANGUAGE_SYSTEM })
                                }
                            }
                        )
                    }
                }
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun FontSizeSettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val palette = iosPalette
    var draft by remember(settings.fontScalePercent) {
        mutableFloatStateOf(settings.fontScalePercent.toFloat())
    }

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.font_size_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                rows = listOf {
                    SettingRow(
                        icon = AppIcons.FormatSize,
                        badgeColor = palette.gray,
                        title = stringResource(R.string.font_size_enable),
                        description = stringResource(R.string.font_size_enable_desc),
                        grouped = true,
                        trailing = {
                            IosSwitch(
                                checked = settings.fontScaleEnabled,
                                onCheckedChange = { vm.setFontScaleEnabled(it) }
                            )
                        }
                    )
                }
            )

            Spacer(Modifier.height(16.dp))
            val draftScale = if (settings.fontScaleEnabled) draft / 100f else 1f
            CompositionLocalProvider(LocalFontScale provides draftScale) {
                MaterialTheme(
                    colorScheme = MaterialTheme.colorScheme,
                    shapes = MaterialTheme.shapes,
                    typography = AppTypography.scaledTo(draftScale)
                ) {
                    FontSizePreview()
                }
            }

            Spacer(Modifier.height(16.dp))
            IosGroupedCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = draft,
                            onValueChange = { draft = it },
                            onValueChangeFinished = { vm.setFontScalePercent(draft.roundToInt()) },
                            valueRange = AppSettings.FONT_SCALE_PERCENT_MIN.toFloat()..AppSettings.FONT_SCALE_PERCENT_MAX.toFloat(),
                            steps = (AppSettings.FONT_SCALE_PERCENT_MAX - AppSettings.FONT_SCALE_PERCENT_MIN) /
                                AppSettings.FONT_SCALE_PERCENT_STEP - 1,
                            enabled = settings.fontScaleEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.cardBackground,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.fill
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${draft.roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = palette.secondaryLabel,
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FONT_PRESETS.forEach { (percent, labelRes) ->
                            IosTagPill(
                                label = stringResource(labelRes),
                                selected = draft.roundToInt() == percent,
                                enabled = settings.fontScaleEnabled,
                                onClick = {
                                    draft = percent.toFloat()
                                    vm.setFontScalePercent(percent)
                                }
                            )
                        }
                    }
                }
            }

            IosSectionFooter(stringResource(R.string.font_size_note))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FontSizePreview() {
    val palette = iosPalette
    val codeScale = LocalFontScale.current.coerceAtMost(1.35f)
    IosGroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Example",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.label
                )
                Text(
                    text = "alice@example.com",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryLabel
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "123 456",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = monospaceFamily,
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp * codeScale,
                        lineHeight = 26.sp * codeScale,
                        letterSpacing = 0.4.sp * codeScale
                    ),
                    color = palette.accent,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    IosCountdownRing(remainingFraction = 0.65f, remainingSeconds = 20, size = 13.dp, strokeWidth = 1.8.dp)
                    Text(
                        text = "20s",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.secondaryLabel
                    )
                }
            }
        }
    }
}

internal val FONT_PRESETS: List<Pair<Int, Int>> = listOf(
    90 to R.string.font_size_small,
    100 to R.string.font_size_default,
    115 to R.string.font_size_large,
    130 to R.string.font_size_xlarge
)

@Composable
fun HapticSettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    val palette = iosPalette
    var draft by remember(settings.hapticIntensityPercent) {
        mutableFloatStateOf(settings.hapticIntensityPercent.toFloat())
    }
    val sliderEnabled = settings.hapticEnabled
    val context = LocalContext.current

    Scaffold(
        containerColor = palette.groupedBackground,
        topBar = { SimpleTopBar(title = stringResource(R.string.haptic_title), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollBelowTopBar(padding)
        ) {
            Spacer(Modifier.height(16.dp))
            IosGroupedList(
                rows = listOf {
                    SettingRow(
                        icon = AppIcons.Vibration,
                        badgeColor = palette.orange,
                        title = stringResource(R.string.haptic_title),
                        description = stringResource(R.string.haptic_desc),
                        grouped = true,
                        trailing = {
                            IosSwitch(
                                checked = settings.hapticEnabled,
                                onCheckedChange = { vm.setHapticEnabled(it) }
                            )
                        }
                    )
                }
            )

            Spacer(Modifier.height(16.dp))
            IosGroupedCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.haptic_intensity),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.label,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${draft.roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = palette.secondaryLabel
                        )
                    }
                    Slider(
                        value = draft,
                        onValueChange = { draft = it },
                        onValueChangeFinished = {
                            vm.setHapticIntensityPercent(draft.roundToInt())
                            previewHaptic(context, draft.roundToInt())
                        },
                        valueRange = AppSettings.HAPTIC_INTENSITY_MIN.toFloat()..
                            AppSettings.HAPTIC_INTENSITY_MAX.toFloat(),
                        steps = (AppSettings.HAPTIC_INTENSITY_MAX - AppSettings.HAPTIC_INTENSITY_MIN) /
                            AppSettings.HAPTIC_INTENSITY_STEP - 1,
                        enabled = sliderEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.cardBackground,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.fill
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            IosSectionFooter(stringResource(R.string.haptic_intensity_desc))
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = iosPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = palette.label,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = AppIcons.Checkmark,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = palette.accent
            )
        }
    }
}

private const val LANGUAGE_SYSTEM = "system"

private val LANGUAGE_CHOICES: List<Pair<String, Int>> = listOf(
    LANGUAGE_SYSTEM to R.string.lang_system,
    "zh" to R.string.lang_zh,
    "zh-TW" to R.string.lang_zh_tw,
    "en" to R.string.lang_en,
    "es" to R.string.lang_es,
    "ja" to R.string.lang_ja,
    "ko" to R.string.lang_ko,
    "de" to R.string.lang_de,
    "ru" to R.string.lang_ru,
    "fr" to R.string.lang_fr,
    "hi" to R.string.lang_hi
)
