package com.momai.ui.screens.appointments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.models.Appointment
import com.momai.models.AppointmentStatus
import com.momai.navigation.Screen
import com.momai.ui.theme.*
import com.momai.viewmodels.AppointmentViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentListScreen(
    navController: NavController,
    viewModel: AppointmentViewModel = hiltViewModel()
) {
    val appointments by viewModel.appointments.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val filter by viewModel.filter.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.fetchAppointments()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Appointments",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BabyBlue,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Screen.NewAppointment.route) },
                containerColor = BabyBlue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Appointment")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Filter tabs
            val filters = listOf("upcoming", "past", "all")
            val filterLabels = listOf("Upcoming", "Past", "All")
            TabRow(
                selectedTabIndex = filters.indexOf(filter),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = BabyBlue
            ) {
                filters.forEachIndexed { index, f ->
                    Tab(
                        selected = filter == f,
                        onClick = { viewModel.setFilter(f) },
                        text = { Text(filterLabels[index]) }
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BabyBlue)
                }
            } else if (appointments.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = BabyBlue,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = when (filter) {
                                "upcoming" -> "No upcoming appointments"
                                "past" -> "No past appointments"
                                else -> "No appointments yet"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap + to create one",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Group appointments by date
                val grouped = groupAppointmentsByDate(appointments)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    grouped.forEach { (dateLabel, appts) ->
                        item {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        items(appts, key = { it.id }) { appointment ->
                            AppointmentRow(
                                appointment = appointment,
                                onDelete = { viewModel.deleteAppointment(appointment.id) }
                            )
                        }
                    }
                }
            }

            error?.let {
                Snackbar(
                    modifier = Modifier.padding(16.dp)
                ) { Text(it) }
            }
        }
    }
}

@Composable
private fun AppointmentRow(
    appointment: Appointment,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Appointment") },
            text = { Text("Are you sure you want to delete \"${appointment.title}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time column
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatTime(appointment.startTime),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BabyBlue
                )
                Text(
                    text = getDurationMinutes(appointment.startTime, appointment.endTime),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Status dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(getStatusColor(appointment.status))
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appointment.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (appointment.provider != null) {
                    Text(
                        text = appointment.provider.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Booking method badge
            if (appointment.bookedViaAI) {
                Icon(
                    Icons.Default.SmartToy,
                    contentDescription = "AI Booked",
                    tint = BabyBlue,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Delete
            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun getStatusColor(status: AppointmentStatus): Color {
    return when (status) {
        AppointmentStatus.SCHEDULED -> StatusScheduled
        AppointmentStatus.COMPLETED -> StatusCompleted
        AppointmentStatus.CANCELLED -> StatusCancelled
        AppointmentStatus.RESCHEDULED -> StatusRescheduled
        AppointmentStatus.NO_SHOW -> StatusNoShow
    }
}

private fun groupAppointmentsByDate(appointments: List<Appointment>): List<Pair<String, List<Appointment>>> {
    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)
    val yesterday = today.minusDays(1)

    return appointments.groupBy { apt ->
        try {
            val date = Instant.parse(apt.startTime).atZone(ZoneId.systemDefault()).toLocalDate()
            when (date) {
                today -> "Today"
                tomorrow -> "Tomorrow"
                yesterday -> "Yesterday"
                else -> date.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
            }
        } catch (e: Exception) {
            "Other"
        }
    }.toList()
}

private fun formatTime(isoString: String): String {
    return try {
        val instant = Instant.parse(isoString)
        val time = instant.atZone(ZoneId.systemDefault()).toLocalTime()
        time.format(DateTimeFormatter.ofPattern("h:mm a"))
    } catch (e: Exception) {
        ""
    }
}

private fun getDurationMinutes(start: String, end: String): String {
    return try {
        val startInstant = Instant.parse(start)
        val endInstant = Instant.parse(end)
        val minutes = java.time.Duration.between(startInstant, endInstant).toMinutes()
        "${minutes}min"
    } catch (e: Exception) {
        ""
    }
}
