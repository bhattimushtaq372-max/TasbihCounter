package com.noor.tasbih

import android.os.Bundle
import android.app.Dialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import android.util.TypedValue
import androidx.fragment.app.Fragment
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.chip.Chip
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.intuit.sdp.R as SdpR
import com.intuit.ssp.R as SspR
import com.noor.tasbih.databinding.SheetAddZikrBinding
import com.noor.tasbih.databinding.DialogNightModeBinding
import com.noor.tasbih.databinding.FragmentTasbihBinding
import com.noor.tasbih.databinding.SheetSetTargetBinding
import com.noor.tasbih.databinding.SheetSaveTasbihBinding
import com.noor.tasbih.databinding.DialogAyahBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import kotlin.math.roundToInt

class TasbihFragment : Fragment() {
    private data class DailyAyah(val arabic: String, val translation: String, val reference: String)
    private data class FatimaStep(val name: String, val arabic: String, val target: Int)

    private val dailyAyahs = listOf(
        DailyAyah("إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Indeed, with hardship is ease.", "Surah Ash-Sharh · 94:6"),
        DailyAyah("فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ", "So remember Me; I will remember you. And be grateful to Me and do not deny Me.", "Surah Al-Baqarah · 2:152"),
        DailyAyah("وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ", "And whoever relies upon Allah, then He is sufficient for him.", "Surah At-Talaq · 65:3")
    )

    private val fatimaSteps = listOf(
        FatimaStep("SubhanAllah", "سُبْحَانَ ٱللَّٰهِ", 33),
        FatimaStep("Alhamdulillah", "ٱلْحَمْدُ لِلَّٰهِ", 33),
        FatimaStep("Allahu Akbar", "ٱللَّٰهُ أَكْبَرُ", 34)
    )

    private var fatimaStep = 0
    private var nightDialog: Dialog? = null
    private var nightUi: DialogNightModeBinding? = null
    private var _b: FragmentTasbihBinding? = null
    private val b get() = _b!!
    private lateinit var zikrs: MutableList<Zikr>

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentTasbihBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        val ctx = requireContext()
        zikrs = Store.zikrs(ctx)
        Session.restore(ctx, zikrs.size)
        Session.count = minOf(Session.count, zikrs[Session.zikr].target)
        b.tvHijri.text = Hijri.format(ctx, Date())
        b.btnAyah.setOnClickListener { ayahDialog() }
        b.btnSaved.setOnClickListener { (activity as MainActivity).push(SavedFragment()) }
        b.btnSettings.setOnClickListener { (activity as MainActivity).push(SettingsFragment()) }
        b.tap.setOnClickListener { tap() }
        b.ringBox.setOnClickListener { tap() }
        b.btnReset.setOnClickListener { fatimaStep = 0; Session.count = 0; Session.persist(ctx); refresh() }
        b.btnVibrate.setOnClickListener { Store.putBool(ctx, "vib", !Store.getBool(ctx, "vib", true)); refresh() }
        b.btnVolume.setOnClickListener { Store.putBool(ctx, "volcount", !Store.getBool(ctx, "volcount")); refresh() }
        b.btnTarget.setOnClickListener { targetDialog() }
        b.btnSave.setOnClickListener { saveDialog() }
        buildChips()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (_b != null && Store.getBool(requireContext(), "night_mode") && nightDialog?.isShowing != true) {
            showNightMode()
        }
    }

    private fun showNightMode() {
        if (_b == null || nightDialog?.isShowing == true) return
        val ctx = requireContext()
        val ui = DialogNightModeBinding.inflate(layoutInflater)
        val dialog = Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(ui.root)
        dialog.window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowInsetsControllerCompat(window, ui.root).hide(WindowInsetsCompat.Type.systemBars())
        }
        ui.root.setOnClickListener {
            tap()
            updateNight()
        }
        ui.btnNightClose.setOnClickListener {
            Store.putBool(ctx, "night_mode", false)
            dialog.dismiss()
        }
        dialog.setOnCancelListener { Store.putBool(ctx, "night_mode", false) }
        dialog.setOnDismissListener {
            if (nightDialog === dialog) {
                nightDialog = null
                nightUi = null
            }
            refresh()
        }
        nightDialog = dialog
        nightUi = ui
        updateNight()
        dialog.show()
    }

    private fun updateNight() {
        val ui = nightUi ?: return
        if (_b == null) return
        val z = zikrs[Session.zikr]
        ui.tvNightCount.text = Session.count.toString()
        ui.tvNightLabel.text = getString(R.string.night_mode_label, z.name, currentTarget())
    }

    private fun currentTarget(): Int {
        val z = zikrs[Session.zikr]
        return if (z.name.contains("Fatima")) fatimaSteps[fatimaStep].target else z.target
    }

    private fun ayahDialog() {
        val ctx = requireContext()
        val sheet = DialogAyahBinding.inflate(layoutInflater)
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val ayah = dailyAyahs[(dayOfYear - 1) % dailyAyahs.size]
        val today = Store.today()
        val isRead = Store.getStr(ctx, "ayah_read_day") == today

        sheet.tvArabic.text = ayah.arabic
        sheet.tvTranslation.text = ayah.translation
        sheet.tvReference.text = ayah.reference

        if (isRead) {
            sheet.btnAction.setText(R.string.close)
            sheet.btnAction.setBackgroundResource(R.drawable.save_sheet_cancel_button)
            sheet.btnAction.setTextColor(ctx.getColor(R.color.gold))
        } else {
            sheet.btnAction.setText(R.string.mark_read)
            sheet.btnAction.setBackgroundResource(R.drawable.save_tasbih_button_bg)
            sheet.btnAction.setTextColor(ctx.getColor(R.color.ink))
        }

        val dialog = Dialog(ctx)
        dialog.setContentView(sheet.root)
        dialog.window?.let { window ->
            window.setBackgroundDrawableResource(android.R.color.transparent)
            window.setLayout(
                resources.displayMetrics.widthPixels - 2 * resources.getDimensionPixelSize(SdpR.dimen._18sdp),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        sheet.btnShare.setOnClickListener {
            val text = "${ayah.arabic}\n${ayah.translation}\n${ayah.reference}"
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }, getString(R.string.share)))
        }
        sheet.btnAction.setOnClickListener {
            if (sheet.btnAction.text == getString(R.string.mark_read)) {
                Store.putStr(ctx, "ayah_read_day", today)
                sheet.btnAction.setText(R.string.close)
                sheet.btnAction.setBackgroundResource(R.drawable.save_sheet_cancel_button)
                sheet.btnAction.setTextColor(ctx.getColor(R.color.gold))
                b.badgeAyah.visibility = View.GONE
            } else {
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    @Suppress("DEPRECATION")
    private fun buildChips() {
        b.chips.removeAllViews()
        zikrs.forEachIndexed { i, z ->
            b.chips.addView(Chip(requireContext()).apply {
                text = z.name
                isCheckable = true
                isCheckedIconVisible = false
                isChecked = i == Session.zikr
                setEnsureMinTouchTargetSize(false)
                chipMinHeight = resources.getDimension(SdpR.dimen._30sdp)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._10ssp))
                chipCornerRadius = resources.getDimension(SdpR.dimen._15sdp)
                chipStrokeWidth = 0f
                chipStartPadding = resources.getDimension(SdpR.dimen._10sdp)
                chipEndPadding = resources.getDimension(SdpR.dimen._10sdp)
                textStartPadding = 0f
                textEndPadding = 0f
                setTextColor(ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(Color.rgb(42, 29, 0), Color.WHITE)
                ))
                chipBackgroundColor = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(Color.rgb(230, 192, 104), Color.rgb(38, 91, 73))
                )
                setOnClickListener {
                    if (Session.zikr != i) {
                        fatimaStep = 0
                        Session.count = 0
                    }
                    Session.zikr = i
                    Session.chalisvan = 0L
                    Session.persist(requireContext())
                    refresh()
                }
            })
        }
        b.chips.addView(Chip(requireContext()).apply {
            setText(R.string.new_zikr_action)
            isCheckable = false
            setEnsureMinTouchTargetSize(false)
            chipMinHeight = resources.getDimension(SdpR.dimen._30sdp)
            setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._10ssp))
            chipCornerRadius = resources.getDimension(SdpR.dimen._15sdp)
            chipStrokeWidth = 0f
            chipStartPadding = resources.getDimension(SdpR.dimen._10sdp)
            chipEndPadding = resources.getDimension(SdpR.dimen._10sdp)
            textStartPadding = 0f
            textEndPadding = 0f
            setTextColor(Color.WHITE)
            chipBackgroundColor = ColorStateList.valueOf(Color.rgb(38, 91, 73))
            setOnClickListener { newDialog() }
        })
    }

    private fun refresh() {
        val ctx = requireContext()
        val z = zikrs[Session.zikr]
        val isFatima = z.name.contains("Fatima")

        b.badgeAyah.visibility = if (Store.getStr(ctx, "ayah_read_day") == Store.today()) View.GONE else View.VISIBLE

        if (isFatima) {
            val step = fatimaSteps[fatimaStep]
            b.tvFatimaStep.visibility = View.VISIBLE
            val completedNamaz = Store.getInt(ctx, "fatima_today_" + Store.today(), 0)
            val checkmarks = "✓".repeat(completedNamaz.coerceAtMost(5)) + "○".repeat((5 - completedNamaz).coerceAtLeast(0))
            b.tvFatimaStep.text = getString(R.string.fatima_step_format, fatimaStep + 1, checkmarks)
            b.tvArabic.text = step.arabic
            b.tvCount.text = Session.count.toString()
            b.tvTarget.text = getString(R.string.target_progress, step.target)
            b.ring.max = step.target
            b.ring.setProgressCompat(minOf(Session.count, step.target), true)
        } else {
            b.tvFatimaStep.visibility = View.GONE
            b.tvArabic.text = z.arabic
            b.tvCount.text = Session.count.toString()
            b.tvTarget.text = getString(R.string.target_progress, z.target)
            b.ring.max = z.target
            b.ring.setProgressCompat(minOf(Session.count, z.target), true)
        }

        b.tvTodayTotal.text = Store.todayTotal(ctx).toString()
        val streak = Store.getInt(ctx, "streak")
        b.tvStreak.text = getString(
            R.string.streak_days,
            streak,
            getString(if (streak == 1) R.string.day_singular else R.string.day_plural)
        )
        val targetVal = if (isFatima) fatimaSteps[fatimaStep].target else z.target
        b.tvTargetPercent.text = "${(Session.count * 100f / targetVal).roundToInt().coerceAtMost(100)}%"
        val vibrate = Store.getBool(ctx, "vib", true)
        val volume = Store.getBool(ctx, "volcount")
        b.tvVibrateLabel.setText(if (vibrate) R.string.vibrate else R.string.vibrate_off_label)
        b.tvVolumeLabel.setText(if (volume) R.string.volume else R.string.volume_off_label)
        b.btnVibrate.alpha = if (vibrate) 1f else 0.5f
        b.btnVolume.alpha = if (volume) 1f else 0.5f
    }

    /** One tap = +1. Also called by the volume buttons. */
    fun tap() {
        if (_b == null) return
        val ctx = requireContext()
        val z = zikrs[Session.zikr]
        val isFatima = z.name.contains("Fatima")

        if (isFatima) {
            val step = fatimaSteps[fatimaStep]
            if (Session.count >= step.target) return
            Session.count++
            Session.persist(ctx)
            Store.bump(ctx, step.name)
            if (Store.getBool(ctx, "vib", true)) Util.vibrate(ctx, if (Session.count == step.target) 150 else 15)
            if (Store.getBool(ctx, "sound", true)) Util.beep(Session.count == step.target)

            if (Session.count >= step.target) {
                if (fatimaStep < 2) {
                    fatimaStep++
                    Session.count = 0
                    Session.persist(ctx)
                    Toast.makeText(ctx, "Step ${fatimaStep + 1}/3: ${fatimaSteps[fatimaStep].name}", Toast.LENGTH_SHORT).show()
                } else {
                    val todayKey = "fatima_today_" + Store.today()
                    val doneCount = Store.getInt(ctx, todayKey, 0) + 1
                    Store.putInt(ctx, todayKey, doneCount)
                    Toast.makeText(ctx, "Tasbih-e-Fatima Complete! 🎉", Toast.LENGTH_SHORT).show()
                    fatimaStep = 0
                    Session.count = 0
                    Session.persist(ctx)
                }
            }
            refresh()
            updateNight()
            return
        }

        if (Session.count >= z.target) return
        Session.count++
        Session.persist(ctx)
        Store.bump(ctx, z.name)
        if (z.name.equals("Durood Sharif", ignoreCase = true)) {
            Store.putInt(ctx, "family_durood", Store.getInt(ctx, "family_durood", 5490) + 1)
            Store.putInt(ctx, "family_you", Store.getInt(ctx, "family_you") + 1)
        }
        if (z.name.equals("Istighfar", ignoreCase = true) && Session.count == z.target) {
            Store.completeChallengeToday(ctx)
        }
        if (Store.getBool(ctx, "vib", true)) Util.vibrate(ctx, if (Session.count == z.target) 150 else 15)
        if (Store.getBool(ctx, "sound", true)) Util.beep(Session.count == z.target)
        refresh()
        updateNight()
        if (Session.count == z.target) Toast.makeText(ctx, R.string.target_reached, Toast.LENGTH_SHORT).show()
        if (Session.chalisvan != 0L && Store.tapChalisvan(ctx, Session.chalisvan)) {
            Toast.makeText(ctx, R.string.chalisvan_day_complete, Toast.LENGTH_SHORT).show()
        }
    }

    private fun targetDialog() {
        val ctx = requireContext()
        val sheet = SheetSetTargetBinding.inflate(layoutInflater)
        sheet.etTarget.setText(zikrs[Session.zikr].target.toString())
        val dialog = BottomSheetDialog(ctx)
        dialog.setContentView(sheet.root)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
            configureBottomSheet(dialog)
        }
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnSet.setOnClickListener {
            val target = sheet.etTarget.text.toString().toIntOrNull()
            if (target == null || target < 1) {
                sheet.etTarget.error = getString(R.string.target_validation)
                return@setOnClickListener
            }
            zikrs[Session.zikr].target = target
            Session.count = minOf(Session.count, target)
            Session.persist(ctx)
            Store.saveZikrs(ctx, zikrs)
            refresh()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun newDialog() {
        val ctx = requireContext()
        val sheet = SheetAddZikrBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(ctx)
        dialog.setContentView(sheet.root)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
            dialog.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
                window.setDimAmount(0.68f)
            }
        }
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnAdd.setOnClickListener {
            val name = sheet.etName.text.toString().trim()
            if (name.isEmpty()) {
                sheet.etName.error = getString(R.string.name_validation)
                return@setOnClickListener
            }
            val target = sheet.etTarget.text.toString().toIntOrNull()
            if (target == null || target < 1) {
                sheet.etTarget.error = getString(R.string.target_validation)
                return@setOnClickListener
            }
            zikrs.add(Zikr(name, sheet.etArabic.text.toString().trim(), target))
            Store.saveZikrs(ctx, zikrs)
            Session.zikr = zikrs.lastIndex
            Session.count = 0
            Session.chalisvan = 0L
            Session.persist(ctx)
            buildChips()
            refresh()
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun saveDialog() {
        val ctx = requireContext()
        val z = zikrs[Session.zikr]
        if (Session.count < 1) {
            Toast.makeText(ctx, R.string.count_first, Toast.LENGTH_SHORT).show()
            return
        }
        val list = Store.saved(ctx)
        if (!Store.getBool(ctx, "premium") && list.size >= 5) {
            Toast.makeText(ctx, R.string.saved_limit, Toast.LENGTH_LONG).show(); return
        }
        val sheet = SheetSaveTasbihBinding.inflate(layoutInflater)
        val currentDedication = Store.getStr(ctx, "dedicate_name")
        sheet.etDedicate.setText(currentDedication)
        val now = Date()
        val percent = (Session.count * 100f / z.target).roundToInt().coerceIn(0, 100)
        sheet.tvZikrName.text = z.name
        sheet.tvCountTarget.text = getString(R.string.saved_count_target, Session.count, z.target)
        sheet.progress.setProgressCompat(percent, false)
        sheet.tvDate.text = "${SimpleDateFormat(getString(R.string.month_year_format), Locale.ENGLISH).format(now)} · ${Hijri.format(ctx, now)}"

        val dialog = BottomSheetDialog(ctx)
        dialog.setContentView(sheet.root)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
            configureBottomSheet(dialog)
        }
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnSave.setOnClickListener {
            val typed = sheet.etDedicate.text.toString().trim()
            val dedicate = typed.ifEmpty { currentDedication }
            val memory = dedicate.isNotEmpty() && dedicate == currentDedication && Store.getBool(ctx, "dedicate_mem")
            list.add(0, Saved(
                System.currentTimeMillis(),
                z.name,
                z.arabic,
                Session.count,
                z.target,
                sheet.etNote.text.toString().trim(),
                dedicate,
                memory
            ))
            Store.saveSaved(ctx, list)
            dialog.dismiss()
            Toast.makeText(ctx, R.string.saved_confirmation, Toast.LENGTH_SHORT).show()
        }
        dialog.show()
    }

    private fun configureBottomSheet(dialog: BottomSheetDialog) {
        dialog.window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowInsetsControllerCompat(window, window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            window.setDimAmount(0.68f)
        }
    }

    override fun onDestroyView() {
        nightDialog?.setOnDismissListener(null)
        nightDialog?.dismiss()
        nightDialog = null
        nightUi = null
        super.onDestroyView()
        _b = null
    }
}
