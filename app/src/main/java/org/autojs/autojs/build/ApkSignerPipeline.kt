package org.autojs.autojs.build

import com.aiselp.autox.apkbuilder.AAPT_Util
import com.aiselp.autox.apkbuilder.ApkKeyStore
import com.aiselp.autox.apkbuilder.ApkSignUtil
import java.io.File

/**
 * Handles intermediate APK packing, AAPT2 optimization, and APK signing using ApkSignUtil.
 */
object ApkSignerPipeline {

    fun signApk(
        workspacePath: String,
        waitSignApkFile: File,
        outApkFile: File,
        apkKeyStore: ApkKeyStore,
        v1Sign: Boolean = true,
        v2Sign: Boolean = true,
        v3Sign: Boolean = false,
        v4Sign: Boolean = false
    ) {
        ApkWorkspaceManager.packToZip(File(workspacePath), waitSignApkFile)

        val optimizeFile = File(
            waitSignApkFile.parentFile,
            waitSignApkFile.nameWithoutExtension + "-opt.apk"
        )
        AAPT_Util.aapt2Optimize(waitSignApkFile, optimizeFile)

        val signedSuccessfully = ApkSignUtil.sign(
            optimizeFile,
            outApkFile,
            apkKeyStore,
            v1Sign,
            v2Sign,
            v3Sign,
            v4Sign
        )
        optimizeFile.delete()

        if (!signedSuccessfully) {
            throw IllegalStateException("Failed to sign APK: ${outApkFile.absolutePath}")
        }
    }
}
