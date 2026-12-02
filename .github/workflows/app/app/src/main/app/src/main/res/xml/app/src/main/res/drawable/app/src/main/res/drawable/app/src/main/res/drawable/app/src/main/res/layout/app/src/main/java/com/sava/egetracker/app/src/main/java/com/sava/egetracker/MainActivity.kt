package com.sava.egetracker

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tvStatus: TextView
    private lateinit var etPhysics: EditText
    private lateinit var etMath: EditText
    private lateinit var etRussian: EditText

    private val ticker = object : Runnable {
        override fun run() {
            refreshLive()
            StudyWidgetProvider.updateAllWidgets(this@MainActivity)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0C0D0F"))
            setPadding(56, 80, 56, 56)
        }

        val title = TextView(this).apply {
            text = "ПОДГОТОВКА ЕГЭ • ПРАВКА"
            setTextColor(Color.parseColor("#7C828D"))
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
        }
        root.addView(title)

        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#E88CA8"))
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 28, 0, 40)
        }
        root.addView(tvStatus)

        etPhysics = addSubjectInput(root, "Физика (часы)")
        etMath = addSubjectInput(root, "Профмат (часы)")
        etRussian = addSubjectInput(root, "Русский (часы)")

        val btnSave = Button(this).apply {
            text = "СОХРАНИТЬ ИЗМЕНЕНИЯ"
            setBackgroundColor(Color.parseColor("#ECEEF2"))
            setTextColor(Color.parseColor("#0C0D0F"))
            setTypeface(null, Typeface.BOLD)
            setOnClickListener {
                StudyWidgetProvider.stopCurrent(this@MainActivity)
                val prefs = getSharedPreferences(StudyWidgetProvider.PREFS, MODE_PRIVATE)
                val p = ((etPhysics.text.toString().toDoubleOrNull() ?: 0.0) * 3600000).toLong().coerceAtLeast(0L)
                val m = ((etMath.text.toString().toDoubleOrNull() ?: 0.0) * 3600000).toLong().coerceAtLeast(0L)
                val r = ((etRussian.text.toString().toDoubleOrNull() ?: 0.0) * 3600000).toLong().coerceAtLeast(0L)
                prefs.edit()
                    .putLong("physics_ms", p)
                    .putLong("math_ms", m)
                    .putLong("russian_ms", r)
                    .apply()
                StudyWidgetProvider.updateAllWidgets(this@MainActivity)
                loadFields()
                refreshLive()
            }
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 40 }
        root.addView(btnSave, lp)

        setContentView(root)
        loadFields()
    }

    private fun addSubjectInput(parent: LinearLayout, label: String): EditText {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 18, 0, 18)
        }
        val tv = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#ECEEF2"))
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.parseColor("#ECEEF2"))
            setBackgroundColor(Color.parseColor("#14161A"))
            setPadding(28, 20, 28, 20)
            gravity = Gravity.END
            minWidth = 220
        }
        row.addView(tv)
        row.addView(et)
        parent.addView(row)
        return et
    }

    private fun loadFields() {
        etPhysics.setText(String.format(Locale.US, "%.1f", StudyWidgetProvider.getElapsedMs(this, "physics") / 3600000.0))
        etMath.setText(String.format(Locale.US, "%.1f", StudyWidgetProvider.getElapsedMs(this, "math") / 3600000.0))
        etRussian.setText(String.format(Locale.US, "%.1f", StudyWidgetProvider.getElapsedMs(this, "russian") / 3600000.0))
    }

    private fun refreshLive() {
        val prefs = getSharedPreferences(StudyWidgetProvider.PREFS, MODE_PRIVATE)
        val active = prefs.getString("active_subject", null)
        val name = when (active) {
            "physics" -> "Физика"
            "math" -> "Профмат"
            "russian" -> "Русский"
            else -> null
        }
        tvStatus.text = if (name != null) "Идёт таймер: $name" else "Таймер на паузе"
    }

    override fun onResume() {
        super.onResume()
        loadFields()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
        StudyWidgetProvider.updateAllWidgets(this)
    }
}
