package com.aiselp.autojs.codeeditor.web

import android.content.Context
import android.util.Log
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WebUtils {
    private const val TAG = "WebUtils"
    private val typeFilesCache = ConcurrentHashMap<String, Map<String, String>>()

    fun registerTypeHandlers(
        jsBridge: JsBridge,
        context: Context,
        coroutineScope: CoroutineScope
    ) {
        listOf("v6", "v7").forEach { version ->
            jsBridge.registerHandler("types.$version", JsBridge.Handle { _, callback ->
                coroutineScope.launch(Dispatchers.IO) {
                    val response = try {
                        mapOf("files" to readTypeFiles(context, version))
                    } catch (error: IOException) {
                        mapOf("error" to (error.message ?: "Unable to load $version types"))
                    } catch (error: SecurityException) {
                        mapOf("error" to (error.message ?: "Unable to load $version types"))
                    }
                    respond(callback, response)
                }
            })
        }
    }

    fun readTypeFiles(context: Context, version: String): Map<String, String> {
        return typeFilesCache.getOrPut(version) {
            val root = "types/$version"
            val files = linkedMapOf<String, String>()

            fun collect(path: String) {
                val entries = context.assets.list(path)
                    ?: throw IOException("Unable to list type assets at $path")
                for (entry in entries) {
                    val assetPath = "$path/$entry"
                    val children = context.assets.list(assetPath)
                    if (!children.isNullOrEmpty()) {
                        collect(assetPath)
                    } else if (entry.endsWith(".ts")) {
                        val relativePath = assetPath.removePrefix("$root/")
                        files["/$root/$relativePath"] = context.assets.open(assetPath)
                            .bufferedReader(Charsets.UTF_8)
                            .use { it.readText() }
                    }
                }
            }

            collect(root)
            if (files.isEmpty()) {
                throw IOException("No TypeScript declarations found at $root")
            }
            Log.d(TAG, "types: ${files.keys}")
            files
        }
    }

    private fun respond(callback: JsBridge.Handle?, response: Map<String, Any>) {
        callback?.invokeToMainThread(JsBridge.gson.toJson(response), null)
    }

    fun clearTypeFilesCache() {
        typeFilesCache.clear()
    }
}
