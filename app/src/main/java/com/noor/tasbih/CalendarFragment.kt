package com.noor.tasbih

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.noor.tasbih.databinding.FragmentCalendarBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale

class CalendarFragment : Fragment() {
    private var _binding: FragmentCalendarBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentCalendarBinding.inflate(i, c, false)
        return binding.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        val ctx = requireContext()
        var cur = Date()
        fun info() {
            val cal = Calendar.getInstance().apply { time = cur }
            val sb = StringBuilder(SimpleDateFormat(getString(R.string.calendar_date_format), Locale.ENGLISH).format(cur))
            sb.append("\n").append(Hijri.format(ctx, cur))
            Hijri.events(ctx, cur).forEach { sb.append("\n🌙 ").append(it) }
            Store.bdays(ctx).filter { it.month == cal.get(Calendar.MONTH) + 1 && it.day == cal.get(Calendar.DAY_OF_MONTH) }
                .forEach { sb.append("\n🎂 ").append(getString(R.string.birthday_display_name, it.name)) }
            binding.tvInfo.text = sb
            binding.tvHeader.text = Hijri.format(ctx, cur)
            val a = Store.getInt(ctx, "hadj")
            binding.btnAdj.text = getString(R.string.hijri_adjust_format, if (a > 0) "+$a" else "$a")
        }
        binding.cal.setOnDateChangeListener { _, y, m, d -> cur = GregorianCalendar(y, m, d).time; info() }
        binding.btnBirthdays.setOnClickListener {
            (activity as? MainActivity)?.push(BirthdaysFragment())
        }
        binding.btnAdj.setOnClickListener {
            val a = Store.getInt(ctx, "hadj")
            Store.putInt(ctx, "hadj", if (a >= 1) -1 else a + 1)
            info()
        }
        info()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
