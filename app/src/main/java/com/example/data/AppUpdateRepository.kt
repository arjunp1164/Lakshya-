package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(
    val version: String,
    val downloadUrl: String,
    val releaseNotes: String
)

object AppUpdateRepository {
    private const val RELEASES_URL =
        "https://api.github.com/repos/arjunp1164/Lakshya-/releases/latest"

    suspend fun checkForUpdate(): AppUpdate? = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        try {
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                throw IllegalStateException("GitHub update check failed (HTTP $responseCode).")
            }
            val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val version = release.optString("tag_name").removePrefix("v").trim()
            if (version.isBlank() || compareVersions(version, BuildConfig.VERSION_NAME) <= 0) {
                return@withContext null
            }
            val assets = release.optJSONArray("assets")
            val apkUrl = (0 until (assets?.length() ?: 0))
                .mapNotNull { assets?.optJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                ?.optString("browser_download_url")
                ?.takeIf { it.startsWith("https://") }
                ?: throw IllegalStateException("The latest release does not include an APK.")
            AppUpdate(
                version = version,
                downloadUrl = apkUrl,
                releaseNotes = release.optString("body").trim()
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun compareVersions(left: String, right: String): Int {
        val leftParts = left.split('.', '-', '+')
        val rightParts = right.split('.', '-', '+')
        val count = maxOf(leftParts.size, rightParts.size)
        for (index in 0 until count) {
            val l = leftParts.getOrNull(index).orEmpty()
            val r = rightParts.getOrNull(index).orEmpty()
            val comparison = if (l.toLongOrNull() != null && r.toLongOrNull() != null) {
                l.toLong().compareTo(r.toLong())
            } else {
                l.compareTo(r, ignoreCase = true)
            }
            if (comparison != 0) return comparison
        }
        return 0
    }
}
