package com.stardust.autojs.core.accessibility

import android.accessibilityservice.AccessibilityServiceInfo
import com.aiselp.autox.utils.multiProcessAppConfig
import com.stardust.view.accessibility.AccessibilityService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class AccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        val serviceInfo = serviceInfo
        runBlocking {
            val config = multiProcessAppConfig.data.first()
            if (config.isStableModeEnabled) {
                serviceInfo.flags =
                    serviceInfo.flags and AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS.inv()
            } else {
                serviceInfo.flags =
                    serviceInfo.flags or AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
            }
            if (config.isGestureObservingEnabled) {
                serviceInfo.flags =
                    serviceInfo.flags or AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE
            } else {
                serviceInfo.flags =
                    serviceInfo.flags and AccessibilityServiceInfo.FLAG_REQUEST_TOUCH_EXPLORATION_MODE.inv()
            }
        }

        serviceInfo.flags =
            serviceInfo.flags or AccessibilityServiceInfo.FLAG_REQUEST_ENHANCED_WEB_ACCESSIBILITY
        setServiceInfo(serviceInfo)
        super.onServiceConnected()
    }
}