package com.mila.universalwebview

import android.app.Activity
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.MediaCodecList
import android.media.MediaDrm
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.webkit.WebView
import java.util.Locale
import java.util.UUID

class DiagnosticsActivity : Activity() {
    private lateinit var report: String
    private lateinit var body: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        report = buildReport()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            setBackgroundColor(Color.rgb(8, 15, 30))
        }
        val heading = TextView(this).apply {
            text = "TV DIAGNOSTICS"
            textSize = 22f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(12))
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        actions.addView(actionButton("COPY REPORT") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Mila TV diagnostics", report))
            android.widget.Toast.makeText(this, "Diagnostic report copied", android.widget.Toast.LENGTH_SHORT).show()
        })
        actions.addView(actionButton("SHARE REPORT") {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Mila Universal WebView - TV Diagnostics")
                putExtra(Intent.EXTRA_TEXT, report)
            }
            startActivity(Intent.createChooser(send, "Share diagnostic report"))
        })
        actions.addView(actionButton("REFRESH") {
            report = buildReport()
            body.text = report
        })

        body = TextView(this).apply {
            text = report
            textSize = 13f
            setTextColor(Color.rgb(225, 233, 245))
            setTextIsSelectable(true)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(19, 30, 49))
            typeface = android.graphics.Typeface.MONOSPACE
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(body, ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }

        root.addView(heading)
        root.addView(actions, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(52)
        ))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun buildReport(): String {
        val out = StringBuilder()
        fun line(label: String, value: Any?) {
            out.append(label).append(": ").append(value ?: "Unavailable").append('\n')
        }
        fun section(name: String) {
            out.append("\n========== ").append(name).append(" ==========\n")
        }
        fun bytes(value: Long): String {
            if (value < 0) return "Unavailable"
            val gib = value / (1024.0 * 1024.0 * 1024.0)
            val mib = value / (1024.0 * 1024.0)
            return if (gib >= 1.0) String.format(Locale.US, "%.2f GiB", gib)
            else String.format(Locale.US, "%.0f MiB", mib)
        }

        section("DEVICE")
        line("Manufacturer", Build.MANUFACTURER)
        line("Brand", Build.BRAND)
        line("Model", Build.MODEL)
        line("Device", Build.DEVICE)
        line("Product", Build.PRODUCT)
        line("Hardware", Build.HARDWARE)
        line("Board", Build.BOARD)
        line("Build fingerprint", Build.FINGERPRINT)
        if (Build.VERSION.SDK_INT >= 31) {
            line("SoC manufacturer", Build.SOC_MANUFACTURER)
            line("SoC model", Build.SOC_MODEL)
        }

        section("ANDROID")
        line("Android release", Build.VERSION.RELEASE)
        line("API level", Build.VERSION.SDK_INT)
        line("Build ID", Build.ID)
        line("Build type", Build.TYPE)
        line("Build tags", Build.TAGS)
        line("Security patch", Build.VERSION.SECURITY_PATCH)
        line("Supported ABIs", Build.SUPPORTED_ABIS.joinToString())
        line("32-bit ABIs", Build.SUPPORTED_32_BIT_ABIS.joinToString())
        line("64-bit ABIs", Build.SUPPORTED_64_BIT_ABIS.joinToString())

        section("PROCESSOR AND MEMORY")
        line("Available processor cores", Runtime.getRuntime().availableProcessors())
        val memory = (getSystemService(ACTIVITY_SERVICE) as ActivityManager).let {
            ActivityManager.MemoryInfo().also(it::getMemoryInfo)
        }
        line("Total RAM", bytes(memory.totalMem))
        line("Available RAM at capture", bytes(memory.availMem))
        line("Low-memory condition", memory.lowMemory)
        line("Low-memory threshold", bytes(memory.threshold))

        section("STORAGE")
        try {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            line("Internal storage total", bytes(stat.totalBytes))
            line("Internal storage available", bytes(stat.availableBytes))
        } catch (e: Exception) {
            line("Internal storage", "Unavailable (${e.javaClass.simpleName})")
        }

        section("DISPLAY AND GRAPHICS")
        val metrics = resources.displayMetrics
        line("Resolution", "${metrics.widthPixels} x ${metrics.heightPixels}")
        line("Density", String.format(Locale.US, "%.2f dpi (scale %.2f)", metrics.densityDpi, metrics.density))
        line("Refresh rate", windowManager.defaultDisplay.refreshRate.toString() + " Hz")
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        line("OpenGL ES requirement reported by system", String.format(Locale.US, "0x%04X", am.deviceConfigurationInfo.reqGlEsVersion))
        line("OpenGL ES version string", am.deviceConfigurationInfo.glEsVersion)

        section("BROWSER ENGINES")
        try {
            val pkg = WebView.getCurrentWebViewPackage()
            line("System WebView package", pkg?.packageName)
            line("System WebView version", pkg?.versionName)
        } catch (e: Exception) {
            line("System WebView", "Unavailable (${e.javaClass.simpleName})")
        }
        try {
            val chrome = packageManager.getPackageInfo("com.android.chrome", 0)
            line("Chrome version", chrome.versionName)
        } catch (_: Exception) {
            line("Chrome version", "Not installed or not visible")
        }
        line("Mila browser engine", "GeckoView")
        line("GeckoView version", "161.0.20261118180411 (configured dependency)")

        section("VIDEO AND AUDIO CODECS")
        try {
            val codecs = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            val entries = codecs.map { info ->
                val kind = if (info.isEncoder) "Encoder" else "Decoder"
                val hw = if (Build.VERSION.SDK_INT >= 29) {
                    when {
                        info.isHardwareAccelerated -> "hardware"
                        info.isSoftwareOnly -> "software"
                        else -> "unknown"
                    }
                } else "not exposed by Android"
                "$kind | $hw | ${info.name} | ${info.supportedTypes.joinToString()}"
            }.distinct().sorted()
            line("Codec entries found", entries.size)
            entries.forEach { out.append(it).append('\n') }
        } catch (e: Exception) {
            line("Codec inventory", "Unavailable (${e.javaClass.simpleName})")
        }

        section("DRM CAPABILITIES")
        try {
            val drm = MediaDrm(UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed"))
            line("Widevine DRM", "Available")
            try { line("Widevine security level", drm.getPropertyString("securityLevel")) }
            catch (_: Exception) { line("Widevine security level", "Not exposed") }
            try { line("Widevine system ID", drm.getPropertyString("systemId")) }
            catch (_: Exception) { line("Widevine system ID", "Not exposed") }
            drm.release()
        } catch (e: Exception) {
            line("Widevine DRM", "Unavailable (${e.javaClass.simpleName})")
        }

        section("NETWORK")
        try {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork
            val caps = network?.let(cm::getNetworkCapabilities)
            line("Connected network", network != null)
            line("Transport", when {
                caps == null -> "Unavailable"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                else -> "Other / unknown"
            })
            line("Internet capability", caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            line("Validated internet", caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        } catch (e: Exception) {
            line("Network details", "Unavailable (${e.javaClass.simpleName})")
        }

        section("ANDROID TV FEATURES")
        line("Leanback feature", packageManager.hasSystemFeature("android.software.leanback"))
        line("Touchscreen feature", packageManager.hasSystemFeature("android.hardware.touchscreen"))
        line("Television feature", packageManager.hasSystemFeature("android.hardware.type.television"))
        line("Picture-in-picture feature", packageManager.hasSystemFeature("android.software.picture_in_picture"))
        line("Remote / keyboard input", "Input devices and key mappings are not exhaustively enumerated")

        section("PRIVACY AND NOTES")
        line("Sensitive identifiers", "Serial number, IMEI, MAC address and account data are not collected")
        line("Capture time", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(java.util.Date()))
        line("Diagnostic limitations", "Some firmware, CPU frequency, GPU model and DRM details may be hidden by Android or the manufacturer.")
        line("Interpretation", "Codec presence does not guarantee smooth playback; real playback tests are still required.")

        return out.toString()
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 10f
            isFocusable = true
            isAllCaps = true
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(31, 111, 255))
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                marginEnd = dp(6)
            }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
