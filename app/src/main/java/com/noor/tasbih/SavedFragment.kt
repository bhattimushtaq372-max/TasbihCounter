package com.noor.tasbih

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.content.Intent
import android.widget.Toast
import android.graphics.Color
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import java.text.NumberFormat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.intuit.sdp.R as SdpR
import com.intuit.ssp.R as SspR
import com.noor.tasbih.databinding.FragmentSavedBinding
import com.noor.tasbih.databinding.ItemSavedBinding
import com.noor.tasbih.databinding.ViewSavedItemsBinding
import com.noor.tasbih.databinding.ViewDedicationsBinding
import com.noor.tasbih.databinding.ViewGoalsBinding
import com.noor.tasbih.databinding.ViewWrappedBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SavedFragment : Fragment() {
    private var _b: FragmentSavedBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSavedBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        b.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        b.btnSavedTab.setOnClickListener { showTab(0) }
        b.btnDedicationsTab.setOnClickListener { showTab(1) }
        b.btnGoalsTab.setOnClickListener { showTab(2) }
        showTab(0)
    }

    override fun onResume() {
        super.onResume()
        if (_b != null && currentTab == 0) showSaved()
    }

    private var currentTab = 0

    private fun showTab(tab: Int) {
        currentTab = tab
        b.header.visibility = View.VISIBLE
        b.tabBar.visibility = View.VISIBLE
        b.content.removeAllViews()
        val ctx = requireContext()
        val buttons = listOf(b.btnSavedTab, b.btnDedicationsTab, b.btnGoalsTab)
        buttons.forEachIndexed { i, button ->
            button.stateListAnimator = null
            button.elevation = 0f
            button.backgroundTintList = ContextCompat.getColorStateList(ctx, if (i == tab) R.color.gold else android.R.color.transparent)
            button.setTextColor(ContextCompat.getColor(ctx, if (i == tab) R.color.ink else R.color.white))
        }
        b.tvTitle.setText(when (tab) {
            1 -> R.string.dedications_title
            2 -> R.string.family_goals_title
            else -> R.string.saved_tasbih
        })
        b.tvItems.visibility = if (tab == 0) View.VISIBLE else View.GONE
        when (tab) {
            1 -> showDedications()
            2 -> showGoals()
            else -> showSaved()
        }
    }

    private fun showSaved() {
        val content = ViewSavedItemsBinding.inflate(layoutInflater, b.content, false)
        b.content.removeAllViews(); b.content.addView(content.root)
        content.list.layoutManager = LinearLayoutManager(requireContext())
        val items = Store.saved(requireContext())
        content.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        b.tvItems.text = getString(R.string.items_count, items.size)
        content.list.adapter = Adapter(items)
    }

    private fun showDedications() {
        val content = ViewDedicationsBinding.inflate(layoutInflater, b.content, false)
        b.content.removeAllViews(); b.content.addView(content.root)
        val saved = Store.saved(requireContext()).filter { it.dedicate.isNotBlank() }
        content.tvDedicationCount.text = saved.sumOf { it.count }.toString()
        val lovedOnes = saved.map { it.dedicate }.distinct().size
        content.tvDedicationLabel.text = resources.getQuantityString(
            R.plurals.dedicate_loved_ones,
            lovedOnes,
            lovedOnes
        )
        content.tvDedicationEmpty.visibility = if (saved.isEmpty()) View.VISIBLE else View.GONE
        if (saved.isNotEmpty()) content.tvDedicationEmpty.text = saved.joinToString("\n\n") {
            "${it.name} · ${if (it.memory) "in memory of " else "for "}${it.dedicate}"
        }
    }

    private fun showGoals() {
        val content = ViewGoalsBinding.inflate(layoutInflater, b.content, false)
        b.content.removeAllViews(); b.content.addView(content.root)
        val ctx = requireContext()
        val total = Store.getInt(ctx, "family_durood", 5490)
        content.familyProgressRing.max = 10000
        content.familyProgressRing.setProgressCompat(total.coerceAtMost(10000), false)
        content.tvGoalProgress.text = getString(R.string.family_goal_total_count, total.coerceAtMost(10000))
        content.memberRows.removeAllViews()
        val family = listOf(
            "Ammi" to 2140,
            "Abbu" to 1650,
            "Ahmed" to 980,
            "Sara" to 720,
            "You" to Store.getInt(ctx, "family_you")
        )
        family.forEachIndexed { index, (name, count) -> addFamilyMemberRow(content.memberRows, name, count, index == family.lastIndex) }
        content.btnWrapped.setOnClickListener { showWrapped() }
        content.btnInvite.setOnClickListener {
            shareText(getString(R.string.family_invite_message), getString(R.string.invite_family))
        }
        content.btnAddDurood.setOnClickListener {
            (activity as? MainActivity)?.openCounterFor("Durood Sharif", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", 10000)
        }
        val challengeDays = Store.getInt(ctx, "challenge_days")
        content.challengeProgress.max = 7
        content.challengeProgress.setProgressCompat(challengeDays.coerceIn(0, 7), false)
        content.tvChallengeDaysCount.text = getString(R.string.challenge_day_count, challengeDays.coerceIn(0, 7))
        buildChallengeDays(content.challengeDays, challengeDays.coerceIn(0, 7))
        content.btnChallenge.setOnClickListener {
            (activity as? MainActivity)?.openCounterFor("Istighfar", "أَسْتَغْفِرُ اللَّهَ", 33)
        }
        content.badgesRow.removeAllViews()
        addBadge(content.badgesRow, "🔒", getString(R.string.badge_istighfar_warrior), false)
        addBadge(content.badgesRow, "🔒", getString(R.string.badge_seven_day_streak), false)
        addBadge(content.badgesRow, "💎", getString(R.string.badge_one_k_zikr), true)
    }

    private fun addFamilyMemberRow(parent: LinearLayout, name: String, count: Int, last: Boolean) {
        val ctx = parent.context
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(SdpR.dimen._28sdp)).apply {
                if (!last) bottomMargin = resources.getDimensionPixelSize(SdpR.dimen._5sdp)
            }
        }
        val nameView = TextView(ctx).apply {
            text = name
            setTextColor(ContextCompat.getColor(ctx, if (name == "You") R.color.gold else R.color.white))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._9ssp))
            if (name == "You") setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(resources.getDimensionPixelSize(SdpR.dimen._45sdp), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val progress = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 2500
            this.progress = count.coerceIn(0, max)
            progressTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.gold))
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(48, 82, 69))
            layoutParams = LinearLayout.LayoutParams(0, resources.getDimensionPixelSize(SdpR.dimen._4sdp), 1f).apply {
                marginStart = resources.getDimensionPixelSize(SdpR.dimen._4sdp)
                marginEnd = resources.getDimensionPixelSize(SdpR.dimen._4sdp)
            }
        }
        val countView = TextView(ctx).apply {
            text = count.toString()
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._9ssp))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(resources.getDimensionPixelSize(SdpR.dimen._28sdp), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        row.addView(nameView)
        row.addView(progress)
        row.addView(countView)
        parent.addView(row)
    }

    private fun buildChallengeDays(parent: LinearLayout, completedDays: Int) {
        val days = listOf("M", "T", "W", "T", "F", "S", "S")
        parent.removeAllViews()
        days.forEachIndexed { index, day ->
            val column = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val marker = TextView(parent.context).apply {
                gravity = Gravity.CENTER
                text = if (index < completedDays) "✓" else ""
                setTextColor(ContextCompat.getColor(context, R.color.ink))
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._10ssp))
                background = ContextCompat.getDrawable(context, if (index < completedDays) R.drawable.challenge_day_done else R.drawable.challenge_day_pending)
                layoutParams = LinearLayout.LayoutParams(resources.getDimensionPixelSize(SdpR.dimen._28sdp), resources.getDimensionPixelSize(SdpR.dimen._28sdp))
            }
            val label = TextView(parent.context).apply {
                text = day
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(context, R.color.white))
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._8ssp))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = resources.getDimensionPixelSize(SdpR.dimen._2sdp)
                }
            }
            column.addView(marker)
            column.addView(label)
            parent.addView(column)
        }
    }

    private fun addBadge(parent: LinearLayout, symbol: String, label: String, unlocked: Boolean) {
        val ctx = parent.context
        val card = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = ContextCompat.getDrawable(ctx, if (unlocked) R.drawable.saved_item_card else R.drawable.goal_badge_card)
            alpha = if (unlocked) 1f else 0.72f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                if (parent.childCount > 0) marginStart = resources.getDimensionPixelSize(SdpR.dimen._5sdp)
            }
            setPadding(resources.getDimensionPixelSize(SdpR.dimen._3sdp), 0, resources.getDimensionPixelSize(SdpR.dimen._3sdp), 0)
            setOnClickListener {
                if (!unlocked) Toast.makeText(ctx, R.string.badge_locked, Toast.LENGTH_SHORT).show()
            }
        }
        card.addView(TextView(ctx).apply {
            text = symbol
            gravity = Gravity.CENTER
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._20ssp))
        })
        card.addView(TextView(ctx).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, if (unlocked) R.color.white else android.R.color.darker_gray))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._8ssp))
        })
        parent.addView(card)
    }

    private fun showWrapped() {
        val content = ViewWrappedBinding.inflate(layoutInflater, b.content, false)
        b.content.removeAllViews(); b.content.addView(content.root)
        b.header.visibility = View.GONE
        b.tabBar.visibility = View.GONE
        val ctx = requireContext()
        content.tvWrappedYear.text = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR).toString()
        val total = Store.getInt(ctx, "total_taps").let { if (it == 0) Store.todayTotal(ctx) else it }
        content.tvWrappedTotal.text = NumberFormat.getIntegerInstance(Locale.US).format(total)
        val activeDays = Store.getInt(ctx, "active_days", if (Store.getStr(ctx, "last") == Store.today()) 1 else 0)
        val bestStreak = Store.getInt(ctx, "best_streak", Store.getInt(ctx, "streak"))
        content.tvWrappedDays.text = activeDays.toString()
        content.tvWrappedStreak.text = bestStreak.toString()
        content.tvWrappedZikrs.text = Store.zikrs(ctx).size.toString()

        val zikrTotals = Store.zikrTotals(ctx).toMutableMap()
        Store.saved(ctx).groupBy { it.name }.forEach { (name, items) ->
            zikrTotals[name] = maxOf(zikrTotals[name] ?: 0, items.sumOf { it.count })
        }
        val zikrs = Store.zikrs(ctx)
        if (zikrTotals.isEmpty()) zikrs.forEach { zikrTotals[it.name] = 0 }
        val ranking = zikrTotals.entries.sortedByDescending { it.value }
        val favorite = ranking.firstOrNull()
        val favoriteZikr = zikrs.firstOrNull { it.name == favorite?.key }
            ?: Store.saved(ctx).firstOrNull { it.name == favorite?.key }?.let { Zikr(it.name, it.arabic, it.target) }
        content.tvWrappedFavoriteArabic.text = favoriteZikr?.arabic.orEmpty()
        content.tvWrappedFavoriteName.text = favorite?.key.orEmpty()
        content.tvWrappedFavoriteCount.text = getString(
            R.string.wrapped_times_count,
            NumberFormat.getIntegerInstance(Locale.US).format(favorite?.value ?: 0)
        )
        content.zikrRows.removeAllViews()
        val maxCount = ranking.firstOrNull()?.value?.coerceAtLeast(1) ?: 1
        ranking.take(4).forEach { addWrappedZikrRow(content.zikrRows, it.key, it.value, maxCount) }

        content.btnWrappedBack.setOnClickListener { showTab(2) }
        val message = getString(R.string.wrapped_share_text, content.tvWrappedTotal.text)
        content.btnShareWrapped.setOnClickListener { shareText(message, getString(R.string.share_wrapped)) }
        content.btnWrappedShareTop.setOnClickListener { shareText(message, getString(R.string.share_wrapped)) }
    }

    private fun addWrappedZikrRow(parent: LinearLayout, name: String, count: Int, maximum: Int) {
        val ctx = parent.context
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(SdpR.dimen._22sdp))
        }
        val label = TextView(ctx).apply {
            text = name
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._9ssp))
            layoutParams = LinearLayout.LayoutParams(resources.getDimensionPixelSize(SdpR.dimen._82sdp), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            this.max = maximum
            this.progress = count.coerceIn(0, maximum)
            progressTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.gold))
            progressBackgroundTintList = ColorStateList.valueOf(Color.rgb(48, 82, 69))
            layoutParams = LinearLayout.LayoutParams(0, resources.getDimensionPixelSize(SdpR.dimen._4sdp), 1f).apply {
                marginStart = resources.getDimensionPixelSize(SdpR.dimen._5sdp)
                marginEnd = resources.getDimensionPixelSize(SdpR.dimen._5sdp)
            }
        }
        val value = TextView(ctx).apply {
            text = NumberFormat.getIntegerInstance(Locale.US).format(count)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(SspR.dimen._9ssp))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(resources.getDimensionPixelSize(SdpR.dimen._30sdp), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        row.addView(label)
        row.addView(bar)
        row.addView(value)
        parent.addView(row)
    }

    private fun shareText(text: String, title: String) {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, title))
    }

    private fun confirmDelete(s: Saved) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_tasbih_title)
            .setMessage(getString(R.string.delete_saved_message, s.name, s.count))
            .setNegativeButton(R.string.dismiss, null)
            .setPositiveButton(R.string.confirm_delete) { _, _ ->
                val all = Store.saved(requireContext()); all.removeAll { it.id == s.id }
                Store.saveSaved(requireContext(), all); showSaved()
            }.show()
    }

    inner class Adapter(private val items: List<Saved>) : RecyclerView.Adapter<Adapter.VH>() {
        inner class VH(val v: ItemSavedBinding) : RecyclerView.ViewHolder(v.root)

        override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(ItemSavedBinding.inflate(LayoutInflater.from(p.context), p, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, i: Int) {
            val s = items[i]
            val pct = s.count * 100 / s.target
            h.v.tvName.text = s.name
            val date = SimpleDateFormat(getString(R.string.month_day_format), Locale.ENGLISH).format(Date(s.id))
            h.v.tvSub.text = if (s.note.isNotEmpty()) {
                getString(R.string.saved_count_date_note, s.count, s.target, date, s.note)
            } else {
                getString(R.string.saved_count_date, s.count, s.target, date)
            }
            h.v.tvPct.text = if (pct >= 100) getString(R.string.done) else getString(R.string.percent, pct)
            h.v.btnEdit.setOnClickListener { (activity as MainActivity).push(EditFragment.of(s.id)) }
            h.v.btnDelete.setOnClickListener { confirmDelete(s) }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
