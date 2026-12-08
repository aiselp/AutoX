package com.aiselp.autox.web

import android.content.Context
import android.content.res.AssetManager
import android.webkit.MimeTypeMap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import java.io.IOException
import java.io.InputStream

/**
 * [WebViewClientCompat] implementation to load static web sites from APK assets.
 *
 * @param assets [AssetManager] instance to open asset files.
 * @param basePath Subfolder path inside APK assets (e.g. "web", "dist", "www", or "" for assets root).
 * @param domain Domain host name for [WebViewAssetLoader] (defaults to [WebViewAssetLoader.DEFAULT_DOMAIN]).
 */
open class ApkAssetWebViewClient @JvmOverloads constructor(
    private val assets: AssetManager,
    private val basePath: String = "",
    private val domain: String = WebViewAssetLoader.DEFAULT_DOMAIN
) : WebViewClientCompat() {

    constructor(
        context: Context,
        basePath: String = "",
        domain: String = WebViewAssetLoader.DEFAULT_DOMAIN
    ) : this(context.assets, basePath, domain)

    private val assetLoader: WebViewAssetLoader =
        WebViewAssetLoader.Builder()
            .setDomain(domain)
            .setHttpAllowed(true)
            .addPathHandler("/", PathHandler(assets, basePath))
            .build()

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest
    ): WebResourceResponse? {
        return assetLoader.shouldInterceptRequest(request.url) ?: super.shouldInterceptRequest(view, request)
    }

    class PathHandler(
        private val assets: AssetManager,
        private val basePath: String
    ) : WebViewAssetLoader.PathHandler {

        override fun handle(path: String): WebResourceResponse? {
            val normalizedPath = sanitizePath(path)
            val assetPath = combinePath(basePath, normalizedPath)

            val openResult = openAssetStream(assetPath) ?: return null
            val (inputStream, resolvedPath) = openResult

            val mimeType = getMimeType(resolvedPath)
            val encoding = getEncoding(mimeType)
            val headers = mapOf("Access-Control-Allow-Origin" to "*")

            return WebResourceResponse(
                mimeType,
                encoding,
                200,
                "OK",
                headers,
                inputStream
            )
        }

        private fun sanitizePath(path: String): String {
            var p = path.replace('\\', '/').trimStart('/')
            while (p.contains("../")) {
                p = p.replace("../", "")
            }
            return p
        }

        private fun combinePath(base: String, path: String): String {
            val cleanBase = base.trim('/')
            return when {
                cleanBase.isEmpty() -> path
                path.isEmpty() -> cleanBase
                else -> "$cleanBase/$path"
            }
        }

        private fun openAssetStream(assetPath: String): Pair<InputStream, String>? {
            val target = assetPath.trimEnd('/')

            // 1. If empty or target path ends with '/' before trim, default to index.html
            if (target.isEmpty() || assetPath.endsWith("/")) {
                val indexPath = if (target.isEmpty()) "index.html" else "$target/index.html"
                tryOpen(indexPath)?.let { return Pair(it, indexPath) }
            } else {
                // 2. Direct attempt for the requested path
                tryOpen(target)?.let { return Pair(it, target) }

                // 3. Attempt appending /index.html if target might be a directory
                val indexPath = "$target/index.html"
                tryOpen(indexPath)?.let { return Pair(it, indexPath) }
            }

            // 4. SPA Fallback: If no file extension exists, attempt loading root index.html
            if (!target.contains(".") && !assetPath.endsWith(".html")) {
                val rootIndexPath = combinePath(basePath, "index.html")
                tryOpen(rootIndexPath)?.let { return Pair(it, rootIndexPath) }
            }

            return null
        }

        private fun tryOpen(path: String): InputStream? {
            return try {
                assets.open(path)
            } catch (_: IOException) {
                null
            }
        }

        private fun getMimeType(filePath: String): String {
            val extension = MimeTypeMap.getFileExtensionFromUrl(filePath).lowercase()
            if (extension.isNotEmpty()) {
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                if (mime != null) return mime
            }
            return when (extension) {
                "js", "mjs" -> "text/javascript"
                "css" -> "text/css"
                "html", "htm" -> "text/html"
                "json" -> "application/json"
                "svg" -> "image/svg+xml"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "ico" -> "image/x-icon"
                "wasm" -> "application/wasm"
                "ttf" -> "font/ttf"
                "woff" -> "font/woff"
                "woff2" -> "font/woff2"
                "xml" -> "text/xml"
                "txt" -> "text/plain"
                else -> "application/octet-stream"
            }
        }

        private fun getEncoding(mimeType: String): String? {
            return if (mimeType.startsWith("text/") ||
                mimeType == "application/json" ||
                mimeType == "image/svg+xml" ||
                mimeType == "application/javascript"
            ) {
                "UTF-8"
            } else {
                null
            }
        }
    }
}
