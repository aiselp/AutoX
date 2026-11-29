package com.aiselp.autox.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.MultiProcessDataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.dataStoreFile
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.aiselp.autox.MultiProcessAppConfig
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream


val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
val Context.multiProcessAppConfig: DataStore<MultiProcessAppConfig>
    get() = createMultiProcessAppConfig(this)

private var multiProcessAppConfig: DataStore<MultiProcessAppConfig>? = null

@Synchronized
fun createMultiProcessAppConfig(context: Context): DataStore<MultiProcessAppConfig> {
    if (multiProcessAppConfig == null) {
        multiProcessAppConfig = MultiProcessDataStoreFactory.create(
            serializer = MultiProcessAppConfigSerializer,
            produceFile = { context.dataStoreFile("multiProcessAppConfig.pb") },
            corruptionHandler = null,
        )
        return multiProcessAppConfig!!
    } else return multiProcessAppConfig!!
}


object MultiProcessAppConfigSerializer : Serializer<MultiProcessAppConfig> {
    override val defaultValue = MultiProcessAppConfig.defaultValue

    override suspend fun readFrom(input: InputStream): MultiProcessAppConfig {
        return try {
            Json.decodeFromString(
                MultiProcessAppConfig.serializer(),
                input.readBytes().decodeToString()
            )
        } catch (_: SerializationException) {
            return defaultValue
        }
    }

    override suspend fun writeTo(
        t: MultiProcessAppConfig,
        output: OutputStream
    ) {
        output.write(Json.encodeToString(MultiProcessAppConfig.serializer(), t).encodeToByteArray())
    }

}