package com.example.zambiaquiz

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity3 : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main3)

        //  Read extras from MainActivity2
        val score     = intent.getIntExtra("SCORE",     0)
        val total     = intent.getIntExtra("TOTAL",     20)
        val category  = intent.getStringExtra("CATEGORY") ?: "Quiz"
        val level     = intent.getStringExtra("LEVEL")    ?: "easy"
        val timedOut  = intent.getBooleanExtra("TIMED_OUT", false)

        // Wire views
        val txtTrophy        = findViewById<TextView>(R.id.txtTrophy)
        val txtComplete      = findViewById<TextView>(R.id.txtComplete)
        val txtCategoryResult= findViewById<TextView>(R.id.txtCategoryResult)
        val txtResult        = findViewById<TextView>(R.id.txtResult)
        val txtPercent       = findViewById<TextView>(R.id.txtPercent)
        val txtCorrectCount  = findViewById<TextView>(R.id.txtCorrectCount)
        val txtWrongCount    = findViewById<TextView>(R.id.txtWrongCount)
        val txtGrade         = findViewById<TextView>(R.id.txtGrade)
        val btnRestart       = findViewById<Button>(R.id.btnRestart)
        val btnHome          = findViewById<Button>(R.id.btnHome)
        val btnExit          = findViewById<Button>(R.id.btnExit)

        // ── Calculate stats
        val wrong   = total - score
        val percent = if (total > 0) (score * 100) / total else 0

        // Populate
        txtCategoryResult.text = "$category  •  ${level.replaceFirstChar { it.uppercase() }}"
        txtResult.text         = "$score / $total"
        txtPercent.text        = "$percent%"
        txtCorrectCount.text   = "$score"
        txtWrongCount.text     = "$wrong"

        // If the quiz ended because time ran out on a question
        if (timedOut) {
            txtComplete.text = "Quiz Ended!"
            txtTrophy.text   = "\uD83D\uDEA8"   // 🚨
            txtGrade.text    = "You ran out of time on question ${total}. Better luck next time!"
            txtGrade.setTextColor(Color.parseColor("#C62828"))
        } else {
            val (trophy, message, colour) = when {
                percent >= 90 -> Triple("🏆", "Outstanding! You're a Zambia expert!", "#F5A623")
                percent >= 75 -> Triple("🥇", "Excellent work! Well done!", "#F5A623")
                percent >= 60 -> Triple("🥈", "Good job! Keep it up!", "#FFFFFF")
                percent >= 40 -> Triple("🥉", "Not bad — keep practising!", "#AAAAAA")
                else          -> Triple("📚", "Keep studying — you'll get there!", "#C62828")
            }
            txtTrophy.text = trophy
            txtGrade.text  = message
            txtGrade.setTextColor(Color.parseColor(colour))
        }

        // ── Play Again — same category + level
        btnRestart.setOnClickListener {
            startActivity(
                Intent(this, MainActivity2::class.java).apply {
                    putExtra("CATEGORY", category)
                    putExtra("LEVEL",    level)
                    putExtra("TTS_ON",   false)
                }
            )
            finish()
        }

        // Home — back to welcome screen
        btnHome.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
            finish()
        }

        // Exit — close the app
        btnExit.setOnClickListener {
            finishAffinity()
        }
    }
}