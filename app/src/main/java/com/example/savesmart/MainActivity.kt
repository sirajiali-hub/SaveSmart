package com.example.savesmart

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = SaveSmartDatabase.get(this)
        val dao = db.dao()
        val insights = db.insightsDao()
        Reminders.schedule(this)              // checks every evening at 7 pm
        setContent {
            // Android 13 and newer: ask once for permission to show reminders
            val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Brand.Green,
                    onPrimary = Color.White,
                    secondary = Brand.Orange,
                    onSecondary = Brand.Ink,
                    background = Brand.Cream,
                    onBackground = Brand.Ink,
                    surface = Color.White,
                    onSurface = Brand.Ink,
                    outline = Brand.Line
                )
            ) {
                SaveSmartApp(dao = dao, insights = insights)
            }
        }
    }
}

fun kes(amount: Double): String = "KES " + "%,.0f".format(amount)

// the screens inside the Goals tab
sealed interface Screen {
    data object Goals : Screen
    data object AddGoal : Screen
    data class Detail(val goalId: Int) : Screen
}

// the four tabs at the bottom
enum class Tab(val label: String) {
    Goals("Goals"),
    Savings("Savings"),
    Insights("Insights"),
    Profile("Profile")
}

@Composable
fun SaveSmartApp(dao: SaveSmartDao, insights: InsightsDao) {
    var tab by remember { mutableStateOf(Tab.Goals) }
    var screen by remember { mutableStateOf<Screen>(Screen.Goals) }
    val onMainScreen = screen == Screen.Goals

    // back button: from a goal screen to My goals, from another tab to Goals
    BackHandler(enabled = !onMainScreen) { screen = Screen.Goals }
    BackHandler(enabled = onMainScreen && tab != Tab.Goals) { tab = Tab.Goals }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Brand.Cream,
        bottomBar = {
            AnimatedVisibility(visible = onMainScreen, enter = fadeIn(), exit = fadeOut()) {
                FloatingTabBar(selected = tab, onSelect = { tab = it })
            }
        }
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        Crossfade(targetState = tab, animationSpec = tween(250), label = "tabs") { current ->
            when (current) {
                Tab.Goals -> AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        if (targetState is Screen.Goals) {
                            (slideInHorizontally(tween(280)) { -it / 4 } + fadeIn(tween(280))) togetherWith
                                    (slideOutHorizontally(tween(280)) { it / 4 } + fadeOut(tween(200)))
                        } else {
                            (slideInHorizontally(tween(280)) { it / 4 } + fadeIn(tween(280))) togetherWith
                                    (slideOutHorizontally(tween(280)) { -it / 4 } + fadeOut(tween(200)))
                        }
                    },
                    label = "goalScreens"
                ) { s ->
                    when (s) {
                        Screen.Goals -> GoalsScreen(
                            dao = dao,
                            onOpen = { id -> screen = Screen.Detail(id) },
                            onAdd = { screen = Screen.AddGoal },
                            modifier = modifier
                        )
                        Screen.AddGoal -> AddGoalScreen(dao = dao, onDone = { screen = Screen.Goals }, modifier = modifier)
                        is Screen.Detail -> GoalDetailScreen(
                            dao = dao,
                            goalId = s.goalId,
                            onBack = { screen = Screen.Goals },
                            modifier = modifier
                        )
                    }
                }
                Tab.Savings -> SavingsScreen(dao = insights, modifier = modifier)
                Tab.Insights -> InsightsScreen(dao = insights, modifier = modifier)
                Tab.Profile -> ProfileScreen(modifier = modifier)
            }
        }
    }
}

@Composable
fun FloatingTabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .shadow(18.dp, shape, ambientColor = Brand.Green.copy(alpha = 0.3f), spotColor = Brand.Green.copy(alpha = 0.3f))
            .background(Color.White, shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Tab.entries.forEach { t ->
            val isOn = t == selected
            val pill by animateColorAsState(
                targetValue = if (isOn) Brand.Green else Color.Transparent,
                animationSpec = tween(250),
                label = "pill"
            )
            val textColor by animateColorAsState(
                targetValue = if (isOn) Color.White else Brand.Ink.copy(alpha = 0.55f),
                animationSpec = tween(250),
                label = "tabText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(pill)
                    .clickable {
                        if (!isOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(t)
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    t.label,
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}