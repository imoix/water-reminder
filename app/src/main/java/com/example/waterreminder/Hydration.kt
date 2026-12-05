package com.example.waterreminder

import kotlin.math.ceil

data class Profile(
    val name: String,
    val ageYears: Int,
    val weightKg: Double,
    val glassMl: Int = 250
)

object Hydration {
    // Ориентир, не медицинская рекомендация. Коэффициент можно менять.
    private const val ML_PER_KG = 30

    fun dailyNormMl(p: Profile): Int =
        (p.weightKg * ML_PER_KG).toInt().coerceIn(1000, 3500)

    fun dailyGlasses(p: Profile): Int =
        ceil(dailyNormMl(p).toDouble() / p.glassMl).toInt()
}