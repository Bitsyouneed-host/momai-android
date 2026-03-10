package com.momai.ui.screens.booking

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.models.CreateBookingRequest
import com.momai.models.PreferredDate
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.BookingViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewBookingScreen(
    navController: NavController,
    viewModel: BookingViewModel = hiltViewModel()
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val context = LocalContext.current

    var currentStep by remember { mutableStateOf(0) }

    // Step 1: Provider
    var providerName by remember { mutableStateOf("") }
    var providerPhone by remember { mutableStateOf("") }

    // Step 2: Details
    var serviceType by remember { mutableStateOf("") }
    var requestDetails by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf(60) }
    var contactMethod by remember { mutableStateOf("call") }

    // Step 3: Schedule
    var preferredDate1 by remember { mutableStateOf(LocalDate.now().plusDays(1)) }
    var preferredDate2 by remember { mutableStateOf<LocalDate?>(null) }

    val error by viewModel.error.collectAsState()
    var submitted by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Navigate back only after successful API response (isLoading goes false with no error)
    LaunchedEffect(isLoading, submitted, error) {
        if (submitted && !isLoading && error == null) {
            navController.popBackStack()
        }
    }

    // Show error as snackbar
    LaunchedEffect(error) {
        if (error != null) {
            submitted = false
            snackbarHostState.showSnackbar(
                message = error ?: "Booking failed",
                duration = SnackbarDuration.Long
            )
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "New AI Booking",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BabyBlue,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Progress indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(4) { step ->
                    LinearProgressIndicator(
                        progress = if (step <= currentStep) 1f else 0f,
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp),
                        color = BabyBlue,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // Step content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentStep) {
                    0 -> ProviderStep(
                        providerName = providerName,
                        onNameChange = { providerName = it },
                        providerPhone = providerPhone,
                        onPhoneChange = { providerPhone = it }
                    )
                    1 -> DetailsStep(
                        serviceType = serviceType,
                        onServiceTypeChange = { serviceType = it },
                        requestDetails = requestDetails,
                        onDetailsChange = { requestDetails = it },
                        duration = selectedDuration,
                        onDurationChange = { selectedDuration = it },
                        contactMethod = contactMethod,
                        onContactMethodChange = { contactMethod = it }
                    )
                    2 -> ScheduleStep(
                        context = context,
                        date1 = preferredDate1,
                        onDate1Change = { preferredDate1 = it },
                        date2 = preferredDate2,
                        onDate2Change = { preferredDate2 = it }
                    )
                    3 -> ConfirmStep(
                        providerName = providerName,
                        providerPhone = providerPhone,
                        serviceType = serviceType,
                        requestDetails = requestDetails,
                        duration = selectedDuration,
                        contactMethod = contactMethod,
                        date1 = preferredDate1,
                        date2 = preferredDate2
                    )
                }
            }

            // Navigation buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep-- },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Previous") }
                }

                Button(
                    onClick = {
                        if (currentStep < 3) {
                            currentStep++
                        } else {
                            val dates = mutableListOf(
                                PreferredDate(
                                    date = preferredDate1.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                    timePreference = "any"
                                )
                            )
                            preferredDate2?.let {
                                dates.add(
                                    PreferredDate(
                                        date = it.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                        timePreference = "any"
                                    )
                                )
                            }
                            submitted = true
                            viewModel.createBookingRequest(
                                CreateBookingRequest(
                                    providerPhone = providerPhone,
                                    providerName = providerName,
                                    serviceType = serviceType,
                                    requestDetails = requestDetails.ifBlank { serviceType },
                                    preferredDates = dates,
                                    duration = selectedDuration,
                                    contactMethod = contactMethod,
                                    additionalNotes = requestDetails.ifBlank { null }
                                )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = BabyBlue),
                    shape = RoundedCornerShape(12.dp),
                    enabled = when (currentStep) {
                        0 -> providerName.isNotBlank() && providerPhone.isNotBlank()
                        1 -> serviceType.isNotBlank()
                        else -> true
                    } && !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(
                            if (currentStep < 3) "Next" else "Submit Booking",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderStep(
    providerName: String,
    onNameChange: (String) -> Unit,
    providerPhone: String,
    onPhoneChange: (String) -> Unit
) {
    Text(
        "Who do you want to book with?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = providerName,
                onValueChange = onNameChange,
                label = { Text("Business Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = providerPhone,
                onValueChange = onPhoneChange,
                label = { Text("Phone Number *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) }
            )
        }
    }
}

@Composable
private fun DetailsStep(
    serviceType: String,
    onServiceTypeChange: (String) -> Unit,
    requestDetails: String,
    onDetailsChange: (String) -> Unit,
    duration: Int,
    onDurationChange: (Int) -> Unit,
    contactMethod: String,
    onContactMethodChange: (String) -> Unit
) {
    Text(
        "What do you need?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = serviceType,
                onValueChange = onServiceTypeChange,
                label = { Text("Service Type *") },
                placeholder = { Text("e.g., Dental cleaning, Haircut") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = requestDetails,
                onValueChange = onDetailsChange,
                label = { Text("Additional Details") },
                placeholder = { Text("Any specific requests or notes...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Duration
            Text(
                "Duration",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60, 90, 120).forEach { d ->
                    FilterChip(
                        selected = duration == d,
                        onClick = { onDurationChange(d) },
                        label = { Text(if (d < 60) "${d}min" else "${d / 60}hr${if (d % 60 > 0) " ${d % 60}m" else ""}") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Contact method
            Text(
                "Contact Method",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = contactMethod == "call",
                    onClick = { onContactMethodChange("call") },
                    label = { Text("Phone Call") },
                    leadingIcon = if (contactMethod == "call") {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
                FilterChip(
                    selected = contactMethod == "sms",
                    onClick = { onContactMethodChange("sms") },
                    label = { Text("Text Message") },
                    leadingIcon = if (contactMethod == "sms") {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun ScheduleStep(
    context: android.content.Context,
    date1: LocalDate,
    onDate1Change: (LocalDate) -> Unit,
    date2: LocalDate?,
    onDate2Change: (LocalDate?) -> Unit
) {
    Text(
        "When works for you?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Preferred Date",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance()
                    cal.set(date1.year, date1.monthValue - 1, date1.dayOfMonth)
                    DatePickerDialog(context, { _, y, m, d ->
                        onDate1Change(LocalDate.of(y, m + 1, d))
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(date1.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Alternative Date (Optional)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val base = date2 ?: date1.plusDays(2)
                    val cal = Calendar.getInstance()
                    cal.set(base.year, base.monthValue - 1, base.dayOfMonth)
                    DatePickerDialog(context, { _, y, m, d ->
                        onDate2Change(LocalDate.of(y, m + 1, d))
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    date2?.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy"))
                        ?: "Tap to add alternative date"
                )
            }
        }
    }
}

@Composable
private fun ConfirmStep(
    providerName: String,
    providerPhone: String,
    serviceType: String,
    requestDetails: String,
    duration: Int,
    contactMethod: String,
    date1: LocalDate,
    date2: LocalDate?
) {
    Text(
        "Review & Confirm",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ConfirmRow("Provider", providerName)
            ConfirmRow("Phone", providerPhone)
            ConfirmRow("Service", serviceType)
            if (requestDetails.isNotBlank()) {
                ConfirmRow("Details", requestDetails)
            }
            ConfirmRow("Duration", "${duration} minutes")
            ConfirmRow("Contact", if (contactMethod == "call") "Phone Call" else "Text Message")
            ConfirmRow("Date", date1.format(DateTimeFormatter.ofPattern("MMM d, yyyy")))
            date2?.let {
                ConfirmRow("Alt. Date", it.format(DateTimeFormatter.ofPattern("MMM d, yyyy")))
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = BabyBlue.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = BabyBlue,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "AI will call or text the provider to book this appointment for you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConfirmRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
