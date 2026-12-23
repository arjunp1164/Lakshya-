package com.example.ui.components

import android.app.DownloadManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppUpdate
import com.example.data.AppUpdateRepository
import kotlinx.coroutines.launch

@Composable
fun AppUpdateCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var status by remember { mutableStateOf("Check GitHub Releases for the latest Lakshya APK.") }
    var checking by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<AppUpdate?>(null) }

    LaunchedEffect(Unit) {
        checking = true
        try {
            val available = AppUpdateRepository.checkForUpdate()
            update = available
            status = if (available == null) {
                "You already have the latest published version."
            } else {
                "A new version is available. Download only if you approve."
            }
        } catch (_: Exception) {
            status = "Automatic update check could not run right now."
        } finally {
            checking = false
        }
    }

    fun enqueueDownload(appUpdate: AppUpdate) {
        val manager = context.getSystemService(DownloadManager::class.java)
        val request = DownloadManager.Request(Uri.parse(appUpdate.downloadUrl))
            .setTitle("Lakshya update ${appUpdate.version}")
            .setDescription("Downloading the latest Lakshya APK")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                "lakshya-update-${appUpdate.version}.apk"
            )
        val downloadId = manager.enqueue(request)
        if (downloadId < 0L) {
            status = "Android could not start the APK download. Try again."
        } else {
            status = "Downloading version ${appUpdate.version}. Tap its notification when it finishes; Android will ask you to confirm installation."
            update = null
        }
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val waitingUpdate = pendingUpdate
        pendingUpdate = null
        if (waitingUpdate == null) return@rememberLauncherForActivityResult
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
        ) {
            enqueueDownload(waitingUpdate)
        } else {
            status = "Allow Lakshya to install unknown apps in Android Settings, then try Download update again."
            update = waitingUpdate
        }
    }

    fun beginDownload(appUpdate: AppUpdate) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            pendingUpdate = appUpdate
            status = "Android requires permission before installing an APK update."
            installPermissionLauncher.launch(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                )
            )
        } else {
            enqueueDownload(appUpdate)
        }
    }

    LakshyaCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("App updates", style = MaterialTheme.typography.titleMedium)
            Text(
                "Updates download from GitHub and Android asks you to confirm installation. Future releases use one stable signing key; an older APK signed with a different key may need one clean install first.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(status, style = MaterialTheme.typography.bodyMedium)
            update?.let { available ->
                Text("Version ${available.version} is available.", color = MaterialTheme.colorScheme.primary)
                if (available.releaseNotes.isNotBlank()) {
                    Text(
                        available.releaseNotes.take(400),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(
                    onClick = { beginDownload(available) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Download update")
                }
            }
            OutlinedButton(
                onClick = {
                    checking = true
                    status = "Checking for updates…"
                    scope.launch {
                        try {
                            val available = AppUpdateRepository.checkForUpdate()
                            update = available
                            status = if (available == null) {
                                "You already have the latest published version."
                            } else {
                                "A newer version is ready to download."
                            }
                        } catch (error: Exception) {
                            status = error.localizedMessage ?: "Could not check for updates. Try again later."
                        } finally {
                            checking = false
                        }
                    }
                },
                enabled = !checking,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (checking) {
                    CircularProgressIndicator()
                } else {
                    Text("Check for updates")
                }
            }
        }
    }
}
