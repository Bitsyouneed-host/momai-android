package com.momai.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momai.models.*
import com.momai.services.ApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppointmentViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _appointments = MutableStateFlow<List<Appointment>>(emptyList())
    val appointments: StateFlow<List<Appointment>> = _appointments.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _filter = MutableStateFlow("upcoming")
    val filter: StateFlow<String> = _filter.asStateFlow()

    fun setFilter(filter: String) {
        _filter.value = filter
        fetchAppointments()
    }

    fun fetchAppointments() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val status = when (_filter.value) {
                    "upcoming" -> "scheduled"
                    "past" -> "completed"
                    else -> null
                }
                val response = apiService.getAppointments(status = status)
                if (response.success && response.data != null) {
                    _appointments.value = response.data.appointments
                } else {
                    _error.value = response.error ?: "Failed to load appointments"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteAppointment(id: String) {
        viewModelScope.launch {
            try {
                val response = apiService.deleteAppointment(id)
                if (response.success) {
                    _appointments.value = _appointments.value.filter { it.id != id }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun createAppointment(request: CreateAppointmentRequest) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = apiService.createAppointment(request)
                if (response.success) {
                    fetchAppointments()
                } else {
                    _error.value = response.error ?: "Failed to create appointment"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }
}
