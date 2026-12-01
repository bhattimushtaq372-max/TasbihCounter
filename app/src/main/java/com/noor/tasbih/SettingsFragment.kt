package com.noor.tasbih

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.intuit.sdp.R as SdpR
import com.noor.tasbih.databinding.FragmentSettingsBinding
import java.util.Date

/** Settings screen: language, appearance, Hijri offset, sound, vibration and support. */
class SettingsFragment : Fragment() {
    private var _b: FragmentSettingsBinding? = null
    private val b get() = _b!!

    private data class Labels(
        val settings: String,
        val preferences: String,
        val language: String,
        val appearance: String,
        val hijri: String,
        val sound: String,
        val vibration: String,
        val support: String,
        val share: String,
        val feedback: String,
        val rate: String
    )

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSettingsBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        val ctx = requireContext()

        b.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        b.cardPremium.setOnClickListener { (activity as MainActivity).push(PremiumFragment()) }

        b.btnLangEn.setOnClickListener { setLanguage("en") }
        b.btnLangUr.setOnClickListener { setLanguage("ur") }
        b.btnLangRoman.setOnClickListener { setLanguage("ru") }

        b.btnModeDark.setOnClickListener { setMode("dark") }
        b.btnModeLight.setOnClickListener { setMode("light") }

        b.btnHijriMinus.setOnClickListener { setHijri(-1) }
        b.btnHijriLocal.setOnClickListener { setHijri(0) }
        b.btnHijriPlus.setOnClickListener { setHijri(1) }

        b.rowSound.setOnClickListener { toggleSound() }
        b.switchSound.setOnClickListener { toggleSound() }
        b.rowVibration.setOnClickListener { toggleVibration() }
        b.switchVibration.setOnClickListener { toggleVibration() }
        b.rowNight.setOnClickListener {
            val on = !Store.getBool(ctx, "night_mode")
            Store.putBool(ctx, "night_mode", on)
            refresh()
            Toast.makeText(ctx, if (on) R.string.settings_night_on else R.string.settings_night_off, Toast.LENGTH_SHORT).show()
        }

        b.rowShare.setOnClickListener { shareApp() }
        b.rowFeedback.setOnClickListener { feedbackDialog() }
        b.rowRate.setOnClickListener { rateApp() }
        b.rowClear.setOnClickListener { confirmClearSampleData() }

        val version = try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
        b.tvFooter.text = getString(R.string.settings_footer, version)

        refresh()
    }

    private fun refresh() {
        val ctx = requireContext()
        val premium = Store.getBool(ctx, "premium")
        b.tvUpgrade.setText(if (premium) R.string.settings_active else R.string.settings_upgrade)
        b.tvPremiumSubtitle.setText(if (premium) R.string.settings_premium_active_subtitle else R.string.settings_premium_subtitle)

        val lang = Store.getStr(ctx, "lang", "en")
        val mode = Store.getStr(ctx, "app_mode", "dark")
        val hijriOffset = Store.getInt(ctx, "hadj")

        b.switchSound.isChecked = Store.getBool(ctx, "sound", true)
        b.switchVibration.isChecked = Store.getBool(ctx, "vib", true)

        setSegment(b.btnLangEn, lang == "en")
        setSegment(b.btnLangUr, lang == "ur")
        setSegment(b.btnLangRoman, lang == "ru")

        setSegment(b.btnModeDark, mode == "dark")
        setSegment(b.btnModeLight, mode == "light")

        setSegment(b.btnHijriMinus, hijriOffset == -1)
        setSegment(b.btnHijriLocal, hijriOffset == 0)
        setSegment(b.btnHijriPlus, hijriOffset == 1)

        applyLanguage(lang)
    }

    private fun applyLanguage(lang: String) {
        val labels = when (lang) {
            "ur" -> Labels(
                "سیٹنگز", "ترجیحات", "زبان", "ظاہری شکل", "ہجری تاریخ",
                "آواز", "وائبریشن", "مدد", "ایپ شیئر کریں", "رائے بھیجیں", "ریٹ کریں"
            )
            "ru" -> Labels(
                "Settings", "Pasandeedgi", "Zubaan", "Andaaz", "Hijri tareekh",
                "Awaaz", "Vibration", "Madad", "App share karein", "Raaye bhejein", "Rate karein"
            )
            else -> Labels(
                getString(R.string.settings),
                getString(R.string.settings_preferences),
                getString(R.string.settings_language),
                getString(R.string.settings_appearance),
                getString(R.string.settings_hijri),
                getString(R.string.settings_sound),
                getString(R.string.settings_vibration),
                getString(R.string.settings_support),
                getString(R.string.settings_share_app),
                getString(R.string.settings_feedback),
                getString(R.string.settings_rate_us)
            )
        }

        b.content.layoutDirection = if (lang == "ur") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        b.tvTitle.text = labels.settings
        b.tvPreferences.text = labels.preferences
        b.tvLanguageLabel.text = labels.language
        b.tvAppearanceLabel.text = labels.appearance
        b.tvHijriLabel.text = "${labels.hijri} · ${Hijri.format(requireContext(), Date())}"
        b.tvSoundLabel.text = labels.sound
        b.tvVibrationLabel.text = labels.vibration
        b.tvSupport.text = labels.support
        b.tvShareLabel.text = labels.share
        b.tvFeedbackLabel.text = labels.feedback
        b.tvRateLabel.text = labels.rate
    }

    private fun setSegment(v: TextView, on: Boolean) {
        v.setBackgroundResource(if (on) R.drawable.settings_segment_selected else 0)
        v.setTextColor(ContextCompat.getColor(v.context, if (on) R.color.ink else R.color.text_light_green))
        v.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun setLanguage(lang: String) {
        Store.putStr(requireContext(), "lang", lang)
        refresh()
    }

    private fun toggleSound() {
        val ctx = requireContext()
        val on = !Store.getBool(ctx, "sound", true)
        Store.putBool(ctx, "sound", on)
        refresh()
        Toast.makeText(ctx, if (on) R.string.settings_sound_on else R.string.settings_sound_off, Toast.LENGTH_SHORT).show()
    }

    private fun toggleVibration() {
        val ctx = requireContext()
        Store.putBool(ctx, "vib", !Store.getBool(ctx, "vib", true))
        refresh()
    }

    private fun setMode(mode: String) {
        Store.putStr(requireContext(), "app_mode", mode)
        refresh()
    }

    private fun setHijri(offset: Int) {
        Store.putInt(requireContext(), "hadj", offset)
        refresh()
    }

    private fun shareApp() {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, getString(R.string.settings_share_message))
        }, getString(R.string.settings_share_app)))
    }

    private fun feedbackDialog() {
        val ctx = requireContext()
        val input = EditText(ctx).apply {
            hint = getString(R.string.settings_feedback_hint)
            minLines = 3
            gravity = Gravity.TOP
        }
        val wrapper = FrameLayout(ctx).apply {
            val horizontal = resources.getDimensionPixelSize(SdpR.dimen._20sdp)
            setPadding(horizontal, resources.getDimensionPixelSize(SdpR.dimen._4sdp), horizontal, 0)
            addView(input)
        }
        val dialog: AlertDialog = MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.settings_feedback)
            .setView(wrapper)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.settings_send, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val body = input.text.toString().trim()
                if (body.isEmpty()) {
                    input.error = getString(R.string.settings_feedback_hint)
                    return@setOnClickListener
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, getString(R.string.settings_feedback_subject))
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                startActivity(Intent.createChooser(intent, getString(R.string.settings_feedback)))
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun rateApp() {
        val ctx = requireContext()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${ctx.packageName}")))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${ctx.packageName}")))
        }
    }

    private fun confirmClearSampleData() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_clear_title)
            .setMessage(R.string.settings_clear_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.settings_clear_action) { _, _ ->
                Store.remove(
                    requireContext(),
                    "family_durood", "family_you", "total_taps", "zikr_totals",
                    "tot", "totd", "streak", "best_streak", "active_days", "last",
                    "challenge_days", "challenge_last_day"
                )
                Toast.makeText(requireContext(), R.string.settings_cleared, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
