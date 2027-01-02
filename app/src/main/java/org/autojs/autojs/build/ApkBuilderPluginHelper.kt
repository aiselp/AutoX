package org.autojs.autojs.build

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Created by Stardust on 2017/11/29.
 * Modified by wilinz on 2022/5/23
 */
object ApkBuilderPluginHelper {

    private const val TAG = "ApkBuilderPluginHelper"
    private const val TEMPLATE_APK_PATH = "template.apk"

    fun openTemplateApk(context: Context): InputStream? {
        val customTemplate = apkFile(context)
        if (customTemplate.isFile) {
            try {
                return customTemplate.inputStream()
            } catch (e: IOException) {
                Log.w(TAG, "Failed to open custom template APK: ${customTemplate.absolutePath}", e)
            }
        }
        return try {
            context.assets.open(TEMPLATE_APK_PATH)
        } catch (e: IOException) {
            Log.e(TAG, "Failed to open template APK from assets", e)
            null
        }
    }

    fun checkTemplateApkAsset(context: Context): Boolean {
        if (apkFile(context).isFile) return true
        return try {
            context.assets.open(TEMPLATE_APK_PATH).use { it.read() }
            true
        } catch (_: IOException) {
            false
        }
    }

    fun setTemplateApkAsset(context: Context, inputStream: InputStream) {
        inputStream.use { input ->
            apkFile(context).outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    private fun apkFile(context: Context): File {
        return File(context.filesDir, TEMPLATE_APK_PATH)
    }
}
