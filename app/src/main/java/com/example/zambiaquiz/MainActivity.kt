package com.example.zambiaquiz

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var selectedCategory : String? = null
    private var selectedLevel    : String? = null

    //  Colours
    private val colSelected   = Color.parseColor("#F5A623")
    private val colUnselected = Color.parseColor("#1E3A5F")
    private val colEasyOn     = Color.parseColor("#2E7D32")
    private val colMediumOn   = Color.parseColor("#F59F00")
    private val colHardOn     = Color.parseColor("#C62828")
    private val colEasyOff    = Color.parseColor("#1B4332")
    private val colMediumOff  = Color.parseColor("#7B4F00")
    private val colHardOff    = Color.parseColor("#7B1A1A")
    private val colTextDark   = Color.parseColor("#0D1B2A")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnHistory  = findViewById<Button>(R.id.btnHistory)
        val btnGeography= findViewById<Button>(R.id.btnGeography)
        val btnCulture  = findViewById<Button>(R.id.btnCulture)
        val btnEasy     = findViewById<Button>(R.id.btnEasy)
        val btnMedium   = findViewById<Button>(R.id.btnMedium)
        val btnHard     = findViewById<Button>(R.id.btnHard)
        val btnStart    = findViewById<Button>(R.id.btnStart)
        val txtSel      = findViewById<TextView>(R.id.txtSelectedCategory)
        val switchTTS   = findViewById<Switch>(R.id.switchTTS)

        val catBtns   = listOf(btnHistory, btnGeography, btnCulture)
        val levelBtns = listOf(btnEasy, btnMedium, btnHard)

        //  Category buttons
        btnHistory.setOnClickListener {
            selectCategory("History", btnHistory, catBtns, txtSel, btnStart)
        }
        btnGeography.setOnClickListener {
            selectCategory("Geography", btnGeography, catBtns, txtSel, btnStart)
        }
        btnCulture.setOnClickListener {
            selectCategory("Culture", btnCulture, catBtns, txtSel, btnStart)
        }

        // ── Level buttons ─────────────────────────────────────────────────────
        btnEasy.setOnClickListener {
            selectLevel("easy", btnEasy, levelBtns, txtSel, btnStart)
        }
        btnMedium.setOnClickListener {
            selectLevel("medium", btnMedium, levelBtns, txtSel, btnStart)
        }
        btnHard.setOnClickListener {
            selectLevel("hard", btnHard, levelBtns, txtSel, btnStart)
        }

        //  Start
        btnStart.setOnClickListener {
            val cat   = selectedCategory ?: return@setOnClickListener
            val level = selectedLevel    ?: return@setOnClickListener
            startActivity(
                Intent(this, MainActivity2::class.java).apply {
                    putExtra("CATEGORY", cat)
                    putExtra("LEVEL",    level)
                    putExtra("TTS_ON",   switchTTS.isChecked)
                }
            )
        }
    }

    // ── Helpers
    private fun selectCategory(
        cat      : String,
        selected : Button,
        all      : List<Button>,
        label    : TextView,
        startBtn : Button
    ) {
        all.forEach {
            it.backgroundTintList = ColorStateList.valueOf(colUnselected)
            it.setTextColor(Color.WHITE)
        }
        selected.backgroundTintList = ColorStateList.valueOf(colSelected)
        selected.setTextColor(colTextDark)
        selectedCategory = cat
        updateLabel(label, startBtn)
    }

    private fun selectLevel(
        level    : String,
        selected : Button,
        all      : List<Button>,
        label    : TextView,
        startBtn : Button
    ) {
        // Reset all level buttons to their off colors
        val offColours = mapOf(
            R.id.btnEasy   to colEasyOff,
            R.id.btnMedium to colMediumOff,
            R.id.btnHard   to colHardOff
        )
        all.forEach { btn ->
            btn.backgroundTintList =
                ColorStateList.valueOf(offColours[btn.id] ?: colUnselected)
            btn.setTextColor(Color.WHITE)
        }
        // Highlight chosen level
        val onColour = when (level) {
            "easy"   -> colEasyOn
            "medium" -> colMediumOn
            else     -> colHardOn
        }
        selected.backgroundTintList = ColorStateList.valueOf(onColour)
        selectedLevel = level
        updateLabel(label, startBtn)
    }

    private fun updateLabel(label: TextView, startBtn: Button) {
        val cat   = selectedCategory ?: "?"
        val level = selectedLevel    ?: "?"
        if (selectedCategory != null && selectedLevel != null) {
            label.text = "Ready: $cat • ${level.replaceFirstChar { it.uppercase() }}"
            label.setTextColor(Color.parseColor("#F5A623"))
            startBtn.isEnabled = true
            startBtn.alpha = 1.0f
        } else {
            label.text = buildString {
                append(if (selectedCategory != null) selectedCategory else "No category")
                append("  |  ")
                append(if (selectedLevel != null) selectedLevel else "No level")
                append(" selected")
            }
            label.setTextColor(Color.parseColor("#AAAAAA"))
        }
    }
}