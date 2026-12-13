package org.autojs.autojs.ui.settings

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.afollestad.materialdialogs.DialogAction
import com.afollestad.materialdialogs.MaterialDialog
import com.aiselp.autox.ui.material3.theme.AppTheme
import com.stardust.util.ClipboardUtil
import com.stardust.util.IntentUtil
import com.stardust.util.IntentUtilKt.launchQQ
import org.autojs.autojs.Pref
import org.autojs.autojs.theme.dialog.ThemeColorMaterialDialogBuilder
import org.autojs.autojs.tool.IntentTool
import org.autojs.autoxjs.R

open class AboutActivity : AppCompatActivity() {

    private var mLolClickCount = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (_: Exception) {
            ""
        }

        setContent {
            AppTheme {
                AboutScreen(
                    versionName = versionName,
                    onLogoClick = { onLogoClick() },
                    onDocsClick = { openDocs() },
                    onGitHubClick = { openGitHub() },
                    onReleasesClick = { openReleases() },
                    onQQClick = { openQQToChatWithMe() },
                    onEmailClick = { openEmailToSendMe() },
                    onDeveloperClick = { onDeveloperClick() },
                    onDeveloperUrlClick = { url -> IntentTool.browse(this, url) },
                    onLicensesClick = { OpenSourceLicenseActivity.start(this) },
                    onShareClick = { onShareClick() },
                    onBack = { finish() },
                )
            }
        }
    }

    private fun onLogoClick() {
        mLolClickCount++
        if (mLolClickCount >= 5) {
            mLolClickCount = 0
            crashTest()
        }
    }

    private fun onDeveloperClick() {
        Toast.makeText(
            this, R.string.text_it_is_the_developer_of_app, Toast.LENGTH_LONG,
        ).show()
    }

    private fun openDocs() {
        IntentTool.browse(this, Pref.getDocumentationUrl())
    }

    private fun openGitHub() {
        IntentTool.browse(this, getString(R.string.my_github))
    }

    private fun openReleases() {
        IntentTool.browse(this, "https://github.com/aiselp/AutoX/releases")
    }

    private fun openQQToChatWithMe() {
        val qq = getString(R.string.qq)
        ClipboardUtil.setClip(this, qq)
        Toast.makeText(this, R.string.text_qq_already_copy_to_clip, Toast.LENGTH_SHORT).show()
        if (!launchQQ(this)) {
            Toast.makeText(this, R.string.text_mobile_qq_not_installed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openEmailToSendMe() {
        val email = getString(R.string.email)
        IntentUtil.sendMailTo(this, email)
    }

    private fun onShareClick() {
        IntentUtil.shareText(this, getString(R.string.share_app))
    }

    private fun crashTest() {
        ThemeColorMaterialDialogBuilder(this).title("Crash Test").positiveText("Crash")
            .onPositive { _: MaterialDialog?, _: DialogAction? ->
                throw RuntimeException("Crash Test")
            }
            .show()
    }
}
