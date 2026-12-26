package com.imroy.steptrack

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("steptrack", MODE_PRIVATE) }
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { startTracking() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val permissions = mutableListOf(Manifest.permission.ACTIVITY_RECOGNITION)
        if (Build.VERSION.SDK_INT >= 33) permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        if (permissions.any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) permissionLauncher.launch(permissions.toTypedArray())
        else startTracking()
        setContent { StepTrackScreen(prefs) }
    }

    private fun startTracking() {
        val sm = getSystemService(SENSOR_SERVICE) as SensorManager
        if (sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null &&
            checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(this, StepService::class.java)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
        }
    }
}

@Composable
fun StepTrackScreen(prefs: android.content.SharedPreferences) {
    var steps by remember { mutableIntStateOf(prefs.getLong("today_steps", 0).toInt()) }
    var goal by remember { mutableIntStateOf(prefs.getInt("goal", 10000)) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var tab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) { steps = prefs.getLong("today_steps", 0).toInt(); delay(2000) }
    }
    val progress = (steps.toFloat() / goal).coerceIn(0f, 1f)
    val todayKey = LocalDate.now().toString()
    val streak = calculateStreak(prefs, LocalDate.now(), goal)

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF55D68B), background = Color(0xFF101713),
        surface = Color(0xFF1B2720), onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Color(0xFF101713), bottomBar = {
            NavigationBar(containerColor = Color(0xFF1B2720)) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text("●") }, label = { Text("Today") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("▦") }, label = { Text("Calendar") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Text("🔥") }, label = { Text("Streaks") })
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("STEPTRACK", color = Color(0xFF55D68B), fontSize = 13.sp)
                when (tab) {
                    0 -> {
                        Text("Your activity", fontSize = 26.sp)
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2720))) {
                            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("TODAY'S STEPS", color = Color.LightGray, fontSize = 12.sp)
                                Text("%,d".format(steps), fontSize = 44.sp, color = Color.White)
                                Text("${(progress * 100).toInt()}% of ${"%,d".format(goal)} steps", color = Color.LightGray)
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF55D68B))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard("Current streak", "$streak days", Modifier.weight(1f))
                            StatCard("Goal", "%,d".format(goal), Modifier.weight(1f))
                        }
                        Text("Daily step goal")
                        Slider(value = goal.toFloat(), onValueChange = { goal = (it / 500).toInt() * 500; prefs.edit().putInt("goal", goal).apply() }, valueRange = 1000f..30000f, steps = 57)
                        Text("Goal: ${"%,d".format(goal)} steps")
                        Text("Steps are estimated from your phone's built-in step sensor.")
                    }
                    1 -> {
                        Text("Fitness calendar", fontSize = 26.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
                            Text("${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}")
                            TextButton(onClick = { month = month.plusMonths(1) }) { Text("›") }
                        }
                        val days = (1..month.lengthOfMonth()).toList()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf("M","T","W","T","F","S","S").forEach { Text(it, modifier = Modifier.weight(1f), color = Color.LightGray) } }
                        val offset = month.atDay(1).dayOfWeek.value - 1
                        LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.weight(1f), userScrollEnabled = false) {
                            items(offset) { Spacer(Modifier.size(40.dp)) }
                            items(days) { day ->
                                val date = month.atDay(day)
                                val isToday = date == LocalDate.now()
                                val isSelected = date == selected
                                Box(Modifier.padding(3.dp).aspectRatio(1f).background(
                                    if (isToday) Color(0xFF286B48) else if (isSelected) Color(0xFF34483B) else Color(0xFF1B2720),
                                    RoundedCornerShape(10.dp)).clickable { selected = date },
                                    contentAlignment = Alignment.Center) { Text("$day", color = Color.White) }
                            }
                        }
                        Text("Selected: $selected")
                        Text(if (selected == LocalDate.now()) "$steps steps today" else "Historical step details will appear as daily records are collected.")
                    }
                    else -> {
                        Text("Your streaks", fontSize = 26.sp)
                        StatCard("Current streak", "$streak days", Modifier.fillMaxWidth())
                        StatCard("Daily goal", "${"%,d".format(goal)} steps", Modifier.fillMaxWidth())
                        Text("A streak is a run of consecutive calendar days meeting your step goal.")
                        Text("Milestones: 3 · 7 · 14 · 30 · 60 · 100 days")
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2720))) {
        Column(Modifier.padding(16.dp)) { Text(label, color = Color.LightGray); Text(value, fontSize = 22.sp) }
    }
}

fun calculateStreak(prefs: android.content.SharedPreferences, today: LocalDate, goal: Int): Int {
    // Current-day count is included only after the goal is reached.
    var date = if (prefs.getLong("today_steps", 0) >= goal) today else today.minusDays(1)
    var count = 0
    while (count < 366) {
        val key = "steps_${date}"
        val value = if (date == today) prefs.getLong("today_steps", 0) else prefs.getLong(key, -1)
        if (value < goal) break
        count++; date = date.minusDays(1)
    }
    return count
}
