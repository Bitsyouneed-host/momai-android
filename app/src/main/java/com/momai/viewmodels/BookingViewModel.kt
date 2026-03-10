package com.momai.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momai.models.*
import com.momai.services.ApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject

@HiltViewModel
class BookingViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _bookingRequests = MutableStateFlow<List<BookingRequest>>(emptyList())
    val bookingRequests: StateFlow<List<BookingRequest>> = _bookingRequests.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearActionMessage() { _actionMessage.value = null }

    fun fetchBookingRequests(status: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = apiService.getBookingRequests(status = status)
                Log.d("BookingVM", "Fetch response: success=${response.success}, data=${response.data}, requests=${response.data?.requests?.size}")
                if (response.success && response.data != null) {
                    Log.d("BookingVM", "Loaded ${response.data.requests.size} booking requests")
                    response.data.requests.forEachIndexed { i, r ->
                        Log.d("BookingVM", "  [$i] id=${r.id}, provider=${r.providerName}, status=${r.status}, service=${r.serviceType}")
                    }
                    _bookingRequests.value = response.data.requests
                } else {
                    Log.w("BookingVM", "Fetch failed: error=${response.error}, message=${response.message}")
                    _error.value = response.error ?: "Failed to load bookings"
                }
            } catch (e: Exception) {
                Log.e("BookingVM", "Fetch exception: ${e.javaClass.simpleName}: ${e.message}", e)
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createBookingRequest(request: CreateBookingRequest) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = apiService.createBookingRequest(request)
                if (response.success) {
                    autoSaveProvider(
                        name = request.providerName,
                        phone = request.providerPhone,
                        businessType = request.serviceType
                    )
                    fetchBookingRequests()
                } else {
                    _error.value = response.error ?: "Failed to create booking"
                }
            } catch (e: HttpException) {
                val errorMsg = parseHttpError(e) ?: "Booking failed (${e.code()})"
                Log.e("BookingVM", "Create booking HTTP error: $errorMsg", e)
                _error.value = errorMsg
            } catch (e: Exception) {
                Log.e("BookingVM", "Create booking error", e)
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun parseHttpError(e: HttpException): String? {
        return try {
            val body = e.response()?.errorBody()?.string()
            if (body != null) {
                val json = org.json.JSONObject(body)
                json.optString("message", null as String?) ?: json.optString("error", null as String?)
            } else null
        } catch (_: Exception) { null }
    }

    private suspend fun autoSaveProvider(name: String?, phone: String?, businessType: String?) {
        if (name.isNullOrBlank() || phone.isNullOrBlank()) return
        try {
            apiService.createProvider(
                CreateProviderRequest(
                    name = name,
                    phone = phone,
                    businessType = businessType
                )
            )
        } catch (e: Exception) {
            Log.w("BookingVM", "Auto-save provider failed: ${e.message}")
        }
    }

    fun cancelBookingRequest(id: String) {
        viewModelScope.launch {
            try {
                val response = apiService.cancelBookingRequest(id, CancelBookingRequest())
                if (response.success) {
                    _actionMessage.value = "Booking cancelled"
                    fetchBookingRequests()
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun retryBookingRequest(id: String) {
        viewModelScope.launch {
            try {
                val response = apiService.retryBookingRequest(id, RetryBookingRequest())
                if (response.success) {
                    _actionMessage.value = "Booking retry initiated"
                    fetchBookingRequests()
                }
            } catch (e: HttpException) {
                _error.value = parseHttpError(e) ?: "Retry failed (${e.code()})"
            } catch (e: Exception) {
                _error.value = e.message ?: "Retry failed"
            }
        }
    }

    fun rescheduleBookingRequest(id: String, scheduledFor: String) {
        viewModelScope.launch {
            try {
                val response = apiService.rescheduleBookingRequest(
                    id,
                    RescheduleBookingRequest(preferredDates = listOf(scheduledFor))
                )
                if (response.success) {
                    _actionMessage.value = "Booking rescheduled"
                    fetchBookingRequests()
                }
            } catch (e: HttpException) {
                _error.value = parseHttpError(e) ?: "Reschedule failed (${e.code()})"
            } catch (e: Exception) {
                _error.value = e.message ?: "Reschedule failed"
            }
        }
    }
}
