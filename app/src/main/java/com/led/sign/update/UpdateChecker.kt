package com.led.sign.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.led.sign.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val downloadUrl: String,
    val body: String
)

object UpdateChecker {

    private const val REPO_OWNER = "Tosencen"
    private const val REPO_NAME = "XMLED"

    /** 语义化版本比较，避免 "1.0.10" < "1.0.2" 的字符串比较错误 */
    private fun isNewer(remote: String, current: String): Boolean {
        fun parse(v: String) = v.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
        val a = parse(remote)
        val b = parse(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun checkUpdate(): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest")
            val connection = url.openConnection() as HttpURLConnection
            connection.setRequestProperty("User-Agent", "XMLED-Android")
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP $responseCode")
            }

            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tagName = json.getString("tag_name").removePrefix("v")
            if (!isNewer(tagName, BuildConfig.VERSION_NAME)) return@runCatching null

            // 只取附件里的 APK，避免 release 附带其它文件时下错
            val assets = json.getJSONArray("assets")
            val apkAsset = (0 until assets.length())
                .map { assets.getJSONObject(it) }
                .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                ?: error("Release 中没有 APK 附件")

            UpdateInfo(
                version = tagName,
                downloadUrl = apkAsset.getString("browser_download_url"),
                body = json.optString("body", ""),
            )
        }
    }

    /**
     * 安装 APK 前确认"安装未知应用"授权（Android 8+ 必需，否则系统直接拒绝安装且无任何提示）。
     * 未授权时拉起对应设置页并返回 false，用户授权后需重新点击检查更新。
     */
    fun ensureInstallPermission(context: Context): Boolean {
        if (context.packageManager.canRequestPackageInstalls()) return true
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        return false
    }

    suspend fun downloadAndInstall(context: Context, downloadUrl: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(downloadUrl).openConnection() as HttpURLConnection
                connection.setRequestProperty("User-Agent", "XMLED-Android")
                connection.connectTimeout = 30_000
                connection.readTimeout = 60_000

                val file = File(context.cacheDir, "update.apk")
                connection.inputStream.use { input ->
                    file.outputStream().use(input::copyTo)
                }

                withContext(Dispatchers.Main) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            }
        }
}
