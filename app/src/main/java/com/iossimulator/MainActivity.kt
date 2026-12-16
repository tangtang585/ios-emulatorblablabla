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
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private val versions = (14..27).map { "iOS $it" }
    private var selected = "iOS 18"
    private var firmwareTarget = "iOS 14"
    private val firmwareTargets = (14..27).map { "iOS $it" }
    private val firmwarePrefs by lazy { getSharedPreferences("kestrel_firmware", MODE_PRIVATE) }
    private val firmwarePickerRequest = 715
    private lateinit var root: LinearLayout
    private val white = Color.WHITE
    private val ink = Color.rgb(25, 28, 40)
    private val blue = Color.rgb(40, 115, 245)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Open the actual QEMU virtual-machine console first. The iOS interface preview
        // remains available only from the research home screen.
        startActivity(Intent(this, QemuVmActivity::class.java))
        finish()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(s: String, size: Float, color: Int = ink, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = s; textSize = size; setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    private fun button(label: String, action: () -> Unit): TextView =
        text(label, 15f, white, true).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.rgb(35, 43, 58))
                setStroke(dp(1), Color.rgb(65, 77, 96))
                cornerRadius = dp(8).toFloat()
            }
            setOnClickListener { action() }
        }

    private fun showHome() {
        window.statusBarColor = Color.rgb(16, 20, 27)
        window.navigationBarColor = Color.rgb(16, 20, 27)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(24))
            setBackgroundColor(Color.rgb(16, 20, 27))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)

        root.addView(text("KESTREL", 13f, Color.rgb(130, 170, 225), true))
        root.addView(text("iOS research environment", 25f, white, true)
            .apply { setPadding(0, dp(5), 0, dp(4)) })
        root.addView(text("Version 0.4 · FULL FIRMWARE CATALOGUE", 12f, Color.LTGRAY)
            .apply { setPadding(0, 0, 0, dp(22)) })

        val device = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = GradientDrawable().apply {
                setColor(Color.rgb(27, 33, 43))
                setStroke(dp(1), Color.rgb(52, 63, 79))
                cornerRadius = dp(8).toFloat()
            }
        }
        device.addView(text("SIMULATOR PROFILE", 11f, Color.LTGRAY, true))
        device.addView(text("$selected · Preview only", 17f, white, true)
            .apply { setPadding(0, dp(5), 0, 0) })
        root.addView(device, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        root.addView(text("SYSTEM VERSION", 11f, Color.rgb(130, 170, 225), true))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, versions)
        spinner.setSelection(versions.indexOf(selected))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selected = versions[position]
            }
        }
        root.addView(spinner, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        fun section(title: String) {
            root.addView(text(title, 11f, Color.rgb(130, 170, 225), true)
                .apply { setPadding(0, dp(13), 0, dp(8)) })
        }
        fun item(label: String, description: String, action: () -> Unit) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(27, 33, 43))
                    setStroke(dp(1), Color.rgb(52, 63, 79))
                    cornerRadius = dp(8).toFloat()
                }
                setOnClickListener { action() }
            }
            row.addView(text(label, 15f, white, true))
            row.addView(text(description, 12f, Color.LTGRAY)
                .apply { setPadding(0, dp(4), 0, 0) })
            root.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }

        section("SIMULATOR")
        item("iOS interface preview", "Home screen and basic app mockups") { showControlCenter() }
        item("Experimental execution", "Execution support is not available yet") { showExperimental() }

        section("RUNTIME & RESEARCH")
        item("iDroid runtime information", "Host compatibility and upstream project") { showIDroidLab() }
        item("QEMU ARM64", "Virtualization research status") { showQemuLab() }
        item("Kestrel kernel lab", "Native C++ and JNI self-test") { showKestrelLab() }

        section("APPLE FIRMWARE")
        item("Firmware catalogue", "All listed iPhone / iPod models · iOS 14–27") { showFirmwareCatalog() }
        item("Local IPSW manager", "Import and inspect a firmware archive") { showFirmwareManager() }

        root.addView(text(
            "Kestrel is a research prototype. Firmware catalogue entries and signing status do not mean iOS can boot in this app.",
            12f, Color.LTGRAY
        ).apply { setPadding(0, dp(16), 0, 0) })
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
        startActivity(Intent(this, QemuVmActivity::class.java))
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
        box.addView(text("IPSW library · iOS 14–27", 14f, Color.LTGRAY)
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
    private data class FirmwareDevice(val name: String, val identifier: String)

    private fun showFirmwareCatalog() {
        var deviceRows = emptyList<FirmwareDevice>()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(Color.rgb(12, 20, 36))
        }
        val scroll = ScrollView(this).apply { addView(box) }
        setContentView(scroll)
        box.addView(text("Kestrel Firmware Catalogue", 25f, white, true))
        box.addView(text("Live IPSW.me device and firmware metadata · iOS 14–27", 14f, Color.LTGRAY)
            .apply { setPadding(0, dp(6), 0, dp(16)) })

        box.addView(text("IPHONE / IPOD MODEL", 12f, Color.rgb(105, 190, 255), true))
        val deviceSpinner = Spinner(this)
        val deviceAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            mutableListOf("Loading supported models…"))
        deviceSpinner.adapter = deviceAdapter
        box.addView(deviceSpinner)

        box.addView(text("TARGET IOS GENERATION", 12f, Color.rgb(105, 190, 255), true)
            .apply { setPadding(0, dp(16), 0, dp(6)) })
        val osTargets = (14..27).map { "iOS $it" }
        val osSpinner = Spinner(this)
        osSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, osTargets)
        box.addView(osSpinner)

        val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(results)
        val modelStatus = text("Loading the full iPhone and iPod model list from IPSW.me…", 13f, Color.LTGRAY)
            .apply { setPadding(0, dp(10), 0, dp(8)) }
        box.addView(modelStatus)

        Thread {
            var loadError: String? = null
            var loadedDevices = emptyList<FirmwareDevice>()
            try {
                val connection = URL("https://api.ipsw.me/v4/devices").openConnection() as HttpURLConnection
                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 12000
                    connection.readTimeout = 15000
                    connection.setRequestProperty("Accept", "application/json")
                    if (connection.responseCode !in 200..299) {
                        throw IllegalStateException("Device catalogue HTTP " + connection.responseCode)
                    }
                    val payload = connection.inputStream.bufferedReader().use { it.readText() }
                    val array = JSONArray(payload)
                    val found = mutableListOf<FirmwareDevice>()
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val identifier = item.optString("identifier", "")
                        val name = item.optString("name", identifier)
                        val family = item.optString("product_type", "").lowercase()
                        val isPhoneOrIpod = family == "iphone" || family == "ipod" ||
                            name.startsWith("iPhone", true) || name.startsWith("iPod", true) ||
                            identifier.startsWith("iPhone", true) || identifier.startsWith("iPod", true)
                        if (identifier.isNotBlank() && isPhoneOrIpod) {
                            found.add(FirmwareDevice(name, identifier))
                        }
                    }
                    loadedDevices = found.distinctBy { it.identifier }
                        .sortedWith(compareBy<FirmwareDevice> { it.name.lowercase() }.thenBy { it.identifier })
                    if (loadedDevices.isEmpty()) throw IllegalStateException("No iPhone or iPod models were returned")
                } finally { connection.disconnect() }
            } catch (e: Exception) {
                loadError = e.message ?: e.javaClass.simpleName
            }
            runOnUiThread {
                if (loadError == null) {
                    deviceRows = loadedDevices
                    deviceAdapter.clear()
                    deviceAdapter.addAll(deviceRows.map { "${it.name} · ${it.identifier}" })
                    deviceAdapter.notifyDataSetChanged()
                    modelStatus.text = "${deviceRows.size} iPhone / iPod models loaded. Availability depends on each model's release history."
                } else {
                    deviceAdapter.clear()
                    deviceAdapter.add("Could not load device list")
                    deviceAdapter.notifyDataSetChanged()
                    modelStatus.text = "Could not load models from IPSW.me: $loadError\nCheck your connection, then reopen the catalogue."
                    modelStatus.setTextColor(Color.rgb(255, 170, 150))
                }
            }
        }.start()

        box.addView(button("Check IPSW firmware") {
            val selectedIndex = deviceSpinner.selectedItemPosition
            if (deviceRows.isEmpty() || selectedIndex !in deviceRows.indices) {
                Toast.makeText(this, "Wait for the IPSW.me model list to load first.", Toast.LENGTH_LONG).show()
                return@button
            }
            val identifier = deviceRows[selectedIndex].identifier
            val targetMajor = osTargets[osSpinner.selectedItemPosition].removePrefix("iOS ").toInt()
            results.removeAllViews()
            results.addView(text("Checking all iOS $targetMajor IPSW entries for $identifier…", 14f, Color.LTGRAY)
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
                        connection.readTimeout = 20000
                        connection.setRequestProperty("Accept", "application/json")
                        if (connection.responseCode !in 200..299) throw IllegalStateException("Firmware catalogue HTTP " + connection.responseCode)
                        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                        if (json.optString("identifier") != identifier) throw IllegalStateException("Device identifier mismatch")
                        val array = json.optJSONArray("firmwares") ?: throw IllegalStateException("Firmware list missing")
                        val found = mutableListOf<FirmwareRow>()
                        for (i in 0 until array.length()) {
                            val item = array.optJSONObject(i) ?: continue
                            val version = item.optString("version", "")
                            if (version.substringBefore(".").toIntOrNull() != targetMajor) continue
                            val url = item.optString("url", "")
                            if (!url.startsWith("https://updates.cdn-apple.com/")) continue
                            found.add(FirmwareRow(version, item.optString("buildid", "Unknown"),
                                item.optBoolean("signed", false), item.optLong("filesize", -1L), url))
                        }
                        rows = found.sortedWith(compareByDescending<FirmwareRow> { it.signed }
                            .thenByDescending { it.version })
                    } finally { connection.disconnect() }
                } catch (e: Exception) {
                    error = e.message ?: e.javaClass.simpleName
                }
                runOnUiThread {
                    results.removeAllViews()
                    if (error != null) {
                        results.addView(text("Catalogue check failed: $error", 14f, Color.rgb(255, 170, 150))
                            .apply { setPadding(0, dp(12), 0, dp(12)) })
                    } else if (rows.isEmpty()) {
                        results.addView(text("No iOS $targetMajor IPSW entries were returned for $identifier. This model may not support that iOS generation.", 14f, white)
                            .apply { setPadding(0, dp(12), 0, dp(12)) })
                    } else {
                        val signedCount = rows.count { it.signed }
                        results.addView(text(
                            "${rows.size} matching IPSW entries · $signedCount reported signed · $identifier\nSigning status is catalogue-reported and can change; check IPSW.me again before relying on it.",
                            13f, Color.LTGRAY
                        ).apply { setPadding(0, dp(12), 0, dp(10)) })
                        rows.forEach { row ->
                            val card = LinearLayout(this).apply {
                                orientation = LinearLayout.VERTICAL
                                setPadding(dp(14), dp(12), dp(14), dp(12))
                                background = GradientDrawable().apply {
                                    setColor(Color.rgb(31, 43, 68)); cornerRadius = dp(12).toFloat()
                                }
                            }
                            card.addView(text("iOS ${row.version} · ${row.build}", 16f, white, true))
                            val sizeText = if (row.size > 0) android.text.format.Formatter.formatFileSize(this, row.size) else "Size unavailable"
                            card.addView(text((if (row.signed) "Reported signed" else "Unsigned") + " · $sizeText",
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

        box.addView(text(
            "SCOPE & LIMITS\nThe model list and firmware entries come from the public IPSW.me v4 API. Kestrel shows the iOS 14–27 generation range, then filters the actual firmware history returned for the selected iPhone or iPod. Older and newer generations will only appear where that device has matching firmware. Signed status is a third-party catalogue report, not a live Apple TSS authorization check. This feature does not download inside Kestrel, decrypt, install, or boot iOS.",
            13f, Color.rgb(255, 205, 145)
        ).apply { setPadding(0, dp(18), 0, dp(18)) })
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
