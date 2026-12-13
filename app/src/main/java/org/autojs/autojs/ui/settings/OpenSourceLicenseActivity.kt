package org.autojs.autojs.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.aiselp.autox.ui.material3.theme.AppTheme
import org.autojs.autojs.tool.IntentTool

class OpenSourceLicenseActivity : AppCompatActivity() {

    private val mLicenses by lazy { getActualLicenses() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                OpenSourceLicenseScreen(
                    licenses = mLicenses,
                    onItemClick = { item ->
                        if (item.url.isNotBlank()) {
                            IntentTool.browse(this, item.url)
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun getActualLicenses(): List<LicenseItem> = listOf(
        LicenseItem(
            name = "Mozilla Rhino",
            url = "https://github.com/mozilla/rhino",
            copyright = "Copyright Mozilla Foundation & Contributors",
            license = "Mozilla Public License 2.0"
        ),
        LicenseItem(
            name = "Javet (V8 & Node.js for Android)",
            url = "https://github.com/caoccao/Javet",
            copyright = "Copyright Caoccao & Contributors",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "OpenCV (Open Source Computer Vision)",
            url = "https://opencv.org/",
            copyright = "Copyright OpenCV Foundation",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Jetpack Compose & Material 3",
            url = "https://developer.android.com/jetpack/compose",
            copyright = "Copyright The Android Open Source Project",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Kotlin Coroutines",
            url = "https://github.com/Kotlin/kotlinx.coroutines",
            copyright = "Copyright JetBrains & Contributors",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Ktor Asynchronous Framework",
            url = "https://github.com/ktorio/ktor",
            copyright = "Copyright JetBrains & Contributors",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "OkHttp & Retrofit",
            url = "https://github.com/square/okhttp",
            copyright = "Copyright Square, Inc.",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "RxJava & RxAndroid",
            url = "https://github.com/ReactiveX/RxJava",
            copyright = "Copyright ReactiveX Contributors",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Coil Image Loading",
            url = "https://github.com/coil-kt/coil",
            copyright = "Copyright Coil Contributors",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Google ML Kit & Text Recognition",
            url = "https://developers.google.com/ml-kit",
            copyright = "Copyright Google LLC",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Tesseract4Android OCR",
            url = "https://github.com/adaptech-cz/Tesseract4Android",
            copyright = "Copyright Adaptech s.r.o. & Contributors",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Rikka Shizuku API",
            url = "https://github.com/RikkaApps/Shizuku",
            copyright = "Copyright RikkaApps",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Termux Terminal View",
            url = "https://github.com/termux/termux-app",
            copyright = "Copyright Termux Open Source Community",
            license = "GNU General Public License 3.0"
        ),
        LicenseItem(
            name = "Google Gson",
            url = "https://github.com/google/gson",
            copyright = "Copyright Google Inc.",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "ZXing Android Embedded",
            url = "https://github.com/journeyapps/zxing-android-embedded",
            copyright = "Copyright JourneyApps",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Markwon & CommonMark",
            url = "https://github.com/noties/Markwon",
            copyright = "Copyright Noties Labs & Atlassian",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "Apache Commons Exec",
            url = "https://commons.apache.org/proper/commons-exec/",
            copyright = "Copyright The Apache Software Foundation",
            license = "Apache Software License 2.0"
        ),
        LicenseItem(
            name = "ApkSigner",
            url = "https://github.com/TimScriptov/apksigner",
            copyright = "Copyright TimScriptov",
            license = "Apache Software License 2.0"
        )
    )

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, OpenSourceLicenseActivity::class.java))
        }
    }
}
