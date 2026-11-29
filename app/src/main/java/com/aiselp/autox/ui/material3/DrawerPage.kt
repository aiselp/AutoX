package com.aiselp.autox.ui.material3

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.preference.PreferenceManager
import coil.compose.rememberAsyncImagePainter
import com.aiselp.autox.DataStoreKey
import com.aiselp.autox.ui.material3.components.AlertDialog
import com.aiselp.autox.ui.material3.components.BaseDialog
import com.aiselp.autox.ui.material3.components.DialogController
import com.aiselp.autox.ui.material3.components.DialogTitle
import com.aiselp.autox.ui.material3.components.SettingOptionSwitch
import com.aiselp.autox.ui.material3.components.UpdateDialog
import com.aiselp.autox.ui.material3.components.Watch
import com.aiselp.autox.utils.dataStore
import com.aiselp.autox.utils.multiProcessAppConfig
import com.github.aiselp.autox.debug.MemoryInformation
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.stardust.app.GlobalAppContext
import com.stardust.app.isOpPermissionGranted
import com.stardust.app.permission.DrawOverlaysPermission.launchCanDrawOverlaysSettings
import com.stardust.app.permission.PermissionsSettingsUtil
import com.stardust.autojs.IndependentScriptService
import com.stardust.autojs.core.accessibility.AccessibilityProxyAccessor
import com.stardust.autojs.core.shizuku.ShizukuClient
import com.stardust.autojs.servicecomponents.EngineController
import com.stardust.autojs.servicecomponents.ScriptServiceConnection
import com.stardust.toast
import com.stardust.util.IntentUtil
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.autojs.autojs.Pref
import org.autojs.autojs.devplugin.DevPlugin
import org.autojs.autojs.tool.WifiTool
import org.autojs.autojs.ui.floating.FloatyWindowManger
import org.autojs.autojs.ui.main.drawer.DrawerViewModel
import org.autojs.autojs.ui.settings.SettingsActivity
import org.autojs.autoxjs.R

private const val TAG = "DrawerPage"
private const val URL_DEV_PLUGIN = "https://github.com/kkevsekk1/Auto.js-VSCode-Extension"
private const val PROJECT_ADDRESS = "https://github.com/aiselp/AutoX"
private const val DOWNLOAD_ADDRESS = "https://github.com/aiselp/AutoX/releases"
private const val FEEDBACK_ADDRESS = "https://github.com/aiselp/AutoX/issues"


@Composable
fun DrawerPage(drawerState: DrawerState) {
    ModalDrawerSheet(Modifier.width(300.dp)) {
        Column(Modifier.fillMaxSize()) {
            val textStyle = MaterialTheme.typography.titleMedium
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = rememberAsyncImagePainter(R.drawable.autojs_logo1),
                        contentDescription = null,
                        modifier = Modifier.size(120.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = stringResource(R.string.text_service), style = textStyle)
                AccessibilityServiceSwitch(drawerState = drawerState)
                StableModeSwitch()
                ForegroundServiceSwitch()
                PermissionGroup(drawerState = drawerState)

                Text(text = stringResource(id = R.string.text_script_record), style = textStyle)
                FloatingWindowSwitch()
                VolumeDownControlSwitch()
                AutoBackupSwitch()

                Text(text = stringResource(id = R.string.text_others), style = textStyle)
                ConnectComputerSwitch()
                USBDebugSwitch()

                MemoryUsage()
                SwitchTimedTaskScheduler()
                ProjectAddress()
                DownloadLink()
                Feedback()
                CheckForUpdate()
                AppDetailsSettings()
            }
            HorizontalDivider()
            BottomButtons()
        }
    }
}

@Composable
private fun AccessibilityServiceSwitch(drawerState: DrawerState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dialog = remember { DialogController() }

    // 状态
    val isAccessibilityServiceEnabled = remember { mutableStateOf(false) }

    // 每次显示时刷新
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            val enabled = withContext<Boolean>(Dispatchers.IO) {
                try {
                    AccessibilityProxyAccessor.getInstance().isEnabled
                } catch (e: Exception) {
                    false
                }
            }
            isAccessibilityServiceEnabled.value = enabled
        }
    }

    val accessibilitySettingsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            // 设置页面返回后刷新
            scope.launch {
                val enabled = withContext<Boolean>(Dispatchers.IO) {
                    try {
                        AccessibilityProxyAccessor.getInstance().isEnabled
                    } catch (e: Exception) {
                        false
                    }
                }
                isAccessibilityServiceEnabled.value = enabled
                if (!enabled) {
                    toast(context, R.string.text_accessibility_service_is_not_enable)
                }
            }
        }
    SettingOptionSwitch(
        icon = {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = Color(0xFF3F51B5)
            )
        },
        title = stringResource(id = R.string.text_accessibility_service),
        checked = isAccessibilityServiceEnabled.value,
        onCheckedChange = {
            scope.launch {
                if (!isAccessibilityServiceEnabled.value) {
                    // 启用
                    val enabled = withContext<Boolean>(Dispatchers.IO) {
                        try {
                            AccessibilityProxyAccessor.getInstance().ensureEnabled()
                        } catch (e: Exception) {
                            false
                        }
                    }
                    if (enabled) {
                        isAccessibilityServiceEnabled.value = true
                    } else {
                        dialog.show()
                    }
                } else {
                    // 禁用
                    val disabled = withContext<Boolean>(Dispatchers.IO) {
                        try {
                            AccessibilityProxyAccessor.getInstance().disable()
                        } catch (e: Exception) {
                            false
                        }
                    }
                    isAccessibilityServiceEnabled.value = !disabled
                }
            }
        })
    dialog.BaseDialog(
        onDismissRequest = { scope.launch { dialog.dismiss() } },
        title = { DialogTitle(title = stringResource(R.string.text_need_to_enable_accessibility_service)) },
        positiveText = stringResource(id = R.string.text_go_to_open),
        onPositiveClick = {
            scope.launch { dialog.dismiss() }
            accessibilitySettingsLauncher.launch(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        },
        negativeText = stringResource(id = R.string.text_cancel),
        onNegativeClick = { scope.launch { dialog.dismiss() } }) {
        Text(
            text = stringResource(
                R.string.explain_accessibility_permission2, GlobalAppContext.appName
            )
        )
    }
}

@Composable
private fun StableModeSwitch() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dialog = remember { DialogController() }

    var isStableMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.multiProcessAppConfig.data.first()
        isStableMode = prefs.isStableModeEnabled
    }

    SettingOptionSwitch(
        icon = {
            Icon(
                painter = painterResource(id = R.drawable.ic_triangle),
                contentDescription = null,
                tint = Color(0xFF4E9117)
            )
        },
        title = stringResource(id = R.string.text_stable_mode),
        checked = isStableMode,
        onCheckedChange = { checked ->
            if (checked) scope.launch { dialog.show() }
            isStableMode = checked
            scope.launch {
                context.multiProcessAppConfig.updateData {
                    it.copy(isStableModeEnabled = isStableMode)
                }
            }
        })
    dialog.AlertDialog(
        title = stringResource(id = R.string.text_stable_mode),
        content = stringResource(R.string.description_stable_mode),
        positiveText = stringResource(id = R.string.ok)
    )
}

@Composable
fun ShizukuPermissionSwitch() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val enabled = ShizukuClient.instance.available && ShizukuClient.instance.userPermission

    SettingOptionSwitch(checked = enabled, title = "Shizuku权限", icon = {
        Icon(
            modifier = Modifier.size(24.dp),
            painter = painterResource(R.drawable.ic_ac_unit_black_48dp),
            contentDescription = null,
            tint = Color(0xFF153B9B)
        )
    }, onCheckedChange = {
        if (it) {
            try {
                ShizukuClient.requestPermission()
            } catch (e: Exception) {
                toast(context, "Shizuku未安装或未激活")
            }
        } else {
            val intent =
                context.packageManager.getLaunchIntentForPackage(ShizukuClient.SHIZUKU_PACKAGE_NAME)
            if (intent != null) {
                toast(context, "请在Shizuku中关闭权限")
                context.startActivity(intent)
            }
        }
    })
}

@Composable
private fun PermissionGroup(drawerState: DrawerState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        expanded = prefs[DataStoreKey.permission_group_expanded] ?: true
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    expanded = !expanded
                    scope.launch {
                        context.dataStore.edit {
                            it[DataStoreKey.permission_group_expanded] = expanded
                        }
                    }
                    PreferenceManager.getDefaultSharedPreferences(context).edit {
                        putBoolean("permission_group_expanded", expanded)
                    }
                }
                .padding(vertical = 12.dp)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.permission_management),
                style = MaterialTheme.typography.titleMedium
            )
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column {
                NotificationUsageRightSwitch()
                UsageStatsPermissionSwitch()
                ShizukuPermissionSwitch()
                MediaProjectionPermissionSwitch(drawerState)
                OverlayPermissionSwitch(drawerState)
                PublishNotificationSwitch()
            }
        }
    }
}

@Composable
fun MediaProjectionPermissionSwitch(drawerState: DrawerState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGranted by remember { mutableStateOf(false) }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            isGranted = ShizukuClient.checkAppOpsPermission("PROJECT_MEDIA")
        }
    }

    SettingOptionSwitch(
        icon = Icons.Default.PlayArrow,
        title = stringResource(R.string.media_projection_permission),
        checked = isGranted,
        tint = Color(0xFFE91E63),
        onCheckedChange = { enable ->
            scope.launch {
                val success = ShizukuClient.setAppOpsPermission("PROJECT_MEDIA", enable)

                if (success) {
                    isGranted = enable
                    toast(
                        context,
                        if (enable) R.string.media_projection_permission_enabled else R.string.media_projection_permission_disabled
                    )
                } else {
                    toast(context, R.string.media_projection_permission_need_shizuku)
                }
            }
        })
}

@Composable
fun OverlayPermissionSwitch(drawerState: DrawerState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGranted by remember { mutableStateOf(false) }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // 从系统设置返回后，直接使用原生的 Settings.canDrawOverlays 检查
        isGranted = Settings.canDrawOverlays(context)
    }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            // 侧边栏打开时，也使用原生 API 检查
            isGranted = Settings.canDrawOverlays(context)
        }
    }

    SettingOptionSwitch(
        icon = Icons.Default.Settings,
        title = stringResource(R.string.overlay_permission),
        checked = isGranted,
        tint = Color(0xFF4CAF50),
        onCheckedChange = { enable ->
            if (enable) {
                // 尝试通过 Shizuku 静默授权
                scope.launch {
                    val success = ShizukuClient.setAppOpsPermission("SYSTEM_ALERT_WINDOW", true)
                    if (success) {
                        isGranted = true
                    } else {
                        // 如果 Shizuku 失败，拉起系统设置页面
                        toast(context, R.string.overlay_permission_need_shizuku)
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                        intent.data = Uri.parse("package:${context.packageName}")
                        overlaySettingsLauncher.launch(intent)
                    }
                }
            } else {
                // 如果要关闭，通常需要去系统设置里关（或者你有 Shizuku 静默关闭）
                scope.launch {
                    val success = ShizukuClient.setAppOpsPermission("SYSTEM_ALERT_WINDOW", false)
                    if (success) {
                        isGranted = false
                    } else {
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                        intent.data = Uri.parse("package:${context.packageName}")
                        overlaySettingsLauncher.launch(intent)
                    }
                }
            }
        })
}

@Composable
private fun NotificationUsageRightSwitch() {
    suspend fun notificationListenerEnable(): Boolean {
        return ScriptServiceConnection.GlobalConnection.notificationListenerServiceStatus()
    }

    val scope = rememberCoroutineScope()

    val isNotificationListenerEnable = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(500)
        isNotificationListenerEnable.value = notificationListenerEnable()
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(), onResult = {
            scope.launch { isNotificationListenerEnable.value = notificationListenerEnable() }
        })
    Watch(isNotificationListenerEnable) {
        scope.launch {
            if (isNotificationListenerEnable.value != notificationListenerEnable()) launcher.launch(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            )
        }
    }

    SettingOptionSwitch(
        icon = Icons.Default.Notifications,
        title = stringResource(id = R.string.text_notification_permission),
        value = isNotificationListenerEnable,
        tint = Color(0xFF331E4B)
    )
}

@Composable
private fun ForegroundServiceSwitch() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isOpenForegroundServices = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val config = context.multiProcessAppConfig.data.first()
        isOpenForegroundServices.value = config.isForegroundServiceEnabled
    }

    Watch(isOpenForegroundServices) {
        context.multiProcessAppConfig.updateData {
            it.copy(isForegroundServiceEnabled = isOpenForegroundServices.value)
        }
        if (isOpenForegroundServices.value) {
            IndependentScriptService.startForeground(context)
        } else IndependentScriptService.stopForeground(context)
    }
    SettingOptionSwitch(
        icon = Icons.Default.Settings,
        title = stringResource(id = R.string.text_foreground_service),
        value = isOpenForegroundServices,
        tint = Color(0xFFA0DFCB)
    )

    val editor = remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        editor.value = prefs[DataStoreKey.editor_new] == true
    }

    Watch(editor) {
        Pref.setEditor(editor.value)
    }
    SettingOptionSwitch(
        icon = Icons.Default.Edit,
        title = "新编辑器",
        value = editor,
        tint = Color(0xFF996231)
    )
}

@Composable
private fun UsageStatsPermissionSwitch() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember {
        mutableStateOf(context.isOpPermissionGranted(AppOpsManager.OPSTR_GET_USAGE_STATS))
    }
    val dialog = remember { DialogController() }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(), onResult = {
            enabled = context.isOpPermissionGranted(AppOpsManager.OPSTR_GET_USAGE_STATS)
        })
    SettingOptionSwitch(
        icon = Icons.Default.Settings,
        title = stringResource(id = R.string.text_usage_stats_permission),
        checked = enabled,
        onCheckedChange = { scope.launch { dialog.show() } },
        tint = Color(0xFF96142F)
    )
    dialog.AlertDialog(
        title = stringResource(id = R.string.text_usage_stats_permission),
        content = stringResource(R.string.description_usage_stats_permission),
        positiveText = stringResource(id = R.string.text_go_to_setting),
        onPositiveClick = {
            scope.launch { dialog.dismiss() }
            launcher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        },
        negativeText = stringResource(id = R.string.text_cancel)
    )
}

@Composable
private fun FloatingWindowSwitch() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isFloatingWindowShowing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        isFloatingWindowShowing =
            prefs[DataStoreKey.floating_menu_shown] ?: Pref.isFloatingMenuShown()
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(), onResult = {
            if (FloatyWindowManger.showCircularMenu()) {
                isFloatingWindowShowing = true
                scope.launch {
                    context.dataStore.edit { it[DataStoreKey.floating_menu_shown] = true }
                }
                Pref.setFloatingMenuShown(true)
            } else {
                isFloatingWindowShowing = false
                scope.launch {
                    context.dataStore.edit { it[DataStoreKey.floating_menu_shown] = false }
                }
                Pref.setFloatingMenuShown(false)
            }
        })
    SettingOptionSwitch(
        icon = {
            Icon(painterResource(id = R.drawable.ic_overlay), null, tint = Color(0xFF025594))
        },
        title = stringResource(id = R.string.text_floating_window),
        checked = isFloatingWindowShowing,
        onCheckedChange = {
            if (isFloatingWindowShowing) {
                FloatyWindowManger.hideCircularMenu()
                isFloatingWindowShowing = false
                scope.launch {
                    context.dataStore.edit { it[DataStoreKey.floating_menu_shown] = false }
                }
                Pref.setFloatingMenuShown(false)
            } else {
                if (FloatyWindowManger.showCircularMenu()) {
                    isFloatingWindowShowing = true
                    scope.launch {
                        context.dataStore.edit { it[DataStoreKey.floating_menu_shown] = true }
                    }
                    Pref.setFloatingMenuShown(true)
                } else launcher.launchCanDrawOverlaysSettings(context.packageName)
            }
        })
}


@Composable
private fun VolumeDownControlSwitch() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enable by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        enable = prefs[DataStoreKey.use_volume_control_record] ?: false
    }

    SettingOptionSwitch(
        icon = {
            Icon(painterResource(id = R.drawable.ic_sound_waves), null, tint = Color(0xFF496F14))
        },
        title = stringResource(id = R.string.text_volume_down_control),
        checked = enable,
        onCheckedChange = { checked ->
            scope.launch {
                context.dataStore.edit {
                    it[DataStoreKey.use_volume_control_record] = checked
                }
            }
            enable = checked
        })
}

@Composable
private fun AutoBackupSwitch() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enable by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        enable = prefs[DataStoreKey.auto_backup] == true
    }

    SettingOptionSwitch(
        icon = {
            Icon(
                painterResource(id = R.drawable.ic_backup), null, tint = Color(0xFF496F14)
            )
        },
        title = stringResource(id = R.string.text_auto_backup),
        checked = enable,
        onCheckedChange = { checked ->
            scope.launch {
                context.dataStore.edit {
                    it[DataStoreKey.auto_backup] = checked
                }
            }
            enable = checked
        })
}

@Composable
private fun ConnectComputerSwitch() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enable by remember { mutableStateOf(DevPlugin.isActive) }

    val scanCodeLauncher =
        rememberLauncherForActivityResult(contract = ScanContract()) { result ->
            // ZXing 扫码成功返回 contents 字符串，取消则返回 null
            result.contents?.let { url ->
                toast(context, url)
                if (url.matches(Regex("^(ws://|wss://).+$"))) {
                    scope.launch {
                        Pref.saveServerAddress(url)
                    }
                    connectServer(url)
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.text_unsupported_qr_code),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    val dialog = object : DialogController() {}

    dialog.ConnectComputerDialog(
        onScanCode = {
            scanCodeLauncher.launch(
                ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt(context.getString(R.string.text_scan_qr))
                    .setBeepEnabled(false)
                    .setOrientationLocked(false)
            )
        }
    )

    LaunchedEffect(Unit) {
        DevPlugin.connectState.collect {
            withContext(Dispatchers.Main) {
                when (it.state) {
                    DevPlugin.State.CONNECTED -> enable = true
                    DevPlugin.State.DISCONNECTED -> enable = false
                }
            }
        }
    }

    SettingOptionSwitch(
        icon = {
            Icon(painterResource(id = R.drawable.ic_debug), null, tint = Color(0xFF008A38))
        },
        title = stringResource(
            id = if (!enable) R.string.text_connect_computer
            else R.string.text_connected_to_computer
        ),
        checked = enable,
        onCheckedChange = {
            scope.launch {
                if (it) {
                    dialog.show()
                } else {
                    DevPlugin.close()
                }
            }
        }
    )
}

@Composable
private fun DialogController.ConnectComputerDialog(
    onScanCode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        host = prefs[DataStoreKey.server_address]
            ?: Pref.getServerAddressOrDefault(WifiTool.getRouterIp(context))
    }

    BaseDialog(onDismissRequest = { scope.launch { dismiss() } }, title = {
        DialogTitle(title = stringResource(id = R.string.text_server_address))
    }, positiveText = stringResource(id = R.string.ok), onPositiveClick = {
        scope.launch { dismiss() }
        scope.launch {
            Pref.saveServerAddress(host)
        }
        connectServer(getUrl(host))
    }, negativeText = stringResource(id = R.string.text_help), onNegativeClick = {
        scope.launch { dismiss() }
        IntentUtil.browse(context, URL_DEV_PLUGIN)
    }, neutralText = stringResource(id = R.string.text_scan_qr), onNeutralClick = {
        scope.launch { dismiss() }
        onScanCode()
    }) {
        TextField(value = host, onValueChange = { host = it })
    }
}

@Composable
fun USBDebugSwitch() {
    val context = LocalContext.current
    var enable by remember {
        mutableStateOf(DevPlugin.isUSBDebugServiceActive)
    }
    val scope = rememberCoroutineScope()
    SettingOptionSwitch(
        icon = {
            Icon(
                painterResource(id = R.drawable.ic_debug),
                contentDescription = null,
                tint = Color(0xFF008A38)
            )
        },
        title = stringResource(id = R.string.text_open_usb_debug),
        checked = enable,
        onCheckedChange = {
            scope.launch {
                if (it) {
                    try {
                        DevPlugin.startUSBDebug()
                        enable = true
                    } catch (e: Exception) {
                        enable = false
                        e.printStackTrace()
                        context.getString(
                            R.string.text_start_service_failed, e.localizedMessage
                        ).toast(context)
                    }
                } else {
                    DevPlugin.stopUSBDebug()
                    enable = false
                }
            }
        })
}

@Composable
fun MemoryUsage() {
    val context = LocalContext.current
    TextButton(onClick = {
        val dialog = MemoryInformation.memoryInfoDialog(context)
        dialog.show()
    }) {
        Text(text = stringResource(id = R.string.memory_usage))
    }
}

@Composable
fun SwitchTimedTaskScheduler() {
    val dialog = remember { DialogController() }
    val scope = rememberCoroutineScope()
    TextButton(onClick = { scope.launch { dialog.show() } }) {
        Text(text = stringResource(id = R.string.text_switch_timed_task_scheduler))
    }
    dialog.TimedTaskSchedulerDialog()
}

@Composable
private fun DialogController.TimedTaskSchedulerDialog() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val prefs = context.dataStore.data.first()
        selected = prefs[DataStoreKey.task_manager] ?: Pref.getTaskManager()
    }

    fun dismissDialog() {
        scope.launch { dismiss() }
    }
    BaseDialog(
        onDismissRequest = { dismissDialog() },
        positiveText = stringResource(R.string.ok),
        onPositiveClick = {
            dismissDialog()
            scope.launch {
                context.dataStore.edit { it[DataStoreKey.task_manager] = selected }
            }
            Pref.setTaskManager(selected)
            toast(context, R.string.text_set_successfully)
        },
        title = {
            DialogTitle(title = stringResource(id = R.string.text_switch_timed_task_scheduler))
        },
    ) {
        Column {
            for (i in 0 until 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = i }) {
                    RadioButton(selected = selected == i, onClick = { selected = i })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (i) {
                            0 -> stringResource(id = R.string.text_work_manager)
                            else -> stringResource(id = R.string.text_alarm_manager)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectAddress() {
    val context = LocalContext.current
    TextButton(onClick = {
        IntentUtil.browse(context, PROJECT_ADDRESS)
    }) {
        Text(text = stringResource(R.string.text_project_link))
    }
}

@Composable
private fun DownloadLink() {
    val context = LocalContext.current
    TextButton(onClick = {
        IntentUtil.browse(context, DOWNLOAD_ADDRESS)
    }) {
        Text(text = stringResource(R.string.text_app_download_link))
    }
}

@Composable
private fun Feedback() {
    val context = LocalContext.current
    TextButton(onClick = {
        IntentUtil.browse(context, FEEDBACK_ADDRESS)
    }) {
        Text(text = stringResource(R.string.text_issue_report))
    }
}

@Composable
private fun CheckForUpdate(model: DrawerViewModel = viewModel()) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dialog = remember { DialogController() }
    var enabled by rememberSaveable { mutableStateOf(true) }

    TextButton(
        enabled = enabled, onClick = {
            enabled = false
            model.checkUpdate(
                onUpdate = {
                    scope.launch { dialog.show() }
                },
                onComplete = { enabled = true },
            )
        }) {
        Text(text = stringResource(R.string.text_check_for_updates))
    }

    dialog.UpdateDialog(model)
}

@Composable
private fun AppDetailsSettings() {
    val context = LocalContext.current
    TextButton(onClick = {
        context.startActivity(PermissionsSettingsUtil.getAppDetailSettingIntent(context.packageName))
    }) {
        Text(text = stringResource(R.string.text_app_detail_settings))
    }
}

@Composable
private fun BottomButtons() {
    val context = LocalContext.current
    var lastBackPressedTime = remember { 0L }
    Row(modifier = Modifier.fillMaxWidth()) {
        TextButton(
            modifier = Modifier.weight(1f),
            onClick = {
                context.startActivity(
                    Intent(
                        context, SettingsActivity::class.java
                    )
                )
            },
        ) {
            Icon(imageVector = Icons.Default.Settings, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.text_setting))
        }
        TextButton(
            modifier = Modifier.weight(1f),
            onClick = {
                val currentTime = System.currentTimeMillis()
                val interval = currentTime - lastBackPressedTime
                if (interval > 2000) {
                    lastBackPressedTime = currentTime
                    Toast.makeText(
                        context,
                        context.getString(R.string.text_press_again_to_exit),
                        Toast.LENGTH_SHORT
                    ).show()
                } else exitCompletely(context)
            },
        ) {
            Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.text_exit))
        }
    }
}

fun exitCompletely(context: Context) {
    EngineController.appExit()
    if (context is Activity) context.finish()
}

@Composable
fun PublishNotificationSwitch() {
    val context = LocalContext.current
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    val enabled = remember {
        val managerCompat = NotificationManagerCompat.from(context)
        mutableStateOf(managerCompat.areNotificationsEnabled())
    }
    val activityResultLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            enabled.value = NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    val launcherForActivityResult =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            enabled.value = NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

    SettingOptionSwitch(
        icon = Icons.Default.Notifications,
        title = stringResource(id = R.string.text_publish_notification_permission),
        checked = enabled.value,
        onCheckedChange = {
//            if (it) {
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//                    launcherForActivityResult.launch(Manifest.permission.POST_NOTIFICATIONS)
//                    return@SettingOptionSwitch
//                }
//            }
            activityResultLauncher.launch(intent)
        },
        tint = Color(0xFF331E4B)
    )
}

@OptIn(DelicateCoroutinesApi::class)
@SuppressLint("HardwareIds")
fun connectServer(url: String) {
    GlobalScope.launch { DevPlugin.connect(url) }
}

fun getUrl(host: String): String {
    var url1 = host
    if (!url1.matches(Regex("^(ws|wss)://.*"))) {
        url1 = "ws://${url1}"
    }
    if (!url1.matches(Regex("^.+://.+?:.+$"))) {
        url1 += ":${DevPlugin.SERVER_PORT}"
    }
    return url1
}