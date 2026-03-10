package com.momai.models

import com.google.gson.annotations.SerializedName

data class ProviderAddress(
    val street: String? = null,
    val city: String? = null,
    val state: String? = null,
    val zipCode: String? = null,
    val country: String = "USA"
)

data class Provider(
    @SerializedName(value = "_id", alternate = ["id"])
    val id: String = "",
    val user: String = "",
    val name: String = "",
    val businessType: String? = null,
    val phone: String = "",
    val email: String? = null,
    val address: ProviderAddress? = null,
    val website: String? = null,
    val notes: String? = null,
    val preferredContactMethod: ContactMethod = ContactMethod.EITHER,
    val operatingHours: OperatingHours? = null,
    val category: Category? = null,
    val isFavorite: Boolean = false,
    val fullAddress: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

enum class ContactMethod {
    @SerializedName("call")
    CALL,

    @SerializedName("sms")
    SMS,

    @SerializedName("either")
    EITHER
}

data class OperatingHours(
    val monday: DayHours? = null,
    val tuesday: DayHours? = null,
    val wednesday: DayHours? = null,
    val thursday: DayHours? = null,
    val friday: DayHours? = null,
    val saturday: DayHours? = null,
    val sunday: DayHours? = null
)

data class DayHours(
    val open: String? = null,
    val close: String? = null,
    val closed: Boolean = false
)

data class Category(
    @SerializedName(value = "_id", alternate = ["id"])
    val id: String = "",
    val name: String = "",
    val color: String = "#89CFF0",
    val icon: String? = null,
    val isDefault: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

// Request DTOs
data class CreateProviderRequest(
    val name: String,
    val phone: String,
    val businessType: String? = null,
    val email: String? = null,
    val address: ProviderAddress? = null,
    val website: String? = null,
    val notes: String? = null,
    val preferredContactMethod: ContactMethod = ContactMethod.EITHER,
    val operatingHours: OperatingHours? = null,
    val isFavorite: Boolean = false
)

data class UpdateProviderRequest(
    val name: String? = null,
    val phone: String? = null,
    val businessType: String? = null,
    val email: String? = null,
    val address: ProviderAddress? = null,
    val website: String? = null,
    val notes: String? = null,
    val preferredContactMethod: ContactMethod? = null,
    val operatingHours: OperatingHours? = null,
    val isFavorite: Boolean? = null
)

data class ProviderListResponse(
    val providers: List<Provider> = emptyList()
)

data class CreateCategoryRequest(
    val name: String,
    val color: String,
    val icon: String? = null
)

data class UpdateCategoryRequest(
    val name: String? = null,
    val color: String? = null,
    val icon: String? = null
)

data class CategoryListResponse(
    val categories: List<Category> = emptyList(),
    val total: Int = 0
)

// Search DTOs
data class ProviderSearchRequest(
    val query: String,
    val location: String? = null,
    val serviceType: String? = null,
    val radius: Int? = 5000 // meters
)

data class ProviderSearchResult(
    val placeId: String? = null,
    val name: String = "",
    val businessName: String? = null,
    val address: String = "",
    val phoneNumber: String? = null,
    val phone: String? = null,
    val rating: Float? = null,
    val totalRatings: Int? = null,
    val distance: Float? = null,
    val serviceType: String? = null,
    val operatingHours: OperatingHours? = null,
    val openNow: Boolean? = null,
    val isOpen: Boolean? = null,
    val types: List<String>? = null,
    val location: LocationCoords? = null,
    val photos: List<String>? = null
)

data class LocationCoords(
    val lat: Double = 0.0,
    val lng: Double = 0.0
)

data class ProviderSearchResponse(
    val providers: List<ProviderSearchResult> = emptyList(),
    val insuranceFiltered: Boolean = false
)

data class PlaceDetailsResponse(
    val provider: PlaceDetailResult? = null
)

data class PlaceDetailResult(
    val placeId: String? = null,
    val name: String? = null,
    val address: String? = null,
    val phoneNumber: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val rating: Float? = null,
    val totalRatings: Int? = null,
    val types: List<String>? = null,
    val isOpen: Boolean? = null
)

// Helper extensions
fun Provider.getDisplayName(): String {
    return name.ifBlank { "Unknown Provider" }
}

fun Provider.getFormattedAddress(): String {
    if (!fullAddress.isNullOrBlank()) return fullAddress
    val addr = address ?: return ""
    return listOfNotNull(addr.street, addr.city, addr.state, addr.zipCode).joinToString(", ")
}

fun Provider.isOpen(): Boolean {
    if (operatingHours == null) return true

    val now = java.time.LocalDateTime.now()
    val dayOfWeek = now.dayOfWeek.toString().lowercase()

    val todayHours = when (dayOfWeek) {
        "monday" -> operatingHours.monday
        "tuesday" -> operatingHours.tuesday
        "wednesday" -> operatingHours.wednesday
        "thursday" -> operatingHours.thursday
        "friday" -> operatingHours.friday
        "saturday" -> operatingHours.saturday
        "sunday" -> operatingHours.sunday
        else -> null
    }

    if (todayHours == null || todayHours.closed) return false
    if (todayHours.open == null || todayHours.close == null) return false

    val currentTime = now.toLocalTime()
    val openTime = java.time.LocalTime.parse(todayHours.open)
    val closeTime = java.time.LocalTime.parse(todayHours.close)

    return currentTime.isAfter(openTime) && currentTime.isBefore(closeTime)
}

fun Category.toColor(): Long {
    return try {
        android.graphics.Color.parseColor(color).toLong() or 0xFF000000
    } catch (e: Exception) {
        0xFF89CFF0 // Default baby blue
    }
}
