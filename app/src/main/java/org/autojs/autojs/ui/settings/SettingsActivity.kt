package org.autojs.autojs.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.datastore.preferences.core.edit
import com.aiselp.autox.DataStoreKey
import com.aiselp.autox.ui.material3.components.BackTopAppBar
import com.aiselp.autox.ui.material3.components.BaseDialog
import com.aiselp.autox.ui.material3.components.DialogController
import com.aiselp.autox.ui.material3.components.DialogTitle
import com.aiselp.autox.ui.material3.theme.AppTheme
import com.aiselp.autox.utils.dataStore
import com.aiselp.autox.utils.multiProcessAppConfig
import com.stardust.autojs.runtime.accessibility.AccessibilityConfig
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.autojs.autojs.Pref
import org.autojs.autojs.external.open.RunIntentActivity
import org.autojs.autojs.model.explorer.Explorers
import org.autojs.autojs.storage.file.FileObservable
import org.autojs.autojs.theme.dialog.ThemeColorMaterialDialogBuilder
import org.autojs.autojs.tool.SimpleObserver
import org.autojs.autoxjs.R
import java.io.File

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                SettingsScreen(onBack = { finish() })
            }
        }
    }


}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val defaultScriptDir = stringResource(R.string.default_value_script_dir_path)

    // States
    var useVolumeControlRecord by remember { mutableStateOf(false) }
    var recordToast by remember { mutableStateOf(true) }
    var rootRecordOutFileType by remember { mutableStateOf("binary") }
    var intentRunScript by remember { mutableStateOf(false) }
    var useVolumeControlRunning by remember { mutableStateOf(false) }
    var guardMode by remember { mutableStateOf(false) }
    var maxLengthCodeCompletion by remember { mutableStateOf("2000") }
    var enableAccessibilityByRoot by remember { mutableStateOf(false) }
    var stableMode by remember { mutableStateOf(false) }
    var scriptDirPath by remember { mutableStateOf(defaultScriptDir) }
    var appLanguage by remember { mutableStateOf(Pref.getAppLanguage()) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        val multiProcessAppConfig = context.multiProcessAppConfig.data.first()
        useVolumeControlRecord = prefs[DataStoreKey.use_volume_control_record] ?: false
        recordToast = prefs[DataStoreKey.record_toast] ?: true
        rootRecordOutFileType = prefs[DataStoreKey.root_record_out_file_type] ?: "binary"
        intentRunScript = prefs[DataStoreKey.intent_run_script] ?: false
        useVolumeControlRunning = prefs[DataStoreKey.use_volume_control_running] ?: false
        guardMode = prefs[DataStoreKey.guard_mode] ?: false
        maxLengthCodeCompletion = prefs[DataStoreKey.max_length_code_completion] ?: "2000"
        enableAccessibilityByRoot = prefs[DataStoreKey.enable_accessibility_service_by_root] ?: false
        stableMode = multiProcessAppConfig.isStableModeEnabled
        scriptDirPath = prefs[DataStoreKey.script_dir_path] ?: defaultScriptDir
        appLanguage = prefs[DataStoreKey.app_language] ?: ""
    }

    // Dialog Controllers
    val fileTypeDialogController = remember { DialogController() }
    val maxLengthDialogController = remember { DialogController() }
    val scriptDirDialogController = remember { DialogController() }
    val languageDialogController = remember { DialogController() }

    Scaffold(
        topBar = {
            BackTopAppBar(
                title = stringResource(R.string.text_setting),
                onBack = onBack
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // Category: 脚本记录
            PreferenceCategoryHeader(title = stringResource(R.string.text_script_record))

            SwitchPreferenceItem(
                title = stringResource(R.string.text_use_volume_control_record),
                summary = stringResource(R.string.summary_use_volume_control_record),
                checked = useVolumeControlRecord,
                onCheckedChange = { checked ->
                    useVolumeControlRecord = checked
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.use_volume_control_record] = checked }
                    }
                }
            )

            SwitchPreferenceItem(
                title = stringResource(R.string.text_record_msg),
                checked = recordToast,
                onCheckedChange = { checked ->
                    recordToast = checked
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.record_toast] = checked }
                    }
                }
            )

            val rootRecordKeys = stringArrayResource(R.array.root_record_out_file_type_keys)
            val rootRecordValues = stringArrayResource(R.array.root_record_out_file_type_values)
            val fileTypeSummaryIndex = rootRecordValues.indexOf(rootRecordOutFileType).coerceAtLeast(0)
            val currentFileTypeSummary = if (fileTypeSummaryIndex in rootRecordKeys.indices) rootRecordKeys[fileTypeSummaryIndex] else rootRecordOutFileType

            PreferenceItem(
                title = stringResource(R.string.text_root_record_out_file_type),
                summary = currentFileTypeSummary,
                onClick = { fileTypeDialogController.show() }
            )

            // Category: 脚本运行
            PreferenceCategoryHeader(title = stringResource(R.string.text_script_running))

            SwitchPreferenceItem(
                title = stringResource(R.string.text_intent_run_script),
                checked = intentRunScript,
                onCheckedChange = { checked ->
                    intentRunScript = checked
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.intent_run_script] = checked }
                    }
                    val state = if (checked) {
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    } else {
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    }
                    context.packageManager.setComponentEnabledSetting(
                        ComponentName(context, RunIntentActivity::class.java),
                        state,
                        PackageManager.DONT_KILL_APP
                    )
                }
            )

            SwitchPreferenceItem(
                title = stringResource(R.string.text_use_volume_to_stop_running),
                checked = useVolumeControlRunning,
                onCheckedChange = { checked ->
                    useVolumeControlRunning = checked
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.use_volume_control_running] = checked }
                        context.multiProcessAppConfig.updateData {
                            it.copy(isRunningVolumeControlEnabled = checked)
                        }
                    }
                }
            )

            SwitchPreferenceItem(
                title = stringResource(R.string.text_guard_mode),
                summary = stringResource(R.string.summary_guard_mode),
                checked = guardMode,
                onCheckedChange = { checked ->
                    guardMode = checked
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.guard_mode] = checked }
                    }
                    AccessibilityConfig.setIsUnintendedGuardEnabled(checked)
                }
            )

            // Category: 编辑
            PreferenceCategoryHeader(title = stringResource(R.string.text_edit))

            PreferenceItem(
                title = stringResource(R.string.text_max_length_for_code_completion),
                summary = maxLengthCodeCompletion,
                onClick = { maxLengthDialogController.show() }
            )

            // Category: 无障碍服务
            PreferenceCategoryHeader(title = stringResource(R.string.text_accessibility_service))

            SwitchPreferenceItem(
                title = stringResource(R.string.text_enable_accessibility_service_by_root),
                summary = stringResource(R.string.summary_enable_accessibility_service_by_root),
                checked = enableAccessibilityByRoot,
                onCheckedChange = { checked ->
                    enableAccessibilityByRoot = checked
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.enable_accessibility_service_by_root] = checked }
                    }
                }
            )

            SwitchPreferenceItem(
                title = stringResource(R.string.text_stable_mode),
                summary = stringResource(R.string.summary_stable_mode),
                checked = stableMode,
                onCheckedChange = { checked ->
                    stableMode = checked
                    scope.launch {
                        context.multiProcessAppConfig.updateData {
                            it.copy(isStableModeEnabled = checked)
                        }
                    }
                }
            )

            // Category: 其他
            PreferenceCategoryHeader(title = stringResource(R.string.text_others))

            PreferenceItem(
                title = "语言设置 (Language)",
                summary = getLanguageDisplayName(appLanguage),
                onClick = { languageDialogController.show() }
            )

            PreferenceItem(
                title = stringResource(R.string.text_change_script_dir),
                summary = scriptDirPath,
                onClick = { scriptDirDialogController.show() }
            )

            // Category: 关于
            PreferenceCategoryHeader(title = stringResource(R.string.text_about))

            PreferenceItem(
                title = stringResource(R.string.text_about_me_and_repo),
                onClick = {
                    context.startActivity(
                        Intent(context, AboutActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            )



            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Dialogs
    val keys = stringArrayResource(R.array.root_record_out_file_type_keys)
    val values = stringArrayResource(R.array.root_record_out_file_type_values)
    fileTypeDialogController.SingleChoiceDialog(
        title = stringResource(R.string.text_root_record_out_file_type),
        options = keys.toList(),
        selectedOptionIndex = values.indexOf(rootRecordOutFileType).coerceAtLeast(0),
        onOptionSelected = { index ->
            val newValue = values[index]
            rootRecordOutFileType = newValue
            scope.launch {
                context.dataStore.edit { it[DataStoreKey.root_record_out_file_type] = newValue }
            }
        }
    )

    maxLengthDialogController.EditTextDialog(
        title = stringResource(R.string.text_max_length_for_code_completion),
        initialValue = maxLengthCodeCompletion,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        onConfirm = { newValue ->
            maxLengthCodeCompletion = newValue
            scope.launch {
                context.dataStore.edit { it[DataStoreKey.max_length_code_completion] = newValue }
            }
        }
    )

    scriptDirDialogController.ScriptDirDialog(
        initialPath = scriptDirPath,
        onConfirm = { newPathValue, selectedAction ->
            val oldPath = Pref.getScriptDirPath()
            scope.launch {
                context.dataStore.edit { it[DataStoreKey.script_dir_path] = newPathValue }
            }
            scriptDirPath = newPathValue

            val newPath = Pref.getScriptDirPath()
            if (oldPath != newPath) {
                when (selectedAction) {
                    ScriptDirAction.NONE -> Explorers.workspace().refreshAll()
                    ScriptDirAction.COPY -> showFileProgressDialog(context, FileObservable.copy(oldPath, newPath))
                    ScriptDirAction.MOVE -> showFileProgressDialog(context, FileObservable.move(oldPath, newPath))
                }
            }
        }
    )

    val languageLabels = listOf(
        "跟随系统 (System Default)",
        "简体中文 (Simplified Chinese)",
        "繁體中文 (Traditional Chinese)",
        "English",
        "日本語 (Japanese)",
        "한국어 (Korean)",
        "Deutsch (German)",
        "Español (Spanish)",
        "Français (French)",
        "Русский (Russian)",
        "Türkçe (Turkish)",
        "Português (Portuguese)"
    )
    val languageCodes = listOf("", "zh-CN", "zh-TW", "en", "ja", "ko", "de", "es", "fr", "ru", "tr", "pt")

    languageDialogController.SingleChoiceDialog(
        title = "语言设置 (Language)",
        options = languageLabels,
        selectedOptionIndex = languageCodes.indexOf(appLanguage).coerceAtLeast(0),
        onOptionSelected = { index ->
            val newCode = languageCodes[index]
            appLanguage = newCode
            runBlocking {
                context.dataStore.edit { it[DataStoreKey.app_language] = newCode }
            }
            if (newCode.isBlank()) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getDefault())
            } else {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(newCode))
            }
        }
    )
}

private fun getLanguageDisplayName(code: String): String {
    return when (code) {
        "zh-CN" -> "简体中文 (Simplified Chinese)"
        "zh-TW" -> "繁體中文 (Traditional Chinese)"
        "en" -> "English"
        "ja" -> "日本語 (Japanese)"
        "ko" -> "한국어 (Korean)"
        "de" -> "Deutsch (German)"
        "es" -> "Español (Spanish)"
        "fr" -> "Français (French)"
        "ru" -> "Русский (Russian)"
        "tr" -> "Türkçe (Turkish)"
        "pt" -> "Português (Portuguese)"
        else -> "跟随系统 (System Default)"
    }
}



private fun showFileProgressDialog(context: Context, observable: Observable<File>) {
    val dialog = ThemeColorMaterialDialogBuilder(context)
        .progress(true, 0)
        .progressIndeterminateStyle(true)
        .title(R.string.text_on_progress)
        .cancelable(false)
        .content("")
        .show()
    observable.subscribeOn(Schedulers.io())
        .observeOn(AndroidSchedulers.mainThread())
        .subscribe(object : SimpleObserver<File>() {
            override fun onNext(file: File) {
                dialog.setContent(file.path)
            }

            override fun onError(e: Throwable) {
                e.printStackTrace()
                dialog.dismiss()
                Explorers.workspace().refreshAll()
                Toast.makeText(
                    context,
                    context.getString(R.string.text_error_copy_file, e.message),
                    Toast.LENGTH_LONG
                ).show()
            }

            override fun onComplete() {
                dialog.dismiss()
                Explorers.workspace().refreshAll()
            }
        })
}

@Composable
private fun PreferenceCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun PreferenceItem(
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!summary.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(4.dp))
            trailingContent()
        }
    }
}

@Composable
private fun SwitchPreferenceItem(
    title: String,
    summary: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    PreferenceItem(
        title = title,
        summary = summary,
        onClick = { onCheckedChange(!checked) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    )
}

@Composable
private fun DialogController.SingleChoiceDialog(
    title: String,
    options: List<String>,
    selectedOptionIndex: Int,
    onOptionSelected: (Int) -> Unit
) {
    var selectedIndex by remember(selectedOptionIndex) { mutableIntStateOf(selectedOptionIndex) }

    BaseDialog(
        onDismissRequest = { dismiss() },
        title = { DialogTitle(title = title) },
        positiveText = stringResource(R.string.ok),
        onPositiveClick = {
            onOptionSelected(selectedIndex)
            dismiss()
        },
        negativeText = stringResource(R.string.cancel),
        onNegativeClick = { dismiss() },
        content = {
            Column(modifier = Modifier.selectableGroup().verticalScroll(ScrollState(0))) {
                options.forEachIndexed { index, text ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = (index == selectedIndex),
                                onClick = { selectedIndex = index },
                                role = Role.RadioButton
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (index == selectedIndex),
                            onClick = null
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun DialogController.EditTextDialog(
    title: String,
    initialValue: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onConfirm: (String) -> Unit
) {
    var textValue by remember(initialValue) { mutableStateOf(initialValue) }

    BaseDialog(
        onDismissRequest = { dismiss() },
        title = { DialogTitle(title = title) },
        positiveText = stringResource(R.string.ok),
        onPositiveClick = {
            onConfirm(textValue)
            dismiss()
        },
        negativeText = stringResource(R.string.cancel),
        onNegativeClick = { dismiss() },
        content = {
            OutlinedTextField(
                value = textValue,
                onValueChange = { textValue = it },
                singleLine = true,
                keyboardOptions = keyboardOptions,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

private enum class ScriptDirAction {
    NONE, COPY, MOVE
}

@Composable
private fun DialogController.ScriptDirDialog(
    initialPath: String,
    onConfirm: (newPath: String, action: ScriptDirAction) -> Unit
) {
    var pathText by remember(initialPath) { mutableStateOf(initialPath) }
    var selectedAction by remember { mutableStateOf(ScriptDirAction.NONE) }

    BaseDialog(
        onDismissRequest = { dismiss() },
        title = { DialogTitle(title = stringResource(R.string.text_change_script_dir)) },
        positiveText = stringResource(R.string.ok),
        onPositiveClick = {
            onConfirm(pathText, selectedAction)
            dismiss()
        },
        negativeText = stringResource(R.string.cancel),
        onNegativeClick = { dismiss() },
        content = {
            Column {
                OutlinedTextField(
                    value = pathText,
                    onValueChange = { pathText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Column(modifier = Modifier.selectableGroup()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = (selectedAction == ScriptDirAction.NONE),
                                onClick = { selectedAction = ScriptDirAction.NONE },
                                role = Role.RadioButton
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedAction == ScriptDirAction.NONE),
                            onClick = null
                        )
                        Text(
                            text = stringResource(R.string.text_do_nothing),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = (selectedAction == ScriptDirAction.COPY),
                                onClick = { selectedAction = ScriptDirAction.COPY },
                                role = Role.RadioButton
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedAction == ScriptDirAction.COPY),
                            onClick = null
                        )
                        Text(
                            text = stringResource(R.string.text_copy_to_new_folder),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .selectable(
                                selected = (selectedAction == ScriptDirAction.MOVE),
                                onClick = { selectedAction = ScriptDirAction.MOVE },
                                role = Role.RadioButton
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedAction == ScriptDirAction.MOVE),
                            onClick = null
                        )
                        Text(
                            text = stringResource(R.string.text_move_new_folder),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp)
                        )
                    }
                }
            }
        }
    )
}
