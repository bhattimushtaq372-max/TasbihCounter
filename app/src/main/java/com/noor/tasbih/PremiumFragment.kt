package com.noor.tasbih

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.noor.tasbih.databinding.FragmentPremiumBinding

/**
 * Premium screen (UI + local flag only).
 * TODO: replace the trial button with Google Play Billing (BillingClient) before release.
 */
class PremiumFragment : Fragment() {
    private var _b: FragmentPremiumBinding? = null
    private val b get() = _b!!

    private data class ThemeOption(
        val key: String,
        val label: Int,
        val circle: Int,
        val background: IntArray
    )

    private data class PlanOption(
        val key: String,
        val title: Int,
        val subtitle: Int,
        val price: Int,
        val priceSub: Int,
        val badge: Int
    )

    private val themeOptions = listOf(
        ThemeOption("emerald", R.string.premium_theme_emerald, R.drawable.theme_circle_emerald,
            intArrayOf(0xFF0F5A41.toInt(), 0xFF0A4230.toInt(), 0xFF04251A.toInt())),
        ThemeOption("midnight", R.string.premium_theme_midnight, R.drawable.theme_circle_midnight,
            intArrayOf(0xFF17407A.toInt(), 0xFF0D2A52.toInt(), 0xFF050F22.toInt())),
        ThemeOption("plum", R.string.premium_theme_plum, R.drawable.theme_circle_plum,
            intArrayOf(0xFF5A2A5A.toInt(), 0xFF3C1B3C.toInt(), 0xFF1A0B1A.toInt())),
        ThemeOption("desert", R.string.premium_theme_desert, R.drawable.theme_circle_desert,
            intArrayOf(0xFF6B5326.toInt(), 0xFF4A3817.toInt(), 0xFF20170A.toInt()))
    )

    private val planOptions = listOf(
        PlanOption("y", R.string.premium_plan_yearly, R.string.premium_plan_yearly_sub,
            R.string.premium_price_yearly, R.string.premium_price_yearly_sub, R.string.premium_best_value),
        PlanOption("m", R.string.premium_plan_monthly, R.string.premium_plan_monthly_sub,
            R.string.premium_price_monthly, R.string.premium_price_monthly_sub, 0),
        PlanOption("l", R.string.premium_plan_lifetime, R.string.premium_plan_lifetime_sub,
            R.string.premium_price_lifetime, R.string.premium_price_lifetime_sub, R.string.premium_one_time)
    )

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentPremiumBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        val ctx = requireContext()

        b.btnBack.setOnClickListener { parentFragmentManager.popBackStack() }
        b.btnRestore.setOnClickListener {
            val premium = Store.getBool(ctx, "premium")
            Toast.makeText(
                ctx,
                if (premium) R.string.premium_restored else R.string.premium_none_found,
                Toast.LENGTH_SHORT
            ).show()
        }
        b.btnCancel.setOnClickListener {
            Store.putBool(ctx, "premium", false)
            Store.putStr(ctx, "theme", "emerald")
            refresh()
            Toast.makeText(ctx, R.string.premium_cancelled, Toast.LENGTH_SHORT).show()
        }
        b.btnTrial.setOnClickListener {
            Store.putBool(ctx, "premium", true)
            refresh()
            Toast.makeText(ctx, R.string.premium_trial_started, Toast.LENGTH_SHORT).show()
        }

        buildCompare()
        refresh()
    }

    private fun refresh() {
        val ctx = requireContext()
        val premium = Store.getBool(ctx, "premium")
        val plan = Store.getStr(ctx, "plan", "y")
        val storedTheme = Store.getStr(ctx, "theme", "emerald")
        val theme = if (premium) storedTheme else "emerald"

        b.cardActive.visibility = if (premium) View.VISIBLE else View.GONE
        b.btnCancel.visibility = if (premium) View.VISIBLE else View.GONE

        b.cardCompare.visibility = if (premium) View.GONE else View.VISIBLE
        b.tvChoosePlan.visibility = if (premium) View.GONE else View.VISIBLE
        b.planList.visibility = if (premium) View.GONE else View.VISIBLE
        b.btnTrial.visibility = if (premium) View.GONE else View.VISIBLE
        b.tvNote.visibility = if (premium) View.GONE else View.VISIBLE

        applyTheme(theme)
        buildThemes(premium, theme)
        if (!premium) buildPlans(plan)

        b.btnTrial.setText(if (plan == "l") R.string.premium_get_lifetime else R.string.premium_start_trial)
        b.tvNote.setText(when (plan) {
            "m" -> R.string.premium_note_monthly
            "l" -> R.string.premium_note_lifetime
            else -> R.string.premium_note_yearly
        })
    }

    private fun applyTheme(key: String) {
        val background = themeOptions.firstOrNull { it.key == key } ?: themeOptions.first()
        b.root.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, background.background)
    }

    private fun buildThemes(premium: Boolean, selected: String) {
        val ctx = requireContext()
        b.themeRow.removeAllViews()
        themeOptions.forEach { option ->
            val locked = !premium && option.key != "emerald"
            val isSelected = option.key == selected

            val item = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                isClickable = true
                isFocusable = true
                contentDescription = getString(option.label)
                setOnClickListener { chooseTheme(option.key, premium) }
            }

            val ring = FrameLayout(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(56), dp(56))
                setPadding(dp(5), dp(5), dp(5), dp(5))
                background = if (isSelected) ContextCompat.getDrawable(ctx, R.drawable.premium_theme_ring) else null
            }
            ring.addView(View(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                setBackgroundResource(option.circle)
            })
            if (locked) {
                ring.addView(TextView(ctx).apply {
                    text = "🔒"
                    gravity = Gravity.CENTER
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(Color.WHITE)
                })
            }
            item.addView(ring)
            item.addView(TextView(ctx).apply {
                text = getString(option.label)
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(ContextCompat.getColor(ctx, if (isSelected) R.color.gold else R.color.white))
                alpha = if (isSelected) 1f else 0.8f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(6) }
            })
            b.themeRow.addView(item)
        }
    }

    private fun chooseTheme(key: String, premium: Boolean) {
        val ctx = requireContext()
        if (!premium && key != "emerald") {
            Toast.makeText(ctx, R.string.premium_theme_locked, Toast.LENGTH_SHORT).show()
            return
        }
        Store.putStr(ctx, "theme", key)
        refresh()
    }

    private fun buildPlans(selected: String) {
        val ctx = requireContext()
        b.planList.removeAllViews()
        planOptions.forEachIndexed { index, plan ->
            val isSelected = plan.key == selected
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { if (index > 0) topMargin = dp(8) }
                background = ContextCompat.getDrawable(
                    ctx,
                    if (isSelected) R.drawable.premium_plan_selected else R.drawable.premium_plan_card
                )
                setPadding(dp(14), dp(13), dp(14), dp(13))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    Store.putStr(ctx, "plan", plan.key)
                    refresh()
                }
            }

            card.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                setBackgroundResource(if (isSelected) R.drawable.premium_radio_on else R.drawable.premium_radio_off)
            })

            val middle = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { marginStart = dp(12) }
            }
            val titleRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            titleRow.addView(TextView(ctx).apply {
                setText(plan.title)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTextColor(ContextCompat.getColor(ctx, R.color.white))
                setTypeface(typeface, Typeface.BOLD)
            })
            if (plan.badge != 0) {
                titleRow.addView(TextView(ctx).apply {
                    setText(plan.badge)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f)
                    setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                    setTypeface(typeface, Typeface.BOLD)
                    setBackgroundResource(R.drawable.premium_badge)
                    setPadding(dp(7), dp(2), dp(7), dp(2))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = dp(8) }
                })
            }
            middle.addView(titleRow)
            middle.addView(TextView(ctx).apply {
                setText(plan.subtitle)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(ContextCompat.getColor(ctx, R.color.white))
                alpha = 0.7f
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(2) }
            })
            card.addView(middle)

            val price = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
            }
            price.addView(TextView(ctx).apply {
                setText(plan.price)
                gravity = Gravity.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(ContextCompat.getColor(ctx, R.color.gold))
                setTypeface(typeface, Typeface.BOLD)
            })
            price.addView(TextView(ctx).apply {
                setText(plan.priceSub)
                gravity = Gravity.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                setTextColor(ContextCompat.getColor(ctx, R.color.white))
                alpha = 0.7f
            })
            card.addView(price)

            b.planList.addView(card)
        }
    }

    private fun buildCompare() {
        val ctx = requireContext()
        b.compareRows.removeAllViews()
        addCompareRow("", getString(R.string.premium_compare_free), getString(R.string.premium_compare_premium), true)

        data class Row(val label: Int, val free: Int, val premium: Int)
        listOf(
            Row(R.string.premium_compare_saved, R.string.premium_compare_saved_free, R.string.premium_compare_saved_premium),
            Row(R.string.premium_compare_family, R.string.premium_compare_family_free, R.string.premium_compare_family_premium),
            Row(R.string.premium_compare_wrapped, R.string.premium_compare_dash, R.string.premium_compare_check),
            Row(R.string.premium_compare_themes, R.string.premium_compare_themes_free, R.string.premium_compare_themes_premium),
            Row(R.string.premium_compare_cloud, R.string.premium_compare_dash, R.string.premium_compare_check),
            Row(R.string.premium_compare_widget, R.string.premium_compare_dash, R.string.premium_compare_check),
            Row(R.string.premium_compare_ads, R.string.premium_compare_ads_free, R.string.premium_compare_ads_premium)
        ).forEach {
            addCompareRow(getString(it.label), getString(it.free), getString(it.premium), false)
        }
    }

    private fun addCompareRow(label: String, free: String, premium: String, header: Boolean) {
        val ctx = requireContext()
        if (b.compareRows.childCount > 0) {
            b.compareRows.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                setBackgroundColor(Color.argb(16, 255, 255, 255))
            })
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        row.addView(TextView(ctx).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (header) 9f else 11f)
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f)
        })
        row.addView(TextView(ctx).apply {
            text = free
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (header) 9f else 10f)
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            alpha = if (header) 0.9f else 0.75f
            letterSpacing = if (header) 0.1f else 0f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(TextView(ctx).apply {
            text = premium
            gravity = Gravity.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (header) 9f else 10f)
            setTextColor(ContextCompat.getColor(ctx, R.color.gold))
            setTypeface(typeface, Typeface.BOLD)
            letterSpacing = if (header) 0.1f else 0f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f)
        })
        b.compareRows.addView(row)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
