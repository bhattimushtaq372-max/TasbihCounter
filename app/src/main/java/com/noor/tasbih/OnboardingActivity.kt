package com.noor.tasbih

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.intuit.sdp.R as SdpR
import com.noor.tasbih.databinding.ActivityOnboardingBinding

class OnboardingActivity : AppCompatActivity() {
    private data class Page(val firstLine: Int, val goldLine: Int, val description: Int, val illustration: Int)

    private val pages = arrayOf(
        Page(R.string.onboarding_create_title, R.string.onboarding_tasbih_title, R.string.onboarding_create_description, R.drawable.onboarding_1),
        Page(R.string.onboarding_dates_title, R.string.onboarding_days_title, R.string.onboarding_dates_description, R.drawable.onboarding_2),
        Page(R.string.onboarding_birthday_title, R.string.onboarding_birthday_gold_title, R.string.onboarding_birthday_description, R.drawable.onboarding_3)
    )
    private var i = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        fun show() {
            val p = pages[i]
            val firstLine = getString(p.firstLine)
            val title = "$firstLine\n${getString(p.goldLine)}"
            binding.ivIllustration.setImageResource(p.illustration)
            binding.tvTitle.text = SpannableString(title).apply {
                setSpan(ForegroundColorSpan(Color.WHITE), 0, firstLine.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(getColor(R.color.gold)), firstLine.length + 1, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            binding.tvDesc.setText(p.description)
            binding.indicatorContainer.removeAllViews()
            pages.indices.forEach { index ->
                val active = index == i
                val dot = View(this).apply {
                    setBackgroundResource(if (active) R.drawable.onboarding_dot_active else R.drawable.onboarding_dot_inactive)
                }
                val size = resources.getDimension(if (active) SdpR.dimen._17sdp else SdpR.dimen._9sdp).toInt()
                binding.indicatorContainer.addView(dot, LinearLayout.LayoutParams(
                    size,
                    resources.getDimension(SdpR.dimen._9sdp).toInt()
                ).apply {
                    marginStart = resources.getDimension(SdpR.dimen._5sdp).toInt()
                    marginEnd = resources.getDimension(SdpR.dimen._5sdp).toInt()
                })
            }
            binding.btnNext.setText(if (i == pages.size - 1) R.string.get_started else R.string.next)
        }
        fun finishOnboarding() {
            Store.putBool(this, "done", true)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
        binding.btnNext.setOnClickListener { if (i < pages.size - 1) { i++; show() } else finishOnboarding() }
        binding.btnSkip.setOnClickListener { finishOnboarding() }
        show()
    }
}
