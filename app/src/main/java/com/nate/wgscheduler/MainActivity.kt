package com.nate.wgscheduler

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WGSchedulerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SchedulerScreen()
                }
            }
        }
    }
}

// ── Theme ──

@Composable
fun WGSchedulerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = dynamicDarkColorScheme(LocalContext.current),
        content = content
    )
}

// ── Main Screen ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulerScreen() {
    val context = LocalContext.current
    val prefs = remember { PrefsManager(context) }

    var tunnelName by remember { mutableStateOf(prefs.tunnelName) }
    var onHour by remember { mutableIntStateOf(prefs.onHour) }
    var onMinute by remember { mutableIntStateOf(prefs.onMinute) }
    var offHour by remember { mutableIntStateOf(prefs.offHour) }
    var offMinute by remember { mutableIntStateOf(prefs.offMinute) }
    var isEnabled by remember { mutableStateOf(prefs.isEnabled) }

    var showOnPicker by remember { mutableStateOf(false) }
    var showOffPicker by remember { mutableStateOf(false) }
    var showAlarmPermission by remember { mutableStateOf(false) }
    var hasTunnelPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, "com.wireguard.android.permission.CONTROL_TUNNELS"
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Launcher to request the CONTROL_TUNNELS runtime permission
    val tunnelPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasTunnelPermission = granted
    }

    // Check permissions on launch
    LaunchedEffect(Unit) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!alarmManager.canScheduleExactAlarms()) {
            showAlarmPermission = true
        }
        // Request tunnel control permission if not granted
        if (!hasTunnelPermission) {
            tunnelPermissionLauncher.launch("com.wireguard.android.permission.CONTROL_TUNNELS")
        }
    }

    fun saveAndSchedule() {
        prefs.tunnelName = tunnelName
        prefs.onHour = onHour
        prefs.onMinute = onMinute
        prefs.offHour = offHour
        prefs.offMinute = offMinute
        prefs.isEnabled = isEnabled

        if (isEnabled && tunnelName.isNotBlank()) {
            ScheduleManager.scheduleAll(context)
        } else {
            ScheduleManager.cancelAll(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WG Scheduler") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Exact alarm permission banner
            if (showAlarmPermission) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Exact alarm permission required",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "This app needs the \"Alarms & reminders\" permission to toggle WireGuard at exact times.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            )
                        }) {
                            Text("Grant Permission")
                        }
                    }
                }
            }

            // Tunnel control permission banner
            if (!hasTunnelPermission) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Tunnel control permission required",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "WireGuard must grant this app permission to control tunnels. Make sure \"Allow remote control\" is enabled in the WireGuard app settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(onClick = {
                            tunnelPermissionLauncher.launch(
                                "com.wireguard.android.permission.CONTROL_TUNNELS"
                            )
                        }) {
                            Text("Grant Permission")
                        }
                    }
                }
            }

            // Tunnel name
            OutlinedTextField(
                value = tunnelName,
                onValueChange = {
                    tunnelName = it
                    saveAndSchedule()
                },
                label = { Text("WireGuard tunnel name") },
                placeholder = { Text("e.g. home-vpn") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // ON time card
            TimeCard(
                label = "Turn ON",
                hour = onHour,
                minute = onMinute,
                onClick = { showOnPicker = true }
            )

            // OFF time card
            TimeCard(
                label = "Turn OFF",
                hour = offHour,
                minute = offMinute,
                onClick = { showOffPicker = true }
            )

            // Enable/disable toggle
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isEnabled)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            if (isEnabled) "Schedule active" else "Schedule inactive",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (isEnabled && tunnelName.isNotBlank()) {
                            Text(
                                nextAlarmText(onHour, onMinute, offHour, offMinute),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = {
                            isEnabled = it
                            saveAndSchedule()
                        },
                        enabled = tunnelName.isNotBlank()
                    )
                }
            }

            // Setup reminder
            if (isEnabled) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Checklist",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "1. WireGuard app → Settings → enable \"Allow remote control\"\n" +
                            "2. When prompted, grant this app the tunnel control permission\n" +
                            "3. Disable battery optimization for this app in system Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Time picker dialogs
    if (showOnPicker) {
        TimePickerDialog(
            initialHour = onHour,
            initialMinute = onMinute,
            title = "Turn ON time",
            onConfirm = { h, m ->
                onHour = h
                onMinute = m
                showOnPicker = false
                saveAndSchedule()
            },
            onDismiss = { showOnPicker = false }
        )
    }

    if (showOffPicker) {
        TimePickerDialog(
            initialHour = offHour,
            initialMinute = offMinute,
            title = "Turn OFF time",
            onConfirm = { h, m ->
                offHour = h
                offMinute = m
                showOffPicker = false
                saveAndSchedule()
            },
            onDismiss = { showOffPicker = false }
        )
    }
}

// ── Components ──

@Composable
fun TimeCard(label: String, hour: Int, minute: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(
                formatTime(hour, minute),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Light
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    title: String,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = state)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// ── Helpers ──

fun formatTime(hour: Int, minute: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
    }
    val h = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
    val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
    return String.format(Locale.US, "%d:%02d %s", h, minute, amPm)
}

fun nextAlarmText(onH: Int, onM: Int, offH: Int, offM: Int): String {
    val now = Calendar.getInstance()

    val onTime = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, onH)
        set(Calendar.MINUTE, onM)
        set(Calendar.SECOND, 0)
        if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
    }

    val offTime = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, offH)
        set(Calendar.MINUTE, offM)
        set(Calendar.SECOND, 0)
        if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
    }

    return if (onTime.before(offTime)) {
        "Next: ON at ${formatTime(onH, onM)}"
    } else {
        "Next: OFF at ${formatTime(offH, offM)}"
    }
}
