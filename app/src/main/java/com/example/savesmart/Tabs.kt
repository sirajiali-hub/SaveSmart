package com.example.savesmart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- helpers ----------

private const val DAY_MS = 86_400_000L
private val Danger = Color(0xFFC0392B)
private val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val dayFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

// dates are saved as days since 1970; this also copes with milliseconds
private fun toMillis(value: Long): Long = if (value < 100_000L) value * DAY_MS else value

private fun monthKey(ms: Long): Int {
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    return c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
}

@Composable
private fun TabTitle(title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 4.dp)) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Brand.Ink)
        Text(subtitle, fontSize = 14.sp, color = Brand.Ink.copy(alpha = 0.6f), modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun TabCard(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, shape, ambientColor = Brand.Green.copy(alpha = 0.12f), spotColor = Brand.Green.copy(alpha = 0.12f))
            .background(color, shape)
            .padding(20.dp),
        content = content
    )
}

@Composable
private fun ProgressLine(fraction: Float, color: Color, track: Color = Brand.Line) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
private fun Pill(text: String, on: Boolean, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (on) Color.White else Brand.Ink.copy(alpha = 0.7f),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (on) Brand.Green else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
    )
}

@Composable
private fun StatusTag(text: String, color: Color) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

// ---------- Savings tab ----------

@Composable
fun SavingsScreen(dao: InsightsDao, modifier: Modifier = Modifier) {
    val deposits by remember { dao.allDeposits() }.collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf<Int?>(null) }
    val goals = deposits.map { it.goalId to it.goalName }.distinct()
    val shown = if (filter == null) deposits else deposits.filter { it.goalId == filter }
    val total = shown.sumOf { it.amount }
    val mpesa = shown.filter { it.method.contains("pesa", ignoreCase = true) }.sumOf { it.amount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TabTitle("Savings", "Every deposit across your goals") }

        item {
            TabCard(color = Brand.Green) {
                Text("Total saved", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                Text(kes(total), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 14.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("M-PESA", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(kes(mpesa), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Cash", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(kes(total - mpesa), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Deposits", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text("${shown.size}", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (goals.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Pill("All", filter == null) { filter = null } }
                    items(goals) { (id, name) -> Pill(name, filter == id) { filter = id } }
                }
            }
        }

        if (shown.isEmpty()) {
            item {
                TabCard {
                    Text("No savings yet", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp)
                    Text("Open a goal and tap Add savings. Every deposit will show here.",
                        color = Brand.Ink.copy(alpha = 0.6f), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        items(shown, key = { it.id }) { d -> DepositItem(d) }
    }
}

@Composable
private fun DepositItem(d: DepositRow) {
    val isMpesa = d.method.contains("pesa", ignoreCase = true)
    val tint = if (isMpesa) Brand.Green else Brand.Orange
    val details = buildList {
        add(d.method)
        add(dayFormat.format(Date(toMillis(d.date))))
        if (d.note.isNotBlank()) add(d.note)
    }
    TabCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (isMpesa) "M" else "C", fontWeight = FontWeight.Bold, color = tint)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(d.goalName, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Brand.Ink)
                Text(details.joinToString("  ·  "), fontSize = 12.sp, color = Brand.Ink.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 2.dp))
            }
            Text("+" + kes(d.amount), fontWeight = FontWeight.Bold, color = Brand.Green, fontSize = 15.sp)
        }
    }
}

// ---------- Insights tab ----------

@Composable
fun InsightsScreen(dao: InsightsDao, modifier: Modifier = Modifier) {
    val deposits by remember { dao.allDeposits() }.collectAsState(initial = emptyList())
    val goals by remember { dao.goalTotals() }.collectAsState(initial = emptyList())
    val now = System.currentTimeMillis()
    val thisMonth = monthKey(now)
    val byMonth = deposits.groupBy { monthKey(toMillis(it.date)) }.mapValues { e -> e.value.sumOf { it.amount } }
    val savedThisMonth = byMonth[thisMonth] ?: 0.0
    val savedLastMonth = byMonth[thisMonth - 1] ?: 0.0
    val change = when {
        savedLastMonth > 0 -> "%+.0f%% compared with last month".format((savedThisMonth / savedLastMonth - 1) * 100)
        savedThisMonth > 0 -> "Your first month of saving. Keep going."
        else -> "Nothing saved yet this month"
    }
    val months = (thisMonth - 5..thisMonth).map { it to (byMonth[it] ?: 0.0) }
    val maxMonth = months.maxOf { it.second }
    val totalSaved = goals.sumOf { it.saved }
    val totalTarget = goals.sumOf { it.target }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TabTitle("Insights", "How your saving is going") }

        item {
            TabCard(color = Brand.Green) {
                Text("Saved this month", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                Text(kes(savedThisMonth), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp))
                Text(change, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }

        item {
            TabCard {
                Text("Last 6 months", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp)
                Row(
                    Modifier.fillMaxWidth().height(150.dp).padding(top = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    months.forEach { (key, value) ->
                        val fraction = if (maxMonth > 0) (value / maxMonth).toFloat() else 0f
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .width(26.dp)
                                    .height((100f * fraction).coerceAtLeast(4f).dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (key == thisMonth) Brand.Green else Brand.Green.copy(alpha = 0.25f))
                            )
                            Text(monthNames[key % 12], fontSize = 12.sp, color = Brand.Ink.copy(alpha = 0.6f),
                                modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }

        if (goals.isNotEmpty()) {
            item {
                TabCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("All goals", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp,
                            modifier = Modifier.weight(1f))
                        Text(
                            if (totalTarget > 0) "${(totalSaved / totalTarget * 100).toInt()}%" else "0%",
                            fontWeight = FontWeight.Bold, color = Brand.Green, fontSize = 16.sp
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    ProgressLine(if (totalTarget > 0) (totalSaved / totalTarget).toFloat() else 0f, Brand.Green)
                    Text("${kes(totalSaved)} of ${kes(totalTarget)}", fontSize = 13.sp,
                        color = Brand.Ink.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))
                }
            }
            item {
                Text("Your goals", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 18.sp,
                    modifier = Modifier.padding(top = 8.dp))
            }
            items(goals, key = { it.id }) { g ->
                val lastFourWeeks = deposits
                    .filter { it.goalId == g.id && toMillis(it.date) >= now - 28 * DAY_MS }
                    .sumOf { it.amount }
                GoalStatusItem(g, weeklyPace = lastFourWeeks / 4.0, now = now)
            }
        } else {
            item {
                TabCard {
                    Text("No goals yet", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp)
                    Text("Create a goal on the Goals tab and your progress will show here.",
                        color = Brand.Ink.copy(alpha = 0.6f), fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun GoalStatusItem(g: GoalTotal, weeklyPace: Double, now: Long) {
    val left = (g.target - g.saved).coerceAtLeast(0.0)
    val weeksLeft = (toMillis(g.deadline) - now) / (7.0 * DAY_MS)
    val needed = if (weeksLeft > 0) left / weeksLeft.coerceAtLeast(1.0) else left
    val (label, color, detail) = when {
        g.saved >= g.target -> Triple("Done", Brand.Green, "Target reached")
        weeksLeft <= 0 -> Triple("Overdue", Danger, "${kes(left)} still to save after the deadline")
        weeklyPace >= needed -> Triple("On track", Brand.Green, "You save about ${kes(weeklyPace)} a week, you need ${kes(needed)}")
        else -> Triple("Behind", Brand.Orange, "Save ${kes(needed)} a week to finish on time")
    }
    val fraction = if (g.target > 0) (g.saved / g.target).toFloat() else 0f

    TabCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(g.name, fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp,
                modifier = Modifier.weight(1f))
            StatusTag(label, color)
        }
        Spacer(Modifier.height(12.dp))
        ProgressLine(fraction, color)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("${kes(g.saved)} of ${kes(g.target)}", fontSize = 13.sp, color = Brand.Ink.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f))
            Text("${(fraction.coerceIn(0f, 1f) * 100).toInt()}%", fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, color = Brand.Ink)
        }
        Text(detail, fontSize = 13.sp, color = Brand.Ink.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp))
    }
}

// ---------- Profile tab ----------

@Composable
fun ProfileScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TabTitle("Profile", "Your reminders and saving tips") }

        item {
            TabCard {
                Text("Reminders", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp)
                Text(
                    "SaveSmart checks your goals every evening at 7 pm and reminds you when a saving is due. " +
                            "You choose Daily, Weekly or HELB day for each goal when you create it.",
                    fontSize = 14.sp, color = Brand.Ink.copy(alpha = 0.65f), modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        item {
            TabCard {
                Text("Saving tips", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp)
                listOf(
                    "Save part of your HELB the day it lands, before you start spending.",
                    "Keep savings in a locked account, such as M-Shwari Lock Savings, so they are harder to touch.",
                    "Small and regular beats big and rare. KES 200 every week is over KES 10,000 a year."
                ).forEach { tip ->
                    Row(Modifier.padding(top = 10.dp)) {
                        Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(Brand.Orange))
                        Text(tip, fontSize = 14.sp, color = Brand.Ink.copy(alpha = 0.75f),
                            modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        }

        item {
            TabCard {
                Text("About", fontWeight = FontWeight.SemiBold, color = Brand.Ink, fontSize = 16.sp)
                Text(
                    "SaveSmart helps students save towards fees, rent, fare and more. Your data stays on this phone.",
                    fontSize = 14.sp, color = Brand.Ink.copy(alpha = 0.65f), modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}