package com.stardust.autojs.core.web

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.aiselp.autox.web.FilePathHandler
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.annotations.Expose
import org.mozilla.javascript.BaseFunction
import org.mozilla.javascript.Context
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.Undefined
import java.io.File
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

    fun registerHandler(
        event: String,
        handle: BaseFunction
    ): JsBridge {
        handles[event] = if (handle is Handle) handle else Handle(handle)
        return this
    }

    fun removeHandler(event: String): JsBridge {
        handles.remove(event)
        return this
    }

    fun callHandler(event: String, data: String?, callBack: BaseFunction?) {
        val fn = if (callBack is Handle) callBack else callBack?.let { Handle(it) }
        val id = idGenerator.getAndIncrement()
        val pos = Pos(id, event, data)
        callHandlerData[pos.id] = pos
        fn?.let {
            it.name = "callBack"
            pos.callBackId = pos.id
            pos.callBack = it
        }
        val js = "$WEBOBJECTNAME._onCallHandler(${pos.id})"
        evaluateJavascript(js, this.webView)
    }

    fun callHandler(event: String, data: String?) {
        callHandler(event, data, null)
    }

    fun callHandler(event: String) {
        callHandler(event, null, null)
    }

    class Handle : BaseFunction, (String?, Handle?) -> Unit {
        private var jsFn: BaseFunction? = null
        private var ktFn: ((data: String?, Handle?) -> Unit)? = null
        var name: String = "handle"

        constructor(jsFn: BaseFunction) {
            this.jsFn = jsFn
        }

        constructor(ktFn: (data: String?, Handle?) -> Unit) {
            this.ktFn = ktFn
        }

        override fun invoke(p1: String?, p2: Handle?) {
            ktFn?.invoke(p1, p2)
            jsFn?.let {
                val cx = Context.getCurrentContext()
                try {
                    val context = cx ?: Context.enter()
                    val scope = it.parentScope
                    val args =
                        arrayListOf(p1, p2).map { v -> Context.javaToJS(v, scope) }.toTypedArray()
                    it.call(context, scope, Undefined.SCRIPTABLE_UNDEFINED, args)
                } finally {
                    cx ?: Context.exit()
                }
            }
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

        override fun call(
            cx: Context,
            scope: Scriptable,
            thisObj: Scriptable?,
            args: Array<out Any>?
        ) {
            val arr = args?.toList()
            // Rhino 字符串拼接产生 ConsString(非 java.lang.String),按 CharSequence 取串
            val data: String = (arr?.elementAtOrNull(0) as? CharSequence)?.toString() ?: ""
            val fn = arr?.elementAtOrNull(1) as? BaseFunction
            ktFn?.invoke(data, fn?.let { Handle(fn) })
            jsFn?.call(cx, scope, thisObj, args)
        }

        override fun getFunctionName() = name
        override fun getArity() = 1
        override fun getLength() = 1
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

    open class SuperWebViewClient : WebViewClient() {
        companion object {
            const val SDKPATH = "autox://sdk.v1.js"
        }

        private var assetLoader: WebViewAssetLoader? = null

        override fun shouldInterceptRequest(
            view: WebView,
            request: WebResourceRequest
        ): WebResourceResponse? {
            val url = request.url
            val context = view.context
            if (url.toString() == SDKPATH) {
                return try {
                    val inputStream = context.assets.open(sdkPath)
                    WebResourceResponse("application/javascript", "UTF-8", inputStream)
                } catch (e: Exception) {
                    super.shouldInterceptRequest(view, request)
                }
            }
            return assetLoader?.shouldInterceptRequest(url)
        }

        fun setFileAsset(path: String, file: File) {
            assetLoader = WebViewAssetLoader.Builder()
                .setHttpAllowed(true)
                .addPathHandler(path, FilePathHandler(file))
                .build()
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            view?.let {
                injectionJsBridge(it)
            }
        }
    }
}