package org.autojs.autojs.build

import com.aiselp.autox.apkbuilder.ApkKeyStore
import com.stardust.autojs.apkbuilder.ManifestEditor
import com.stardust.autojs.project.ProjectConfig
import com.stardust.pio.PFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/**
 * Created by Stardust on 2017/10/24.
 * Modified by wilinz on 2022/5/23
 */
class ApkBuilder(
    private val apkInputStream: InputStream,
    private val outApkFile: File,
    private val workspacePath: String
) {

    object BuildState {
        const val PREPARE = 0
        const val BUILD = 1
        const val SIGN = 2
        const val CLEAN = 3
        const val FINISH = 4
    }

    private val _progressState = MutableSharedFlow<Int>()
    val progressState get() = _progressState.asSharedFlow()

    private var arscPackageName: String? = null
    private var manifestEditor: ManifestEditor? = null
    private var projectConfig: ProjectConfig? = null

    private val waitSignApkFile: File =
        File(outApkFile.parentFile, outApkFile.nameWithoutExtension + NO_SIGN_APK_SUFFIX)

    private val projectProcessor = ApkProjectProcessor(workspacePath, ApkWorkspaceManager.nativePath)

    private var splashThemeId: Int = 0
    private var noDisplayThemeId: Int = 0

    init {
        PFiles.ensureDir(outApkFile.path)
    }

    /**
     * 新建工作目录并解压apk
     */
    suspend fun prepare(): ApkBuilder {
        _progressState.emit(BuildState.PREPARE)
        ApkWorkspaceManager.prepareWorkspace(workspacePath, apkInputStream)
        return this
    }

    suspend fun finish() {
        _progressState.emit(BuildState.FINISH)
    }

    fun copyDir(
        srcPath: String,
        relativeTargetPath: String,
        ignoredPathList: List<String> = emptyList(),
    ) {
        val config = checkNotNull(projectConfig) { "ProjectConfig must be set before calling copyDir" }
        projectProcessor.copyDir(config, srcPath, relativeTargetPath, ignoredPathList)
    }

    fun replaceFile(oldFile: File, relativeTargetPath: String): ApkBuilder {
        val config = checkNotNull(projectConfig) { "ProjectConfig must be set before calling replaceFile" }
        projectProcessor.replaceFile(config, oldFile, relativeTargetPath)
        return this
    }

    fun withConfig(config: ProjectConfig): ApkBuilder {
        projectConfig = config
        if (!config.launchConfig.displaySplash) {
            val (splashId, noDisplayId) = ApkArscProcessor.findSplashThemes(workspacePath)
            splashThemeId = splashId
            noDisplayThemeId = noDisplayId
        }

        manifestEditor = editManifest()

        projectProcessor.setupEncryption(config)
        arscPackageName = config.packageName

        projectProcessor.copyLibraries(config)
        projectProcessor.copyAssets(config)
        projectProcessor.setScriptFile(config, config.sourcePath!!)
        projectProcessor.updateAndWriteProjectConfig(config)
        return this
    }

    @Throws(FileNotFoundException::class)
    fun editManifest(): ManifestEditor {
        val config = checkNotNull(projectConfig) { "ProjectConfig must be set before editManifest" }
        manifestEditor = ApkManifestProcessor.editManifest(
            workspacePath = workspacePath,
            config = config,
            splashThemeId = splashThemeId,
            noDisplayThemeId = noDisplayThemeId
        )
        return manifestEditor!!
    }

    suspend fun build(): ApkBuilder = withContext(Dispatchers.IO) {
        _progressState.emit(BuildState.BUILD)
        val config = checkNotNull(projectConfig) { "ProjectConfig must be set before building" }

        manifestEditor?.let {
            ApkManifestProcessor.commitAndWriteManifest(it, workspacePath)
        }

        arscPackageName?.let { pkgName ->
            ApkArscProcessor.processArsc(workspacePath, config, pkgName)
        }

        return@withContext this@ApkBuilder
    }

    suspend fun sign(
        apkKeyStore: ApkKeyStore,
        v1Sign: Boolean = true,
        v2Sign: Boolean = true,
        v3Sign: Boolean = false,
        v4Sign: Boolean = false
    ): ApkBuilder {
        _progressState.emit(BuildState.SIGN)
        withContext(Dispatchers.IO) {
            ApkSignerPipeline.signApk(
                workspacePath = workspacePath,
                waitSignApkFile = waitSignApkFile,
                outApkFile = outApkFile,
                apkKeyStore = apkKeyStore,
                v1Sign = v1Sign,
                v2Sign = v2Sign,
                v3Sign = v3Sign,
                v4Sign = v4Sign
            )
        }
        return this
    }

    suspend fun cleanWorkspace(): ApkBuilder {
        _progressState.emit(BuildState.CLEAN)
        ApkWorkspaceManager.cleanWorkspace(workspacePath, waitSignApkFile)
        return this
    }

    companion object {
        private const val NO_SIGN_APK_SUFFIX = "_no-sign.apk"
        private const val TAG: String = "ApkBuilder"
    }
}
