package com.fitgoblin

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

private const val APK_TYPE = "application/vnd.android.package-archive"
private const val MAX_APK_BYTES = 128L * 1024 * 1024
private val updateTokenPattern = Regex("github_pat_[A-Za-z0-9_]+")
private const val BUILDS_URL = "https://github.com/RobinV87/fitgoblin/actions/workflows/android.yml"

internal data class BuildIdentity(val packageName: String, val version: Long, val signers: Set<String>)

internal fun updateProblem(installed: BuildIdentity, candidate: BuildIdentity): String? = when {
    candidate.packageName != installed.packageName -> "This APK belongs to a different app."
    candidate.signers.isEmpty() || installed.signers != candidate.signers ->
        "This APK uses a different signing key. Your existing FitGoblin records are still on this device."
    candidate.version <= installed.version -> "Choose a newer FitGoblin build."
    else -> null
}

@Composable
internal fun AppUpdatePanel() {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf<String?>(null) }
    var pending by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val installed = remember(app) { installedPackage(app) }
    val identity = remember(installed) { installed.identity() }
    var token by remember { mutableStateOf("") }
    var available by remember { mutableStateOf<PrivateBuild?>(null) }
    var publicBuild by remember { mutableStateOf<Long?>(null) }

    fun withUpdateWork(failure: String, work: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = null
        scope.launch {
            try {
                work()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (problem: UpdateRejected) {
                status = problem.message
            } catch (problem: PrivateUpdateFailure) {
                status = problem.message
            } catch (_: Exception) {
                status = failure
            } finally {
                busy = false
            }
        }
    }

    fun openInstaller() {
        val file = File(app.cacheDir, "updates/FitGoblin.apk")
        if (!file.isFile) {
            pending = false
            status = "Select the update file again."
            return
        }
        if (!app.packageManager.canRequestPackageInstalls()) {
            status = "Allow installs from FitGoblin in Android Settings. Return here and tap Install update."
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
            runCatching { context.startActivity(settings) }.onFailure {
                status = "Open Android Settings and allow FitGoblin to install unknown apps."
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.updates", file)
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
            status = "Confirm the update in Android’s installer."
        } catch (_: RuntimeException) {
            status = "Couldn’t open Android’s installer."
        }
    }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            withUpdateWork("Couldn’t read this update. Download the FitGoblin APK or build ZIP again.") {
                pending = false
                withContext(Dispatchers.IO) {
                    prepareUpdate(app, identity, open = { app.contentResolver.openInputStream(uri) })
                }
                pending = true
                openInstaller()
            }
        }
    }

    Panel(Modifier.fillMaxWidth()) {
        Heading(Icons.Rounded.SystemUpdate, "App updates")
        Caption("Installed version ${installed.versionName} · build ${identity.version}")
        OutlinedButton(enabled = !busy, onClick = {
            withUpdateWork("Couldn’t check for updates. Check your connection and try again.") {
                publicBuild = null
                val build = withContext(Dispatchers.IO) { findPublicBuild(identity.version) }
                publicBuild = build
                status = if (build == null) "You’re using the latest available public build." else "Build $build is available."
            }
        }) { Text("Check for public updates") }
        publicBuild?.let { version ->
            OutlinedButton(enabled = !busy, onClick = {
                withUpdateWork("Couldn’t download the update. Try again.") {
                    pending = false
                    withContext(Dispatchers.IO) {
                        val apk = File.createTempFile("public-update-", ".apk", app.cacheDir)
                        try {
                            downloadPublicBuild(version, apk)
                            prepareUpdate(app, identity, version) { apk.inputStream() }
                        } finally {
                            apk.delete()
                        }
                    }
                    pending = true
                    openInstaller()
                }
            }) { Text("Download & install public update") }
        }
        Caption("Use a fine-grained GitHub token with Actions read access to FitGoblin. The token stays in memory while this screen is open.")
        OutlinedTextField(
            value = token,
            onValueChange = {
                token = it
                available = null
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            singleLine = true,
            label = { Text("GitHub update token") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
        )
        OutlinedButton(enabled = !busy && updateTokenPattern.matches(token.trim()), onClick = {
            val credential = token.trim()
            withUpdateWork("Couldn’t check for updates. Check your connection and try again.") {
                available = null
                val build = withContext(Dispatchers.IO) { findPrivateBuild(credential, identity.version) }
                available = build
                status = if (build == null) "No newer signed private build is available." else "Build ${build.version} is available."
            }
        }) { Text("Check for updates") }
        available?.let { candidate ->
            OutlinedButton(enabled = !busy, onClick = {
                val credential = token.trim()
                withUpdateWork("Couldn’t download the update. Check your connection and try again.") {
                    pending = false
                    withContext(Dispatchers.IO) {
                        val zip = File.createTempFile("update-", ".zip", app.cacheDir)
                        try {
                            downloadPrivateBuild(credential, candidate, zip)
                            prepareUpdate(app, identity, candidate.version) { zip.inputStream() }
                        } finally {
                            zip.delete()
                        }
                    }
                    pending = true
                    openInstaller()
                }
            }) { Text("Download & install") }
        }
        if (busy) Caption("Working on the update…")
        OutlinedButton(onClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BUILDS_URL))) }
                .onFailure { status = "Couldn’t open the browser." }
        }) { Text("Open private builds") }
        OutlinedButton(enabled = !busy, onClick = { pickFile.launch(arrayOf("*/*")) }) {
            Text(if (busy) "Checking update…" else "Select APK or ZIP")
        }
        if (pending) OutlinedButton(enabled = !busy, onClick = ::openInstaller) { Text("Install update") }
        status?.let { Caption(it) }
    }
}

@Suppress("DEPRECATION")
private fun installedPackage(context: Context): PackageInfo =
    context.packageManager.getPackageInfo(context.packageName, signatureFlags())

@Suppress("DEPRECATION")
private fun signatureFlags(): Int = if (Build.VERSION.SDK_INT >= 28) {
    PackageManager.GET_SIGNING_CERTIFICATES
} else PackageManager.GET_SIGNATURES

@Suppress("DEPRECATION")
private fun PackageInfo.identity(): BuildIdentity {
    val version = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()
    val signatures = if (Build.VERSION.SDK_INT >= 28) signingInfo?.apkContentsSigners else this.signatures
    return BuildIdentity(packageName, version, signatures.orEmpty().map { it.toCharsString() }.toSet())
}

private class UpdateRejected(message: String) : IOException(message)

@Suppress("DEPRECATION")
private fun prepareUpdate(
    context: Context,
    installed: BuildIdentity,
    expectedVersion: Long? = null,
    open: () -> InputStream?,
) {
    val directory = File(context.cacheDir, "updates")
    directory.mkdirs()
    val staged = File(directory, "FitGoblin.apk")
    val temporary = File.createTempFile("incoming-", ".apk", directory)
    try {
        open()?.use { raw ->
            val input = BufferedInputStream(raw)
            input.mark(4)
            val zip = input.read() == 'P'.code && input.read() == 'K'.code
            input.reset()
            if (zip) {
                // APKs are ZIPs too. A GitHub artifact wraps the APK as a top-level entry.
                if (!extractArtifact(input, temporary)) {
                    open()?.use { copyApk(it, temporary) }
                        ?: throw IOException("Missing APK")
                }
            } else {
                throw UpdateRejected("Choose a FitGoblin APK or GitHub build ZIP.")
            }
        } ?: throw IOException("Missing update file")

        val archive = context.packageManager.getPackageArchiveInfo(temporary.path, signatureFlags())
            ?: throw UpdateRejected("This file does not contain a readable Android APK.")
        val candidate = archive.identity()
        updateProblem(installed, candidate)?.let { throw UpdateRejected(it) }
        if (expectedVersion != null && candidate.version != expectedVersion) {
            throw UpdateRejected("The downloaded APK does not match the listed build.")
        }
        if (!temporary.renameTo(staged)) throw IOException("Cannot stage APK")
    } finally {
        temporary.delete()
    }
}

private fun extractArtifact(input: InputStream, target: File): Boolean {
    // Only inspect the first entry. GitHub artifacts contain one APK at the root.
    // Avoid decompressing arbitrary entries just to decide whether the input is an APK.
    ZipInputStream(input).use { zip ->
        val first = zip.nextEntry ?: return false
        if (first.isDirectory || first.name !in setOf("app-debug.apk", "FitGoblin.apk")) return false
        copyApk(zip, target)
        if (zip.nextEntry != null) throw UpdateRejected("Choose a build ZIP containing a single APK.")
        return true
    }
}

private fun copyApk(input: InputStream, target: File) {
    target.outputStream().use { output ->
        val buffer = ByteArray(64 * 1024)
        var size = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            size += count
            if (size > MAX_APK_BYTES) throw UpdateRejected("This update exceeds the supported APK size.")
            output.write(buffer, 0, count)
        }
        if (size == 0L) throw UpdateRejected("This update file is empty.")
    }
}
