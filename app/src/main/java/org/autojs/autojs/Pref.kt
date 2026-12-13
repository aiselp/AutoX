package org.autojs.autojs

import android.content.SharedPreferences
import android.os.Environment
import androidx.datastore.preferences.core.edit
import androidx.preference.PreferenceManager
import com.aiselp.autox.DataStoreKey
import com.aiselp.autox.utils.dataStore
import com.stardust.app.GlobalAppContext
import com.stardust.autojs.runtime.accessibility.AccessibilityConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.autojs.autoxjs.R
import java.io.File

object Pref {


    init {
        AccessibilityConfig.setIsUnintendedGuardEnabled(
            runBlocking {
                GlobalAppContext.get().dataStore.data.first()[DataStoreKey.guard_mode] ?: false
            }
        )
    }

    @JvmStatic
    fun def(): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(GlobalAppContext.get())
    }

    @JvmStatic
    fun getEditor(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.editor_new] ?: false
    }


    suspend fun setEditor(shouldOpen: Boolean) {
        GlobalAppContext.get().dataStore.edit { it[DataStoreKey.editor_new] = shouldOpen }
    }

    @JvmStatic
    fun isNightModeEnabled(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.night_mode] ?: false
    }

    @JvmStatic
    fun isRunningVolumeControlEnabled(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.use_volume_control_running]
            ?: false
    }

    @JvmStatic
    fun shouldEnableAccessibilityServiceByRoot(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.enable_accessibility_service_by_root]
            ?: false
    }

    @JvmStatic
    fun getServerAddressOrDefault(defaultAddress: String): String = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.server_address] ?: defaultAddress
    }


    suspend fun saveServerAddress(address: String) {
        GlobalAppContext.get().dataStore.edit { it[DataStoreKey.server_address] = address }
    }

    @JvmStatic
    fun isRecordToastEnabled(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.record_toast] ?: true
    }

    @JvmStatic
    fun rootRecordGeneratesBinary(): Boolean = runBlocking {
        (GlobalAppContext.get().dataStore.data.first()[DataStoreKey.root_record_out_file_type]
            ?: "binary") == "binary"
    }

    @JvmStatic
    fun isObservingKeyEnabled(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.enable_observe_key] ?: false
    }

    @JvmStatic
    fun isSingleBuildCleanModeEnabled(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.single_build_clean_mode] ?: true
    }

    @JvmStatic
    fun getDocumentationUrl(): String = "https://autox-doc.vercel.app/"

    @JvmStatic
    fun isFloatingMenuShown(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.floating_menu_shown] ?: false
    }


    @JvmStatic
    fun setFloatingMenuShown(checked: Boolean) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit { it[DataStoreKey.floating_menu_shown] = checked }
        }
    }

    @JvmStatic
    fun getCurrentTheme(): String? = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.editor_theme]
    }

    @JvmStatic
    fun setCurrentTheme(theme: String?) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit {
                if (theme != null) it[DataStoreKey.editor_theme] = theme
                else it.remove(DataStoreKey.editor_theme)
            }
        }
    }

    @JvmStatic
    fun setEditorTextSize(value: Int) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit { it[DataStoreKey.editor_text_size] = value }
        }
    }

    @JvmStatic
    fun getEditorTextSize(defValue: Int): Int = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.editor_text_size] ?: defValue
    }

    @JvmStatic
    fun getScriptDirPath(): String = runBlocking {
        val dir = GlobalAppContext.get().dataStore.data.first()[DataStoreKey.script_dir_path]
            ?: GlobalAppContext.getString(R.string.default_value_script_dir_path)
        File(Environment.getExternalStorageDirectory(), dir).path
    }

    @JvmStatic
    fun getKeyStorePath(): String = getScriptDirPath() + "/.keyStore/"

    @JvmStatic
    fun setCode(value: String) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit { it[DataStoreKey.user_code] = value }
        }
    }

    @JvmStatic
    fun getCode(defValue: String): String = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.user_code] ?: defValue
    }

    @JvmStatic
    fun setWebData(webDataJson: String) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit { it[DataStoreKey.web_data] = webDataJson }
        }
    }

    @JvmStatic
    fun getWebData(): String = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.web_data] ?: ""
    }

    @JvmStatic
    fun setPermissionCheck(flag: Boolean?) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit {
                it[DataStoreKey.permission_check] = flag ?: true
            }
        }
    }

    @JvmStatic
    fun getPermissionCheck(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.permission_check] ?: true
    }

    @JvmStatic
    fun setLineWrap(flag: Boolean?) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit { it[DataStoreKey.line_wrap] = flag ?: false }
        }
    }

    @JvmStatic
    fun getLineWrap(): Boolean = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.line_wrap] ?: false
    }

    @JvmStatic
    fun setTaskManager(number: Int) {
        runBlocking {
            GlobalAppContext.get().dataStore.edit { it[DataStoreKey.task_manager] = number }
        }
    }

    @JvmStatic
    fun getTaskManager(): Int = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.task_manager] ?: 0
    }

    @JvmStatic
    fun getAppLanguage(): String = runBlocking {
        GlobalAppContext.get().dataStore.data.first()[DataStoreKey.app_language] ?: ""
    }
}
