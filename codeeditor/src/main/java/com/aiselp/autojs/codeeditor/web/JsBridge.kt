package com.aiselp.autojs.codeeditor.web

import android.content.res.AssetManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.webkit.WebViewAssetLoader
import com.aiselp.autox.web.ApkAssetWebViewClient
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.annotations.Expose
import com.stardust.util.IntentUtil
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class JsBridge(private val webView: WebView) {
    companion object {
        const val WEBOBJECTNAME = "\$autox"
        const val JAVABRIDGE = "AutoxJavaBridge"
        const val sdkPath = "web/autox.sdk.v1.js"
        const val LOG_TAG = "JsBridge"

        @Volatile
        private var cachedSdkJs: String? = null

        fun evaluateJavascript(js: String, webView: WebView) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                webView.evaluateJavascript(js, null)
            } else {
                webView.post {
                    webView.evaluateJavascript(js, null)
                }
            }
        }

        fun injectionJsBridge(webView: WebView) {
            val js: String = cachedSdkJs ?: try {
                webView.context.assets.open(sdkPath).bufferedReader().use {
                    it.readText()
                }.also {
                    cachedSdkJs = it
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed to load SDK JS: ${e.message}", e)
                ""
            }
            if (js.isNotEmpty()) {
                evaluateJavascript(js, webView)
            }
        }

        val gson: Gson = GsonBuilder().excludeFieldsWithoutExposeAnnotation().create()
    }

    private val handles = ConcurrentHashMap<String, Handle>()
    private val callHandlerData = ConcurrentHashMap<Int, Pos>()
    private val idGenerator = AtomicInteger(1)

    init {
        webView.addJavascriptInterface(this.JsObject(), JAVABRIDGE)
    }

    fun registerHandler(event: String, handle: Handle): JsBridge {
        handles[event] = handle
        return this
    }

    fun removeHandler(event: String): JsBridge {
        handles.remove(event)
        return this
    }

    fun callHandler(event: String, data: String?, callBack: Handle?) {
        val id = idGenerator.getAndIncrement()
        val pos = Pos(id, event, data)
        callHandlerData[pos.id] = pos
        callBack?.let {
            it.name = "callBack"
            pos.callBackId = pos.id
            pos.callBack = it
        }
        val js = "$WEBOBJECTNAME._onCallHandler(${pos.id})"
        evaluateJavascript(js, this.webView)
    }

    class Handle(private val ktFn: ((data: String?, Handle?) -> Unit)? = null) : (String?, Handle?) -> Unit {
        var name: String = "handle"

        override fun invoke(p1: String?, p2: Handle?) {
            ktFn?.invoke(p1, p2)
        }

        fun invokeToMainThread(p1: String?, p2: Handle?) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                invoke(p1, p2)
            } else {
                Handler(Looper.getMainLooper()).post {
                    invoke(p1, p2)
                }
            }
        }
    }

    private data class CallbackData(
        @Expose val data: String?,
        @Expose val callBackId: Int?
    )

    inner class JsObject {
        private val callBackData = ConcurrentHashMap<Int, CallbackData>()

        @JavascriptInterface
        // web调用安卓
        fun callHandle(reqData: String) {
            val pos = gson.fromJson(reqData, Pos::class.java) ?: return
            Log.i(LOG_TAG, "onHandle: ${pos.event}")
            val handler = handles[pos.event]
            val callBack: Handle? = if (pos.callBackId != null) {
                Handle { responseData, _ ->
                    pos.callBackId?.let { callbackId ->
                        callBackData[callbackId] = CallbackData(responseData, callbackId)
                        val js = "$WEBOBJECTNAME._onCallBack($callbackId)"
                        evaluateJavascript(js, webView)
                    }
                }
            } else null
            handler?.let { it.name = "callBack" }
            handler?.invokeToMainThread(pos.data, callBack)
        }

        @JavascriptInterface
        fun getCallBackData(id: Int): String {
            val data = callBackData.remove(id)
            return gson.toJson(data)
        }

        @JavascriptInterface
        fun callBack(callBackId: Int, data: String?) {
            val callBack = callHandlerData.remove(callBackId)?.callBack
            callBack?.invokeToMainThread(data, null)
        }

        @JavascriptInterface
        fun getCallHandlerData(id: Int): String {
            val pos = callHandlerData[id]
            if (pos != null && pos.callBack == null) {
                callHandlerData.remove(id)
            }
            return gson.toJson(pos)
        }
    }

    data class Pos(@Expose val id: Int, @Expose val event: String, @Expose var data: String?) {
        @Expose
        var callBackId: Int? = null

        @Expose(serialize = false, deserialize = false)
        var callBack: Handle? = null
    }

    open class SuperWebViewClient(
        private val assets: AssetManager,
        basePath: String = "",
        domain: String = WebViewAssetLoader.DEFAULT_DOMAIN
    ) : ApkAssetWebViewClient(assets, basePath, domain) {
        companion object {
            const val SDKPATH = "autox://sdk.v1.js"
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest
        ): WebResourceResponse? {
            val url = request.url
            if (url.toString() == SDKPATH) {
                return try {
                    val inputStream = assets.open(sdkPath)
                    WebResourceResponse("application/javascript", "UTF-8", inputStream)
                } catch (_: Exception) {
                    super.shouldInterceptRequest(view, request)
                }
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            view?.let {
                injectionJsBridge(it)
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            IntentUtil.browse(view.context, request.url.toString())
            return true
        }
    }
}