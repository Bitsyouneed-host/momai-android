package com.momai.ui.screens.booking

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.models.ProviderSearchResult
import com.momai.models.User
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.MomMeStep
import com.momai.viewmodels.MomMeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomMeScreen(
    navController: NavController,
    user: User? = null,
    viewModel: MomMeViewModel = hiltViewModel()
) {
    val currentStep by viewModel.currentStep.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val selectedProvider by viewModel.selectedProvider.collectAsState()
    val error by viewModel.error.collectAsState()

    // Input state — use type IDs matching web (Google Places types)
    var selectedTypeId by remember { mutableStateOf("") }
    val profileZip = user?.address?.zipCode ?: ""
    var zipCode by remember { mutableStateOf(profileZip) }
    var requestDetails by remember { mutableStateOf("") }
    var timePreference by remember { mutableStateOf("any") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "MOM ME",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentStep == MomMeStep.INPUT) navController.popBackStack()
                        else viewModel.retry()
                    }) {
                        Icon(
                            if (currentStep == MomMeStep.INPUT) Icons.Default.Close else Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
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
            // Progress bar
            ProgressSteps(currentStep)

            when (currentStep) {
                MomMeStep.INPUT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        InputStep(
                            selectedTypeId = selectedTypeId,
                            onTypeSelected = { selectedTypeId = it },
                            zipCode = zipCode,
                            onZipChange = { zipCode = it },
                            requestDetails = requestDetails,
                            onDetailsChange = { requestDetails = it },
                            timePreference = timePreference,
                            onTimeChange = { timePreference = it },
                            onStart = {
                                viewModel.startMomMe(
                                    providerTypeId = selectedTypeId,
                                    zipCode = zipCode,
                                    requestDetails = requestDetails,
                                    timePreference = timePreference
                                )
                            },
                            canStart = selectedTypeId.isNotBlank() && zipCode.length >= 5 && requestDetails.isNotBlank()
                        )
                    }
                }

                MomMeStep.SEARCHING -> {
                    val typeLabel = MomMeViewModel.PROVIDER_TYPES.find { it.id == selectedTypeId }?.label ?: selectedTypeId
                    SearchingStep(providerType = typeLabel, zipCode = zipCode)
                }

                MomMeStep.RESULTS -> {
                    ResultsStep(
                        results = searchResults,
                        onSelectProvider = { viewModel.selectProvider(it) },
                        onSearchAgain = { viewModel.retry() }
                    )
                }

                MomMeStep.CONFIRM -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ConfirmStep(
                            provider = selectedProvider,
                            requestDetails = requestDetails,
                            timePreference = timePreference,
                            onBook = { viewModel.confirmAndBook() },
                            onChooseDifferent = { viewModel.goBackToResults() }
                        )
                    }
                }

                MomMeStep.BOOKING -> {
                    val typeLabel = MomMeViewModel.PROVIDER_TYPES.find { it.id == selectedTypeId }?.label ?: selectedTypeId
                    BookingStep(
                        providerName = selectedProvider?.businessName ?: selectedProvider?.name ?: "",
                        serviceType = typeLabel
                    )
                }

                MomMeStep.COMPLETE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CompleteStep(
                            providerName = selectedProvider?.businessName ?: selectedProvider?.name ?: "",
                            serviceDetails = requestDetails,
                            onDone = { navController.popBackStack() }
                        )
                    }
                }

                MomMeStep.ERROR -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ErrorStep(
                            error = error ?: "An unknown error occurred",
                            onRetry = { viewModel.retry() },
                            onCancel = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressSteps(currentStep: MomMeStep) {
    val stepIndex = when (currentStep) {
        MomMeStep.INPUT -> 0
        MomMeStep.SEARCHING -> 1
        MomMeStep.RESULTS -> 1
        MomMeStep.CONFIRM -> 2
        MomMeStep.BOOKING -> 3
        MomMeStep.COMPLETE -> 4
        MomMeStep.ERROR -> -1
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val labels = listOf("Details", "Search", "Confirm", "Done")
        labels.forEachIndexed { index, _ ->
            LinearProgressIndicator(
                progress = if (index < stepIndex || currentStep == MomMeStep.COMPLETE) 1f
                else if (index == stepIndex) 0.5f
                else 0f,
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp),
                color = BabyBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

// ===================== INPUT STEP =====================

@Composable
private fun InputStep(
    selectedTypeId: String,
    onTypeSelected: (String) -> Unit,
    zipCode: String,
    onZipChange: (String) -> Unit,
    requestDetails: String,
    onDetailsChange: (String) -> Unit,
    timePreference: String,
    onTimeChange: (String) -> Unit,
    onStart: () -> Unit,
    canStart: Boolean
) {
    Text(
        "What type of provider?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(12.dp))

    // Use ProviderType list with Google Places IDs
    val types = MomMeViewModel.PROVIDER_TYPES

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in types.chunked(3)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (type in row) {
                    val isSelected = selectedTypeId == type.id
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTypeSelected(type.id) }
                            .then(
                                if (isSelected) Modifier.border(
                                    2.dp, BabyBlue, RoundedCornerShape(12.dp)
                                ) else Modifier
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) BabyBlue.copy(alpha = 0.15f)
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                type.icon,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                type.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) BabyBlue else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                repeat(3 - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // ZIP code
    Text(
        "Where?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = zipCode,
        onValueChange = { if (it.length <= 10) onZipChange(it) },
        label = { Text("ZIP Code") },
        placeholder = { Text("Enter ZIP code") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) }
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Details
    Text(
        "What do you need?",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = requestDetails,
        onValueChange = onDetailsChange,
        label = { Text("Describe your appointment") },
        placeholder = { Text("e.g., Annual checkup, teeth cleaning...") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3,
        maxLines = 5
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Time preference
    Text(
        "Preferred Time",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("morning" to "Morning", "afternoon" to "Afternoon", "any" to "Anytime").forEach { (value, label) ->
            FilterChip(
                selected = timePreference == value,
                onClick = { onTimeChange(value) },
                label = { Text(label) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(modifier = Modifier.height(32.dp))

    // MOM ME button
    Button(
        onClick = onStart,
        enabled = canStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF9333EA)
        )
    ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("MOM ME!", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}

// ===================== SEARCHING STEP =====================

@Composable
private fun SearchingStep(providerType: String, zipCode: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "spin")
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation"
        )

        Icon(
            Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = Color(0xFF9333EA),
            modifier = Modifier
                .size(80.dp)
                .rotate(rotation)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Finding providers...",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            "Searching for $providerType near $zipCode",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        CircularProgressIndicator(color = BabyBlue)
    }
}

// ===================== RESULTS STEP =====================

@Composable
private fun ResultsStep(
    results: List<ProviderSearchResult>,
    onSelectProvider: (ProviderSearchResult) -> Unit,
    onSearchAgain: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "${results.size} provider${if (results.size != 1) "s" else ""} found",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(results) { result ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = { onSelectProvider(result) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                result.businessName ?: result.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    result.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                result.rating?.let { rating ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFF97316),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            String.format("%.1f", rating),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                result.isOpen?.let { open ->
                                    Text(
                                        if (open) "Open" else "Closed",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (open) Color(0xFF22C55E) else Color(0xFFEF4444)
                                    )
                                }
                            }
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        TextButton(
            onClick = onSearchAgain,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Search Again", color = BabyBlue, fontWeight = FontWeight.Medium)
        }
    }
}

// ===================== CONFIRM STEP =====================

@Composable
private fun ConfirmStep(
    provider: ProviderSearchResult?,
    requestDetails: String,
    timePreference: String,
    onBook: () -> Unit,
    onChooseDifferent: () -> Unit
) {
    if (provider == null) return

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        "Selected Provider",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(12.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                provider.businessName ?: provider.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (provider.address.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(provider.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val phone = provider.phone ?: provider.phoneNumber
            if (!phone.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            provider.rating?.let { rating ->
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(String.format("%.1f", rating), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Request details card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BabyBlue.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Your Request", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(requestDetails, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Preferred time: ${timePreference.replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onBook,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
    ) {
        Icon(Icons.Default.Phone, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Book Now", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedButton(
        onClick = onChooseDifferent,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text("Choose Different Provider")
    }
}

// ===================== BOOKING STEP =====================

@Composable
private fun BookingStep(providerName: String, serviceType: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val scale by infiniteTransition.animateFloat(
            initialValue = 0.8f,
            targetValue = 1.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )

        Box(
            modifier = Modifier
                .size((80 * scale).dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF9333EA).copy(alpha = 0.3f), Color.Transparent)
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Phone,
                contentDescription = null,
                tint = Color(0xFF9333EA),
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "AI is booking your appointment...",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            "Claudia is calling $providerName to schedule your $serviceType",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        CircularProgressIndicator(color = Color(0xFF9333EA))
    }
}

// ===================== COMPLETE STEP =====================

@Composable
private fun CompleteStep(
    providerName: String,
    serviceDetails: String,
    onDone: () -> Unit
) {
    Spacer(modifier = Modifier.height(60.dp))

    Box(
        modifier = Modifier
            .size(80.dp)
            .background(Color(0xFF22C55E).copy(alpha = 0.15f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF22C55E),
            modifier = Modifier.size(48.dp)
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        "Booking Started!",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        "Your AI agent is working on booking your appointment at $providerName. You'll be notified when it's confirmed.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp)
    )

    Spacer(modifier = Modifier.height(24.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Business, contentDescription = null, tint = BabyBlue, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(providerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(serviceDetails, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onDone,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        Text("Done", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
    }
}

// ===================== ERROR STEP =====================

@Composable
private fun ErrorStep(
    error: String,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Spacer(modifier = Modifier.height(60.dp))

    Box(
        modifier = Modifier
            .size(80.dp)
            .background(Color(0xFFF97316).copy(alpha = 0.15f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.Warning,
            contentDescription = null,
            tint = Color(0xFFF97316),
            modifier = Modifier.size(48.dp)
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        "Oops!",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        error,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 16.dp)
    )

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onRetry,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        Icon(Icons.Default.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Try Again", fontWeight = FontWeight.Bold)
    }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedButton(
        onClick = onCancel,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text("Cancel")
    }
}
