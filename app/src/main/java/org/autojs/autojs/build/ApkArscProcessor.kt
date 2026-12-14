package org.autojs.autojs.build

import androidx.core.net.toUri
import com.stardust.app.GlobalAppContext
import com.stardust.autojs.project.Constant
import com.stardust.autojs.project.ProjectConfig
import org.autojs.autojs.tool.copyTo
import org.autojs.autojs.tool.parseUriOrNull
import zhao.arsceditor.ArscUtil
import zhao.arsceditor.ResDecoder.ARSCDecoder
import zhao.arsceditor.ResDecoder.data.ResTable
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Handles resources.arsc parsing, package name cloning, icon replacements, and string resource modifications.
 */
object ApkArscProcessor {

    data class ThemeIds(
        val splashThemeId: Int = 0,
        val noDisplayThemeId: Int = 0
    )

    fun findSplashThemes(workspacePath: String): ThemeIds {
        val arsc = File(workspacePath, "resources.arsc")
        if (!arsc.exists()) return ThemeIds()

        var splashId = 0
        var noDisplayId = 0
        val util = ArscUtil()
        util.openArsc(arsc.absolutePath) { _, type, key, _, id ->
            if (type == "style") {
                if (key == "ScriptTheme.Splash") {
                    splashId = id
                } else if (key == "SplashNoDisplay") {
                    noDisplayId = id
                }
            }
        }
        return ThemeIds(splashId, noDisplayId)
    }

    fun processArsc(
        workspacePath: String,
        config: ProjectConfig,
        arscPackageName: String
    ) {
        val oldArsc = File(workspacePath, "resources.arsc")
        val newArsc = File(workspacePath, "resources_new.arsc")
        if (!oldArsc.exists()) return

        val decoder = ARSCDecoder(BufferedInputStream(FileInputStream(oldArsc)), null as ResTable?, false)
        FileOutputStream(newArsc).use { out ->
            decoder.CloneArsc(out, arscPackageName, false)
        }

        val dir = config.projectDirectory
        val util = ArscUtil()
        util.openArsc(newArsc.absolutePath) { _, type, key, value, _ ->
            when (type) {
                "mipmap", "drawable" -> {
                    val icon: String? = when (key) {
                        Constant.ResourceId.LAUNCHER_ICON -> config.icon
                        Constant.ResourceId.SPLASH_ICON -> config.launchConfig.splashIcon
                        else -> null
                    }
                    icon?.let { iconPath ->
                        val uri = parseUriOrNull(iconPath) ?: File(dir, iconPath).toUri()
                        uri.copyTo(GlobalAppContext.get(), File(workspacePath, value))
                    }
                }
            }
        }

        util.getResouces("string", "[DEFAULT]")
        val launchConfig = config.launchConfig
        launchConfig.splashText.let { util.changeResource("powered_by_autojs", it) }
        if (launchConfig.serviceDesc.isNotBlank()) {
            util.changeResource("text_accessibility_service_description", launchConfig.serviceDesc)
        }
        util.saveArsc(newArsc.absolutePath, oldArsc.absolutePath)
        newArsc.delete()
    }
}
