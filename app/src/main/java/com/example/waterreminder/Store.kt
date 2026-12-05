package com.example.waterreminder

import android.content.Context
import java.time.LocalDate

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("water", Context.MODE_PRIVATE)

    fun loadProfile(): Profile? {
        val name = prefs.getString("name", null) ?: return null
        return Profile(
            name = name,
            ageYears = prefs.getInt("age", 13),
            weightKg = prefs.getFloat("weight", 60f).toDouble(),
            glassMl = prefs.getInt("glass", 250)
        )
    }

    fun saveProfile(p: Profile) {
        prefs.edit()
            .putString("name", p.name)
            .putInt("age", p.ageYears)
            .putFloat("weight", p.weightKg.toFloat())
            .putInt("glass", p.glassMl)
            .apply()
    }

    fun glassesToday(): Int {
        val today = LocalDate.now()
        val key = "d_$today"
        if (prefs.contains(key)) return prefs.getInt(key, 0)
        // старый формат хранения (до появления истории)
        return if (prefs.getString("day", "") == today.toString()) prefs.getInt("count", 0) else 0
    }

    fun setGlassesToday(count: Int) {
        val c = count.coerceAtLeast(0)
        val today = LocalDate.now().toString()
        prefs.edit()
            .putString("day", today)
            .putInt("count", c)
            .putInt("d_$today", c)
            .apply()
    }

    /** Последние n дней, сегодня последним. */
    fun lastDays(n: Int): List<Pair<LocalDate, Int>> {
        val today = LocalDate.now()
        return (n - 1 downTo 0).map { i ->
            val d = today.minusDays(i.toLong())
            d to (if (i == 0) glassesToday() else prefs.getInt("d_$d", 0))
        }
    }
}