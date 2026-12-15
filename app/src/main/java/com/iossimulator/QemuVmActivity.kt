package com.iossimulator

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.os.StatFs
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.widget.*
import java.io.File

class QemuVmActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("kestrel_qemu_vm", MODE_PRIVATE) }
    private val kernelRequest = 821
    private val initrdRequest = 822
    private var pendingKind = ""

    private val white = Color.WHITE
    private val muted = Color.LTGRAY
    private val blue = Color.rgb(105, 190, 255)
    private lateinit var details: TextView
    private lateinit var memorySpinner: Spinner
    private lateinit var memoryInfo: TextView
    private lateinit var runtimeLog: TextView
    @Volatile private var qemuProcess: Process? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 20, 36)
        window.navigationBarColor = Color.rgb(12, 20, 36)
        render()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun label(value: String, size: Float = 14f, color: Int = white, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
        }

    private fun panel(view: View) {
        view.setPadding(dp(14), dp(13), dp(14), dp(13))
        view.background = GradientDrawable().apply {
            setColor(Color.rgb(27, 33, 43))
            setStroke(dp(1), Color.rgb(52, 63, 79))
            cornerRadius = dp(9).toFloat()
        }
    }

    private fun action(title: String, callback: () -> Unit) =
        label(title, 15f, white, true).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
            background = GradientDrawable().apply {
                setColor(Color.rgb(35, 43, 58))
                setStroke(dp(1), Color.rgb(65, 77, 96))
                cornerRadius = dp(8).toFloat()
            }
            setOnClickListener { callback() }
        }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(24))
            setBackgroundColor(Color.rgb(16, 20, 27))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)

        root.addView(label("KESTREL / QEMU", 12f, blue, true))
        root.addView(label("ARM64 virtual machine", 25f, white, true).apply {
            setPadding(0, dp(5), 0, dp(5))
        })
        root.addView(label(
            "Boot the bundled ARM64 Linux test guest first. This validates QEMU on Android; it is not an iPhone machine or iOS emulator.",
            13f, muted
        ).apply { setPadding(0, 0, 0, dp(18)) })

        root.addView(label("GUEST KERNEL (OPTIONAL OVERRIDE)", 11f, blue, true))
        root.addView(action("Choose Linux kernel image") { chooseFile("kernel") }.apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
        })
        root.addView(label(kernelDescription(), 12f, muted).apply {
            setPadding(0, dp(6), 0, dp(14))
        })

        root.addView(label("INITRAMFS (OPTIONAL)", 11f, blue, true))
        root.addView(action("Choose initramfs image") { chooseFile("initrd") }.apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
        })
        root.addView(label(initrdDescription(), 12f, muted).apply {
            setPadding(0, dp(6), 0, dp(16))
        })

        root.addView(label("GUEST MEMORY", 11f, blue, true))
        memorySpinner = Spinner(this)
        val memoryChoices = listOf("Auto (recommended)", "128 MB", "256 MB", "384 MB", "512 MB")
        memorySpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, memoryChoices
        )
        val savedMode = prefs.getString("memory_mode", "auto")
        val savedMemory = prefs.getInt("memory_mb", 256)
        val selectedIndex = if (savedMode == "manual") {
            listOf(128, 256, 384, 512).indexOf(savedMemory).let { if (it >= 0) it + 1 else 0 }
        } else 0
        memorySpinner.setSelection(selectedIndex)
        memoryInfo = label(memoryRecommendation(), 12f, muted)
        root.addView(memorySpinner)
        root.addView(memoryInfo.apply { setPadding(0, dp(6), 0, 0) })
        memorySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                memoryInfo.text = if (position == 0) memoryRecommendation()
                    else "Manual guest RAM: ${listOf(128, 256, 384, 512)[position - 1]} MB"
            }
        }

        root.addView(label("FIRST iPHONE RESEARCH TARGET", 11f, blue, true).apply {
            setPadding(0, dp(16), 0, dp(6))
        })
        val target = label(
            "iPhone 11 · iPhone12,1 · A13 Bionic\nInitial compatibility research target only. The iPhone SoC, boot chain, device tree, security hardware and drivers are NOT emulated yet.",
            13f, Color.rgb(255, 205, 145)
        )
        panel(target)
        root.addView(target)

        root.addView(label("MACHINE PROFILE", 11f, blue, true).apply {
            setPadding(0, dp(16), 0, dp(6))
        })
        val profile = label(
            "Machine: QEMU virt\nGuest CPU: generic AArch64\nCPU cores: 1\nDisplay: serial console (planned)",
            14f, white
        )
        panel(profile)
        root.addView(profile)

        root.addView(action("Save VM profile") {
            val auto = memorySpinner.selectedItemPosition == 0
            val memory = if (auto) recommendedGuestRamMb() else
                listOf(128, 256, 384, 512)[memorySpinner.selectedItemPosition - 1]
            prefs.edit()
                .putString("memory_mode", if (auto) "auto" else "manual")
                .putInt("memory_mb", memory)
                .apply()
            details.text = "Saved profile: QEMU virt · AArch64 · 1 CPU · $memory MB" +
                if (auto) " (auto-selected from current available RAM)" else " (manual)"
            Toast.makeText(this, "VM profile saved", Toast.LENGTH_SHORT).show()
        }.apply { setPadding(dp(14), dp(12), dp(14), dp(12)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })

        details = label(runtimeReport(), 13f, muted)
        panel(details)
        root.addView(details, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(12)
        })
        runtimeLog = label("VM console is idle.", 12f, Color.rgb(190, 210, 230)).apply {
            maxLines = 24
            setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        panel(runtimeLog)
        root.addView(runtimeLog, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        root.addView(action("Check QEMU runtime") {
            details.text = runtimeReport()
        }.apply { setPadding(dp(14), dp(12), dp(14), dp(12)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        root.addView(action("Start virtual machine") { startVirtualMachine() }
            .apply { setPadding(dp(14), dp(12), dp(14), dp(12)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        root.addView(action("Stop virtual machine") { stopVirtualMachine() }
            .apply { setPadding(dp(14), dp(12), dp(14), dp(12)) },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        val warning = label(
            "CURRENT BUILD LIMITS\nThis APK includes QEMU and a bundled ARM64 Linux test guest. Starting it attempts a real generic QEMU virt boot; success must still be verified on your Android device. This is not iPhone hardware emulation and does not boot IPSW, XNU, iOS, or IPA apps. Do not select an IPSW as a Linux kernel.",
            13f, Color.rgb(255, 205, 145)
        )
        panel(warning)
        root.addView(warning, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(18)
        })
        root.addView(action("Back to Kestrel") { finish() },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
    }

    private fun appendConsole(message: String) {
        runOnUiThread { runtimeLog.text = (runtimeLog.text.toString() + "\n" + message).takeLast(12000) }
    }

    private fun copyGuestAsset(assetName: String, fileName: String): File {
        val destination = File(filesDir, fileName)
        assets.open("qemu/$assetName").use { source ->
            destination.outputStream().use { sink -> source.copyTo(sink) }
        }
        if (!destination.isFile || destination.length() == 0L) {
            throw IllegalStateException("Bundled guest asset $assetName is missing or empty.")
        }
        return destination
    }

    private fun copyGuestDocument(uriText: String, fileName: String): File {
        val destination = File(filesDir, fileName)
        val input = contentResolver.openInputStream(Uri.parse(uriText))
            ?: throw IllegalStateException("Cannot open selected guest image.")
        input.use { source -> destination.outputStream().use { sink -> source.copyTo(sink) } }
        if (!destination.isFile || destination.length() == 0L) throw IllegalStateException("Guest image is empty.")
        return destination
    }

    private fun startVirtualMachine() {
        if (qemuProcess?.isAlive == true) { details.text = "A QEMU guest is already running."; return }
        if (!Build.SUPPORTED_ABIS.contains("arm64-v8a")) { details.text = "This runtime requires arm64-v8a."; return }
        val launcher = File(applicationInfo.nativeLibraryDir, "libpodroid-launcher.so")
        val qemu = File(applicationInfo.nativeLibraryDir, "libqemu-system-aarch64.so")
        val slirp = File(applicationInfo.nativeLibraryDir, "libslirp.so")
        if (!launcher.isFile || !qemu.isFile || !slirp.isFile) { details.text = "QEMU runtime is missing from this APK."; return }
        val kernelUri = prefs.getString("kernel_uri", null)
        val memoryMb = if (memorySpinner.selectedItemPosition == 0) recommendedGuestRamMb() else listOf(128, 256, 384, 512)[memorySpinner.selectedItemPosition - 1]
        runtimeLog.text = "Preparing guest files and starting QEMU…"
        details.text = "QEMU startup requested · AArch64 virt · " + memoryMb + " MB RAM"
        Thread {
            try {
                val kernel = if (kernelUri.isNullOrBlank()) {
                    copyGuestAsset("vmlinuz-virt", "kestrel-guest-kernel")
                } else {
                    copyGuestDocument(kernelUri, "kestrel-guest-kernel")
                }
                val initrdUri = prefs.getString("initrd_uri", null)
                val initrd = if (initrdUri.isNullOrBlank()) {
                    copyGuestAsset("initrd.img", "kestrel-guest-initramfs")
                } else {
                    copyGuestDocument(initrdUri, "kestrel-guest-initramfs")
                }
                val command = mutableListOf(
                    launcher.absolutePath, qemu.absolutePath, "-machine", "virt",
                    "-accel", "tcg,thread=single", "-cpu", "cortex-a57", "-smp", "1",
                    "-m", memoryMb.toString() + "M", "-display", "none", "-serial", "stdio",
                    "-monitor", "none", "-kernel", kernel.absolutePath,
                    "-append", "console=ttyAMA0,115200 panic=-1"
                )
                command.addAll(listOf("-initrd", initrd.absolutePath))
                val process = ProcessBuilder(command).directory(filesDir).redirectErrorStream(true).start()
                qemuProcess = process
                appendConsole("QEMU process started. Waiting for serial output…")
                process.inputStream.bufferedReader().useLines { lines -> lines.forEach { appendConsole(it) } }
                val exitCode = process.waitFor()
                qemuProcess = null
                appendConsole("QEMU exited with code " + exitCode + ".")
                runOnUiThread { details.text = "QEMU stopped · exit code " + exitCode }
            } catch (error: Exception) {
                qemuProcess = null
                appendConsole("QEMU launch failed: " + (error.message ?: error.javaClass.simpleName))
                runOnUiThread { details.text = "QEMU could not start. See console output." }
            }
        }.start()
    }

    private fun stopVirtualMachine() {
        val process = qemuProcess
        if (process == null || !process.isAlive) { details.text = "No QEMU guest is running."; return }
        process.destroy()
        Thread {
            try { if (!process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) process.destroyForcibly() }
            catch (_: InterruptedException) { process.destroyForcibly(); Thread.currentThread().interrupt() }
        }.start()
        details.text = "Stop requested for QEMU guest."
        appendConsole("Stop requested.")
    }

    override fun onDestroy() { qemuProcess?.destroy(); super.onDestroy() }

    private fun chooseFile(kind: String) {
        pendingKind = kind
        val request = if (kind == "kernel") kernelRequest else initrdRequest
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, request)
    }

    private fun displayName(uri: Uri): String {
        var name = uri.lastPathSegment ?: "Selected file"
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = it.getString(index) ?: name
            }
        }
        return name
    }

    private fun kernelDescription(): String =
        prefs.getString("kernel_name", null) ?: "Bundled ARM64 Linux kernel will be used"

    private fun initrdDescription(): String =
        prefs.getString("initrd_name", null) ?: "Bundled Linux initramfs will be used"

    private fun recommendedGuestRamMb(): Int {
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        val info = android.app.ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        // Keep at least 768 MiB available to Android, then use a conservative,
        // capped guest allocation. This is a one-time estimate, not live resizing.
        val usableMb = ((info.availMem / (1024L * 1024L)) - 768L).coerceAtLeast(0L)
        return when {
            usableMb >= 512L -> 512
            usableMb >= 384L -> 384
            usableMb >= 256L -> 256
            else -> 128
        }
    }

    private fun memoryRecommendation(): String {
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        val info = android.app.ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        val availableMb = info.availMem / (1024L * 1024L)
        return "Available system RAM: about $availableMb MB · Auto guest allocation: ${recommendedGuestRamMb()} MB (keeps an Android memory reserve)"
    }

    private fun runtimeReport(): String {
        val nativeDir = File(applicationInfo.nativeLibraryDir)
        val engine = File(nativeDir, "libqemu-system-aarch64.so")
        val abi = Build.SUPPORTED_ABIS.joinToString()
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        val memoryClass = manager.memoryClass
        val memory = android.app.ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        val storage = StatFs(filesDir.absolutePath)
        val freeStorageMb = storage.availableBytes / (1024L * 1024L)
        val cpuLines = try {
            File("/proc/cpuinfo").readLines()
                .filter { it.startsWith("Hardware") || it.startsWith("model name") || it.startsWith("Processor") }
                .distinct()
                .take(3)
                .joinToString("\n")
                .ifBlank { "CPU details: not exposed by Android" }
        } catch (_: Exception) {
            "CPU details: not readable"
        }
        val soc = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else "not exposed by this Android version"
        return "ANDROID HOST\nModel: ${Build.MODEL}\nManufacturer: ${Build.MANUFACTURER}\nSoC: $soc\nHardware: ${Build.HARDWARE}\nABI: $abi\nCPU cores exposed: ${Runtime.getRuntime().availableProcessors()}\n$cpuLines\nApp memory class: $memoryClass MB\nAvailable RAM: ${memory.availMem / (1024L * 1024L)} MB\nFree app-storage volume: $freeStorageMb MB\n${memoryRecommendation()}\n\niPHONE RESEARCH TARGET\niPhone 11 (iPhone12,1), A13 Bionic — research profile only; no iPhone hardware model exists in this build.\n\n" +
            if (engine.exists()) {
                if (File(nativeDir, "libpodroid-launcher.so").exists() && File(nativeDir, "libslirp.so").exists()) "QEMU engine, launcher, networking library and bundled Linux guest are present. Ready for an on-device boot test." else "QEMU runtime is incomplete: required libraries are missing."
            } else {
                "QEMU runtime: NOT FOUND in this APK."
            }
    }

    @Deprecated("Deprecated in Android API; retained for document-picker compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val kind = when (requestCode) {
            kernelRequest -> "kernel"
            initrdRequest -> "initrd"
            else -> return
        }
        val uri = data.data!!
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {}
        val name = displayName(uri)
        prefs.edit()
            .putString("${kind}_uri", uri.toString())
            .putString("${kind}_name", name)
            .apply()
        render()
        Toast.makeText(this, "$name selected", Toast.LENGTH_SHORT).show()
    }
}
