package com.stardust.autojs.runtime.api

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Custom in-process broadcast manager to replace the deprecated
 * androidx.localbroadcastmanager.content.LocalBroadcastManager.
 */
class LocalBroadcastManager private constructor(context: Context) {

    private val mContext: Context = context.applicationContext
    private val mMainHandler: Handler = Handler(Looper.getMainLooper())
    private val mReceivers = CopyOnWriteArrayList<ReceiverRecord>()

    private class ReceiverRecord(
        val filter: IntentFilter,
        val receiver: BroadcastReceiver,
    )

    fun registerReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
        synchronized(mReceivers) {
            if (mReceivers.none { (it.receiver == receiver) && (it.filter == filter) }) {
                mReceivers.add(ReceiverRecord(filter, receiver))
            }
        }
    }

    fun unregisterReceiver(receiver: BroadcastReceiver) {
        synchronized(mReceivers) {
            mReceivers.removeAll { it.receiver == receiver }
        }
    }

    fun sendBroadcast(intent: Intent): Boolean {
        mMainHandler.post {
            sendBroadcastSync(intent)
        }
        return true
    }

    fun sendBroadcastSync(intent: Intent): Boolean {
        val action = intent.action ?: return false
        val type = intent.type
        val scheme = intent.scheme
        val data = intent.data
        val categories = intent.categories

        val receiversToNotify = mutableListOf<BroadcastReceiver>()
        synchronized(mReceivers) {
            for (record in mReceivers) {
                val match = record.filter.match(
                    action,
                    type,
                    scheme,
                    data,
                    categories,
                    "LocalBroadcastManager",
                )
                if (match >= 0) {
                    receiversToNotify.add(record.receiver)
                }
            }
        }

        for (receiver in receiversToNotify) {
            try {
                receiver.onReceive(mContext, intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return receiversToNotify.isNotEmpty()
    }

    companion object {
        @SuppressLint("StaticFieldLeak")
        @Volatile
        private var instance: LocalBroadcastManager? = null

        @JvmStatic
        fun getInstance(context: Context): LocalBroadcastManager {
            return instance ?: synchronized(this) {
                instance ?: LocalBroadcastManager(context).also { instance = it }
            }
        }
    }
}
