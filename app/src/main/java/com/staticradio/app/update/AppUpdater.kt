package com.staticradio.app.update

import com.staticradio.app.i18n.tr
import android.content.Context
import android.content.Intent
import com.staticradio.app.BuildConfig
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/** Own subclass so the authority never clashes with a library's FileProvider. */
class UpdateFileProvider : androidx.core.content.FileProvider()

data class Release(val version: String, val apkUrl: String)

/** Checks the repo's latest GitHub Release and installs its APK. */
object AppUpdater {
    private val client = OkHttpClient()

    private fun request(url: String) = Request.Builder()
        .url(url)
        .header("User-Agent", "RadioNet/${BuildConfig.VERSION_NAME}")
        .build()

    /** Returns the newer release, or null when already up to date. */
    suspend fun check(): Release? = withContext(Dispatchers.IO) {
        val repo = BuildConfig.UPDATE_REPO
        if (repo.isBlank()) throw IOException(tr("Update source is not configured in this build"))
        client.newCall(request("https://api.github.com/repos/$repo/releases/latest")).execute().use { response ->
            if (response.code == 404) throw IOException(tr("No published release found"))
            if (!response.isSuccessful) throw IOException("Server error ${response.code}")
            val json = JSONObject(response.body!!.string())
            val version = json.getString("tag_name").removePrefix("v")
            if (!isNewer(version, BuildConfig.VERSION_NAME)) return@use null
            val assets = json.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.getString("name").endsWith(".apk") }
                ?: throw IOException(tr("The new release has no APK"))
            Release(version, apk.getString("browser_download_url"))
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        fun parts(v: String) = v.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val l = parts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val diff = r.getOrElse(i) { 0 }.compareTo(l.getOrElse(i) { 0 })
            if (diff != 0) return diff > 0
        }
        return false
    }

    suspend fun download(context: Context, release: Release, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "RadioNet.apk")
            client.newCall(request(release.apkUrl)).execute().use { response ->
                if (!response.isSuccessful) throw IOException("Download failed ${response.code}")
                val body = response.body!!
                val total = body.contentLength()
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            if (total > 0) onProgress(done.toFloat() / total)
                        }
                    }
                }
            }
            target
        }

    fun install(context: Context, apk: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    }
}
