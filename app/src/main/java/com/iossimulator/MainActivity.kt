package com.iossimulator

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val versions = listOf("iOS 15", "iOS 16", "iOS 17", "iOS 18", "iOS 26", "iOS 27")
    private var selected = "iOS 18"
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

    private fun showExperimental() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(30), dp(24), dp(24)); setBackgroundColor(Color.rgb(245,247,251)) }
        box.addView(text("Experimental execution", 25f, ink, true))
        box.addView(text("\nStatus: Not available in this build\n\nAndroid cannot natively boot iOS firmware. Real iOS execution would require a compatible virtualization or emulation platform and legally obtained firmware.\n\nThis build provides the visual simulator only. It will not download firmware, bypass Apple security, or claim to run IPA apps.\n\nFuture work: investigate ARM64 virtualization feasibility and document compatible research backends.", 16f, ink))
        box.addView(button("Back") { showHome() }.apply { setPadding(dp(12), dp(12), dp(12), dp(12)) })
        setContentView(box)
    }
}
