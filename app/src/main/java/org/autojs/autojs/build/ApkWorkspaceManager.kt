package org.autojs.autojs.build

import com.stardust.app.GlobalAppContext
import com.stardust.io.Zip
import com.stardust.pio.PFiles
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Manages workspace directories, native library extraction, APK packaging, and workspace cleanup.
 */
object ApkWorkspaceManager {

    val nativePath: String
        get() = File(GlobalAppContext.get().cacheDir, "native-lib").path

    fun prepareWorkspace(workspacePath: String, apkInputStream: InputStream) {
        val workspaceDir = File(workspacePath)
        workspaceDir.mkdirs()
        PFiles.deleteFilesOfDir(workspaceDir)
        Zip.unzip(apkInputStream, workspaceDir)
        unzipNativeLibs()
    }

    fun unzipNativeLibs() {
        val context = GlobalAppContext.get()
        val myApkFile = File(context.packageManager.getApplicationInfo(context.packageName, 0).sourceDir)
        Zip.unzip(myApkFile, File(nativePath), "lib/")
    }

    fun packToZip(workspaceDir: File, outputZipFile: File) {
        outputZipFile.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(outputZipFile)).use { zos ->
            inZip(workspaceDir, zos)
        }
    }

    fun cleanWorkspace(workspacePath: String, waitSignApkFile: File) {
        File(workspacePath).deleteRecursively()
        File(nativePath).deleteRecursively()
        if (waitSignApkFile.exists()) {
            waitSignApkFile.delete()
        }
    }

    private fun inZip(dir: File, out: ZipOutputStream) {
        val md = MessageDigest.getInstance("SHA-256")
        val dos = DigestOutputStream(out, md)
        File(dir, "META-INF/MANIFEST.MF").delete()
        File(dir, "META-INF/CERT.RSA").delete()
        File(dir, "META-INF/CERT.SF").delete()

        val files = dir.listFiles() ?: return
        for (file in files) {
            if (file.isFile) {
                doFile(file.name, file, out, dos)
            } else {
                doDir(file.name + "/", file, out, dos)
            }
        }
    }

    private fun doDir(
        prefix: String,
        dir: File,
        zos: ZipOutputStream,
        dos: DigestOutputStream
    ) {
        zos.putNextEntry(ZipEntry(prefix))
        zos.closeEntry()
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isFile) {
                doFile(prefix + f.name, f, zos, dos)
            } else {
                doDir(prefix + f.name + "/", f, zos, dos)
            }
        }
    }

    private fun doFile(name: String, f: File, zos: ZipOutputStream, dos: DigestOutputStream) {
        zos.putNextEntry(ZipEntry(name))
        f.inputStream().use { input ->
            input.copyTo(dos)
        }
        zos.closeEntry()
    }
}
