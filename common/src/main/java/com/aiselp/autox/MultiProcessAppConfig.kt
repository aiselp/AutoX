package com.aiselp.autox

import kotlinx.serialization.Serializable

@Serializable
data class MultiProcessAppConfig(
    val isRunningVolumeControlEnabled: Boolean,
    val isStableModeEnabled: Boolean,
    val isGestureObservingEnabled: Boolean,
    val isForegroundServiceEnabled: Boolean
){
    companion object  {
        val defaultValue = MultiProcessAppConfig(
            isRunningVolumeControlEnabled = false,
            isStableModeEnabled = false,
            isGestureObservingEnabled = false,
            isForegroundServiceEnabled = false,
        )
    }
}