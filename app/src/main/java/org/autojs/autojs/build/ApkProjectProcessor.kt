package org.autojs.autojs.build

import com.stardust.app.GlobalAppContext
import com.stardust.autojs.project.BuildInfo
import com.stardust.autojs.project.Constant
import com.stardust.autojs.project.ProjectConfig
import com.stardust.autojs.script.EncryptedScriptFileHeader
import com.stardust.autojs.script.JavaScriptFileSource
import com.stardust.pio.PFiles
import com.stardust.util.AdvancedEncryptionStandard
import com.stardust.util.MD5
import org.autojs.autojs.tool.addAllIfNotExist
import org.autojs.autojs.tool.copyTo
import java.io.File

/**
 * Handles project files copy, asset resolution, script encryption, and native libraries bundling.
 */
class ApkProjectProcessor(
    private val workspacePath: String,
    private val nativePath: String
) {

    private var encryptionStandard: AdvancedEncryptionStandard? = null

    fun setupEncryption(config: ProjectConfig) {
        config.buildInfo = BuildInfo.generate(config.versionCode.toLong())
        encryptionStandard = AdvancedEncryptionStandard(
            MD5.md5(config.packageName + config.versionName).toByteArray(Charsets.UTF_8),
            MD5.md5(config.buildInfo.buildId + config.name).substring(0, 16)
        )
    }

    fun setScriptFile(config: ProjectConfig, path: String) {
        if (PFiles.isDir(path)) {
            copyDir(config, path, "assets/project/")
        } else if (PFiles.isFile(path)) {
            val mainFile = File(path)
            replaceFile(config, mainFile, "assets/project/${mainFile.name}")
            config.mainScript = mainFile.name
        } else {
            throw IllegalArgumentException("Invalid source path: $path")
        }
    }

    fun copyDir(
        config: ProjectConfig,
        srcPath: String,
        relativeTargetPath: String,
        ignoredPathList: List<String> = emptyList(),
    ) {
        val ignoredPaths = ignoredPathList.toMutableList().apply {
            addAllIfNotExist(config.ignoredDirs.map { config.getAbsolutePath(it) })
        }

        val fromDir = File(srcPath)
        val toDir = File(workspacePath, relativeTargetPath)
        toDir.mkdirs()

        val children = fromDir.listFiles()
            ?.filter { file ->
                !ignoredPaths.any {
                    val dir = if (it.endsWith("/")) it else "$it/"
                    (file.path.startsWith(dir) || file.canonicalFile == File(it).canonicalFile)
                }
            } ?: return

        for (child in children) {
            if (child.isFile) {
                if (child.name.endsWith(".js")) {
                    encryptToDir(config, child, toDir)
                } else {
                    child.copyTo(File(toDir, child.name), overwrite = true)
                }
            } else {
                copyDir(config, child.path, PFiles.join(relativeTargetPath, child.name + "/"), ignoredPaths)
            }
        }
    }

    fun replaceFile(config: ProjectConfig, oldFile: File, relativeTargetPath: String) {
        val newFile = File(workspacePath, relativeTargetPath)
        if (newFile.name.endsWith(".js")) {
            encrypt(config, oldFile, newFile)
        } else {
            oldFile.copyTo(newFile, overwrite = true)
        }
    }

    private fun encryptToDir(config: ProjectConfig, file: File, toDir: File) {
        val newFile = File(toDir, file.name)
        encrypt(config, file, newFile)
    }

    private fun encrypt(config: ProjectConfig, file: File, newFile: File) {
        if (!config.isEncrypt) {
            newFile.delete()
            file.copyTo(newFile, overwrite = true)
            return
        }
        val out = newFile.outputStream()
        EncryptedScriptFileHeader.writeHeader(
            out, JavaScriptFileSource(file).executionMode.toShort()
        )
        encryptionStandard?.encrypt(file.inputStream(), out, true)
    }

    fun copyAssets(config: ProjectConfig) {
        config.assets.forEach { asset ->
            var form = asset.form
            if (!form.matches(Regex("^.*?://.*|^/.*")) || form.startsWith("./")) {
                form = config.getAbsolutePath(form)
            }
            val relativeTo = File("assets", asset.to)
            val to = File(workspacePath, relativeTo.path)

            if (form.startsWith(Constant.Protocol.ASSETS)) {
                val path = form.replace(Constant.Protocol.ASSETS + "/", "")
                PFiles.copyAssetDir(GlobalAppContext.get().assets, path, to.path, null)
                return@forEach
            }

            if (asset.to == Constant.Assets.PROJECT) {
                val file = File(form)
                copyDir(
                    config = config,
                    srcPath = file.path,
                    relativeTargetPath = relativeTo.path,
                    ignoredPathList = listOf(
                        config.getAbsolutePath(ProjectConfig.CONFIG_FILE_NAME),
                        config.getAbsolutePath(config.sourcePath!!)
                    )
                )
                return@forEach
            }

            val file = File(form)
            if (file.isFile) {
                file.copyTo(to, overwrite = true)
            } else {
                copyDir(
                    config = config,
                    srcPath = file.path,
                    relativeTargetPath = relativeTo.path,
                )
            }
        }
    }

    fun copyLibraries(config: ProjectConfig) {
        config.libs.addAllIfNotExist(Constant.Libraries.TERMINAL_EMULATOR)
        config.abis.forEach { abi ->
            val abiDir = File(nativePath, abi)
            if (!abiDir.isDirectory) return@forEach
            if (config.useNodejs) {
                abiDir.list()?.find {
                    it.startsWith("libjavet-")
                }?.let {
                    File(abiDir, it).copyTo(
                        File(workspacePath, "lib/$abi/$it"), overwrite = true
                    )
                }
            }
            config.libs.forEach { name ->
                kotlin.runCatching {
                    File(abiDir, name).copyTo(
                        File(workspacePath, "lib/$abi/$name"),
                        overwrite = true
                    )
                }
            }
        }
    }

    fun updateAndWriteProjectConfig(config: ProjectConfig) {
        val projectFile = File(workspacePath, "assets/project/project.json")
        projectFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
        projectFile.writeText(config.toJson())
    }
}
