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
import android.widget.RadioButton
import android.widget.RadioGroup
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
    private lateinit var channels: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        fun px(value: Int) = (value * dp + 0.5f).toInt()
        val root = FrameLayout(this)
        val dashboard = DashboardView(this)
        root.addView(dashboard, FrameLayout.LayoutParams(-1, -1))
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
        val channelCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(18), px(16), px(18), px(16))
            background = GradientDrawable().apply { setColor(Color.rgb(240, 238, 235)); cornerRadius = px(18).toFloat() }
        }
        channelCard.addView(TextView(this).apply { text = "Update channel"; textSize = 18f; setTextColor(Color.BLACK); setTypeface(null, Typeface.BOLD) })
        channels = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        val stable = RadioButton(this).apply { id = View.generateViewId(); text = "Stable only" }
        val alpha = RadioButton(this).apply { id = View.generateViewId(); text = "Include alpha" }
        channels.addView(stable); channels.addView(alpha)
        channels.check(if (getPreferences(MODE_PRIVATE).getBoolean("include_alpha", true)) alpha.id else stable.id)
        channels.setOnCheckedChangeListener { _, checkedId ->
            getPreferences(MODE_PRIVATE).edit().putBoolean("include_alpha", checkedId == alpha.id).apply()
            pendingApk = null
            status.visibility = View.GONE
            button.text = "Check for updates"
        }
        channelCard.addView(channels)
        val settings = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        settings.addView(card)
        settings.addView(channelCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(12) })
        root.addView(settings, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { setMargins(px(16), px(16), px(16), 0) })
        var selected by mutableIntStateOf((savedInstanceState?.getInt("tab") ?: 0).coerceIn(0, 1))
        fun showTab(index: Int) { selected = index; if (index == 0) dashboard.refresh(); dashboard.visibility = if (index == 0) View.VISIBLE else View.GONE; settings.visibility = if (index == 1) View.VISIBLE else View.GONE }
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
        for (i in 0 until channels.childCount) channels.getChildAt(i).isEnabled = false
        val includeAlpha = getPreferences(MODE_PRIVATE).getBoolean("include_alpha", true)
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
                val latest = (0 until releases.length()).map { releases.getJSONObject(it) }.filter { !it.optBoolean("draft") && (!it.optBoolean("prerelease") || (includeAlpha && it.optString("tag_name").contains("alpha", ignoreCase = true))) }
                    .maxByOrNull { it.optString("published_at") }
                val tag = latest?.optString("tag_name").orEmpty()
                if (latest == null || tag.removePrefix("v") == BuildConfig.VERSION_NAME) {
                    ui { status.text = if (latest == null) if (includeAlpha) "No releases available yet." else "No stable releases available yet." else "You have the latest release."; enableUpdateControls() }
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
                ui { pendingApk = file; status.text = "Update $tag downloaded and verified."; button.text = "Install update"; enableUpdateControls(); install(file) }
            } catch (_: Exception) {
                ui { status.text = "Could not download or verify the update. Try again."; enableUpdateControls() }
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

    private fun enableUpdateControls() { button.isEnabled = true; for (i in 0 until channels.childCount) channels.getChildAt(i).isEnabled = true }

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
