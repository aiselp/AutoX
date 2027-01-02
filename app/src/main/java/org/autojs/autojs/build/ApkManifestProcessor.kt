package org.autojs.autojs.build

import android.util.Log
import com.stardust.autojs.apkbuilder.ManifestEditor
import com.stardust.autojs.project.ProjectConfig
import pxb.android.StringItem
import pxb.android.axml.AxmlWriter
import java.io.File
import java.io.FileOutputStream

/**
 * Handles AndroidManifest.xml editing, replacing package names, permissions, activities, and launcher intents.
 */
object ApkManifestProcessor {

    private const val INRT_APP_ID = "org.autojs.autoxjs.inrt"

    fun editManifest(
        workspacePath: String,
        config: ProjectConfig,
        splashThemeId: Int = 0,
        noDisplayThemeId: Int = 0
    ): ManifestEditor {
        val manifestFile = File(workspacePath, "AndroidManifest.xml")
        val editor = ManifestEditorWithAuthorities(
            sourceManifestData = manifestFile.readBytes(),
            config = config,
            splashThemeId = splashThemeId,
            noDisplayThemeId = noDisplayThemeId
        )
        editor.setAppName(config.name)
            .setVersionName(config.versionName)
            .setVersionCode(config.versionCode)
            .setPackageName(config.packageName)
        return editor
    }

    fun commitAndWriteManifest(manifestEditor: ManifestEditor, workspacePath: String) {
        val manifestFile = File(workspacePath, "AndroidManifest.xml")
        manifestEditor.commit()
        FileOutputStream(manifestFile).use { out ->
            manifestEditor.writeTo(out)
        }
    }

    private class ManifestEditorWithAuthorities(
        sourceManifestData: ByteArray,
        private val config: ProjectConfig,
        private val splashThemeId: Int,
        private val noDisplayThemeId: Int
    ) : ManifestEditor(sourceManifestData) {

        override fun onAttr(attr: AxmlWriter.Attr) {
            val launchConfig = config.launchConfig
            if (launchConfig.isHideLauncher && attr.value is StringItem && "android.intent.category.LAUNCHER" == (attr.value as StringItem).data) {
                Log.e("ManifestProcessor", "onAttr: " + (attr.value as StringItem).data)
                (attr.value as StringItem).data = "android.intent.category.DEFAULT"
            } else if (launchConfig.isHideAccessibilityServices && "permission" == attr.name.data && attr.value is StringItem && "android.permission.BIND_ACCESSIBILITY_SERVICE" == (attr.value as StringItem).data) {
                (attr.value as StringItem).data = ""
            } else if (!launchConfig.displaySplash && splashThemeId != 0 && attr.value == splashThemeId) {
                attr.value = noDisplayThemeId
            } else if ("authorities" == attr.name.data && attr.value is StringItem) {
                val item = attr.value as StringItem
                config.packageName?.let { pkg ->
                    item.data = item.data.replace(INRT_APP_ID, pkg)
                }
            } else {
                super.onAttr(attr)
            }
        }
    }
}
