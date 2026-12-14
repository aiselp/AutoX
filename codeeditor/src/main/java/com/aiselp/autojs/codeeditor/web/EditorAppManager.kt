package com.aiselp.autojs.codeeditor.web

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import android.webkit.WebView
import androidx.webkit.WebViewAssetLoader
import com.aiselp.autojs.codeeditor.EditActivity
import com.aiselp.autojs.codeeditor.dialogs.AssetDownloadDialog
import com.aiselp.autojs.codeeditor.dialogs.LoadDialog
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class EditorAppManager(val context: Activity, val editorModel: EditActivity.EditorModel) {
    companion object {
        const val TAG = "EditorAppManager"
    }

    private val coroutineScope = CoroutineScope(Dispatchers.Default)
    val webView = createWebView(context)
    private val jsBridge = JsBridge(webView)
    var openedFile: String? = null
    var targetUri: android.net.Uri? = null
    var hasUnsavedChanges: Boolean = false
        private set
    private var keyboardVisible = false

    val loadDialog = LoadDialog()
    val assetDownloadDialog = object : AssetDownloadDialog() {
        override fun onNeutralClick() {
        }
    }

    init {
        webView.webViewClient = JsBridge.SuperWebViewClient(context.assets, "codeeditor")
    }

    suspend fun init() {
        registerFileHandlers()
        WebUtils.registerTypeHandlers(jsBridge, context, coroutineScope)
        launchPage()
    }

    private fun registerFileHandlers() {
        jsBridge.registerHandler("editor.dirtyChanged", JsBridge.Handle { data, _ ->
            when (data) {
                "true" -> hasUnsavedChanges = true
                "false" -> hasUnsavedChanges = false
                else -> Log.w(TAG, "Ignoring invalid editor dirty state: $data")
            }
        })
        jsBridge.registerHandler("file.getCurrent", JsBridge.Handle { _, callback ->
            val path = openedFile
            if (path == null) {
                respond(callback, mapOf("available" to false))
            } else {
                coroutineScope.launch(Dispatchers.IO) {
                    val response = try {
                        val file = File(path)
                        mapOf("file" to getFileInfo(file, file.readText()))
                    } catch (error: IOException) {
                        mapOf("error" to (error.message ?: "Unable to read the current file"))
                    } catch (error: SecurityException) {
                        mapOf("error" to (error.message ?: "Unable to read the current file"))
                    }
                    respond(callback, response)
                }
            }
        })
        jsBridge.registerHandler("file.save", JsBridge.Handle { content, callback ->
            val path = openedFile
            if (path == null) {
                respond(callback, mapOf("error" to "No file is open"))
            } else if (content == null) {
                respond(callback, mapOf("error" to "File content is missing"))
            } else {
                coroutineScope.launch(Dispatchers.IO) {
                    val response = try {
                        val file = File(path)
                        file.writeText(content)
                        targetUri?.let { uri ->
                            context.contentResolver.openOutputStream(uri)?.use { output ->
                                output.write(content.toByteArray())
                            }
                        }
                        mapOf("file" to getFileInfo(file, content))
                    } catch (error: IOException) {
                        mapOf("error" to (error.message ?: "Unable to save the current file"))
                    } catch (error: SecurityException) {
                        mapOf("error" to (error.message ?: "Unable to save the current file"))
                    }
                    respond(callback, response)
                }
            }
        })
        jsBridge.registerHandler("script.run", JsBridge.Handle { _, callback ->
            val path = openedFile
            if (path == null) {
                respond(callback, mapOf("error" to "No file is open"))
            } else {
                val file = File(path)
                if (!file.isFile) {
                    respond(callback, mapOf("error" to "The current file does not exist"))
                } else {
                    editorModel.runScript(file)
                    respond(callback, mapOf("started" to true))
                }
            }
        })
    }

    private fun getFileInfo(file: File, content: String): Map<String, Any> = mapOf(
        "path" to file.absolutePath,
        "name" to file.name,
        "extension" to file.extension,
        "content" to content,
        "length" to content.length,
        "size" to file.length(),
        "lastModified" to file.lastModified()
    )

    private fun respond(callback: JsBridge.Handle?, response: Map<String, Any>) {
        callback?.invokeToMainThread(JsBridge.gson.toJson(response), null)
    }


    private suspend fun launchPage() {
        webView.loadUrl("https://${WebViewAssetLoader.DEFAULT_DOMAIN}")
    }



    fun destroy() {
        webView.destroy()
        coroutineScope.cancel()
    }

    fun openFile(path: String) {
        openedFile = path
//        jsBridge.callHandler("file.open", path, null)
    }


    fun onKeyboardDidShow() {
        if (keyboardVisible) return
        keyboardVisible = true
        Log.d(TAG, "onKeyboardDidShow")
        jsBridge.callHandler("app.onKeyboardDidShow", null, null)
    }

    fun onKeyboardDidHide() {
        if (!keyboardVisible) return
        keyboardVisible = false
        Log.d(TAG, "onKeyboardDidHide")
        jsBridge.callHandler("app.onKeyboardDidHide", null, null)
    }

    fun onBackButton() {
        Log.d(TAG, "onBackButton")
        jsBridge.callHandler("app.onBackButton", null, null)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView(context: Context): WebView {
        return WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
            }
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }
}