package com.momai.ui.screens.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.momai.models.CreateProviderRequest
import com.momai.models.ProviderSearchResult
import com.momai.models.User
import com.momai.ui.theme.*
import com.momai.viewmodels.ProviderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderSearchScreen(
    navController: NavController,
    user: User? = null,
    viewModel: ProviderViewModel = hiltViewModel()
) {
    val searchResults by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<String?>(null) }

    // Zip code: pre-fill from user profile, allow manual override
    val profileZip = user?.address?.zipCode ?: ""
    var zipCode by remember { mutableStateOf(profileZip) }
    var isEditingZip by remember { mutableStateOf(profileZip.isBlank()) }
    var manualZip by remember { mutableStateOf("") }

    // Provider types matching web SearchPage (id = Google Places type)
    val providerTypes = listOf(
        "doctor" to "Doctor",
        "dentist" to "Dentist",
        "hospital" to "Hospital",
        "pharmacy" to "Pharmacy",
        "physiotherapist" to "Physical Therapy",
        "veterinary_care" to "Veterinarian",
        "health" to "Health"
    )

    fun doSearch(overrideQuery: String? = null, overrideType: String? = null) {
        val q = overrideQuery ?: query
        val t = overrideType ?: selectedType
        if (q.isBlank() && t == null) return
        viewModel.searchProviders(
            query = q.ifBlank { t ?: "" },
            type = t,
            zipCode = zipCode.ifBlank { null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Search Providers",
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
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search bar
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search doctors, dentists, salons...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    Row {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                        IconButton(onClick = {
                            if (query.isNotBlank()) doSearch()
                        }) {
                            Icon(Icons.Default.MyLocation, contentDescription = "Search", tint = BabyBlue)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp)
            )

            // Type filter chips
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                providerTypes.forEach { (typeId, label) ->
                    FilterChip(
                        selected = selectedType == typeId,
                        onClick = {
                            val isDeselecting = selectedType == typeId
                            selectedType = if (isDeselecting) null else typeId
                            if (!isDeselecting) {
                                query = label
                                doSearch(overrideQuery = label, overrideType = typeId)
                            }
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BabyBlue,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
            }

            // Location banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = BabyBlue.copy(alpha = 0.08f)
                )
            ) {
                if (zipCode.isNotBlank() && !isEditingZip) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Navigation,
                                contentDescription = null,
                                tint = BabyBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Searching near ",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                zipCode,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = { isEditingZip = true; manualZip = zipCode },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Change", style = MaterialTheme.typography.bodySmall, color = BabyBlue)
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (profileZip.isNotBlank()) "Enter a different zip code"
                                else "Enter a zip code for nearby results",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = manualZip,
                                onValueChange = { if (it.length <= 5) manualZip = it.filter { c -> c.isDigit() } },
                                placeholder = { Text("Zip code") },
                                modifier = Modifier.width(100.dp),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = {
                                    if (manualZip.length == 5) {
                                        zipCode = manualZip
                                        manualZip = ""
                                        isEditingZip = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BabyBlue),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Use", style = MaterialTheme.typography.bodySmall)
                            }
                            if (isEditingZip && zipCode.isNotBlank()) {
                                TextButton(onClick = { isEditingZip = false; manualZip = "" }) {
                                    Text("Cancel", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            Divider(modifier = Modifier.padding(top = 8.dp))

            // Results
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BabyBlue)
                }
            } else if (searchResults.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = BabyBlue.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (query.isBlank()) "Search for providers" else "No results found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (query.isBlank()) {
                            Text(
                                text = "Enter a name or tap a category",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchResults) { result ->
                        SearchResultRow(
                            result = result,
                            onAdd = {
                                viewModel.createProvider(
                                    CreateProviderRequest(
                                        name = result.businessName ?: result.name,
                                        phone = result.phone ?: result.phoneNumber ?: "",
                                        businessType = result.serviceType
                                    )
                                )
                            }
                        )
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
private fun SearchResultRow(
    result: ProviderSearchResult,
    onAdd: () -> Unit
) {
    var added by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(BabyBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Business,
                    contentDescription = null,
                    tint = BabyBlue,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = result.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    result.rating?.let { rating ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format("%.1f", rating),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    result.distance?.let { dist ->
                        Text(
                            text = if (dist < 1000) "${dist.toInt()}m" else String.format("%.1fkm", dist / 1000),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    result.isOpen?.let { open ->
                        Text(
                            text = if (open) "Open" else "Closed",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (open) Success else Error
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    if (!added) {
                        onAdd()
                        added = true
                    }
                }
            ) {
                Icon(
                    if (added) Icons.Default.Check else Icons.Default.AddCircle,
                    contentDescription = if (added) "Added" else "Add",
                    tint = if (added) Success else BabyBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
