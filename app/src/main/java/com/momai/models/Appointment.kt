package com.momai.models

import com.google.gson.annotations.SerializedName

data class Appointment(
    @SerializedName(value = "_id", alternate = ["id"])
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val provider: Provider? = null,
    val providerId: String? = null,
    val startTime: String = "",
    val endTime: String = "",
    val location: String? = null,
    val category: Category? = null,
    val categoryId: String? = null,
    val reminderMinutes: List<Int> = listOf(1440, 60, 15),
    val reminderSent: Boolean = false,
    val invitees: List<String> = emptyList(),
    val notes: String? = null,
    val status: AppointmentStatus = AppointmentStatus.SCHEDULED,
    val recurrence: RecurrenceRule? = null,
    val parentAppointmentId: String? = null,
    val isRecurring: Boolean = false,
    val syncedToAppleCalendar: Boolean = false,
    val appleCalendarEventId: String? = null,
    val syncedToGoogleCalendar: Boolean = false,
    val googleCalendarEventId: String? = null,
    val bookedViaAI: Boolean = false,
    val bookingRequestId: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

enum class AppointmentStatus {
    @SerializedName("scheduled")
    SCHEDULED,

    @SerializedName("completed")
    COMPLETED,

    @SerializedName("cancelled")
    CANCELLED,

    @SerializedName("rescheduled")
    RESCHEDULED,

    @SerializedName("no_show")
    NO_SHOW
}

data class RecurrenceRule(
    val frequency: RecurrenceFrequency,
    val interval: Int = 1,
    val endDate: String? = null,
    val count: Int? = null,
    val daysOfWeek: List<Int>? = null, // 0 = Sunday, 6 = Saturday
    val dayOfMonth: Int? = null
)

enum class RecurrenceFrequency {
    @SerializedName("daily")
    DAILY,

    @SerializedName("weekly")
    WEEKLY,

    @SerializedName("biweekly")
    BIWEEKLY,

    @SerializedName("monthly")
    MONTHLY,

    @SerializedName("yearly")
    YEARLY
}

// Request DTOs
data class CreateAppointmentRequest(
    val title: String,
    val description: String? = null,
    val providerId: String? = null,
    val startTime: String,
    val endTime: String,
    val location: String? = null,
    val categoryId: String? = null,
    val reminderMinutes: List<Int> = listOf(1440, 60, 15),
    val invitees: List<String> = emptyList(),
    val notes: String? = null,
    val recurrence: RecurrenceRule? = null,
    val syncToAppleCalendar: Boolean = false,
    val syncToGoogleCalendar: Boolean = false
)

data class UpdateAppointmentRequest(
    val title: String? = null,
    val description: String? = null,
    val providerId: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val location: String? = null,
    val categoryId: String? = null,
    val reminderMinutes: List<Int>? = null,
    val invitees: List<String>? = null,
    val notes: String? = null,
    val status: AppointmentStatus? = null
)

data class AppointmentListResponse(
    val appointments: List<Appointment> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 50
)

// Helper extensions
fun Appointment.isUpcoming(): Boolean {
    return status == AppointmentStatus.SCHEDULED &&
           startTime > java.time.Instant.now().toString()
}

fun Appointment.isPast(): Boolean {
    return endTime < java.time.Instant.now().toString()
}

fun Appointment.isMedical(): Boolean {
    return category?.name?.lowercase()?.contains("medical") == true ||
           category?.name?.lowercase()?.contains("doctor") == true ||
           category?.name?.lowercase()?.contains("health") == true
}
