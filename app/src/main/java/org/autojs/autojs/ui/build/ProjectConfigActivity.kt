package org.autojs.autojs.ui.build

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.aiselp.autox.ui.material3.theme.AppTheme
import com.stardust.autojs.project.ProjectConfig
import com.stardust.autojs.project.ProjectConfig.Companion.configFileOfDir
import com.stardust.pio.PFiles.ensureDir
import com.stardust.pio.PFiles.write
import com.stardust.toast
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.autojs.autojs.model.explorer.ExplorerDirPage
import org.autojs.autojs.model.explorer.ExplorerFileItem
import org.autojs.autojs.model.explorer.Explorers
import org.autojs.autojs.model.project.ProjectTemplate
import org.autojs.autojs.tool.getRandomString
import org.autojs.autojs.ui.shortcut.ShortcutIconSelectActivity
import org.autojs.autoxjs.R
import java.io.File
import java.io.FileOutputStream

open class ProjectConfigActivity : AppCompatActivity() {

    private var mDirectory: File? = null
    private var mParentDirectory: File? = null
    private var mProjectConfig: ProjectConfig? = null
    private var mNewProject = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                ProjectConfigContainer()
            }
        }
    }

    @SuppressLint("CheckResult")
    @Composable
    private fun ProjectConfigContainer() {
        var appName by remember { mutableStateOf("") }
        var packageName by remember { mutableStateOf("") }
        var versionName by remember { mutableStateOf("1.0.0") }
        var versionCode by remember { mutableStateOf("1") }
        var mainScript by remember { mutableStateOf("main.js") }
        var projectLocation by remember { mutableStateOf("") }
        var iconBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var existingIconFile by remember { mutableStateOf<File?>(null) }
        var isInitialized by remember { mutableStateOf(false) }

        var appNameError by remember { mutableStateOf<String?>(null) }
        var packageNameError by remember { mutableStateOf<String?>(null) }
        var versionNameError by remember { mutableStateOf<String?>(null) }
        var versionCodeError by remember { mutableStateOf<String?>(null) }

        val scope = rememberCoroutineScope()

        val launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                ShortcutIconSelectActivity.getBitmapFromIntent(applicationContext, result.data!!)
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe({ bitmap: Bitmap? ->
                        iconBitmap = bitmap
                    }) { obj: Throwable -> obj.printStackTrace() }
            }
        }

        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                mNewProject = intent.getBooleanExtra(EXTRA_NEW_PROJECT, false)
                val parentDir = intent.getStringExtra(EXTRA_PARENT_DIRECTORY)
                if (mNewProject) {
                    if (parentDir == null) {
                        withContext(Dispatchers.Main) { finish() }
                        return@withContext
                    }
                    mParentDirectory = File(parentDir)
                    mProjectConfig = ProjectConfig()
                    val initialPackage = getString(R.string.format_default_package_name, getRandomString(6))
                    val defaultMain = getString(R.string.default_main_file_name)
                    withContext(Dispatchers.Main) {
                        packageName = initialPackage
                        mainScript = mProjectConfig?.mainScript ?: defaultMain
                        versionName = mProjectConfig?.versionName ?: "1.0.0"
                        versionCode = mProjectConfig?.versionCode?.toString() ?: "1"
                        projectLocation = mParentDirectory?.path ?: ""
                        isInitialized = true
                    }
                } else {
                    val dir = intent.getStringExtra(EXTRA_DIRECTORY)
                    if (dir == null) {
                        withContext(Dispatchers.Main) { finish() }
                        return@withContext
                    }
                    mDirectory = File(dir)
                    val config = ProjectConfig.fromProject(mDirectory!!)
                    if (config == null) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@ProjectConfigActivity,
                                R.string.text_invalid_project,
                                Toast.LENGTH_SHORT
                            ).show()
                            finish()
                        }
                        return@withContext
                    }
                    mProjectConfig = config
                    val initialAppName = config.name ?: ""
                    val initialVersionCode = config.versionCode.toString()
                    val initialVersionName = config.versionName.ifEmpty { "1.0.0" }
                    val initialMain = config.mainScript ?: "main.js"
                    val initialPkg = config.packageName.takeIf { !it.isNullOrBlank() && REGEX_PACKAGE_NAME.matches(it) }
                        ?: getString(R.string.format_default_package_name, getRandomString(6))
                    val iconName = config.icon
                    val iconFile = iconName?.let { File(mDirectory, it) }

                    withContext(Dispatchers.Main) {
                        appName = initialAppName
                        versionCode = initialVersionCode
                        versionName = initialVersionName
                        mainScript = initialMain
                        packageName = initialPkg
                        if (iconFile != null && iconFile.exists()) {
                            existingIconFile = iconFile
                        }
                        isInitialized = true
                    }
                }
                Log.i(TAG, "project config: $mProjectConfig")
            }
        }

        fun commit() {
            var valid = true
            val currentAppName = appName
            val currentPackageName = packageName
            val currentVersionName = versionName
            val currentVersionCode = versionCode
            val currentMainScript = mainScript

            val appNameErr = if (currentAppName.isEmpty()) {
                valid = false
                getString(R.string.text_app_name) + getString(R.string.text_should_not_be_empty)
            } else null

            val packageNameErr = if (currentPackageName.isEmpty()) {
                valid = false
                getString(R.string.text_package_name) + getString(R.string.text_should_not_be_empty)
            } else if (!REGEX_PACKAGE_NAME.matches(currentPackageName)) {
                valid = false
                getString(R.string.text_invalid_package_name)
            } else null

            val versionNameErr = if (currentVersionName.isEmpty()) {
                valid = false
                getString(R.string.text_version_name) + getString(R.string.text_should_not_be_empty)
            } else null

            val versionCodeErr = if (currentVersionCode.isEmpty()) {
                valid = false
                getString(R.string.text_version_code) + getString(R.string.text_should_not_be_empty)
            } else null

            appNameError = appNameErr
            packageNameError = packageNameErr
            versionNameError = versionNameErr
            versionCodeError = versionCodeErr

            if (!valid) return

            scope.launch(Dispatchers.IO) {
                try {
                    val config = mProjectConfig ?: return@launch
                    config.name = currentAppName
                    config.versionCode = currentVersionCode.toIntOrNull() ?: 1
                    config.versionName = currentVersionName
                    config.mainScript = currentMainScript
                    config.packageName = currentPackageName

                    if (mNewProject) {
                        mDirectory = File(projectLocation)
                    }

                    iconBitmap?.let { saveIcon(it) }

                    saveProjectConfig()

                    withContext(Dispatchers.Main) {
                        finish()
                    }
                } catch (e: Throwable) {
                    Log.e(TAG,e.stackTraceToString())
                    withContext(Dispatchers.Main) {
                        toast(this@ProjectConfigActivity,e.message)
                    }
                }
            }
        }

        val uiState = ProjectConfigUiState(
            isInitialized = isInitialized,
            isNewProject = mNewProject,
            appName = appName,
            packageName = packageName,
            versionName = versionName,
            versionCode = versionCode,
            mainScript = mainScript,
            projectLocation = projectLocation,
            iconBitmap = iconBitmap,
            existingIconFile = existingIconFile,
            appNameError = appNameError,
            packageNameError = packageNameError,
            versionNameError = versionNameError,
            versionCodeError = versionCodeError
        )

        ProjectConfigScreen(
            uiState = uiState,
            onAppNameChange = { newName ->
                appName = newName
                appNameError = null
                if (mNewProject) {
                    projectLocation = File(mParentDirectory, newName).path
                    packageName = packageName.replacePackageName(newName)
                }
            },
            onPackageNameChange = {
                packageName = it
                packageNameError = null
            },
            onVersionNameChange = {
                versionName = it
                versionNameError = null
            },
            onVersionCodeChange = {
                versionCode = it
                versionCodeError = null
            },
            onMainScriptChange = { mainScript = it },
            onProjectLocationChange = { projectLocation = it },
            onSelectIcon = {
                launcher.launch(
                    Intent(this@ProjectConfigActivity, ShortcutIconSelectActivity::class.java)
                )
            },
            onCommit = { commit() },
            onBack = { finish() }
        )
    }

    private fun String.replacePackageName(newValue: String): String {
        val split = this.split(".").toMutableList()
        split.lastIndex.takeIf { it >= 0 }?.let { split[it] = newValue }
        val newPackage = split.joinToString(".")
        return if (REGEX_PACKAGE_NAME.matches(newPackage)) newPackage
        else this
    }

    private fun saveIcon(bitmap: Bitmap) {
        val projectConfig = mProjectConfig ?: return
        var iconPath = projectConfig.icon
        if (iconPath == null) {
            iconPath = "res/logo.png"
        }
        val iconFile = File(mDirectory, iconPath)
        ensureDir(iconFile.path)
        FileOutputStream(iconFile).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        projectConfig.icon = iconPath
    }

    private suspend fun saveProjectConfig() {
        val config = mProjectConfig ?: return
        val dir = mDirectory ?: return
        if (mNewProject) {
            ProjectTemplate(config, dir).newProject()
            Explorers.workspace()
                .notifyChildrenChanged(ExplorerDirPage(mParentDirectory, null))
        } else {
            asyncWriteProjectConfig()
            val item = ExplorerFileItem(dir, null)
            Explorers.workspace().notifyItemChanged(item, item)
        }
    }

    private suspend fun asyncWriteProjectConfig() = withContext(Dispatchers.IO) {
        val config = mProjectConfig ?: return@withContext
        val dir = mDirectory ?: return@withContext
        write(
            configFileOfDir(dir.path),
            config.toJson()
        )
    }

    companion object {
        fun editProjectConfig(context: Context, directory: File) {
            context.startActivity(
                Intent(context, ProjectConfigActivity::class.java).putExtra(
                    EXTRA_DIRECTORY, directory.path
                )
            )
        }

        fun newProject(context: Context, parentDirectory: File) {
            context.startActivity(Intent(context, ProjectConfigActivity::class.java).apply {
                putExtra(
                    EXTRA_PARENT_DIRECTORY, parentDirectory.path
                )
                putExtra(EXTRA_NEW_PROJECT, true)
            })
        }

        private const val TAG = "ProjectConfigActivity"
        const val EXTRA_PARENT_DIRECTORY = "parent_directory"
        const val EXTRA_NEW_PROJECT = "new_project"
        const val EXTRA_DIRECTORY = "directory"
        private val REGEX_PACKAGE_NAME =
            Regex("^([A-Za-z][A-Za-z\\d_]*\\.)+([A-Za-z][A-Za-z\\d_]*)$")
    }
}
