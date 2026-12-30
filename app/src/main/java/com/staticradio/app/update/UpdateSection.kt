package com.staticradio.app.update

import com.staticradio.app.i18n.tr
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.staticradio.app.BuildConfig
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun UpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(tr("Version %s", BuildConfig.VERSION_NAME)) }
    var release by remember { mutableStateOf<Release?>(null) }
    var apk by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var busy by remember { mutableStateOf(false) }

    fun run(block: suspend () -> Unit) {
        busy = true
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = e.message ?: tr("Update failed")
            } finally {
                busy = false
            }
        }
    }

    fun install(file: File) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            status = tr("Allow installs from RadioNet, then come back and tap Install")
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            )
        } else {
            AppUpdater.install(context, file)
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(status)
        if (busy && release != null) {
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
        OutlinedButton(
            enabled = !busy,
            onClick = {
                val ready = apk
                val found = release
                when {
                    ready != null -> run { install(ready) }
                    found != null -> run {
                        status = tr("Downloading %s…", found.version)
                        val file = AppUpdater.download(context, found) { progress = it }
                        apk = file
                        status = tr("Version %s downloaded", found.version)
                        install(file)
                    }
                    else -> run {
                        status = tr("Checking…")
                        val result = AppUpdater.check()
                        release = result
                        status = if (result == null) tr("You're up to date (%s)", BuildConfig.VERSION_NAME)
                        else tr("Version %s is available", result.version)
                    }
                }
            }
        ) {
            Text(
                when {
                    apk != null -> tr("Install")
                    release != null -> tr("Download and update")
                    else -> tr("Check for updates")
                }
            )
        }
    }
}
