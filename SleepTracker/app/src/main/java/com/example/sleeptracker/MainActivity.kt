package com.example.sleeptracker

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.Chronometer
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var chronometer: Chronometer
    private lateinit var tvSleepStage: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvGoalValue: TextView
    private lateinit var tvHistoryInfo: TextView
    private lateinit var tvQualityScore: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvSleepTip: TextView
    private lateinit var tvLastMood: TextView
    private lateinit var tvLightBreakdown: TextView
    private lateinit var tvDeepBreakdown: TextView
    private lateinit var tvRemBreakdown: TextView
    private lateinit var tvSleepDebt: TextView
    private lateinit var tvTargetBedtime: TextView
    private lateinit var tvBedtimeSuggestion: TextView
    private lateinit var tvInsight: TextView
    
    private lateinit var btnStart: MaterialButton
    private lateinit var btnStop: MaterialButton
    private lateinit var btnReset: MaterialButton
    private lateinit var btnSettings: MaterialButton
    private lateinit var btnClearData: MaterialButton
    private lateinit var btnNap: MaterialButton
    private lateinit var btnSetBedtime: MaterialButton
    
    private lateinit var moodCard: MaterialCardView
    private lateinit var btnMoodRefreshed: MaterialButton
    private lateinit var btnMoodNeutral: MaterialButton
    private lateinit var btnMoodTired: MaterialButton
    private lateinit var tagGroup: ChipGroup
    
    private lateinit var statusIndicator: View
    private lateinit var goalProgress: LinearProgressIndicator

    private var isTracking = false
    private var isNap = false
    private val tips = listOf(
        R.string.tip_consistency,
        R.string.tip_caffeine,
        R.string.tip_screen,
        R.string.tip_cool,
        R.string.tip_exercise
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize Views
        chronometer = findViewById(R.id.chronometer)
        tvSleepStage = findViewById(R.id.tvSleepStage)
        tvSummary = findViewById(R.id.tvSummary)
        tvGoalValue = findViewById(R.id.tvGoalValue)
        tvHistoryInfo = findViewById(R.id.tvHistoryInfo)
        tvQualityScore = findViewById(R.id.tvQualityScore)
        tvStreak = findViewById(R.id.tvStreak)
        tvSleepTip = findViewById(R.id.tvSleepTip)
        tvLastMood = findViewById(R.id.tvLastMood)
        tvLightBreakdown = findViewById(R.id.tvLightBreakdown)
        tvDeepBreakdown = findViewById(R.id.tvDeepBreakdown)
        tvRemBreakdown = findViewById(R.id.tvRemBreakdown)
        tvSleepDebt = findViewById(R.id.tvSleepDebt)
        tvTargetBedtime = findViewById(R.id.tvTargetBedtime)
        tvBedtimeSuggestion = findViewById(R.id.tvBedtimeSuggestion)
        tvInsight = findViewById(R.id.tvInsight)
        
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)
        btnReset = findViewById(R.id.btnReset)
        btnSettings = findViewById(R.id.btnSettings)
        btnClearData = findViewById(R.id.btnClearData)
        btnNap = findViewById(R.id.btnNap)
        btnSetBedtime = findViewById(R.id.btnSetBedtime)
        
        moodCard = findViewById(R.id.moodCard)
        btnMoodRefreshed = findViewById(R.id.mood1)
        btnMoodNeutral = findViewById(R.id.mood2)
        btnMoodTired = findViewById(R.id.mood3)
        tagGroup = findViewById(R.id.tagGroup)
        
        statusIndicator = findViewById(R.id.statusIndicator)
        goalProgress = findViewById(R.id.goalProgress)

        updateSummary()
        updateGoalDisplay()
        showRandomTip()

        btnStart.setOnClickListener { startTracking(false) }
        btnStop.setOnClickListener { stopTracking() }
        btnReset.setOnClickListener { resetTracking() }
        btnSettings.setOnClickListener { showTimePicker(true) }
        btnClearData.setOnClickListener { clearHistory() }
        btnNap.setOnClickListener { startTracking(true) }
        btnSetBedtime.setOnClickListener { showTimePicker(false) }
        
        btnMoodRefreshed.setOnClickListener { saveMood(getString(R.string.mood_refreshed)) }
        btnMoodNeutral.setOnClickListener { saveMood(getString(R.string.mood_neutral)) }
        btnMoodTired.setOnClickListener { saveMood(getString(R.string.mood_tired)) }

        chronometer.onChronometerTickListener = Chronometer.OnChronometerTickListener { chrono ->
            val elapsedMillis = SystemClock.elapsedRealtime() - chrono.base
            updateSleepStage(elapsedMillis)
            updateRealtimeProgress(elapsedMillis)
        }
    }

    private fun saveMood(mood: String) {
        val selectedTags = mutableListOf<String>()
        for (i in 0 until tagGroup.childCount) {
            val chip = tagGroup.getChildAt(i) as Chip
            if (chip.isChecked) {
                selectedTags.add(chip.text.toString())
                chip.isChecked = false
            }
        }

        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("last_mood", mood)
            .putString("last_tags", selectedTags.joinToString(", "))
            .apply()
            
        tvLastMood.text = getString(R.string.last_mood_label, mood)
        moodCard.visibility = View.GONE
        
        shareReport(selectedTags)
    }

    private fun shareReport(tags: List<String> = emptyList()) {
        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        val lastSession = prefs.getLong("last_session", 0)
        val quality = prefs.getInt("last_quality", 0)
        val mood = prefs.getString("last_mood", "Unknown")
        
        val h = lastSession / 3600000
        val m = (lastSession % 3600000) / 60000
        
        val tagsText = if (tags.isNotEmpty()) "\nFactors: ${tags.joinToString(", ")}" else ""
        
        val report = """
            🌙 Sleep Report
            Duration: ${h}h ${m}m
            Quality: $quality%
            Mood: $mood$tagsText
            Streak: ${prefs.getInt("current_streak", 0)} days
            #SleepTracker
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(intent, "Share Sleep Report"))
    }

    private fun showRandomTip() {
        tvSleepTip.setText(tips.random())
    }

    private fun updateSleepStage(elapsedMillis: Long) {
        val minutes = elapsedMillis / (1000 * 60)
        when {
            minutes >= 270 -> setStageUI(R.string.rem_sleep, R.color.stage_rem)
            minutes >= 90 -> setStageUI(R.string.deep_sleep, R.color.stage_deep)
            else -> setStageUI(R.string.light_sleep, R.color.stage_light)
        }
    }

    private fun setStageUI(stageResId: Int, colorResId: Int) {
        tvSleepStage.text = getString(R.string.sleep_stage_label, getString(stageResId))
        statusIndicator.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, colorResId)
        )
    }

    private fun startTracking(isNapSession: Boolean) {
        if (!isTracking) {
            isNap = isNapSession
            chronometer.base = SystemClock.elapsedRealtime()
            chronometer.start()
            isTracking = true
            btnStart.isEnabled = false
            btnStop.isEnabled = true
            moodCard.visibility = View.GONE
            setStageUI(R.string.light_sleep, R.color.stage_light)
            
            if (isNapSession) Toast.makeText(this, "Power Nap Started (Target: 20m)", Toast.LENGTH_SHORT).show()
            
            val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
            prefs.edit().putLong("current_session_start", System.currentTimeMillis()).apply()
        }
    }

    private fun stopTracking() {
        if (isTracking) {
            chronometer.stop()
            isTracking = false
            btnStart.isEnabled = true
            btnStop.isEnabled = false
            moodCard.visibility = View.VISIBLE

            val durationMillis = SystemClock.elapsedRealtime() - chronometer.base
            saveSleepRecord(durationMillis)
            updateSummary()
            showRandomTip()
            
            statusIndicator.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.text_gray)
            )
            tvSleepStage.text = getString(R.string.sleep_stage_label, getString(R.string.no_stage))
            goalProgress.progress = 0
        }
    }

    private fun resetTracking() {
        chronometer.stop()
        chronometer.base = SystemClock.elapsedRealtime()
        isTracking = false
        isNap = false
        btnStart.isEnabled = true
        btnStop.isEnabled = false
        moodCard.visibility = View.GONE
        tvSleepStage.text = getString(R.string.sleep_stage_label, getString(R.string.no_stage))
        statusIndicator.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, R.color.text_gray)
        )
        goalProgress.progress = 0
    }

    private fun clearHistory() {
        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        updateSummary()
        updateGoalDisplay()
        tvQualityScore.text = "--%"
        tvLastMood.text = getString(R.string.last_mood_label, "--")
        Toast.makeText(this, getString(R.string.history_cleared), Toast.LENGTH_SHORT).show()
    }

    private fun showTimePicker(isGoal: Boolean) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePickerDialog = TimePickerDialog(this, { _, selectedHour, selectedMinute ->
            val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
            if (isGoal) {
                val goalMinutes = selectedHour * 60 + selectedMinute
                prefs.edit().putInt("sleep_goal_minutes", goalMinutes).apply()
                updateGoalDisplay()
            } else {
                val bedtime = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
                prefs.edit().putString("target_bedtime", bedtime).apply()
                updateGoalDisplay()
            }
            Toast.makeText(this, "Setting Saved", Toast.LENGTH_SHORT).show()
        }, hour, minute, true)
        timePickerDialog.show()
    }

    private fun updateGoalDisplay() {
        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        val goalMinutes = prefs.getInt("sleep_goal_minutes", 0)
        val bedtime = prefs.getString("target_bedtime", "--:--")
        
        if (goalMinutes > 0) {
            val h = goalMinutes / 60
            val m = goalMinutes % 60
            tvGoalValue.text = getString(R.string.goal_value_template, h, m)
        } else {
            tvGoalValue.text = getString(R.string.not_set)
        }
        
        tvTargetBedtime.text = bedtime
        calculateWakeUpTime(bedtime)
    }

    private fun calculateWakeUpTime(bedtime: String?) {
        if (bedtime == null || bedtime == "--:--") {
            tvBedtimeSuggestion.text = ""
            return
        }
        try {
            val parts = bedtime.split(":")
            val hour = parts[0].toInt()
            val minute = parts[1].toInt()
            
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, hour)
            calendar.set(Calendar.MINUTE, minute)
            
            val format = java.text.SimpleDateFormat("HH:mm", Locale.getDefault())
            
            calendar.add(Calendar.MINUTE, 450) // 7.5 hours
            val time1 = format.format(calendar.time)
            
            calendar.add(Calendar.MINUTE, 90) // 9 hours total
            val time2 = format.format(calendar.time)
            
            tvBedtimeSuggestion.text = getString(R.string.bedtime_suggestion, time1, time2)
        } catch (e: Exception) {
            tvBedtimeSuggestion.text = ""
        }
    }

    private fun updateRealtimeProgress(elapsedMillis: Long) {
        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        val goalMinutes = prefs.getInt("sleep_goal_minutes", 0)
        if (goalMinutes > 0) {
            val elapsedMinutes = (elapsedMillis / (1000 * 60)).toInt()
            val progress = (elapsedMinutes.toFloat() / goalMinutes.toFloat() * 100).toInt()
            goalProgress.setProgress(progress.coerceAtMost(100), true)
        }
    }

    private fun saveSleepRecord(durationMillis: Long) {
        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        val totalDuration = prefs.getLong("total_duration", 0) + durationMillis
        val count = prefs.getInt("record_count", 0) + 1
        
        val goalMinutes = prefs.getInt("sleep_goal_minutes", 480).takeIf { it > 0 } ?: 480
        val actualMinutes = (durationMillis / (1000 * 60)).toInt()
        
        var quality = if (isNap) {
            if (actualMinutes in 15..30) 100 else (100 - Math.abs(20 - actualMinutes) * 5).coerceIn(0, 100)
        } else {
            ((actualMinutes.toFloat() / goalMinutes.toFloat() * 100).toInt()).coerceIn(0, 100)
        }

        val sessionDebt = if (!isNap) (goalMinutes - actualMinutes).toFloat() / 60f else 0f
        val currentDebt = (prefs.getFloat("total_sleep_debt", 0f) + sessionDebt).coerceAtLeast(0f)

        val lastSavedTime = prefs.getLong("last_saved_timestamp", 0)
        var streak = prefs.getInt("current_streak", 0)
        val currentTime = System.currentTimeMillis()
        if (lastSavedTime > 0) {
            val diff = currentTime - lastSavedTime
            if (diff < 2 * 24 * 60 * 60 * 1000L) streak++ else streak = 1
        } else streak = 1

        val deepMillis = if (durationMillis > 90 * 60 * 1000L) durationMillis - 90 * 60 * 1000L else 0L
        val remMillis = if (durationMillis > 270 * 60 * 1000L) durationMillis - 270 * 60 * 1000L else 0L
        val lightMillis = durationMillis - deepMillis - remMillis

        prefs.edit()
            .putLong("total_duration", totalDuration)
            .putInt("record_count", count)
            .putLong("last_session", durationMillis)
            .putInt("last_quality", quality)
            .putInt("current_streak", streak)
            .putLong("last_saved_timestamp", currentTime)
            .putLong("last_light", lightMillis)
            .putLong("last_deep", deepMillis)
            .putLong("last_rem", remMillis)
            .putFloat("total_sleep_debt", currentDebt)
            .apply()

        Toast.makeText(this, getString(R.string.record_saved), Toast.LENGTH_SHORT).show()
        isNap = false
    }

    private fun updateSummary() {
        val prefs = getSharedPreferences("SleepPrefs", Context.MODE_PRIVATE)
        val totalDuration = prefs.getLong("total_duration", 0)
        val count = prefs.getInt("record_count", 0)
        val lastQuality = prefs.getInt("last_quality", 0)
        val streak = prefs.getInt("current_streak", 0)
        val lastMood = prefs.getString("last_mood", "--")
        val debt = prefs.getFloat("total_sleep_debt", 0f)
        val goalMinutes = prefs.getInt("sleep_goal_minutes", 0)
        val lastSession = prefs.getLong("last_session", 0)
        
        val light = prefs.getLong("last_light", 0)
        val deep = prefs.getLong("last_deep", 0)
        val rem = prefs.getLong("last_rem", 0)

        tvHistoryInfo.text = getString(R.string.records_count, count)
        tvStreak.text = getString(R.string.streak_value, streak)
        tvStreak.setTextColor(if (streak >= 3) ContextCompat.getColor(this, R.color.accent_pink) else ContextCompat.getColor(this, R.color.teal_200))
        
        tvQualityScore.text = if (lastQuality > 0) getString(R.string.quality_value, lastQuality) else "--%"
        tvLastMood.text = getString(R.string.last_mood_label, lastMood)
        
        tvSleepDebt.text = if (debt > 0) getString(R.string.debt_value, debt) else getString(R.string.debt_good)

        tvLightBreakdown.text = getString(R.string.light_short, "${light / 60000}m")
        tvDeepBreakdown.text = getString(R.string.deep_short, "${deep / 60000}m")
        tvRemBreakdown.text = getString(R.string.rem_short, "${rem / 60000}m")

        if (count > 0) {
            val avgMillis = totalDuration / count
            val h = avgMillis / 3600000
            val m = (avgMillis % 3600000) / 60000
            tvSummary.text = getString(R.string.avg_sleep_label, String.format(Locale.getDefault(), "%dh %dm", h, m))
            
            val lastMinutes = (lastSession / 60000).toInt()
            if (goalMinutes > 0 && !isNap) {
                tvInsight.text = if (lastMinutes >= goalMinutes) getString(R.string.insight_positive) else getString(R.string.insight_negative)
            }
        } else {
            tvSummary.text = getString(R.string.avg_sleep_label, getString(R.string.no_stage))
            tvInsight.text = ""
        }
    }
}
