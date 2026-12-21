package com.shruti.wanderstow.weather

import java.time.LocalDate

internal data class DailyForecast(
    val date: LocalDate,
    val highCelsius: Double,
    val lowCelsius: Double,
    val precipitationChance: Int?,
)
