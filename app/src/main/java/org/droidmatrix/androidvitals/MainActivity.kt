package org.droidmatrix.androidvitals

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class MainActivity : ComponentActivity() {
    private var pendingApk: File? = null
    private var awaitingPermission = false
    private lateinit var status: TextView
    private lateinit var button: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        fun px(value: Int) = (value * dp + 0.5f).toInt()
        val root = FrameLayout(this)
        val dashboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(18), px(16), px(18), px(16))
            background = GradientDrawable().apply { setColor(Color.rgb(240, 238, 235)); cornerRadius = px(18).toFloat() }
        }
        dashboard.addView(TextView(this).apply { text = "Device information"; textSize = 18f; setTextColor(Color.BLACK); setTypeface(null, Typeface.BOLD) })
        val details = mutableListOf(
            "Manufacturer" to Build.MANUFACTURER,
            "Model" to Build.MODEL,
            "Device codename" to Build.DEVICE,
            "Android version" to Build.VERSION.RELEASE,
            "API level" to Build.VERSION.SDK_INT.toString(),
            "Security patch" to Build.VERSION.SECURITY_PATCH
        )
        if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL != Build.UNKNOWN) details.add("Processor" to Build.SOC_MODEL)
        details.forEach { (label, value) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, px(8), 0, 0) }
            row.addView(TextView(this).apply { text = label; textSize = 14f; setTextColor(Color.DKGRAY) }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(this).apply { text = value.ifBlank { "Unknown" }; textSize = 14f; setTextColor(Color.BLACK); gravity = Gravity.END }, LinearLayout.LayoutParams(0, -2, 1f))
            dashboard.addView(row)
        }
        root.addView(dashboard, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(px(16), px(16), px(16), 0) })
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(18), px(16), px(18), px(16))
            background = GradientDrawable().apply { setColor(Color.rgb(240, 238, 235)); cornerRadius = px(18).toFloat() }
        }
        card.addView(TextView(this).apply { text = "App version"; textSize = 18f; setTextColor(Color.BLACK); setTypeface(null, Typeface.BOLD) })
        card.addView(TextView(this).apply { text = BuildConfig.VERSION_NAME; textSize = 15f; setTextColor(Color.DKGRAY) })
        status = TextView(this).apply { text = ""; textSize = 14f; visibility = View.GONE }
        card.addView(status)
        button = Button(this).apply { text = "Check for updates"; isAllCaps = false }
        card.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(12) })
        root.addView(card, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(px(16), px(16), px(16), 0) })
        var selected by mutableIntStateOf(savedInstanceState?.getInt("tab") ?: 0)
        fun showTab(index: Int) { selected = index; dashboard.visibility = if (index == 0) View.VISIBLE else View.GONE; card.visibility = if (index == 2) View.VISIBLE else View.GONE }
        showTab(selected)
        root.addView(ComposeView(this).apply { setContent { BottomBar(selected) { showTab(it) } } }, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
        button.setOnClickListener { pendingApk?.let { install(it) } ?: checkForUpdates() }
    }

    override fun onResume() {
        super.onResume()
        if (awaitingPermission) {
            awaitingPermission = false
            pendingApk?.let { if (packageManager.canRequestPackageInstalls()) install(it) else status.text = "Allow installs from Android Vitals, then tap Install update." }
        }
    }

    private fun checkForUpdates() {
        button.isEnabled = false
        status.visibility = View.VISIBLE
        status.text = "Checking for updates…"
        Thread {
            try {
                val connection = URL("https://api.github.com/repos/DroidMatrix/Android-Vitals/releases?per_page=30").openConnection() as HttpURLConnection
                val releases = try {
                    connection.connectTimeout = 10000; connection.readTimeout = 10000
                    connection.setRequestProperty("Accept", "application/vnd.github+json")
                    if (connection.responseCode != 200) error("GitHub returned ${connection.responseCode}")
                    JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                } finally { connection.disconnect() }
                val latest = (0 until releases.length()).map { releases.getJSONObject(it) }.firstOrNull { !it.optBoolean("draft") }
                val tag = latest?.optString("tag_name").orEmpty()
                if (latest == null || tag.removePrefix("v") == BuildConfig.VERSION_NAME) {
                    ui { status.text = if (latest == null) "No releases available yet." else "You have the latest release."; button.isEnabled = true }
                    return@Thread
                }
                val assets = latest.getJSONArray("assets")
                val asset = (0 until assets.length()).map { assets.getJSONObject(it) }.firstOrNull { it.optString("name").endsWith(".apk", true) } ?: error("No APK attached to release")
                val uri = Uri.parse(asset.getString("browser_download_url"))
                require(uri.scheme == "https" && uri.host == "github.com" && uri.path?.startsWith("/DroidMatrix/Android-Vitals/releases/download/") == true)
                ui { status.text = "Downloading $tag…" }
                val dir = File(cacheDir, "updates").apply { mkdirs() }
                val file = File(dir, "update.apk")
                val download = (URL(uri.toString()).openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 30000; instanceFollowRedirects = false }
                try {
                    val location = if (download.responseCode in 300..399) download.getHeaderField("Location") else null
                    if (location != null) {
                        val target = Uri.parse(location)
                        require(target.scheme == "https" && (target.host == "release-assets.githubusercontent.com" || target.host == "objects.githubusercontent.com"))
                        val second = URL(location).openConnection() as HttpURLConnection
                        try { second.connectTimeout = 15000; second.readTimeout = 30000; second.instanceFollowRedirects = false; require(second.responseCode == 200); second.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } } } finally { second.disconnect() }
                    } else {
                        require(download.responseCode == 200)
                        download.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                    }
                } finally { download.disconnect() }
                val digest = asset.optString("digest")
                if (digest.startsWith("sha256:")) {
                    val hash = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
                    require(hash.equals(digest.substringAfter(':'), true)) { "Checksum mismatch" }
                }
                verifyApk(file)
                ui { pendingApk = file; status.text = "Update $tag downloaded and verified."; button.text = "Install update"; button.isEnabled = true; install(file) }
            } catch (_: Exception) {
                ui { status.text = "Could not download or verify the update. Try again."; button.isEnabled = true }
            }
        }.start()
    }

    @Suppress("DEPRECATION")
    private fun verifyApk(file: File) {
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = packageManager.getPackageArchiveInfo(file.absolutePath, flags) ?: error("Invalid APK")
        val installed = packageManager.getPackageInfo(packageName, flags)
        require(archive.packageName == packageName)
        val version = if (Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
        val current = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        require(version > current)
        val archiveSigners = if (Build.VERSION.SDK_INT >= 28) archive.signingInfo?.apkContentsSigners else archive.signatures
        val currentSigners = if (Build.VERSION.SDK_INT >= 28) installed.signingInfo?.apkContentsSigners else installed.signatures
        require(!archiveSigners.isNullOrEmpty() && !currentSigners.isNullOrEmpty() && archiveSigners.toSet() == currentSigners.toSet())
    }

    private fun install(file: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            awaitingPermission = true
            status.text = "Allow Android Vitals to install updates."
            startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.updates", file)
        startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
    private fun ui(action: () -> Unit) { runOnUiThread { if (!isFinishing && !isDestroyed) action() } }
}
