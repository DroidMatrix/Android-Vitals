package org.droidmatrix.androidvitals

import androidx.activity.ComponentActivity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import android.widget.TextView
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }
        val status = TextView(this).apply { text = "Alpha • ${BuildConfig.VERSION_NAME}"; gravity = Gravity.CENTER }
        val button = Button(this).apply { text = "Check for updates" }
        layout.addView(TextView(this).apply { text = "Hello World"; textSize = 28f; gravity = Gravity.CENTER })
        layout.addView(status)
        layout.addView(button)
        val root = FrameLayout(this)
        root.addView(layout, FrameLayout.LayoutParams(-1, -1))
        val nav = ComposeView(this).apply { setContent { BottomBar() } }
        root.addView(nav, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)
        button.setOnClickListener {
            button.isEnabled = false
            status.text = "Checking for updates…"
            Thread {
                try {
                    val connection = URL("https://api.github.com/repos/DroidMatrix/Android-Vitals/releases?per_page=30").openConnection() as HttpURLConnection
                    val releases = try {
                        connection.connectTimeout = 10000
                        connection.readTimeout = 10000
                        connection.setRequestProperty("Accept", "application/vnd.github+json")
                        if (connection.responseCode != 200) error("GitHub returned ${connection.responseCode}")
                        JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                    } finally { connection.disconnect() }
                    val latest = (0 until releases.length()).map { releases.getJSONObject(it) }
                        .firstOrNull { !it.optBoolean("draft") }
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        button.isEnabled = true
                        val tag = latest?.optString("tag_name").orEmpty()
                        when {
                            latest == null -> status.text = "No releases available yet."
                            tag.removePrefix("v") == BuildConfig.VERSION_NAME -> status.text = "You have the latest release."
                            else -> {
                                status.text = "Latest release: $tag"
                                button.text = "Open releases"
                                button.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/DroidMatrix/Android-Vitals/releases"))) }
                            }
                        }
                    }
                } catch (_: Exception) {
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) { status.text = "Could not check for updates. Try again."; button.isEnabled = true }
                    }
                }
            }.start()
        }
    }
}
