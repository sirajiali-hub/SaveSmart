@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.savesmart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// ---------------------------------------------------------------- colours from the agreed design
object Brand {
    val Green = Color(0xFF0F4D2F)       // dark green: summary card, buttons
    val Bar = Color(0xFF2E7D50)         // progress bars, + amounts
    val Orange = Color(0xFFF2A541)      // New goal and Create goal buttons
    val OrangeSoft = Color(0xFFFCEBD3)  // Save weekly tile, due soon chip, summary box
    val OrangeText = Color(0xFF8A4B00)
    val Cream = Color(0xFFEFF0EA)       // screen background
    val Line = Color(0xFFE2E3DC)        // borders and empty bar
    val Muted = Color(0xFF6B6F69)       // small grey text
    val Ink = Color(0xFF1C1F1D)         // main text
}

private val dayMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM")
private val fullDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")
private fun amount(v: Double): String = "%,.0f".format(v)

// ---------------------------------------------------------------- small building blocks
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Brand.Line)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brand.Bar))
    }
}

@Composable
fun CircleButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White)
            .border(1.dp, Brand.Line, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(symbol, fontSize = 20.sp, color = Brand.Ink) }
}

@Composable
fun WhiteCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
            .border(1.dp, Brand.Line, RoundedCornerShape(18.dp))
    ) { content() }
}

@Composable
fun Pill(text: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Brand.Green else Color.White)
            .border(1.dp, if (selected) Brand.Green else Brand.Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, fontSize = 14.sp, color = if (selected) Color.White else Brand.Ink,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Brand.Ink)
}

@Composable
fun BrandField(value: String, onChange: (String) -> Unit, placeholder: String, number: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder, color = Brand.Muted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Brand.Green,
            unfocusedBorderColor = Brand.Line
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun BigButton(text: String, color: Color, textColor: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = textColor),
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun DateField(date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
            .border(1.dp, Brand.Line, RoundedCornerShape(14.dp)).clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(date.format(fullDate), fontSize = 16.sp, color = Brand.Ink, modifier = Modifier.weight(1f))
        Text("📅", fontSize = 18.sp)
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

// ---------------------------------------------------------------- 1. My goals
@Composable
fun GoalsScreen(dao: SaveSmartDao, onOpen: (Int) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val goals by remember { dao.goalsWithSaved() }.collectAsState(initial = null as List<GoalWithSaved>?)
    val monthStart = LocalDate.now().withDayOfMonth(1).toEpochDay()
    val thisMonth by remember(monthStart) { dao.savedSince(monthStart) }.collectAsState(initial = 0.0)
    var showSettings by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize()) {
        val list = goals
        if (list == null) {
            Text("Loading...", modifier = Modifier.padding(24.dp))
        } else {
            val all = list.map { it.toGoal() }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Habari, comrade", fontSize = 14.sp, color = Brand.Muted)
                            Text("My goals", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Brand.Ink)
                        }
                        CircleButton("⚙") { showSettings = true }
                    }
                }
                item { SummaryCard(goalCount = all.size, total = all.sumOf { it.saved }, thisMonth = thisMonth, stillToSave = all.sumOf { it.remaining() }) }
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Active goals", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("Sorted by deadline", fontSize = 13.sp, color = Brand.Muted)
                    }
                }
                if (all.isEmpty()) {
                    item { Text("No goals yet. Tap New goal to add one, for example your Sem 2 fee balance.", color = Brand.Muted) }
                }
                items(list, key = { it.goal.id }) { row -> GoalCard(goal = row.toGoal(), onClick = { onOpen(row.goal.id) }) }
                item {
                    Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Top) {
                        Text("💡", fontSize = 16.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Save part of your HELB upkeep the day it lands.", fontSize = 14.sp, color = Brand.Muted)
                    }
                }
            }
        }
        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("Reminders") },
                text = {
                    Text(
                        "SaveSmart checks your goals every evening at 7 pm.\n\n" +
                        "Daily: a reminder every day.\nWeekly: every Monday.\nHELB day: on the 1st of each month.\n\n" +
                        "Each goal uses the reminder you picked when you created it."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        context.sendBroadcast(Intent(context, ReminderReceiver::class.java).putExtra("test", true))
                        showSettings = false
                    }) { Text("Send a test reminder now") }
                },
                dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Close") } }
            )
        }
        ExtendedFloatingActionButton(
            onClick = onAdd,
            containerColor = Brand.Orange,
            contentColor = Brand.Ink,
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)
        ) { Text("+  New goal", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
fun SummaryCard(goalCount: Int, total: Double, thisMonth: Double, stillToSave: Double) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brand.Green).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "Total saved across $goalCount goal" + if (goalCount == 1) "" else "s",
            fontSize = 14.sp, color = Color.White.copy(alpha = 0.75f)
        )
        Text(kes(total), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryTile("This month", "+ " + kes(thisMonth), Modifier.weight(1f))
            SummaryTile("Still to save", kes(stillToSave), Modifier.weight(1f))
        }
    }
}

@Composable
fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.12f)).padding(12.dp)) {
        Text(label, fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
fun GoalCard(goal: Goal, onClick: () -> Unit) {
    val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), goal.deadline)
    val soon = daysLeft <= 45
    WhiteCard(modifier = Modifier.clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(goal.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    "Due " + goal.deadline.format(dayMonth),
                    fontSize = 12.sp, fontWeight = FontWeight.Medium,
                    color = if (soon) Brand.OrangeText else Brand.Muted,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (soon) Brand.OrangeSoft else Brand.Line)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            ProgressBar(goal.progress())
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("KES ${amount(goal.saved)} of ${amount(goal.target)}", fontSize = 14.sp, color = Brand.Muted, modifier = Modifier.weight(1f))
                Text("${(goal.progress() * 100).toInt()}%", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------------------------------------------------------- 2. Goal detail
@Composable
fun GoalDetailScreen(dao: SaveSmartDao, goalId: Int, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val row by remember(goalId) { dao.goalWithSaved(goalId) }.collectAsState(initial = null)
    val deposits by remember(goalId) { dao.depositsFor(goalId) }.collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<DepositEntity?>(null) }

    val r = row
    if (r == null) {
        Column(modifier = modifier.padding(20.dp)) {
            CircleButton("‹", onBack)
            Text("Loading...", modifier = Modifier.padding(top = 16.dp))
        }
        return
    }
    val goal = r.toGoal()

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CircleButton("‹", onBack)
            Text(goal.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            CircleButton("✎") { editing = true }
        }

        WhiteCard {
            Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(goal.progress())
                Spacer(Modifier.width(18.dp))
                Column {
                    Text("Saved so far", fontSize = 14.sp, color = Brand.Muted)
                    Text(kes(goal.saved), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("of ${kes(goal.target)} by ${goal.deadline.format(fullDate)}", fontSize = 13.sp, color = Brand.Muted)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTile("Remaining", kes(goal.remaining()), Modifier.weight(1f))
            InfoTile("Weeks left", goal.weeksLeft().toString(), Modifier.weight(1f))
            if (goal.remaining() == 0.0) {
                InfoTile("Status", "Reached 🎉", Modifier.weight(1f), highlight = true)
            } else {
                InfoTile("Save weekly", kes(goal.weeklyNeeded()), Modifier.weight(1f), highlight = true)
            }
        }

        BigButton("+  Add savings", Brand.Green, Color.White) { adding = true }

        Text("Savings history", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
        if (deposits.isEmpty()) {
            Text("No savings yet. Tap Add savings to record your first amount.", color = Brand.Muted)
        } else {
            WhiteCard {
                Column {
                    deposits.forEachIndexed { i, d ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { removing = d }.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.note.ifBlank { "Savings" }, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    LocalDate.ofEpochDay(d.date).format(dayMonth) + " · via " + d.method,
                                    fontSize = 12.sp, color = Brand.Muted
                                )
                            }
                            Text("+ " + amount(d.amount), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Brand.Bar)
                        }
                        if (i < deposits.size - 1) HorizontalDivider(color = Brand.Line)
                    }
                }
            }
            Text("Tap an entry to remove it.", fontSize = 12.sp, color = Brand.Muted)
        }
    }

    if (adding) {
        AddSavingsDialog(
            onDismiss = { adding = false },
            onAdd = { value, note, method ->
                adding = false
                scope.launch {
                    dao.insertDeposit(
                        DepositEntity(goalId = goalId, amount = value, date = LocalDate.now().toEpochDay(), note = note, method = method)
                    )
                }
            }
        )
    }

    removing?.let { d ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove this saving?") },
            text = { Text("${kes(d.amount)}, ${d.note.ifBlank { "Savings" }}, ${LocalDate.ofEpochDay(d.date).format(fullDate)}") },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    scope.launch { dao.deleteDeposit(d) }
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } }
        )
    }

    if (editing) {
        EditGoalDialog(
            goal = r.goal,
            onDismiss = { editing = false },
            onSave = { updated ->
                editing = false
                scope.launch { dao.updateGoal(updated) }
            },
            onDelete = {
                editing = false
                scope.launch {
                    dao.deleteDepositsFor(goalId)
                    dao.deleteGoalById(goalId)
                    onBack()
                }
            }
        )
    }
}

@Composable
fun ProgressRing(fraction: Float) {
    Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(Brand.Line, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(width = stroke))
            drawArc(Brand.Bar, startAngle = -90f, sweepAngle = 360f * fraction.coerceIn(0f, 1f), useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(width = stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(fraction * 100).toInt()}%", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("saved", fontSize = 12.sp, color = Brand.Muted)
        }
    }
}

@Composable
fun InfoTile(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(if (highlight) Brand.OrangeSoft else Color.White)
            .border(1.dp, if (highlight) Brand.OrangeSoft else Brand.Line, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Text(label, fontSize = 12.sp, color = if (highlight) Brand.OrangeText else Brand.Muted)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AddSavingsDialog(onDismiss: () -> Unit, onAdd: (Double, String, String) -> Unit) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("M-PESA") }
    val value = amountText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add savings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FieldLabel("Amount (KES)")
                BrandField(amountText, { amountText = it }, "e.g. 1,500", number = true)
                FieldLabel("What was it?")
                BrandField(note, { note = it }, "e.g. HELB upkeep")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("HELB upkeep") { note = "HELB upkeep" }
                    Pill("Pocket money") { note = "Pocket money from home" }
                }
                FieldLabel("Paid via")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("M-PESA", selected = method == "M-PESA") { method = "M-PESA" }
                    Pill("Cash", selected = method == "cash") { method = "cash" }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = value != null && value > 0, onClick = { if (value != null) onAdd(value, note.trim(), method) }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditGoalDialog(goal: GoalEntity, onDismiss: () -> Unit, onSave: (GoalEntity) -> Unit, onDelete: () -> Unit) {
    var name by remember { mutableStateOf(goal.name) }
    var targetText by remember { mutableStateOf("%.0f".format(goal.target)) }
    var deadline by remember { mutableStateOf(LocalDate.ofEpochDay(goal.deadline)) }
    var confirmDelete by remember { mutableStateOf(false) }
    val target = targetText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FieldLabel("Name")
                BrandField(name, { name = it }, "Goal name")
                FieldLabel("Target amount (KES)")
                BrandField(targetText, { targetText = it }, "e.g. 50,000", number = true)
                FieldLabel("Deadline")
                DateField(deadline) { deadline = it }
                TextButton(onClick = { confirmDelete = true }) { Text("Delete this goal", color = Color(0xFFB3261E)) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && target != null && target > 0,
                onClick = { if (target != null) onSave(goal.copy(name = name.trim(), target = target, deadline = deadline.toEpochDay())) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${goal.name}?") },
            text = { Text("This removes the goal and all its savings records.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

// ---------------------------------------------------------------- 3. New goal
@Composable
fun AddGoalScreen(dao: SaveSmartDao, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf(LocalDate.now().plusMonths(6)) }
    var savedText by remember { mutableStateOf("") }
    var reminder by remember { mutableStateOf("Weekly") }
    var error by remember { mutableStateOf<String?>(null) }
    val target = targetText.toDoubleOrNull()
    val already = savedText.toDoubleOrNull() ?: 0.0

    Column(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleButton("✕", onDone)
            Spacer(Modifier.width(14.dp))
            Text("New goal", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        FieldLabel("What are you saving for?")
        BrandField(name, { name = it }, "e.g. New laptop")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Fee balance") { name = "Fee balance" }
            Pill("Hostel rent") { name = "Hostel rent" }
            Pill("Attachment fare") { name = "Attachment fare" }
        }
        Row { Pill("Laptop") { name = "New laptop" } }

        FieldLabel("Target amount (KES)")
        BrandField(targetText, { targetText = it }, "e.g. 50,000", number = true)

        FieldLabel("Deadline")
        DateField(deadline) { deadline = it }

        FieldLabel("Already saved (optional)")
        BrandField(savedText, { savedText = it }, "e.g. 10,000", number = true)

        FieldLabel("Remind me to save")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Daily", "Weekly", "HELB day").forEach { option ->
                Pill(option, selected = reminder == option, modifier = Modifier.weight(1f)) { reminder = option }
            }
        }

        if (target != null && target > 0) {
            val preview = Goal(name, target, already, deadline)
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.OrangeSoft).padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text("🕑", fontSize = 18.sp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Save ${kes(preview.weeklyNeeded())} a week", fontWeight = FontWeight.Bold, color = Brand.OrangeText)
                    Text(
                        "for ${preview.weeksLeft()} weeks to reach ${kes(target)} by ${deadline.format(fullDate)}",
                        fontSize = 13.sp, color = Brand.OrangeText
                    )
                }
            }
        }

        error?.let { Text(it, color = Color(0xFFB3261E)) }
        Spacer(Modifier.height(8.dp))
        BigButton("Create goal", Brand.Orange, Brand.Ink) {
            error = when {
                name.isBlank() -> "Tell us what you are saving for."
                target == null || target <= 0 -> "Enter a target amount in KES."
                !deadline.isAfter(LocalDate.now()) -> "Pick a deadline after today."
                target != null && already >= target -> "Already saved is more than the target."
                else -> null
            }
            if (error == null && target != null) {
                scope.launch {
                    val id = dao.insertGoal(
                        GoalEntity(name = name.trim(), target = target, deadline = deadline.toEpochDay(), reminder = reminder)
                    ).toInt()
                    if (already > 0) {
                        dao.insertDeposit(
                            DepositEntity(goalId = id, amount = already, date = LocalDate.now().toEpochDay(), note = "Already saved", method = "cash")
                        )
                    }
                    onDone()
                }
            }
        }
    }
}
