package com.momai.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.models.EmergencyContact
import com.momai.models.UpdateUserRequest
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val user by authViewModel.currentUser.collectAsState()
    val authState by authViewModel.authState.collectAsState()

    // Basic info
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }

    // Emergency contact
    var emergencyName by remember { mutableStateOf("") }
    var emergencyPhone by remember { mutableStateOf("") }
    var emergencyRelationship by remember { mutableStateOf("") }

    var hasChanges by remember { mutableStateOf(false) }
    var showSuccessSnackbar by remember { mutableStateOf(false) }

    // Load user data
    LaunchedEffect(user) {
        user?.let {
            firstName = it.firstName ?: ""
            lastName = it.lastName ?: ""
            phone = it.phone ?: it.phoneNumber ?: ""
            dateOfBirth = it.dateOfBirth ?: ""
            emergencyName = it.emergencyContact?.name ?: ""
            emergencyPhone = it.emergencyContact?.phoneNumber ?: ""
            emergencyRelationship = it.emergencyContact?.relationship ?: ""
            hasChanges = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val emergencyContact = if (emergencyName.isNotBlank()) {
                                EmergencyContact(
                                    name = emergencyName,
                                    phoneNumber = emergencyPhone,
                                    relationship = emergencyRelationship
                                )
                            } else null

                            authViewModel.updateProfile(
                                UpdateUserRequest(
                                    firstName = firstName.ifBlank { null },
                                    lastName = lastName.ifBlank { null },
                                    phoneNumber = phone.ifBlank { null },
                                    dateOfBirth = dateOfBirth.ifBlank { null },
                                    emergencyContact = emergencyContact
                                )
                            )
                            hasChanges = false
                            showSuccessSnackbar = true
                        },
                        enabled = hasChanges
                    ) {
                        Text("Save", color = if (hasChanges) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f))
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Basic Information
            ProfileSection(title = "Basic Information") {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; hasChanges = true },
                    label = { Text("First Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; hasChanges = true },
                    label = { Text("Last Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; hasChanges = true },
                    label = { Text("Phone") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = { dateOfBirth = it; hasChanges = true },
                    label = { Text("Date of Birth") },
                    placeholder = { Text("YYYY-MM-DD") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Email (read-only)
            ProfileSection(title = "Email") {
                Text(
                    text = user?.email ?: "Not set",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Email cannot be changed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Emergency Contact
            ProfileSection(title = "Emergency Contact") {
                OutlinedTextField(
                    value = emergencyName,
                    onValueChange = { emergencyName = it; hasChanges = true },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = emergencyPhone,
                    onValueChange = { emergencyPhone = it; hasChanges = true },
                    label = { Text("Phone") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = emergencyRelationship,
                    onValueChange = { emergencyRelationship = it; hasChanges = true },
                    label = { Text("Relationship") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (showSuccessSnackbar) {
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(2000)
                showSuccessSnackbar = false
            }
        }
    }
}

@Composable
private fun ProfileSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = BabyBlue,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}
