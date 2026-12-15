package com.iossimulator

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.StatFs
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.util.zip.ZipInputStream
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private val versions = listOf("iOS 15", "iOS 16", "iOS 17", "iOS 18", "iOS 26", "iOS 27")
    private var selected = "iOS 18"
    private var firmwareTarget = "iOS 15"
    private val firmwareTargets = listOf("iOS 15", "iOS 16", "iOS 17")
    private val firmwarePrefs by lazy { getSharedPreferences("kestrel_firmware", MODE_PRIVATE) }
    private val firmwarePickerRequest = 715
    private lateinit var root: LinearLayout
    private val white = Color.WHITE
    private val ink = Color.rgb(25, 28, 40)
    private val blue = Color.rgb(40, 115, 245)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(27, 48, 92)
        window.navigationBarColor = Color.rgb(15, 20, 38)
        showHome()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(s: String, size: Float, color: Int = ink, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = s; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    private fun button(label: String, action: () -> Unit): TextView =
        text(label, 15f, white, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = GradientDrawable().apply { setColor(blue); cornerRadius = dp(16).toFloat() }
            setOnClickListener { action() }
        }

    private fun showHome() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(20))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(30,70,145), Color.rgb(105,87,185), Color.rgb(238,139,169)))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        root.addView(text("9:41                                      ●  ●  ▰", 15f, white, true))
        root.addView(text("Tuesday, December 15", 16f, white).apply { setPadding(0, dp(30), 0, dp(4)) })
        root.addView(text("Welcome to your\niPhone experience.", 30f, white, true).apply { setPadding(0, 0, 0, dp(24)) })
        root.addView(text("SIMULATED DEVICE", 11f, white, true))
        root.addView(text("$selected  •  Preview mode", 19f, white, true).apply { setPadding(0, dp(5), 0, dp(16)) })
        val grid = GridLayout(this).apply { columnCount = 3 }
        val names = listOf("Phone", "Messages", "Photos", "Camera", "Safari", "Music", "Settings", "Calendar", "Clock")
        val symbols = listOf("☎", "●", "▧", "◉", "◎", "♫", "⚙", "▦", "◷")
        names.forEachIndexed { i, name ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(4), dp(12), dp(4), dp(12))
                setOnClickListener { openApp(name) }
            }
            val glyph = text(symbols[i], 27f, white, true).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(intArrayOf(0xff27a4e8.toInt(),0xff35b875.toInt(),0xffe47d9c.toInt(),0xff515c72.toInt())[i%4])
                    cornerRadius = dp(15).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(dp(58), dp(58))
            }
            tile.addView(glyph)
            tile.addView(text(name, 12f, white).apply { setPadding(0, dp(5), 0, 0) })
            grid.addView(tile, GridLayout.LayoutParams().apply {
                width = 0; height = dp(100); columnSpec = GridLayout.spec(i/3, 1f)
            })
        }
        root.addView(grid)
        root.addView(text("Choose system version", 18f, white, true).apply { setPadding(0, dp(18), 0, dp(10)) })
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, versions)
        spinner.setSelection(versions.indexOf(selected))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selected = versions[position]
                Toast.makeText(this@MainActivity, "$selected preview selected", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(spinner)
        root.addView(button("Open Control Center") { showControlCenter() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        root.addView(button("Experimental iOS execution") { showExperimental() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(button("iDroid Runtime Lab") { showIDroidLab() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(button("QEMU ARM64 Lab") { showQemuLab() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(button("Kestrel Kernel Lab") { showKestrelLab() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(button("Apple Firmware Manager · Local IPSW") { showFirmwareManager() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(button("Kestrel Live Firmware Catalogue · iOS 26/27") { showFirmwareCatalog() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(text("This app simulates the iOS interface. It does not contain Apple's iOS firmware or run iPhone apps.", 12f, white)
            .apply { setPadding(0, dp(16), 0, 0) })
    }

    private fun openApp(name: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(dp(24), dp(24), dp(24), dp(24)) }
        box.addView(text(name, 28f, ink, true))
        box.addView(text(when(name) {
            "Phone" -> "Favorites     Recents     Contacts\n\nKeypad preview"
            "Messages" -> "Messages preview\nNo real SMS is sent."
            "Photos" -> "Your simulated photo library is empty."
            "Camera" -> "Camera interface preview"
            "Safari" -> "Browser interface preview"
            "Music" -> "Music library preview"
            "Settings" -> "System version: $selected\nAbout • Display • Sounds • Privacy"
            else -> "$name interface preview"
        }, 16f).apply { setPadding(0, dp(20), 0, dp(20)) })
        box.addView(button("Back to Home") { showHome() })
        setContentView(box)
    }

    private fun showControlCenter() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(24), dp(30), dp(24), dp(30))
            setBackgroundColor(Color.rgb(31, 43, 68))
        }
        box.addView(text("Control Center", 27f, white, true))
        listOf("Airplane Mode       Wi-Fi", "Bluetooth             Focus", "Brightness  ━━━━━━━━━", "Volume       ━━━━━━━━━", "Screen Mirroring").forEach {
            box.addView(text(it, 17f, white).apply { setPadding(0, dp(18), 0, dp(18)) })
        }
        box.addView(button("Done") { showHome() })
        setContentView(box)
    }

    private fun showQemuLab() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            setBackgroundColor(Color.rgb(12, 20, 36))
        }
        val scroll = ScrollView(this).apply { addView(box) }
        setContentView(scroll)
        box.addView(text("QEMU ARM64 Lab", 27f, white, true))
        box.addView(text("Experimental virtualization research", 14f, Color.LTGRAY)
            .apply { setPadding(0, dp(5), 0, dp(18)) })
        box.addView(text("DEVICE REPORT", 12f, Color.rgb(105, 190, 255), true))
        box.addView(text(
            "Android: \${android.os.Build.VERSION.RELEASE} (API \${android.os.Build.VERSION.SDK_INT})\n" +
            "Supported ABI: \${android.os.Build.SUPPORTED_ABIS.joinToString()}\n" +
            "App memory class: \${(getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager).memoryClass} MB\n" +
            "CPU virtualization: not verified by this app\n" +
            "QEMU runtime: not bundled\n" +
            "GPU passthrough: unavailable / not verified",
            15f, white
        ).apply { setPadding(0, dp(10), 0, dp(20)) })
        box.addView(text("VM PROFILE", 12f, Color.rgb(105, 190, 255), true))
        box.addView(text(
            "Target: generic AArch64 Linux guest\n" +
            "Machine: QEMU virt (planned profile)\n" +
            "Display: software or host-supported virtual display\n" +
            "Acceleration: only if the host runtime and device support it",
            15f, white
        ).apply { setPadding(0, dp(10), 0, dp(20)) })
        box.addView(text(
            "IMPORTANT\nA QEMU ARM64 virtual machine is not an iPhone. This screen does not boot iOS, install Apple firmware, run IPA apps, or provide an Adreno-to-iOS GPU driver. QEMU itself and a compatible guest image are not included in this APK.",
            14f, Color.rgb(255, 205, 145)
        ).apply {
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackground(GradientDrawable().apply {
                setColor(Color.rgb(48, 39, 35)); cornerRadius = dp(14).toFloat()
            })
        })
        box.addView(button("Back to Home") { showHome() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) })
    }



    private fun showFirmwareManager() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            setBackgroundColor(Color.rgb(12, 20, 36))
        }
        val scroll = ScrollView(this).apply { addView(box) }
        setContentView(scroll)
        box.addView(text("Apple Firmware Manager", 26f, white, true))
        box.addView(text("IPSW library · iOS 15, 16 and 17", 14f, Color.LTGRAY)
            .apply { setPadding(0, dp(5), 0, dp(18)) })
        box.addView(text("Choose the iOS generation this IPSW is intended for:", 14f, white))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, firmwareTargets)
        spinner.setSelection(firmwareTargets.indexOf(firmwareTarget))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                firmwareTarget = firmwareTargets[position]
            }
        }
        box.addView(spinner)
        box.addView(button("Import IPSW from device") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/octet-stream"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(intent, firmwarePickerRequest)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        box.addView(text("IMPORTED FIRMWARE RECORDS", 12f, Color.rgb(105, 190, 255), true)
            .apply { setPadding(0, dp(22), 0, dp(8)) })
        firmwareTargets.forEach { target ->
            val name = firmwarePrefs.getString("$target.name", null)
            val size = firmwarePrefs.getLong("$target.size", -1L)
            val uri = firmwarePrefs.getString("$target.uri", null)
            val sizeText = if (size >= 0) android.text.format.Formatter.formatFileSize(this, size) else "Size unavailable"
            val details = if (name == null || uri == null) "$target\nNo IPSW selected"
                else "$target\n$name\n$sizeText\nFile reference saved"
            box.addView(text(details, 14f, white).apply {
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(31, 43, 68)); cornerRadius = dp(12).toFloat()
                }
            })
            if (uri != null) {
                box.addView(button("Inspect $target IPSW archive") {
                    inspectFirmwareArchive(Uri.parse(uri), target, box)
                }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            }
        }
        box.addView(text(
            "IMPORTANT\nThis manager stores a reference to a user-selected IPSW using Android's document picker. It does not include, download, decrypt, modify, install, or boot Apple firmware. A filename and selected iOS generation do not prove device compatibility or Apple signature validity. Real execution is not implemented in Kestrel.",
            13f, Color.rgb(255, 205, 145)
        ).apply { setPadding(0, dp(18), 0, dp(18)) })
        box.addView(button("Back to Home") { showHome() })
    }

    private fun inspectFirmwareArchive(uri: Uri, target: String, container: LinearLayout) {
        val status = text("Inspecting $target archive…", 14f, Color.LTGRAY)
        status.setPadding(dp(12), dp(12), dp(12), dp(12))
        container.addView(status)
        Thread {
            val found = mutableListOf<String>()
            var entries = 0
            var bytesRead = 0L
            var stoppedEarly = false
            var zipHeader = false
            var error: String? = null
            try {
                val stream = contentResolver.openInputStream(uri)
                if (stream == null) {
                    error = "Android could not open this file reference."
                } else {
                    ZipInputStream(stream).use { zip ->
                        var entry = zip.nextEntry
                        if (entry != null) zipHeader = true
                        val buffer = ByteArray(8192)
                        while (entry != null && entries < 500 && bytesRead < 64L * 1024L * 1024L) {
                            entries++
                            val lower = entry.name.lowercase()
                            if (lower.endsWith("buildmanifest.plist") ||
                                lower.endsWith("restore.plist") ||
                                lower.contains("kernelcache") ||
                                lower.contains("devicetree") ||
                                lower.contains("iboot") ||
                                lower.contains("firmware/all_flash")) {
                                found.add(entry.name.take(220))
                            }
                            if (entry.size > 8L * 1024L * 1024L) {
                                stoppedEarly = true
                                break
                            }
                            var entryBytes = 0L
                            while (entryBytes <= 8L * 1024L * 1024L) {
                                val remaining = 8L * 1024L * 1024L + 1L - entryBytes
                                val n = zip.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                if (n <= 0) break
                                entryBytes += n
                                bytesRead += n
                                if (bytesRead >= 64L * 1024L * 1024L) {
                                    stoppedEarly = true
                                    break
                                }
                            }
                            if (entryBytes > 8L * 1024L * 1024L || stoppedEarly) {
                                stoppedEarly = true
                                break
                            }
                            entry = zip.nextEntry
                        }
                        if (entries >= 500 || bytesRead >= 64L * 1024L * 1024L) stoppedEarly = true
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: e.javaClass.simpleName
            }
            val report = buildString {
                append("IPSW archive inspection · $target\n")
                append("ZIP local header: ").append(if (zipHeader) "detected" else "not detected").append("\n")
                append("Entries inspected: ").append(entries).append("\n")
                append("Uncompressed data read: ").append(android.text.format.Formatter.formatFileSize(this@MainActivity, bytesRead)).append("\n\n")
                if (found.isEmpty()) append("No recognized manifest, kernelcache, device-tree or iBoot paths were found in the inspected portion.\n")
                else {
                    append("Recognized paths:\n")
                    found.take(30).forEach { append("• ").append(it).append("\n") }
                }
                if (stoppedEarly) append("\nInspection stopped at its safety limit; this is a partial scan.\n")
                if (error != null) append("\nRead error: ").append(error).append("\n")
                append("\nThis is archive-structure inspection only. It does not verify Apple signatures, decrypt firmware, validate device compatibility, or boot iOS.")
            }
            runOnUiThread {
                status.text = report
                status.setTextColor(white)
                status.background = GradientDrawable().apply {
                    setColor(Color.rgb(31, 43, 68)); cornerRadius = dp(12).toFloat()
                }
            }
        }.start()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != firmwarePickerRequest || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {}
        var displayName = uri.lastPathSegment ?: "Selected firmware file"
        var size = -1L
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) displayName = cursor.getString(nameIndex) ?: displayName
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }
        if (!displayName.lowercase().endsWith(".ipsw")) {
            Toast.makeText(this, "Selected file does not have an .ipsw extension", Toast.LENGTH_LONG).show()
            return
        }
        firmwarePrefs.edit()
            .putString("$firmwareTarget.name", displayName)
            .putString("$firmwareTarget.uri", uri.toString())
            .putLong("$firmwareTarget.size", size)
            .apply()
        Toast.makeText(this, "$firmwareTarget IPSW reference saved", Toast.LENGTH_LONG).show()
        showFirmwareManager()
    }


    private data class FirmwareRow(val version: String, val build: String, val signed: Boolean, val size: Long, val url: String)

    private fun showFirmwareCatalog() {
        val devices = listOf("iPhone 11 · iPhone12,1", "iPhone 12 · iPhone13,2", "iPhone 13 · iPhone14,5")
        val identifiers = listOf("iPhone12,1", "iPhone13,2", "iPhone14,5")
        val osTargets = listOf("iOS 26", "iOS 27")
        var selectedDevice = 0
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(Color.rgb(12, 20, 36))
        }
        val scroll = ScrollView(this).apply { addView(box) }
        setContentView(scroll)
        box.addView(text("Kestrel Firmware Catalogue", 25f, white, true))
        box.addView(text("Live device-specific IPSW.me metadata · iOS 26 / 27", 14f, Color.LTGRAY)
            .apply { setPadding(0, dp(6), 0, dp(16)) })
        box.addView(text("REFERENCE IPHONE", 12f, Color.rgb(105, 190, 255), true))
        val deviceSpinner = Spinner(this)
        deviceSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, devices)
        deviceSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { selectedDevice = position }
        }
        box.addView(deviceSpinner)
        box.addView(text("TARGET IOS GENERATION", 12f, Color.rgb(105, 190, 255), true)
            .apply { setPadding(0, dp(16), 0, dp(6)) })
        val osSpinner = Spinner(this)
        osSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, osTargets)
        box.addView(osSpinner)
        val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(results)
        box.addView(button("Check signed firmware") {
            val identifier = identifiers[selectedDevice]
            val targetVersion = osTargets[osSpinner.selectedItemPosition].removePrefix("iOS ")
            results.removeAllViews()
            results.addView(text("Checking IPSW.me catalogue for $identifier…", 14f, Color.LTGRAY)
                .apply { setPadding(0, dp(14), 0, dp(14)) })
            Thread {
                var rows = emptyList<FirmwareRow>()
                var error: String? = null
                try {
                    val endpoint = "https://api.ipsw.me/v4/device/$identifier?type=ipsw"
                    val connection = URL(endpoint).openConnection() as HttpURLConnection
                    try {
                        connection.requestMethod = "GET"
                        connection.connectTimeout = 12000
                        connection.readTimeout = 15000
                        connection.setRequestProperty("Accept", "application/json")
                        if (connection.responseCode !in 200..299) throw IllegalStateException("Catalogue HTTP " + connection.responseCode)
                        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                        if (json.optString("identifier") != identifier) throw IllegalStateException("Device identifier mismatch")
                        val array = json.optJSONArray("firmwares") ?: throw IllegalStateException("Firmware list missing")
                        val found = mutableListOf<FirmwareRow>()
                        for (i in 0 until array.length()) {
                            val item = array.optJSONObject(i) ?: continue
                            val version = item.optString("version", "")
                            if (version != targetVersion && !version.startsWith("$targetVersion.")) continue
                            val url = item.optString("url", "")
                            if (!url.startsWith("https://updates.cdn-apple.com/")) continue
                            found.add(FirmwareRow(version, item.optString("buildid", "Unknown"),
                                item.optBoolean("signed", false), item.optLong("filesize", -1L), url))
                        }
                        rows = found.sortedWith(compareByDescending<FirmwareRow> { it.signed }.thenByDescending { it.version })
                    } finally { connection.disconnect() }
                } catch (e: Exception) { error = e.message ?: e.javaClass.simpleName }
                runOnUiThread {
                    results.removeAllViews()
                    if (error != null) {
                        results.addView(text("Catalogue check failed: $error", 14f, Color.rgb(255, 170, 150))
                            .apply { setPadding(0, dp(12), 0, dp(12)) })
                    } else if (rows.isEmpty()) {
                        results.addView(text("No iOS $targetVersion IPSW entries were returned for $identifier.", 14f, white)
                            .apply { setPadding(0, dp(12), 0, dp(12)) })
                    } else {
                        results.addView(text("Results for $identifier · iOS $targetVersion. Signing status is catalogue-reported and may be stale; recheck before any restore.",
                            13f, Color.LTGRAY).apply { setPadding(0, dp(12), 0, dp(10)) })
                        rows.forEach { row ->
                            val card = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(14), dp(12), dp(14), dp(12))
                                background = GradientDrawable().apply { setColor(Color.rgb(31, 43, 68)); cornerRadius = dp(12).toFloat() }
                            }
                            card.addView(text("iOS ${row.version} · ${row.build}", 16f, white, true))
                            val sizeText = if (row.size > 0) android.text.format.Formatter.formatFileSize(this, row.size) else "Size unavailable"
                            card.addView(text((if (row.signed) "Reported signed" else "Not signed") + " · $sizeText",
                                13f, if (row.signed) Color.rgb(100, 230, 160) else Color.rgb(255, 170, 150))
                                .apply { setPadding(0, dp(5), 0, dp(8)) })
                            if (row.signed) card.addView(button("Open Apple-hosted IPSW link") {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(row.url)))
                            })
                            results.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
                        }
                    }
                }
            }.start()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        box.addView(text("LIMITS\nThis catalogue reads metadata from the public IPSW.me v4 API. It displays entries reported as signed and opens the Apple CDN URL externally. It does not download firmware inside Kestrel, verify restore authorization with Apple's TSS server, decrypt firmware, or boot iOS. The iPhone profiles are catalogue targets only, not proof of hardware emulation.",
            13f, Color.rgb(255, 205, 145)).apply { setPadding(0, dp(18), 0, dp(18)) })
        box.addView(button("Open IPSW.me website") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ipsw.me/")))
        })
        box.addView(button("Back to Home") { showHome() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }

    private fun showKestrelLab() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            setBackgroundColor(Color.rgb(12, 20, 36))
        }
        val scroll = ScrollView(this).apply { addView(box) }
        setContentView(scroll)

        box.addView(text("Kestrel Kernel Lab", 27f, white, true))
        box.addView(text("Native Android + C++ runtime bridge", 14f, Color.LTGRAY)
            .apply { setPadding(0, dp(5), 0, dp(18)) })

        val loaded = KestrelBridge.isLoaded()
        box.addView(text(
            "JNI STATUS: " + if (loaded) "CONNECTED" else "NOT LOADED",
            14f, if (loaded) Color.rgb(100, 230, 160) else Color.rgb(255, 150, 130), true
        ))
        box.addView(text(KestrelBridge.getBuildInfo(), 14f, white)
            .apply { setPadding(0, dp(10), 0, dp(16)) })

        val results = text(
            if (loaded) "Run the native smoke test to check task creation, virtual memory and message IPC."
            else "The native library did not load. Check that this device ABI is included in the APK.",
            14f, Color.LTGRAY
        )
        results.setPadding(dp(14), dp(14), dp(14), dp(14))
        results.setBackground(GradientDrawable().apply {
            setColor(Color.rgb(31, 43, 68)); cornerRadius = dp(14).toFloat()
        })
        box.addView(results)

        box.addView(button("Run Kestrel native self-test") {
            results.text = KestrelBridge.runSelfTest()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })

        box.addView(text(
            "CURRENT SCOPE\\nThis is a real JNI connection from the Android app to our C++ Kestrel library. The prototype currently tests task records, bounded virtual-memory regions and message-port IPC. It is NOT an XNU replacement, does not execute ARM64 guest code, and cannot boot iOS or run IPA apps yet.",
            14f, Color.rgb(255, 205, 145)
        ).apply { setPadding(0, dp(18), 0, dp(18)) })
        box.addView(button("Back to Home") { showHome() })
    }

    private fun showIDroidLab() {
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        val memory = android.app.ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val storage = StatFs(filesDir.absolutePath)
        val freeGb = storage.availableBytes / (1024L * 1024L * 1024L)
        val ramGb = memory.totalMem / (1024L * 1024L * 1024L)
        val arm64 = android.os.Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }
        val vulkan = packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(24))
            setBackgroundColor(Color.rgb(12, 20, 36))
        }
        val scroll = ScrollView(this).apply { addView(box) }
        setContentView(scroll)
        box.addView(text("iDroid Runtime Lab", 27f, white, true))
        box.addView(text("Real iOS-on-Android compatibility check", 14f, Color.LTGRAY)
            .apply { setPadding(0, dp(5), 0, dp(18)) })
        box.addView(text("HOST DEVICE CHECK", 12f, Color.rgb(105, 190, 255), true))
        val report = "Android: " + android.os.Build.VERSION.RELEASE +
            " (API " + android.os.Build.VERSION.SDK_INT + ")\\n" +
            "CPU ABI: " + android.os.Build.SUPPORTED_ABIS.joinToString() + "\\n" +
            "64-bit ARM: " + (if (arm64) "Detected" else "Not detected") +
            "\\nInstalled RAM: " + ramGb + " GB" +
            "\\nFree storage: " + freeGb + " GB" +
            "\\nVulkan feature: " + (if (vulkan) "Detected" else "Not detected")
        box.addView(text(report, 15f, white).apply { setPadding(0, dp(10), 0, dp(20)) })
        box.addView(text("UPSTREAM iDROID STATUS", 12f, Color.rgb(105, 190, 255), true))
        box.addView(text(
            "Current upstream target: iOS 27.2.1\\n" +
            "iOS 15 / 16 / 17 / 18 / 26: not supported by this upstream target\\n" +
            "Runtime in this APK: NOT integrated\\nFirmware: not bundled",
            15f, white
        ).apply { setPadding(0, dp(10), 0, dp(20)) })
        box.addView(text(
            "REQUIREMENTS & LIMITS\\nUpstream iDroid documents ARM64 with LSE atomics, Linux kernel 4.19+ (5.13+ on PAC devices), 6 GB RAM minimum (4 GB experimental), and about 50 GB free storage. Vulkan is optional but recommended for hardware rendering. This screen cannot verify LSE, PAC, kernel compatibility, or GPU driver compatibility.\\n\\nThis APK does NOT contain the iDroid runtime. It does not boot iOS or execute IPA apps. A real port requires integrating the upstream GPL-3.0 native runtime and its build system; version labels alone cannot add older iOS support.",
            14f, Color.rgb(255, 205, 145)
        ).apply {
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.rgb(48, 39, 35)); cornerRadius = dp(14).toFloat()
            }
        })
        box.addView(button("Open official iDroid project") {
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://github.com/tiann/iDroid")))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        box.addView(button("Back to Home") { showHome() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
    }

    private fun showExperimental() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(30), dp(24), dp(24)); setBackgroundColor(Color.rgb(245,247,251)) }
        box.addView(text("Experimental execution", 25f, ink, true))
        box.addView(text("\nStatus: Not available in this build\n\nAndroid cannot natively boot iOS firmware. Real iOS execution would require a compatible virtualization or emulation platform and legally obtained firmware.\n\nThis build provides the visual simulator only. It will not download firmware, bypass Apple security, or claim to run IPA apps.\n\nFuture work: investigate ARM64 virtualization feasibility and document compatible research backends.", 16f, ink))
        box.addView(button("Back") { showHome() }.apply { setPadding(dp(12), dp(12), dp(12), dp(12)) })
        setContentView(box)
    }
}
