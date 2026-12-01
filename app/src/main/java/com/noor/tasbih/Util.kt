package com.noor.tasbih

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import java.util.Calendar
import java.util.Date

object Util {
    private var tone: ToneGenerator? = null

    @Suppress("DEPRECATION")
    fun vibrate(c: Context, ms: Long) {
        val v = c.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) else v.vibrate(ms)
    }

    fun beep(high: Boolean) {
        try {
            val t = tone ?: ToneGenerator(AudioManager.STREAM_MUSIC, 45).also { tone = it }
            t.startTone(if (high) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP, if (high) 250 else 40)
        } catch (_: Exception) {
            tone?.release()
            tone = null
        }
    }

    fun field(c: Context, hint: String, number: Boolean = false, text: String = ""): EditText =
        EditText(c).apply {
            this.hint = hint
            setText(text)
            if (number) inputType = InputType.TYPE_CLASS_NUMBER
        }

    fun box(c: Context, vararg views: View) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(56, 24, 56, 0)
        views.forEach { addView(it) }
    }

    /** Days until the next occurrence of a birthday, plus that date. */
    fun next(b: Bday): Pair<Int, Date> {
        val t = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val n = Calendar.getInstance().apply { time = t.time; set(t.get(Calendar.YEAR), b.month - 1, b.day) }
        if (n.before(t)) n.add(Calendar.YEAR, 1)
        return Pair(Math.round((n.timeInMillis - t.timeInMillis) / 86400000.0).toInt(), n.time)
    }
}
