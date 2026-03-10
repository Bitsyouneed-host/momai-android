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
class ProviderViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _providers = MutableStateFlow<List<Provider>>(emptyList())
    val providers: StateFlow<List<Provider>> = _providers.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ProviderSearchResult>>(emptyList())
    val searchResults: StateFlow<List<ProviderSearchResult>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
        fetchProviders()
    }

    fun fetchProviders() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val isFav = if (_favoritesOnly.value) true else null
                val response = apiService.getProviders(favorite = isFav)
                if (response.success && response.data != null) {
                    _providers.value = response.data.providers
                } else {
                    _error.value = response.error ?: "Failed to load providers"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            try {
                val response = apiService.toggleProviderFavorite(id)
                if (response.success) {
                    _providers.value = _providers.value.map {
                        if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
                    }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun deleteProvider(id: String) {
        viewModelScope.launch {
            try {
                val response = apiService.deleteProvider(id)
                if (response.success) {
                    _providers.value = _providers.value.filter { it.id != id }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun searchProviders(query: String, type: String? = null, zipCode: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = apiService.searchProviders(
                    query = query,
                    serviceType = type,
                    location = zipCode
                )
                if (response.success && response.data != null) {
                    _searchResults.value = response.data.providers
                } else {
                    _error.value = response.error ?: "Search failed"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createProvider(request: CreateProviderRequest) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = apiService.createProvider(request)
                if (response.success) {
                    fetchProviders()
                } else {
                    _error.value = response.error ?: "Failed to add provider"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }
}
