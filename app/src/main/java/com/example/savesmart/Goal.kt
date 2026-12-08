package com.example.savesmart

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

data class Goal(
    val name: String,
    val target: Double,
    val saved: Double,
    val deadline: LocalDate
)

fun Goal.remaining(): Double = (target - saved).coerceAtLeast(0.0)

fun Goal.weeksLeft(today: LocalDate = LocalDate.now()): Long =
    ceil(ChronoUnit.DAYS.between(today, deadline) / 7.0).toLong().coerceAtLeast(1)

fun Goal.weeklyNeeded(today: LocalDate = LocalDate.now()): Double =
    remaining() / weeksLeft(today)

fun Goal.progress(): Float =
    if (target <= 0) 0f else (saved / target).toFloat().coerceIn(0f, 1f)
