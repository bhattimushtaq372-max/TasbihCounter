package com.noor.tasbih

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.noor.tasbih.databinding.FragmentDedicateBinding
import com.noor.tasbih.databinding.SheetNewChalisvanBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Dedicate Reward: gifting zikr, dedications summary and 40-day Chalisvan. */
class DedicateFragment : Fragment() {
    private var _b: FragmentDedicateBinding? = null
    private val b get() = _b!!

    private data class DedicationGroup(val name: String, val total: Int, val sessions: Int)

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentDedicateBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        b.btnForThem.setOnClickListener { startDedication(false) }
        b.btnInMemory.setOnClickListener { startDedication(true) }
        b.btnNewChalisvan.setOnClickListener { showNewChalisvan() }
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) refresh()
    }

    private fun startDedication(memory: Boolean) {
        val ctx = requireContext()
        val name = b.etDedicateName.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(ctx, R.string.name_validation, Toast.LENGTH_SHORT).show()
            return
        }
        Store.putStr(ctx, "dedicate_name", name)
        Store.putBool(ctx, "dedicate_mem", memory)
        Toast.makeText(ctx, R.string.dedicate_count_start, Toast.LENGTH_SHORT).show()
        (activity as? MainActivity)?.showTasbih()
    }

    private fun refresh() {
        val ctx = requireContext()
        val saved = Store.saved(ctx).filter { it.dedicate.isNotBlank() }
        val groups = saved.groupBy { it.dedicate }
            .map { (name, items) -> DedicationGroup(name, items.sumOf { it.count }, items.size) }
            .sortedByDescending { it.total }

        val total = groups.sumOf { it.total }
        b.tvGiftedCount.text = NumberFormat.getIntegerInstance(Locale.US).format(total)
        b.tvGiftedLabel.text = resources.getQuantityString(
            R.plurals.dedicate_loved_ones,
            groups.size,
            groups.size
        )
        b.tvEmpty.visibility = if (groups.isEmpty()) View.VISIBLE else View.GONE

        b.dedicationList.removeAllViews()
        groups.forEach { b.dedicationList.addView(dedicationCard(it)) }

        buildChalisvans(Store.chalisvans(ctx))
    }

    private fun dedicationCard(group: DedicationGroup): View {
        val ctx = requireContext()
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundResource(R.drawable.dedicate_card_background)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(7) }
        }

        card.addView(TextView(ctx).apply {
            text = group.name.trim().take(1).uppercase(Locale.getDefault()).ifEmpty { "?" }
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
            setBackgroundResource(R.drawable.dedicate_avatar)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        })

        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = dp(12) }
        }
        texts.addView(TextView(ctx).apply {
            text = group.name
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(typeface, Typeface.BOLD)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        texts.addView(TextView(ctx).apply {
            text = resources.getQuantityString(R.plurals.dedicate_sessions, group.sessions, group.sessions)
            setTextColor(Color.WHITE)
            alpha = 0.7f
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(2) }
        })
        card.addView(texts)

        val numbers = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        }
        numbers.addView(TextView(ctx).apply {
            text = NumberFormat.getIntegerInstance(Locale.US).format(group.total)
            gravity = Gravity.END
            setTextColor(ContextCompat.getColor(ctx, R.color.gold))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(typeface, Typeface.BOLD)
        })
        numbers.addView(TextView(ctx).apply {
            text = getString(R.string.dedicate_zikr)
            gravity = Gravity.END
            setTextColor(Color.WHITE)
            alpha = 0.7f
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        })
        card.addView(numbers)

        card.addView(TextView(ctx).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.red_accent))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setBackgroundResource(R.drawable.dedicate_delete_button)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(8) }
            isClickable = true
            setOnClickListener { confirmDeleteDedication(group.name) }
        })

        return card
    }

    private fun confirmDeleteDedication(name: String) {
        val ctx = requireContext()
        MaterialAlertDialogBuilder(ctx)
            .setMessage(getString(R.string.dedicate_delete_message, name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.dedicate_delete) { _, _ ->
                Store.saveSaved(ctx, Store.saved(ctx).filterNot { it.dedicate == name })
                if (Store.getStr(ctx, "dedicate_name") == name) {
                    Store.remove(ctx, "dedicate_name", "dedicate_mem")
                }
                refresh()
            }
            .show()
    }

    private fun buildChalisvans(list: List<Chalisvan>) {
        b.chalisvanList.removeAllViews()
        list.forEach { b.chalisvanList.addView(chalisvanCard(it)) }
    }

    private fun chalisvanCard(ch: Chalisvan): View {
        val ctx = requireContext()
        val today = Store.today()
        val elapsed = dayDiff(ch.start, today).coerceAtLeast(0)
        val todayCount = ch.days[today] ?: 0
        val dates = datesFor(ch.start)
        val completedDays = dates.count { (ch.days[it] ?: 0) >= ch.target }
        val done = completedDays >= 40 || elapsed >= 40

        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundResource(R.drawable.dedicate_card_background)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(7) }
        }

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleRow.addView(TextView(ctx).apply {
            text = ch.name
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(typeface, Typeface.BOLD)
        })
        titleRow.addView(TextView(ctx).apply {
            text = if (done) {
                getString(R.string.chalisvan_complete)
            } else {
                getString(R.string.chalisvan_day_progress, elapsed + 1)
            }
            setTextColor(ContextCompat.getColor(ctx, R.color.gold_light))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            setBackgroundResource(R.drawable.dedicate_day_pill)
            setPadding(dp(9), dp(2), dp(9), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = dp(8) }
        })
        header.addView(titleRow)
        header.addView(TextView(ctx).apply {
            text = "✕"
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.red_accent))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setBackgroundResource(R.drawable.dedicate_delete_button)
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(8) }
            isClickable = true
            setOnClickListener { confirmDeleteChalisvan(ch) }
        })
        card.addView(header)

        card.addView(TextView(ctx).apply {
            text = getString(R.string.chalisvan_days_done, completedDays, todayCount, ch.target)
            setTextColor(Color.WHITE)
            alpha = 0.7f
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(3) }
        })

        val dots = GridLayout(ctx).apply {
            columnCount = 20
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        dates.forEachIndexed { index, key ->
            val filled = (ch.days[key] ?: 0) >= ch.target
            val background = when {
                filled -> R.drawable.dedicate_dot_done
                index == elapsed -> R.drawable.dedicate_dot_today
                index < elapsed -> R.drawable.dedicate_dot_missed
                else -> R.drawable.dedicate_dot_off
            }
            dots.addView(View(ctx).apply {
                setBackgroundResource(background)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(10)
                    height = dp(10)
                    setMargins(dp(1), dp(1), dp(1), dp(1))
                }
            })
        }
        card.addView(dots)

        if (done) {
            card.addView(TextView(ctx).apply {
                text = getString(R.string.chalisvan_complete_message)
                setTextColor(ContextCompat.getColor(ctx, R.color.gold))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
            })
        } else if (elapsed < 40) {
            card.addView(AppCompatButton(ctx).apply {
                setText(R.string.chalisvan_start_today)
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(typeface, Typeface.BOLD)
                isAllCaps = false
                gravity = Gravity.CENTER
                minimumHeight = 0
                stateListAnimator = null
                setBackgroundResource(R.drawable.dedicate_primary_button)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(42)
                ).apply { topMargin = dp(12) }
                setOnClickListener {
                    (activity as? MainActivity)?.openCounterFor(
                        "Durood Sharif",
                        "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
                        ch.target,
                        ch.id
                    )
                    Toast.makeText(
                        ctx,
                        getString(R.string.chalisvan_today_started, ch.target, ch.name),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
        }

        return card
    }

    private fun confirmDeleteChalisvan(ch: Chalisvan) {
        val ctx = requireContext()
        MaterialAlertDialogBuilder(ctx)
            .setMessage(getString(R.string.chalisvan_delete_message, ch.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.dedicate_delete) { _, _ ->
                Store.saveChalisvans(ctx, Store.chalisvans(ctx).filterNot { it.id == ch.id })
                if (Session.chalisvan == ch.id) {
                    Session.chalisvan = 0L
                    Session.persist(ctx)
                }
                refresh()
            }
            .show()
    }

    private fun showNewChalisvan() {
        val ctx = requireContext()
        val sheet = SheetNewChalisvanBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(ctx)
        dialog.setContentView(sheet.root)
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundColor(Color.TRANSPARENT)
            dialog.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, sheet.root)
                    .hide(WindowInsetsCompat.Type.systemBars())
                window.setDimAmount(0.68f)
            }
        }
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnStart.setOnClickListener {
            val name = sheet.etChalisvanName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(ctx, R.string.name_validation, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val target = sheet.etChalisvanTarget.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 100
            val list = Store.chalisvans(ctx)
            list.add(
                Chalisvan(
                    System.currentTimeMillis(),
                    name,
                    target,
                    Store.today(),
                    mutableMapOf()
                )
            )
            Store.saveChalisvans(ctx, list)
            dialog.dismiss()
            refresh()
            Toast.makeText(ctx, R.string.chalisvan_started, Toast.LENGTH_SHORT).show()
        }
        dialog.show()
    }

    private fun datesFor(start: String): List<String> {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val base = format.parse(start) ?: return emptyList()
        val cal = Calendar.getInstance()
        return (0 until 40).map { offset ->
            cal.time = base
            cal.add(Calendar.DAY_OF_YEAR, offset)
            format.format(cal.time)
        }
    }

    private fun dayDiff(start: String, end: String): Int {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val s = format.parse(start) ?: return 0
        val e = format.parse(end) ?: return 0
        return ((e.time - s.time) / 86_400_000L).toInt()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
