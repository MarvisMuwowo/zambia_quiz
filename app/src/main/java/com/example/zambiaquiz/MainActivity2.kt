package com.example.zambiaquiz

import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import android.os.CountDownTimer
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import androidx.core.graphics.toColorInt

class MainActivity2 : AppCompatActivity() {

    // ─ Quiz state
    private lateinit var questions : List<JSONObject>
    private var currentIndex       = 0
    private var score              = 0
    private var answered           = false
    private var ttsEnabled         = false
    private lateinit var level     : String

    //  TTS
    private lateinit var tts    : TextToSpeech
    private var ttsReady        = false

    // ── Sound pool
    private lateinit var soundPool  : SoundPool
    private var soundCorrect        = 0
    private var soundWrong          = 0
    private var soundGameOver       = 0
    private var soundTimeout        = 0
    private var soundsLoaded        = false

    //  Timer
    private var countDownTimer   : CountDownTimer? = null
    // Timer length per level (seconds)
    private val timerForLevel    get() = when (level) {
        "easy"   -> 30L
        "medium" -> 20L
        else     -> 12L   // hard
    }
    // Delay before auto-advancing after timeout so user sees correct answer
    private val autoAdvanceMs    = 2500L

    //  Views
    private lateinit var txtCategory  : TextView
    private lateinit var txtLevelBadge: TextView
    private lateinit var txtProgress  : TextView
    private lateinit var txtScore     : TextView
    private lateinit var txtQuestion  : TextView
    private lateinit var txtTimer     : TextView
    private lateinit var progressBar  : ProgressBar
    private lateinit var btnA         : Button
    private lateinit var btnB         : Button
    private lateinit var btnC         : Button
    private lateinit var btnD         : Button
    private lateinit var btnNext      : Button
    private lateinit var optionBtns   : List<Button>

    // ── Colours
    private val colDefault   = "#1E3A5F".toColorInt()
    private val colCorrect   = "#2E7D32".toColorInt()
    private val colWrong     = "#C62828".toColorInt()
    private val colTimerLow  = Color.parseColor("#C62828")
    private val colTimerOk   = "#F5A623".toColorInt()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main2)

        val category  = intent.getStringExtra("CATEGORY") ?: "History"
        level         = intent.getStringExtra("LEVEL")    ?: "easy"
        ttsEnabled    = intent.getBooleanExtra("TTS_ON", false)

        // Wire views
        txtCategory   = findViewById(R.id.txtCategory)
        txtLevelBadge = findViewById(R.id.txtLevelBadge)
        txtProgress   = findViewById(R.id.txtProgress)
        txtScore      = findViewById(R.id.txtScore)
        txtQuestion   = findViewById(R.id.txtQuestion)
        txtTimer      = findViewById(R.id.txtTimer)
        progressBar   = findViewById(R.id.progressBar)
        btnA          = findViewById(R.id.btnA)
        btnB          = findViewById(R.id.btnB)
        btnC          = findViewById(R.id.btnC)
        btnD          = findViewById(R.id.btnD)
        btnNext       = findViewById(R.id.btnNext)
        optionBtns    = listOf(btnA, btnB, btnC, btnD)



        txtCategory.text   = category
        txtLevelBadge.text = level.uppercase()
        // Badge colour per level
        txtLevelBadge.backgroundTintList =
            android.content.res.ColorStateList.valueOf(
                when (level) {
                    "easy"   -> Color.parseColor("#1B4332")
                    "medium" -> Color.parseColor("#7B4F00")
                    else     -> Color.parseColor("#7B1A1A")
                }
            )
        progressBar.max = 20

        //  Init SoundPool
        val audioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(audioAttr)
            .build()
        soundPool.setOnLoadCompleteListener { _, _, _ -> soundsLoaded = true }

        soundCorrect  = soundPool.load(this, R.raw.correct,  1)
        soundWrong    = soundPool.load(this, R.raw.wrong,    1)
        soundGameOver = soundPool.load(this, R.raw.gameover, 1)
        soundTimeout  = soundPool.load(this, R.raw.timeout,  1)

        // Init TTS (only if user switched it on)
        if (ttsEnabled) {
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts.setLanguage(Locale.UK)
                    if (result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        tts.setSpeechRate(0.9f)
                        ttsReady = true
                        // Speak the first question now that engine is ready
                        if (::questions.isInitialized && questions.isNotEmpty()) {
                            speak(questions[currentIndex].getString("question"))
                        }
                    }
                }
            }
        }

        //  Load questions
        questions = loadQuestions(category, level).shuffled().take(20)
        if (questions.isEmpty()) {
            Toast.makeText(
                this,
                "No $level questions for $category. Try another level.",
                Toast.LENGTH_LONG
            ).show()
            finish(); return
        }

        showQuestion()

        // Option buttons
        optionBtns.forEach { btn ->
            btn.setOnClickListener { if (!answered) handleAnswer(btn) }
        }

        // Next button
        btnNext.setOnClickListener { advanceToNext() }
    }


    override fun onDestroy() {
        countDownTimer?.cancel()
        soundPool.release()
        if (ttsEnabled && ::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }

    // Render current question
    private fun showQuestion() {
        val q       = questions[currentIndex]
        val options = q.getJSONArray("options")

        txtProgress.text     = "Q ${currentIndex + 1} / ${questions.size}"
        txtScore.text        = "Score: $score"
        txtQuestion.text     = q.getString("question")
        progressBar.progress = currentIndex + 1

        optionBtns.forEachIndexed { i, btn -> btn.text = options.getString(i) }
        btnNext.visibility = View.INVISIBLE

        if (ttsEnabled && ttsReady) speak(q.getString("question"))

        startTimer()
    }

    // ── Countdown timer ──
    private fun startTimer() {
        countDownTimer?.cancel()
        val totalMs = timerForLevel * 1000

        countDownTimer = object : CountDownTimer(totalMs, 1000) {

            override fun onTick(millisRemaining: Long) {
                val secs = millisRemaining / 1000
                txtTimer.text = "⏱ ${secs}s"
                txtTimer.setTextColor(if (secs <= 5) colTimerLow else colTimerOk)
            }

            override fun onFinish() {
                if (answered) return
                // ── QUIZ ENDS when timer hits 0 with no answer ────────────────
                txtTimer.text = "⏱ Time's up!"
                txtTimer.setTextColor(colTimerLow)

                playSound(soundTimeout)

                // Reveal correct answer
                val correct = questions[currentIndex].getString("answer")
                optionBtns.firstOrNull { it.text == correct }
                    ?.let { tintButton(it, colCorrect) }
                disableOptions()
                answered = true

                // Show game-over sound after a short pause then end quiz
                txtTimer.postDelayed({
                    playSound(soundGameOver)
                }, 600)

                // Auto-advance after delay — goes to results
                txtTimer.postDelayed({
                    goToResults(timedOut = true)
                }, autoAdvanceMs)
            }
        }.start()
    }

    // ── User tapped an answer
    private fun handleAnswer(tapped: Button) {
        answered = true
        countDownTimer?.cancel()
        if (ttsEnabled && ttsReady) tts.stop()

        val correct = questions[currentIndex].getString("answer")

        if (tapped.text.toString() == correct) {
            tintButton(tapped, colCorrect)
            playSound(soundCorrect)
            score++
        } else {
            tintButton(tapped, colWrong)
            playSound(soundWrong)
            optionBtns.firstOrNull { it.text == correct }
                ?.let { tintButton(it, colCorrect) }
        }

        disableOptions()
        revealNextButton()
    }

    // ── Advance to next question or results ───────────────────────────────────
    private fun advanceToNext() {
        countDownTimer?.cancel()
        currentIndex++
        if (currentIndex < questions.size) {
            answered = false
            resetButtons()
            showQuestion()
        } else {
            goToResults(timedOut = false)
        }
    }

    // ── Helpers
    private fun tintButton(btn: Button, colour: Int) {
        btn.backgroundTintList =
            android.content.res.ColorStateList.valueOf(colour)
    }

    private fun disableOptions() = optionBtns.forEach { it.isEnabled = false }

    private fun resetButtons() {
        optionBtns.forEach {
            it.isEnabled = true
            tintButton(it, colDefault)
            it.setTextColor(Color.WHITE)
        }
    }

    private fun revealNextButton() {
        btnNext.visibility = View.VISIBLE
        btnNext.text =
            if (currentIndex == questions.size - 1) "See Results" else "Next →"
    }

    private fun playSound(soundId: Int) {
        if (soundsLoaded) soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
    }

    private fun speak(text: String) {
        if (ttsEnabled && ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    // Load & filter questions
    private fun loadQuestions(category: String, level: String): List<JSONObject> {
        return try {
            val json = assets.open("questions.json")
                .bufferedReader().use { it.readText() }
            val arr  = JSONArray(json)
            (0 until arr.length())
                .map    { arr.getJSONObject(it) }
                .filter {
                    it.getString("category").equals(category, ignoreCase = true) &&
                            it.optString("difficulty", "easy").equals(level, ignoreCase = true)
                }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    //  Navigate to results
    private fun goToResults(timedOut: Boolean) {
        startActivity(
            Intent(this, MainActivity3::class.java).apply {
                putExtra("SCORE",      score)
                putExtra("TOTAL",      if (timedOut) currentIndex + 1 else questions.size)
                putExtra("CATEGORY",   questions[0].getString("category"))
                putExtra("LEVEL",      level)
                putExtra("TIMED_OUT",  timedOut)
            }
        )
        finish()



    }
}