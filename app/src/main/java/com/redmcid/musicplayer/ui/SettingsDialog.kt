package com.redmcid.musicplayer.ui

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.redmcid.musicplayer.R
import com.redmcid.musicplayer.data.AppLog
import com.redmcid.musicplayer.data.AppPreferences
import com.redmcid.musicplayer.data.PlayerSettings
import kotlinx.coroutines.launch

@Composable
fun SettingsDialog(
    settings: PlayerSettings,
    selectedLanguage: String,
    onDismiss: () -> Unit,
    onTheme: (String) -> Unit,
    onPalette: (String) -> Unit,
    onFont: (String) -> Unit,
    onFlexMode: (Boolean) -> Unit,
    onDarkStart: (Int) -> Unit,
    onDarkEnd: (Int) -> Unit,
    onIcon: (String) -> Unit,
    onLanguage: (String) -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val visualScope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var showDynamicWarning by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var logText by remember { mutableStateOf("") }
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun pick(key: String, apply: (String) -> Unit) {
        if (key == "dynamic" && !supportsDynamic) showDynamicWarning = true else apply(key)
    }

    val palettes = listOf(
        "blue" to R.string.palette_blue,
        "red" to R.string.palette_red,
        "green" to R.string.palette_green,
        "mono" to R.string.palette_mono,
        "dynamic" to R.string.dynamic_color
    )
    val icons = listOf(
        "blue" to R.string.icon_blue,
        "red" to R.string.icon_red,
        "green" to R.string.icon_green,
        "mono" to R.string.icon_mono,
        "dynamic" to R.string.icon_dynamic
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.display_settings)) },
        text = {
            LazyColumn {
                choiceGroup(
                    R.string.theme_mode, settings.themeMode, listOf(
                        "system" to R.string.system_default,
                        "light" to R.string.light,
                        "dark" to R.string.dark,
                        "auto" to R.string.auto_dark_mode
                    ), onTheme
                )
                if (settings.themeMode == "auto") {
                    item {
                        SettingToggleRow(
                            title = stringResource(R.string.flex_mode),
                            description = stringResource(R.string.flex_mode_description),
                            checked = settings.flexMode,
                            onCheckedChange = onFlexMode
                        )
                    }
                    if (settings.flexMode) {
                        item {
                            SettingTimeRow(stringResource(R.string.start_time), settings.darkStartMinutes) { showStartPicker = true }
                        }
                        item {
                            SettingTimeRow(stringResource(R.string.end_time), settings.darkEndMinutes) { showEndPicker = true }
                        }
                    }
                }
                choiceGroup(R.string.color_palette, settings.palette, palettes) { pick(it, onPalette) }
                choiceGroup(
                    R.string.font_title, settings.fontMode, listOf(
                        "system" to R.string.font_system,
                        "google" to R.string.font_google
                    ), onFont
                )

                item { SettingGroupTitle(stringResource(R.string.visualizer_title)) }
                item {
                    SettingToggleRow(
                        title = stringResource(R.string.visualizer_gif_title),
                        description = stringResource(R.string.visualizer_gif_desc),
                        checked = settings.enableGifBanner,
                        onCheckedChange = { visualScope.launch { preferences.setEnableGifBanner(it) } }
                    )
                }
                item {
                    SettingToggleRow(
                        title = stringResource(R.string.visualizer_rosette_title),
                        description = stringResource(R.string.visualizer_rosette_desc),
                        checked = settings.enableRosetteSpin,
                        onCheckedChange = { visualScope.launch { preferences.setEnableRosetteSpin(it) } }
                    )
                }
                item {
                    SettingToggleRow(
                        title = stringResource(R.string.visualizer_wave_title),
                        description = stringResource(R.string.visualizer_wave_desc),
                        checked = settings.enableReactiveWave,
                        onCheckedChange = { visualScope.launch { preferences.setEnableReactiveWave(it) } }
                    )
                }

                choiceGroup(R.string.app_icon, settings.appIcon, icons) { pick(it, onIcon) }
                choiceGroup(
                    R.string.language, selectedLanguage, listOf(
                        "" to R.string.system_default,
                        "en" to R.string.language_english,
                        "in" to R.string.language_indonesian,
                        "ms" to R.string.language_malay,
                        "ja" to R.string.language_japanese
                    ), onLanguage
                )

                item { SettingGroupTitle(stringResource(R.string.debug_title)) }
                item {
                    SettingToggleRow(
                        title = stringResource(R.string.debug_log_toggle),
                        description = stringResource(R.string.debug_log_desc),
                        checked = AppLog.enabled,
                        onCheckedChange = { AppLog.enabled = it }
                    )
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {
                            logText = AppLog.read()
                            showLog = true
                        }) { Text(stringResource(R.string.debug_view_log)) }
                        TextButton(onClick = { AppLog.clear() }) { Text(stringResource(R.string.debug_clear_log)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } }
    )

    if (showLog) {
        AlertDialog(
            onDismissRequest = { showLog = false },
            title = { Text(stringResource(R.string.debug_log_title)) },
            text = {
                SelectionContainer {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text(logText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { clipboard.setText(AnnotatedString(logText)) }) {
                    Text(stringResource(R.string.debug_copy))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLog = false }) { Text(stringResource(R.string.debug_close)) }
            }
        )
    }

    if (showStartPicker) {
        ScheduleTimeDialog(
            title = stringResource(R.string.start_time),
            initialMinutes = settings.darkStartMinutes,
            onDismiss = { showStartPicker = false },
            onConfirm = {
                onDarkStart(it)
                showStartPicker = false
            }
        )
    }
    if (showEndPicker) {
        ScheduleTimeDialog(
            title = stringResource(R.string.end_time),
            initialMinutes = settings.darkEndMinutes,
            onDismiss = { showEndPicker = false },
            onConfirm = {
                onDarkEnd(it)
                showEndPicker = false
            }
        )
    }
    if (showDynamicWarning) {
        AlertDialog(
            onDismissRequest = { showDynamicWarning = false },
            text = { Text(stringResource(R.string.dynamic_min_android)) },
            confirmButton = {
                TextButton(onClick = { showDynamicWarning = false }) { Text(stringResource(R.string.done)) }
            }
        )
    }
}

private fun LazyListScope.choiceGroup(
    title: Int,
    selected: String,
    options: List<Pair<String, Int>>,
    onSelect: (String) -> Unit
) {
    item { SettingGroupTitle(stringResource(title)) }
    items(options) { (key, label) ->
        ChoiceRow(stringResource(label), selected == key) { onSelect(key) }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingTimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        TextButton(onClick = onClick) {
            Text("%02d:%02d".format(java.util.Locale.ROOT, minutes / 60, minutes % 60))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleTimeDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun SettingGroupTitle(title: String) {
    Text(title, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, modifier = Modifier.padding(start = 4.dp))
    }
}
