package dev.lkz.autoadb

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var step1: TextView
    private lateinit var grantHelp: TextView
    private lateinit var step2: TextView
    private lateinit var pairForm: LinearLayout
    private lateinit var status: TextView
    private lateinit var message: TextView
    private lateinit var pairInputs: List<View>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val port = numberField("Pairing port")
        val code = numberField("Pairing code")
        val pair = Button(this).apply { text = "Pair" }
        pairInputs = listOf(port, code, pair)
        pair.setOnClickListener {
            message.text = "Pairing…"
            thread {
                val result = runCatching {
                    Adb(this).pair("127.0.0.1", port.text.toString().toInt(), code.text.toString())
                }
                runOnUiThread {
                    if (result.isSuccess) AdbJob.schedule(this, AdbJob.NOW)
                    refresh(result.exceptionOrNull()?.let { "Pairing failed: ${it.message}" })
                }
            }
        }

        step1 = text(18f)
        grantHelp = text().apply {
            text = "Run once from a computer:\n\n" +
                "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
        }
        step2 = text(18f)
        val half = { LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) }
        pairForm = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(text().apply {
                text = "In split screen, open Developer options → Wireless debugging → " +
                    "Pair device with pairing code, then enter the port and code here."
            })
            addView(LinearLayout(this@MainActivity).apply {
                addView(port, half())
                addView(code, half())
            })
            addView(pair)
        }
        message = text()
        status = text()
        val statusTitle = text(18f).apply { text = bold("", "Status", "") }

        val pad = (12 * resources.displayMetrics.density).toInt()
        val sections = listOf(
            listOf(statusTitle, status),
            listOf(step1, grantHelp),
            listOf(step2, pairForm, message),
        )
        setContentView(FrameLayout(this).apply {
            fitsSystemWindows = true
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(pad, pad, pad, pad)
                sections.forEach { views ->
                    addView(LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        views.forEach {
                            addView(it)
                            (it.layoutParams as LinearLayout.LayoutParams).bottomMargin = pad / 2
                        }
                    })
                    (getChildAt(childCount - 1).layoutParams as LinearLayout.LayoutParams).bottomMargin = pad * 2
                }
            })
        })
    }

    override fun onResume() {
        super.onResume()
        AdbJob.schedule(this, AdbJob.NOW)
        refresh()
    }

    private fun refresh(error: String? = null) {
        val granted = checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
        step1.text = bold(if (granted) "☑ " else "☐ ", "1. Permission", ": keeps wireless debugging on")
        grantHelp.alpha = if (granted) DISABLED_ALPHA else 1f
        step2.text = bold("… ", "2. Pairing", PAIRING_DESC)
        thread {
            val paired = runCatching { Adb.paired(this) }
            val open = Adb.portOpen()
            val wireless = Settings.Global.getInt(contentResolver, AdbJob.ADB_WIFI, 0) == 1
            runOnUiThread {
                val done = paired.getOrDefault(false)
                step2.text = bold(if (done) "☑ " else "☐ ", "2. Pairing", PAIRING_DESC)
                pairForm.alpha = if (done) DISABLED_ALPHA else 1f
                pairInputs.forEach { it.isEnabled = !done }
                status.text = "Wireless debugging: ${if (wireless) "on" else "off"}\n" +
                    "Port ${Adb.PORT}: ${if (open) "listening" else "not listening"}"
                message.text = error
                    ?: paired.exceptionOrNull()?.let { "Can't check pairing, is wireless debugging on? (${it.message})" }
                    ?: ""
            }
        }
    }

    private fun bold(prefix: String, label: String, rest: String) =
        SpannableString(prefix + label + rest).apply {
            val end = prefix.length + label.length
            setSpan(StyleSpan(Typeface.BOLD), prefix.length, end, 0)
            setSpan(ForegroundColorSpan(Color.BLACK), prefix.length, end, 0)
        }

    private fun text(size: Float = 15f) = TextView(this).apply {
        textSize = size
        setTextIsSelectable(true)
    }

    private fun numberField(hint: String) = EditText(this).apply {
        this.hint = hint
        inputType = InputType.TYPE_CLASS_NUMBER
    }

    private companion object {
        const val DISABLED_ALPHA = 0.4f
        val PAIRING_DESC = ": reopens port ${Adb.PORT} after reboot"
    }
}
