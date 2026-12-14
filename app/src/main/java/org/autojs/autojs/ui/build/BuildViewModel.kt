package org.autojs.autojs.ui.build

import android.app.Application
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aiselp.autox.apkbuilder.ApkKeyStore
import com.aiselp.autox.apkbuilder.ApkSignUtil
import com.stardust.app.GlobalAppContext
import com.stardust.autojs.project.Asset
import com.stardust.autojs.project.Constant
import com.stardust.autojs.project.LaunchConfig
import com.stardust.autojs.project.ProjectConfig
import com.stardust.autojs.project.SigningConfig
import com.stardust.pio.PFiles
import com.stardust.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.autojs.autojs.Pref
import org.autojs.autojs.build.ApkBuilder
import org.autojs.autojs.build.ApkBuilderPluginHelper
import org.autojs.autojs.model.explorer.ExplorerFileItem
import org.autojs.autojs.model.explorer.Explorers
import org.autojs.autojs.model.script.ScriptFile
import org.autojs.autojs.tool.addIfNotExist
import org.autojs.autojs.tool.getRandomString
import org.autojs.autojs.tool.parseUriOrNull
import org.autojs.autojs.tool.saveIcon
import org.autojs.autoxjs.R
import java.io.File
import java.net.URLDecoder

class BuildViewModelFactory(
    private val application: Application,
    private val source: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BuildViewModel::class.java)) {
            return BuildViewModel(application, source) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

/**
 * @author wilinz
 * @date 2022/5/23
 */
class BuildViewModel(private val app: Application, private var source: String) :
    AndroidViewModel(app) {

    val apkSignUtil = ApkSignUtil(app)

    companion object {
        const val TAG = "BuildViewModel"
        private val REGEX_PACKAGE_NAME =
            Regex("^([A-Za-z][A-Za-z\\d_]*\\.)+([A-Za-z][A-Za-z\\d_]*)$")
    }

    var directory: String? = null
    var isSingleFile: Boolean = false
    var oldProjectConfig: ProjectConfig? = null
    var projectConfig: ProjectConfig = ProjectConfig()
    var isOldProjectConfigExist: Boolean = false

    var buildDialogText by mutableStateOf("")
    var buildDialogError: Exception? by mutableStateOf(null)
    var isShowBuildDialog by mutableStateOf(false)
    var isShowBuildSuccessfullyDialog by mutableStateOf(false)
    var outApk: File? = null

    // 文件
    var sourcePath by mutableStateOf("")
    var outputPath by mutableStateOf("")

    // 配置
    var appName by mutableStateOf("")
    var packageName by mutableStateOf("")
    var versionName by mutableStateOf("1.0.0")
    var versionCode by mutableStateOf("1")
    var icon by mutableStateOf<Uri?>(null)

    // 编译选项
    // --abi
    var abiList by mutableStateOf(Constant.Abi.abis.joinToString(", "))
    var useNodejs: Boolean by mutableStateOf(false)

    // --so
    var isRequiredOpenCv by mutableStateOf(false)
    var isRequiredPaddleOCR by mutableStateOf(false)
    var isRequiredTesseractOCR by mutableStateOf(false)
    var isRequired7Zip by mutableStateOf(false)
    var isRequiredTerminalEmulator by mutableStateOf(true)

    // --assets
    var isRequiredDefaultOcrModelData by mutableStateOf(false)

    // --so and assets
    var isRequiredMlKitOCR by mutableStateOf(false)

    // 运行配置
    var mainScriptFile by mutableStateOf("main.js")
    var isHideLauncher by mutableStateOf(false)
    var isStableMode by mutableStateOf(false)
    var isHideLogs by mutableStateOf(false)
    var isVolumeUpControl by mutableStateOf(false)
    var displaySplash by mutableStateOf(true)
    var isHideAccessibilityServices by mutableStateOf(false)

    // --特殊权限
    var isRequiredAccessibilityServices by mutableStateOf(false)
    var isRequiredBackgroundStart by mutableStateOf(false)
    var isRequiredDrawOverlay by mutableStateOf(false)
    var isRequiredFileManagerPermission by mutableStateOf(false)
    var isRequiredPublishNotificationPermission by mutableStateOf(false)

    // --
    var splashText by mutableStateOf(app.getString(R.string.powered_by_autojs))
    var splashIcon by mutableStateOf<Uri?>(null)
    var serviceDesc by mutableStateOf(app.getString(R.string.text_accessibility_service_description))

    // 签名
    var keyStore by mutableStateOf<ApkKeyStore?>(null)
    var v1Sign: Boolean by mutableStateOf(true)
    var v2Sign: Boolean by mutableStateOf(true)
    var v3Sign: Boolean by mutableStateOf(false)
    var v4Sign: Boolean by mutableStateOf(false)

    var isEncrypt by mutableStateOf(false)

    val isConfigurationHasChanged: Boolean
        get() {
            val oldConfig = oldProjectConfig ?: return true
            syncToProjectConfig()
            Log.d(TAG, "oldConfig: $oldConfig")
            Log.d(TAG, "newConfig: $projectConfig")
            return oldConfig != projectConfig
        }

    init {
        addCloseable { apkSignUtil.close() }
        setIsSingleFile()
        mainScriptFile = getMainScriptName()
        setupWithSourceFile(ScriptFile(source))
    }

    fun saveAsProject() {
        isSingleFile = false
        val currentDir = directory ?: return

        if (currentDir == Pref.getScriptDirPath()) {
            val newProjectDir = File(currentDir, PFiles.getNameWithoutExtension(source))
            newProjectDir.mkdirs()
            val newSourceFile = File(newProjectDir, PFiles.getName(source))
            File(source).renameTo(newSourceFile)

            source = newSourceFile.path
            directory = newProjectDir.path
            sourcePath = source
            outputPath = File(newProjectDir, projectConfig.buildDir).path
            saveConfig(onCompletion = {
                deleteOldFile(currentDir)
                toast(app, app.getString(R.string.text_save_project_to, directory))
            })
        } else {
            outputPath = File(currentDir, projectConfig.buildDir).path
            saveConfig(onCompletion = {
                deleteOldFile(currentDir)
                toast(getApplication(), R.string.text_save_successfully)
            })
        }
    }

    private fun deleteOldFile(oldDirectory: String) {
        File(oldDirectory, getConfigName(true)).delete()
        PFiles.deleteRecursively(File(oldDirectory, getResourcePath(true)))
    }

    private fun setIsSingleFile() {
        val sourceFile = File(source)
        isSingleFile = sourceFile.isFile && !File(sourceFile.parentFile, ProjectConfig.CONFIG_FILE_NAME).exists()
    }

    fun saveConfig(
        showToast: Boolean = true,
        onCompletion: () -> Unit = {
            if (showToast) toast(
                getApplication(),
                R.string.text_save_successfully
            )
        },
    ) {
        syncToProjectConfig()
        viewModelScope.launch {
            writeProjectConfigAndRefreshView()
            onCompletion()
        }
    }

    private suspend fun writeProjectConfigAndRefreshView() {
        withContext(Dispatchers.IO) {
            saveLogo()
            saveSplashIcon()
            val targetDir = directory ?: return@withContext
            PFiles.write(
                ProjectConfig.configFileOfDir(targetDir, configName),
                projectConfig.toJson()
            )
        }
        withContext(Dispatchers.Main) {
            oldProjectConfig = projectConfig.copy()
            val item = ExplorerFileItem(source, null)
            Explorers.workspace().notifyItemChanged(item, item)
        }
    }

    private val configName: String
        get() = getConfigName(isSingleFile)

    private fun getConfigName(singleFile: Boolean = isSingleFile): String {
        return if (singleFile) {
            "${PFiles.getNameWithoutExtension(source)}_config.json"
        } else {
            ProjectConfig.CONFIG_FILE_NAME
        }
    }

    /**
     * 从 viewModel 保存配置到 projectConfig
     */
    private fun syncToProjectConfig() {
        if (projectConfig.mainScript.isNullOrEmpty() && source.isNotEmpty() && PFiles.isFile(source)) {
            projectConfig.mainScript = File(source).name
        }

        val dir = directory ?: ""
        projectConfig.apply {
            sourcePath = this@BuildViewModel.sourcePath
            projectDirectory = dir
            outputPath = this@BuildViewModel.outputPath
            assets = updateAssets(assets)
            isEncrypt = this@BuildViewModel.isEncrypt
            libs = updateLibs()
            updateAbiList(abis)
            if (ignoredDirs.isEmpty()) ignoredDirs = listOf(buildDir)
            name = appName
            versionCode = this@BuildViewModel.versionCode.toIntOrNull() ?: 1
            versionName = this@BuildViewModel.versionName
            packageName = this@BuildViewModel.packageName
            mainScript = mainScriptFile
            icon = this@BuildViewModel.icon?.toRelativePathOrString()
            launchConfig = LaunchConfig().apply {
                isStableMode = this@BuildViewModel.isStableMode
                displaySplash = this@BuildViewModel.displaySplash
                isHideLauncher = this@BuildViewModel.isHideLauncher
                isHideLogs = this@BuildViewModel.isHideLogs
                isVolumeUpControl = this@BuildViewModel.isVolumeUpControl
                splashText = this@BuildViewModel.splashText
                splashIcon = this@BuildViewModel.splashIcon?.toRelativePathOrString()
                serviceDesc = this@BuildViewModel.serviceDesc
                permissions = updatePermissions()
                isHideAccessibilityServices = this@BuildViewModel.isHideAccessibilityServices
            }
            useNodejs = this@BuildViewModel.useNodejs
            SigningConfig(
                keyStore = this@BuildViewModel.keyStore?.path,
                alias = this@BuildViewModel.keyStore?.alias,
                v1Sign = v1Sign,
                v2Sign = v2Sign,
                v3Sign = v3Sign,
                v4Sign = v4Sign,
            ).let {
                if (it != signingConfig) signingConfig = it
            }
        }
    }

    private fun syncViewModelByConfig(config: ProjectConfig) {
        config.sourcePath?.takeIf { it.isNotBlank() }?.let { sourcePath = it }
        config.outputPath?.takeIf { it.isNotBlank() }?.let { outputPath = it }
        config.name?.takeIf { it.isNotBlank() }?.let { appName = it }
        config.packageName?.takeIf { it.isNotBlank() }?.let { packageName = it }
        versionName = config.versionName
        versionCode = config.versionCode.toString()
        icon = config.icon?.let { getUri(it) }
        isEncrypt = config.isEncrypt
        mainScriptFile = config.mainScript ?: getMainScriptName()
        isStableMode = config.launchConfig.isStableMode
        displaySplash = config.launchConfig.displaySplash
        isHideLauncher = config.launchConfig.isHideLauncher
        isHideAccessibilityServices = config.launchConfig.isHideAccessibilityServices
        isHideLogs = config.launchConfig.isHideLogs
        isVolumeUpControl = config.launchConfig.isVolumeUpControl
        splashText = config.launchConfig.splashText
        serviceDesc = config.launchConfig.serviceDesc
        splashIcon = config.launchConfig.splashIcon?.let { getUri(it) }
        useNodejs = config.useNodejs

        val signConfig = config.signingConfig
        v1Sign = signConfig.v1Sign
        v2Sign = signConfig.v2Sign
        v3Sign = signConfig.v3Sign
        v4Sign = signConfig.v4Sign
        signConfig.keyStore?.takeIf { it.isNotEmpty() }?.let {
            keyStore = apkSignUtil.queryPath(it)
        }
        setPermissions(config)
        setAssetsAndLibs(config)
        setAbis(config)
    }

    private fun Uri.toRelativePathOrString(): String {
        val uriString = toString()
        if (uriString.startsWith("file://")) {
            val path = URLDecoder.decode(uriString.replace("file://", ""), Charsets.UTF_8.name())
            val dir = directory
            if (dir != null && path.startsWith(dir)) {
                return path.replace(Regex("^${Regex.escape(dir)}/"), "")
            }
        }
        return uriString
    }

    private fun updateAssets(oldAsset: List<Asset>): List<Asset> {
        val assetsList = oldAsset.toMutableList()
        if (isRequiredDefaultOcrModelData) {
            assetsList.addIfNotExist(
                Asset(
                    form = Constant.Protocol.ASSETS + Constant.Assets.PADDLE_OCR,
                    to = Constant.Assets.PADDLE_OCR
                )
            )
        }
        if (isRequiredMlKitOCR) {
            assetsList.addIfNotExist(
                Asset(
                    form = Constant.Protocol.ASSETS + Constant.Assets.GOOGLE_ML_KIT_OCR,
                    to = Constant.Assets.GOOGLE_ML_KIT_OCR
                )
            )
        }
        val dir = directory
        if (!isSingleFile && dir != null) {
            assetsList.addIfNotExist(
                Asset(
                    form = dir,
                    to = Constant.Assets.PROJECT
                )
            )
        }
        return assetsList.distinct()
    }

    private fun updateAbiList(aLibs: MutableList<String>) {
        aLibs.clear()
        abiList.split(",").forEach {
            val trimmed = it.trim()
            if (trimmed.isNotEmpty()) aLibs.add(trimmed)
        }
    }

    private fun updateLibs(): MutableList<String> {
        val libs = mutableListOf<String>()
        libs.addAll(Constant.Libraries.BASE)
        if (isRequiredOpenCv) libs.addAll(Constant.Libraries.OPEN_CV)
        if (isRequiredPaddleOCR) libs.addAll(Constant.Libraries.PADDLE_OCR)
        if (isRequiredMlKitOCR) libs.addAll(Constant.Libraries.GOOGLE_ML_KIT_OCR)
        if (isRequiredTesseractOCR) libs.addAll(Constant.Libraries.TESSERACT_OCR)
        if (isRequired7Zip) libs.addAll(Constant.Libraries.P7ZIP)
        if (isRequiredTerminalEmulator) libs.addAll(Constant.Libraries.TERMINAL_EMULATOR)
        return libs
    }

    private fun updatePermissions(): List<String> {
        val permissionList = ArrayList<String>()
        if (isRequiredAccessibilityServices) permissionList.add(Constant.Permissions.ACCESSIBILITY_SERVICES)
        if (isRequiredBackgroundStart) permissionList.add(Constant.Permissions.BACKGROUND_START)
        if (isRequiredDrawOverlay) permissionList.add(Constant.Permissions.DRAW_OVERLAY)
        if (isRequiredFileManagerPermission) permissionList.add(Constant.Permissions.EXTERNAL_STORAGE)
        if (isRequiredPublishNotificationPermission) permissionList.add(Constant.Permissions.PUBLISH_NOTIFICATION)
        return permissionList
    }

    private fun getMainScriptName(): String {
        return if (source.endsWith(".js")) {
            PFiles.getName(source)
        } else "main.js"
    }

    private fun getUri(uriString: String): Uri {
        return parseUriOrNull(uriString) ?: File(directory, uriString).toUri()
    }

    private fun setAbis(config: ProjectConfig) {
        abiList = if (Constant.Abi.abis.any { config.abis.contains(it) }) {
            config.abis.joinToString(", ")
        } else {
            Constant.Abi.abis.joinToString(", ")
        }
    }

    private fun setAssetsAndLibs(config: ProjectConfig) {
        var isRequiredMlKitOCRLibs = false
        var isRequiredMlKitOCRModels = false
        config.libs.let {
            isRequiredMlKitOCRLibs = it.containsAll(Constant.Libraries.GOOGLE_ML_KIT_OCR)
            isRequiredPaddleOCR = it.containsAll(Constant.Libraries.PADDLE_OCR)
            isRequiredTesseractOCR = it.containsAll(Constant.Libraries.TESSERACT_OCR)
            isRequired7Zip = it.containsAll(Constant.Libraries.P7ZIP)
            isRequiredOpenCv = it.containsAll(Constant.Libraries.OPEN_CV)
        }
        config.assets.forEach {
            if (it.form == "${Constant.Protocol.ASSETS}${Constant.Assets.GOOGLE_ML_KIT_OCR}") {
                isRequiredMlKitOCRModels = true
            }
            if (it.form == "${Constant.Protocol.ASSETS}${Constant.Assets.PADDLE_OCR}") {
                isRequiredDefaultOcrModelData = true
            }
        }
        isRequiredMlKitOCR = isRequiredMlKitOCRLibs && isRequiredMlKitOCRModels
    }

    private fun setPermissions(config: ProjectConfig) {
        config.launchConfig.permissions.forEach { permission ->
            when (permission) {
                Constant.Permissions.ACCESSIBILITY_SERVICES -> isRequiredAccessibilityServices = true
                Constant.Permissions.BACKGROUND_START -> isRequiredBackgroundStart = true
                Constant.Permissions.DRAW_OVERLAY -> isRequiredDrawOverlay = true
                Constant.Permissions.EXTERNAL_STORAGE -> isRequiredFileManagerPermission = true
                Constant.Permissions.PUBLISH_NOTIFICATION -> isRequiredPublishNotificationPermission = true
            }
        }
    }

    /**
     * 选择图标后立即复制到缓存目录，避免高版本安卓的临时 content:// 地址在打包时失效
     */
    fun selectIcon(uri: Uri?) {
        icon = copyToCache(uri, "logo")
    }

    /**
     * 选择启动图标后立即复制到缓存目录
     */
    fun selectSplashIcon(uri: Uri?) {
        splashIcon = copyToCache(uri, "splashIcon")
    }

    private fun copyToCache(uri: Uri?, name: String): Uri? {
        if (uri == null) return null
        if (uri.scheme == "file") return uri
        return try {
            val iconDir = File(app.cacheDir, "icons").apply { if (!exists()) mkdirs() }
            val ext = app.contentResolver.getType(uri)?.let {
                MimeTypeMap.getSingleton().getExtensionFromMimeType(it)
            } ?: "png"
            val file = File(iconDir, "$name-${System.currentTimeMillis()}.$ext")
            app.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            file.toUri()
        } catch (e: Exception) {
            Log.e(TAG, "copy icon to cache failed", e)
            uri
        }
    }

    private suspend fun saveLogo() {
        val uri = icon?.let { saveIcon(it, "logo")?.toUri() }
        icon = uri
        projectConfig.icon = uri?.toRelativePathOrString()
    }

    private suspend fun saveSplashIcon() {
        val uri = splashIcon?.let {
            saveIcon(it, "splashIcon")?.toUri()
        }
        splashIcon = uri
        projectConfig.launchConfig.splashIcon = uri?.toRelativePathOrString()
    }

    private suspend fun saveIcon(uri: Uri, iconName: String): File? {
        val dir = directory ?: return null
        val path = getIconPath(iconName)
        val file = File(dir, path)
        if (file.toUri().toString() != uri.toString()) {
            return saveIcon(app, uri, file)
        }
        return file
    }

    private fun getIconPath(iconName: String): String {
        var formattedName = iconName
        if (!formattedName.endsWith(".png")) formattedName += ".png"
        return "${getResourcePath()}/$formattedName"
    }

    private fun getResourcePath(isSingleFile: Boolean = this.isSingleFile): String {
        return if (isSingleFile) {
            "res_${PFiles.getNameWithoutExtension(source)}"
        } else "res"
    }

    private fun setupWithSourceFile(file: ScriptFile) {
        appName = file.simplifiedName
        packageName = app.getString(
            R.string.format_default_package_name,
            file.simplifiedName
        )
        if (!checkPackageNameValid(packageName)) {
            packageName = app.getString(
                R.string.format_default_package_name,
                getRandomString(6)
            )
        }
        viewModelScope.launch {
            setSource(file)
        }
    }

    private fun setSource(file: File) {
        if (file.isFile) {
            directory = file.parent
            sourcePath = file.path
            val lastSavedConfigFile = File(directory, getConfigName(true))
            val configFile = if (lastSavedConfigFile.isFile) lastSavedConfigFile
            else File(file.parentFile, ProjectConfig.CONFIG_FILE_NAME)
            ProjectConfig.fromProjectLoose(configFile)?.let {
                oldProjectConfig = it
                isOldProjectConfigExist = true
                projectConfig = it.copy()
                syncViewModelByConfig(projectConfig)
            }
        } else {
            directory = file.path
            oldProjectConfig = ProjectConfig.fromProject(file)
            oldProjectConfig?.let {
                it.sourcePath = file.path
                isOldProjectConfigExist = true
                projectConfig = it.copy()
                syncViewModelByConfig(projectConfig)
            }
        }

        setOutputPath()
    }

    private fun setOutputPath() {
        oldProjectConfig?.outputPath?.let {
            outputPath = it
        } ?: kotlin.run {
            var dir: String = if (isSingleFile) directory ?: ""
            else File(source, projectConfig.buildDir).path
            if (dir.startsWith(app.filesDir.path)) {
                dir = PFiles.join(Pref.getScriptDirPath(), "build")
            }
            outputPath = dir
        }
    }

    private fun checkPackageNameValid(text: String): Boolean =
        REGEX_PACKAGE_NAME.matches(text)

    private suspend fun doBuildingApk() {
        val tmpDir = File(app.cacheDir, "build/")
        val outApk = File(
            outputPath,
            String.format("%s_v%s.apk", projectConfig.name, projectConfig.versionName)
        )
        callApkBuilder(tmpDir, outApk, projectConfig.copy())
    }

    private suspend fun onBuildFailed(error: Exception) {
        Log.e(BuildActivity.TAG, "Build failed", error)
        withContext(Dispatchers.Main) {
            buildDialogError = error
        }
    }

    private suspend fun onBuildSuccessful(outApk: File) {
        withContext(Dispatchers.Main) {
            this@BuildViewModel.outApk = outApk
            isShowBuildSuccessfullyDialog = true
        }
    }

    fun buildApk() = viewModelScope.launch {
        syncToProjectConfig()
        saveConfig(showToast = false)
        doBuildingApk()
    }

    fun checkInputs(): Boolean {
        return checkPackageNameValid(packageName) &&
                sourcePath.isNotEmpty() &&
                outputPath.isNotEmpty() &&
                appName.isNotEmpty() &&
                versionCode.isNotEmpty() &&
                versionName.isNotEmpty() &&
                packageName.isNotEmpty()
    }

    private suspend fun callApkBuilder(
        tmpDir: File,
        outApk: File,
        config: ProjectConfig,
    ) = coroutineScope {
        val templateApk = ApkBuilderPluginHelper.openTemplateApk(app) ?: kotlin.run {
            GlobalAppContext.toast(R.string.text_template_apk_not_found)
            return@coroutineScope null
        }
        val apkBuilder = ApkBuilder(templateApk, outApk, tmpDir.path)

        val j = launch {
            apkBuilder.progressState.onEach { state ->
                onBuildState(state)
            }.launchIn(this)
        }
        launch(Dispatchers.IO) {
            try {
                withContext(Dispatchers.Main) { isShowBuildDialog = true }
                val apkKeyStore = keyStore ?: apkSignUtil.getDefaultKeyStore()
                apkBuilder
                    .prepare()
                    .withConfig(config)
                    .build()
                    .sign(apkKeyStore, v1Sign, v2Sign, v3Sign, v4Sign)
                    .cleanWorkspace()
                onBuildSuccessful(outApk)
            } catch (e: Exception) {
                onBuildFailed(e)
            } finally {
                apkBuilder.finish()
                j.cancel()
            }
        }
    }

    private fun onBuildState(state: Int) {
        when (state) {
            ApkBuilder.BuildState.PREPARE -> {
                buildDialogText = app.getString(R.string.apk_builder_prepare)
            }

            ApkBuilder.BuildState.BUILD -> {
                buildDialogText = app.getString(R.string.apk_builder_build)
            }

            ApkBuilder.BuildState.SIGN -> {
                buildDialogText = app.getString(R.string.apk_builder_sign)
            }

            ApkBuilder.BuildState.CLEAN -> {
                buildDialogText = app.getString(R.string.apk_builder_clean)
            }

            ApkBuilder.BuildState.FINISH -> {
                isShowBuildDialog = false
            }
        }
    }
}
