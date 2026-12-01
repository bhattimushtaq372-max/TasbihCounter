package com.noor.tasbih

import android.content.Context
import android.icu.util.Calendar
import android.icu.util.IslamicCalendar
import java.util.Date

object Hijri {
    fun parts(context: Context, date: Date): Triple<Int, Int, Int> {
        val cal = IslamicCalendar()
        cal.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        cal.time = Date(date.time + Store.getInt(context, "hadj") * 86400000L)
        return Triple(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH), cal.get(Calendar.YEAR))
    }

    fun format(context: Context, date: Date): String {
        val (a, m, y) = parts(context, date)
        val month = context.resources.getStringArray(R.array.hijri_months)[m]
        return context.getString(R.string.hijri_date_format, a, month, y)
    }

    fun events(context: Context, date: Date): List<String> {
        val (a, m, _) = parts(context, date)
        val r = mutableListOf<String>()
        val cal = Calendar.getInstance().also { it.time = date }
        if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) r.add(context.getString(R.string.friday_event))
        if (a in 13..15) r.add(context.getString(R.string.white_days_event))
        if (m == 0 && a == 10) r.add(context.getString(R.string.ashura_event))
        if (m == 7 && a == 15) r.add(context.getString(R.string.shab_barat_event))
        if (m == 8 && a == 1) r.add(context.getString(R.string.ramadan_first_event))
        if (m == 9 && a == 1) r.add(context.getString(R.string.eid_fitr_event))
        if (m == 11 && a == 10) r.add(context.getString(R.string.eid_adha_event))
        return r
    }
}
