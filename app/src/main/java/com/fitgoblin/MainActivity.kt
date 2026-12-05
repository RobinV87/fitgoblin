package com.fitgoblin

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent { FitGoblinTheme { FitGoblin() } }
    }
}

private enum class Tab(val title: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Habits("Habits", Icons.Rounded.CheckCircleOutline),
    Training("Training", Icons.Rounded.FitnessCenter),
    Progress("Progress", Icons.Rounded.BarChart),
    Achievements("Achievements", Icons.Rounded.EmojiEvents),
    Profile("Profile", Icons.Rounded.PersonOutline),
}

@Composable
private fun FitGoblin(model: FitGoblinViewModel = viewModel()) {
    val result by model.records.collectAsStateWithLifecycle()
    val saving by model.saving.collectAsStateWithLifecycle()
    val restoreRevision by model.restoreRevision.collectAsStateWithLifecycle()
    val records = result?.getOrNull()
    var onboardingBackup by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = Charcoal) {
        when {
            result == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            records == null -> Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Couldn’t open your local records.")
                Text("FitGoblin will not reset your database automatically. Check available storage and try again. If the problem persists, keep the app installed and contact support before clearing app data.", textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
                TextButton(onClick = model::retry) { Text("Try again") }
            }
            records.profile == null && onboardingBackup -> BackupScreen(model, false, { onboardingBackup = false }, { onboardingBackup = false })
            records.profile == null -> ProfileForm(null, saving, openBackup = { onboardingBackup = true }) { profile, weight, done ->
                model.saveProfile(profile, weight?.let { newWeight(it) }, true, done)
            }
            else -> key(restoreRevision) { FitGoblinTabs(records.profile, records, model, saving) }
        }
    }
}

@Composable
private fun FitGoblinTabs(profile: UserProfile, records: Records, model: FitGoblinViewModel, saving: Boolean) {
    val weights = records.weights
    val nav = rememberNavController()
    val destination by nav.currentBackStackEntryAsState()
    val weightRevision by model.weightRevision.collectAsStateWithLifecycle()
    var editorRevision by rememberSaveable { mutableLongStateOf(weightRevision) }
    var editorId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editing = weights.firstOrNull { it.id == editorId }
    val visibleWeights = if (profile.trackWeight) weights else emptyList()
    var editorDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val addOnDay: (Long) -> Unit = { day ->
        editorDay = day
        editorRevision = weightRevision
        editorId = 0L
    }
    val addWeight = { addOnDay(LocalDate.now().toEpochDay()) }
    var quickMessage by rememberSaveable { mutableStateOf<String?>(null) }
    val openTab: (Tab) -> Unit = { tab ->
        nav.navigate(tab.name) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        containerColor = Charcoal,
        bottomBar = { FitGoblinNavigation(when (destination?.destination?.route) { "QuickFood" -> Tab.Habits.name; "QuickRide" -> Tab.Training.name; "Backup", "Export" -> Tab.Profile.name; else -> destination?.destination?.route }, openTab) },
    ) { padding ->
        NavHost(nav, startDestination = Tab.Home.name, modifier = Modifier.padding(padding)) {
            composable(Tab.Home.name) {
                HomeScreen(
                    profile, visibleWeights, records.water, records.activities, records.health,
                    adventureProgress(records, LocalDate.now().toEpochDay()), addWeight,
                    addWater = {
                        quickMessage = null
                        model.saveWater(WaterEntry(day = LocalDate.now().toEpochDay(), recordedAt = System.currentTimeMillis(), milliliters = 250)) {
                            quickMessage = if (it) "Added 250 mL of water." else "Couldn’t log water. Try again."
                        }
                    }, addFood = { nav.navigate("QuickFood") }, addRide = { nav.navigate("QuickRide") },
                    saving = saving, quickMessage = quickMessage,
                    openHabits = { openTab(Tab.Habits) }, openTraining = { openTab(Tab.Training) },
                )
            }
            composable(Tab.Habits.name) {
                LogScreen(profile, visibleWeights, records, model, saving, training = false, add = addOnDay) {
                    editorRevision = weightRevision
                    editorId = it.id
                }
            }
            composable(Tab.Training.name) {
                LogScreen(profile, visibleWeights, records, model, saving, training = true, add = addOnDay) {
                    editorRevision = weightRevision
                    editorId = it.id
                }
            }
            composable("QuickFood") {
                LogScreen(profile, visibleWeights, records, model, saving, training = false, quickAction = true, add = addOnDay) {
                    editorRevision = weightRevision; editorId = it.id
                }
            }
            composable("QuickRide") {
                LogScreen(profile, visibleWeights, records, model, saving, training = true, quickAction = true, add = addOnDay) {
                    editorRevision = weightRevision; editorId = it.id
                }
            }
            composable(Tab.Progress.name) {
                ProgressScreen(profile, records.copy(weights = visibleWeights)) { metric ->
                    val trainingMetrics = setOf(StatMetric.Activity, StatMetric.CyclingDistance, StatMetric.Cycling, StatMetric.RegularCycling, StatMetric.ElectricCycling, StatMetric.Lifting, StatMetric.Walking, StatMetric.Steps)
                    openTab(if (metric in trainingMetrics) Tab.Training else Tab.Habits)
                }
            }
            composable(Tab.Achievements.name) { AchievementsScreen(records) }
            composable(Tab.Profile.name) {
                ProfileForm(profile, saving, Modifier.padding(horizontal = 12.dp), openExport = { nav.navigate("Export") }, openBackup = { nav.navigate("Backup") }) { updated, _, done ->
                    model.saveProfile(updated, null, false, done)
                }
            }
            composable("Export") { ExportScreen(records, onBack = { nav.popBackStack() }) }
            composable("Backup") { BackupScreen(model, true, { nav.popBackStack() }, {}) }
        }
    }
    if (profile.trackWeight && editorRevision == weightRevision && (editorId == 0L || editing != null)) {
        WeightEditor(
            profile, editing, editorDay, saving, dismiss = { editorId = null },
            save = model::saveWeight, delete = model::deleteWeight,
        )
    }
}

@Composable
private fun FitGoblinNavigation(route: String?, navigate: (Tab) -> Unit) {
    val labelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp)
    Surface(color = SurfaceDark) {
        Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = Border)
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                Tab.entries.forEach { tab ->
                    val selected = route == tab.name
                    val tint = if (selected) Ember else Muted
                    Column(
                        Modifier.weight(1f).heightIn(min = 62.dp)
                            .selectable(selected, role = Role.Tab, onClick = { navigate(tab) })
                            .padding(horizontal = 2.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(tab.icon, null, tint = tint)
                        Text(tab.title, color = tint, style = labelStyle, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

internal fun newWeight(kg: Double, day: Long = LocalDate.now().toEpochDay()): WeightEntry {
    val now = Instant.now()
    val zone = ZoneId.systemDefault()
    return WeightEntry(kg = kg, recordedAt = now.toEpochMilli(), day = day, zoneId = zone.id)
}
