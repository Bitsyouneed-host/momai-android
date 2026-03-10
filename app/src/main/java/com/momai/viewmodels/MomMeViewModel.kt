package com.momai.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momai.models.*
import com.momai.services.ApiService
import retrofit2.HttpException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class MomMeStep {
    INPUT, SEARCHING, RESULTS, CONFIRM, BOOKING, COMPLETE, ERROR
}

data class ProviderType(
    val id: String,    // Google Places type sent to backend
    val label: String, // Display name
    val icon: String   // Emoji
)

@HiltViewModel
class MomMeViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    companion object {
        val PROVIDER_TYPES = listOf(
            ProviderType("doctor", "Doctor", "\uD83E\uDE7A"),
            ProviderType("dentist", "Dentist", "\uD83E\uDDB7"),
            ProviderType("hospital", "Hospital", "\uD83C\uDFE5"),
            ProviderType("pharmacy", "Pharmacy", "\uD83D\uDC8A"),
            ProviderType("physiotherapist", "Physical Therapy", "\uD83C\uDFCB\uFE0F"),
            ProviderType("veterinary_care", "Veterinarian", "\uD83D\uDC3E")
        )
    }

    private val _currentStep = MutableStateFlow(MomMeStep.INPUT)
    val currentStep: StateFlow<MomMeStep> = _currentStep.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ProviderSearchResult>>(emptyList())
    val searchResults: StateFlow<List<ProviderSearchResult>> = _searchResults.asStateFlow()

    private val _selectedProvider = MutableStateFlow<ProviderSearchResult?>(null)
    val selectedProvider: StateFlow<ProviderSearchResult?> = _selectedProvider.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Store search params for the booking request
    private var searchTypeId: String = ""
    private var searchTypeLabel: String = ""
    private var searchZip: String = ""
    private var searchDetails: String = ""
    private var searchTimePreference: String = "any"

    fun startMomMe(
        providerTypeId: String,
        zipCode: String,
        requestDetails: String,
        timePreference: String
    ) {
        searchTypeId = providerTypeId
        searchTypeLabel = PROVIDER_TYPES.find { it.id == providerTypeId }?.label ?: providerTypeId
        searchZip = zipCode
        searchDetails = requestDetails
        searchTimePreference = timePreference

        _currentStep.value = MomMeStep.SEARCHING
        _error.value = null

        viewModelScope.launch {
            try {
                val response = apiService.searchProviders(
                    query = providerTypeId,
                    serviceType = providerTypeId,
                    location = zipCode.ifBlank { null }
                )

                if (response.success && response.data != null) {
                    val providers = response.data.providers
                    if (providers.isNotEmpty()) {
                        _searchResults.value = providers
                        _currentStep.value = MomMeStep.RESULTS
                    } else {
                        _error.value = "No providers found for \"$searchTypeLabel\" near $zipCode. Try a different search."
                        _currentStep.value = MomMeStep.ERROR
                    }
                } else {
                    _error.value = response.error ?: "Search failed. Please try again."
                    _currentStep.value = MomMeStep.ERROR
                }
            } catch (e: HttpException) {
                Log.e("MomMeVM", "Search HTTP error: ${e.code()} ${e.message()}", e)
                _error.value = "Search failed (${e.code()}). Please try again."
                _currentStep.value = MomMeStep.ERROR
            } catch (e: Exception) {
                Log.e("MomMeVM", "Search error: ${e.javaClass.simpleName}: ${e.message}", e)
                _error.value = e.message ?: "An error occurred while searching."
                _currentStep.value = MomMeStep.ERROR
            }
        }
    }

    fun selectProvider(provider: ProviderSearchResult) {
        viewModelScope.launch {
            val enriched = enrichWithPhoneNumber(provider)
            _selectedProvider.value = enriched
            _currentStep.value = MomMeStep.CONFIRM
        }
    }

    private suspend fun enrichWithPhoneNumber(result: ProviderSearchResult): ProviderSearchResult {
        val existingPhone = result.phone ?: result.phoneNumber
        if (!existingPhone.isNullOrBlank()) return result

        val placeId = result.placeId ?: return result
        return try {
            val detailsResponse = apiService.getPlaceDetails(placeId)
            if (detailsResponse.success && detailsResponse.data != null) {
                val details = detailsResponse.data.provider
                val detailPhone = details?.phone ?: details?.phoneNumber
                Log.d("MomMeVM", "Got place details for ${result.name}: phone=$detailPhone")
                result.copy(phone = detailPhone ?: result.phone)
            } else {
                result
            }
        } catch (e: Exception) {
            Log.e("MomMeVM", "Failed to get place details", e)
            result
        }
    }

    fun confirmAndBook() {
        val provider = _selectedProvider.value ?: return

        _currentStep.value = MomMeStep.BOOKING

        viewModelScope.launch {
            try {
                // Pre-check: verify the user can book
                try {
                    val preCheck = apiService.bookingPreCheck()
                    Log.d("MomMeVM", "Pre-check result: success=${preCheck.success}, canBook=${preCheck.canBook}, needsApproval=${preCheck.needsApproval}")

                    if (!preCheck.success) {
                        _error.value = preCheck.message ?: "Unable to book right now."
                        _currentStep.value = MomMeStep.ERROR
                        return@launch
                    }

                    if (!preCheck.canBook && preCheck.needsApproval) {
                        // Auto-approve escrow for email users with generated wallets
                        Log.d("MomMeVM", "Needs escrow approval, auto-approving...")
                        try {
                            val approveResult = apiService.approveEscrow()
                            if (!approveResult.success) {
                                _error.value = approveResult.message ?: "Failed to approve escrow."
                                _currentStep.value = MomMeStep.ERROR
                                return@launch
                            }
                            Log.d("MomMeVM", "Escrow approved: ${approveResult.data?.txHash}")
                            // Small delay for RPC to sync
                            kotlinx.coroutines.delay(3000)
                        } catch (e: Exception) {
                            Log.e("MomMeVM", "Escrow approval failed: ${e.message}")
                            _error.value = "Failed to approve token escrow. Please try again."
                            _currentStep.value = MomMeStep.ERROR
                            return@launch
                        }
                    } else if (!preCheck.canBook) {
                        _error.value = preCheck.message ?: "Unable to book. Check your subscription."
                        _currentStep.value = MomMeStep.ERROR
                        return@launch
                    }
                } catch (e: Exception) {
                    Log.e("MomMeVM", "Pre-check failed, proceeding: ${e.message}")
                }

                val providerPhone = provider.phone ?: provider.phoneNumber
                if (providerPhone.isNullOrBlank()) {
                    _error.value = "No phone number found for this provider. Try a different one."
                    _currentStep.value = MomMeStep.ERROR
                    return@launch
                }

                val today = java.time.LocalDate.now()
                val dates = listOf(
                    PreferredDate(date = today.plusDays(1).toString(), timePreference = searchTimePreference),
                    PreferredDate(date = today.plusDays(2).toString(), timePreference = searchTimePreference),
                    PreferredDate(date = today.plusDays(3).toString(), timePreference = searchTimePreference)
                )

                val request = CreateBookingRequest(
                    providerPhone = providerPhone,
                    providerName = provider.businessName ?: provider.name,
                    serviceType = searchTypeId,
                    requestDetails = searchDetails,
                    preferredDates = dates,
                    duration = 60,
                    contactMethod = "call",
                    isMomMe = true
                )

                val response = apiService.createBookingRequest(request)

                if (response.success) {
                    // Auto-save the provider to the user's provider list
                    autoSaveProvider(provider)
                    _currentStep.value = MomMeStep.COMPLETE
                } else {
                    _error.value = response.error ?: "Failed to create booking request."
                    _currentStep.value = MomMeStep.ERROR
                }
            } catch (e: HttpException) {
                Log.e("MomMeVM", "Booking HTTP error: ${e.code()} ${e.message()}", e)
                _error.value = "Booking failed (${e.code()}). Please try again."
                _currentStep.value = MomMeStep.ERROR
            } catch (e: Exception) {
                Log.e("MomMeVM", "Booking error: ${e.javaClass.simpleName}: ${e.message}", e)
                _error.value = e.message ?: "An error occurred while booking."
                _currentStep.value = MomMeStep.ERROR
            }
        }
    }

    private suspend fun autoSaveProvider(provider: ProviderSearchResult) {
        val providerName = provider.businessName ?: provider.name
        val providerPhone = provider.phone ?: provider.phoneNumber
        if (providerName.isBlank() || providerPhone.isNullOrBlank()) return
        try {
            apiService.createProvider(
                CreateProviderRequest(
                    name = providerName,
                    phone = providerPhone,
                    businessType = searchTypeLabel
                )
            )
        } catch (e: Exception) {
            Log.w("MomMeVM", "Auto-save provider failed: ${e.message}")
        }
    }

    fun goBackToResults() {
        _currentStep.value = MomMeStep.RESULTS
        _selectedProvider.value = null
    }

    fun retry() {
        _currentStep.value = MomMeStep.INPUT
        _searchResults.value = emptyList()
        _selectedProvider.value = null
        _error.value = null
    }
}
