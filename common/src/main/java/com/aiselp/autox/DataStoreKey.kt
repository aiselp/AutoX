package com.aiselp.autox

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object DataStoreKey {
    val ignore_update = stringPreferencesKey("key_ignore_update")
    val editor_new = booleanPreferencesKey("KEY_EDITOR_NEW")
    val floating_menu_shown = booleanPreferencesKey("KEY_FLOATING_MENU_SHOWN")
    val server_address = stringPreferencesKey("KEY_SERVER_ADDRESS")
    val task_manager = intPreferencesKey("TaskManager")
    val use_volume_control_record = booleanPreferencesKey("key_use_volume_control_record")
    val auto_backup = booleanPreferencesKey("key_auto_backup")
    val permission_group_expanded = booleanPreferencesKey("permission_group_expanded")

    val night_mode = booleanPreferencesKey("key_night_mode")
    val is_first_go_to_accessibility = booleanPreferencesKey("isFirstGoToAccessibilitySetting")
    val use_volume_control_running = booleanPreferencesKey("key_use_volume_control_running")
    val enable_accessibility_service_by_root = booleanPreferencesKey("key_enable_accessibility_service_by_root")
    val is_first_using = booleanPreferencesKey("isFirstUsing")
    val first_using_millis = longPreferencesKey("firstUsingMillis")
    val record_toast = booleanPreferencesKey("key_record_toast")
    val root_record_out_file_type = stringPreferencesKey("key_root_record_out_file_type")
    val enable_observe_key = booleanPreferencesKey("key_enable_observe_key")
    val single_build_clean_mode = booleanPreferencesKey("key_single_build_clean_mode")
    val editor_theme = stringPreferencesKey("editor.theme")
    val editor_text_size = intPreferencesKey("editor.textSize")
    val script_dir_path = stringPreferencesKey("key_script_dir_path")
    val user_code = stringPreferencesKey("user_code")
    val web_data = stringPreferencesKey("WebData")
    val permission_check = booleanPreferencesKey("permissionCheck")
    val line_wrap = booleanPreferencesKey("LineWrap")
    val guard_mode = booleanPreferencesKey("key_guard_mode")
    val intent_run_script = booleanPreferencesKey("key_intent_run_script")
    val max_length_code_completion = stringPreferencesKey("key_max_length_for_code_completion")
    val app_version_code = intPreferencesKey("app_version_code")
    val app_language = stringPreferencesKey("key_app_language")
}
