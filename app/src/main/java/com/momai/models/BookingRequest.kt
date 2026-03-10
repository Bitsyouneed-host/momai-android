package com.momai.models

import com.google.gson.annotations.SerializedName

data class BookingRequest(
    @SerializedName(value = "_id", alternate = ["id"])
    val id: String = "",
    val userId: String? = null,
    val provider: Provider? = null,
    val providerId: String? = null,
    val providerPhone: String? = null,
    val providerName: String? = null,
    val serviceType: String? = null,
    val requestDetails: String? = null,
    val preferredDates: List<PreferredDate>? = null,
    val preferredTimes: List<String>? = null,
    val duration: Int = 60,
    val estimatedDuration: Int? = null,
    val contactMethod: String? = null,
    val status: BookingStatus? = BookingStatus.PENDING,
    val aiProvider: String? = null,
    val aiService: String? = null,
    val includeInsurance: Boolean? = null,
    val includeDateOfBirth: Boolean? = null,
    val includeEmergencyContact: Boolean? = null,
    val additionalNotes: String? = null,
    val scheduledCallTime: String? = null,
    val scheduledFor: String? = null,
    val callId: String? = null,
    val callSid: String? = null,
    val aiTranscript: String? = null,
    val transcript: List<TranscriptEntry>? = null,
    val recording: String? = null,
    val result: BookingResult? = null,
    val resultNotes: String? = null,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val appointmentId: String? = null,
    val bookedAppointment: String? = null,
    val tokenEscrowed: Boolean? = null,
    val tokenRefunded: Boolean? = null,
    val isMomMe: Boolean? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val completedAt: String? = null
)

data class PreferredDate(
    val date: String = "",
    val timePreference: String? = null
)

data class TranscriptEntry(
    val role: String = "",
    val text: String = ""
)

enum class BookingStatus {
    @SerializedName("pending")
    PENDING,

    @SerializedName("scheduled")
    SCHEDULED,

    @SerializedName("calling")
    CALLING,

    @SerializedName("in-progress")
    IN_PROGRESS,

    @SerializedName("success")
    SUCCESS,

    @SerializedName("completed")
    COMPLETED,

    @SerializedName("failed")
    FAILED,

    @SerializedName("cancelled")
    CANCELLED,

    @SerializedName("no-answer")
    NO_ANSWER,

    @SerializedName("callback")
    CALLBACK,

    @SerializedName("voicemail")
    VOICEMAIL,

    @SerializedName("needs_retry")
    NEEDS_RETRY
}

data class BookingResult(
    val success: Boolean = false,
    val appointmentDate: String? = null,
    val appointmentTime: String? = null,
    val confirmationNumber: String? = null,
    val notes: String? = null,
    val alternativeSuggestions: List<String>? = null,
    val requiresCallback: Boolean = false,
    val callbackNumber: String? = null
)

// Request DTOs
data class CreateBookingRequest(
    val providerId: String? = null,
    val providerPhone: String? = null,
    val providerName: String? = null,
    val serviceType: String? = null,
    val requestDetails: String? = null,
    val preferredDates: List<PreferredDate>? = null,
    val preferredTimes: List<String>? = null,
    val duration: Int = 60,
    val contactMethod: String = "call",
    val aiProvider: String = "platform",
    val includeInsurance: Boolean = false,
    val includeDateOfBirth: Boolean = false,
    val includeEmergencyContact: Boolean = false,
    val additionalNotes: String? = null,
    val isMomMe: Boolean = false
)

data class UpdateBookingRequest(
    val status: BookingStatus? = null,
    val transcript: String? = null,
    val recording: String? = null,
    val result: BookingResult? = null,
    val errorMessage: String? = null
)

data class BookingRequestListResponse(
    @SerializedName("bookingRequests")
    val requests: List<BookingRequest> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 50
)

data class CancelBookingRequest(
    val reason: String? = null
)

data class RescheduleBookingRequest(
    val preferredDates: List<String>? = null,
    val preferredTimes: List<String>? = null,
    val reason: String? = null
)

data class RetryBookingRequest(
    val preferredDates: List<String>? = null,
    val preferredTimes: List<String>? = null,
    val additionalNotes: String? = null
)

// Response DTOs
// Note: canBook and needsApproval are top-level fields in the backend response (not inside data)
data class BookingPreCheckResponse(
    val success: Boolean = false,
    val canBook: Boolean = false,
    val needsApproval: Boolean = false,
    val reason: String? = null,
    val message: String? = null,
    val code: String? = null
)

data class ApproveEscrowResponse(
    val txHash: String? = null,
    val walletAddress: String? = null,
    val escrowContractAddress: String? = null
)

data class BookingRequestResponse(
    val request: BookingRequest? = null,
    val estimatedCallTime: String? = null,
    val message: String = ""
)

// Helper extensions — use safe status (default to PENDING if null)
val BookingRequest.safeStatus: BookingStatus get() = status ?: BookingStatus.PENDING

fun BookingRequest.isActive(): Boolean {
    return safeStatus in listOf(
        BookingStatus.PENDING,
        BookingStatus.SCHEDULED,
        BookingStatus.CALLING,
        BookingStatus.IN_PROGRESS
    )
}

fun BookingRequest.canRetry(): Boolean {
    return safeStatus in listOf(BookingStatus.FAILED, BookingStatus.NEEDS_RETRY, BookingStatus.NO_ANSWER) &&
           retryCount < maxRetries
}

fun BookingRequest.canCancel(): Boolean {
    return safeStatus in listOf(
        BookingStatus.PENDING,
        BookingStatus.SCHEDULED,
        BookingStatus.NEEDS_RETRY
    )
}

fun BookingRequest.getStatusColor(): Long {
    return when (safeStatus) {
        BookingStatus.PENDING -> 0xFFFFA500 // Orange
        BookingStatus.SCHEDULED -> 0xFF89CFF0 // Baby Blue
        BookingStatus.CALLING, BookingStatus.IN_PROGRESS -> 0xFF4169E1 // Royal Blue
        BookingStatus.SUCCESS, BookingStatus.COMPLETED -> 0xFF32CD32 // Lime Green
        BookingStatus.FAILED, BookingStatus.NO_ANSWER -> 0xFFDC143C // Crimson
        BookingStatus.CANCELLED -> 0xFF808080 // Gray
        BookingStatus.NEEDS_RETRY -> 0xFFFFD700 // Gold
        BookingStatus.CALLBACK -> 0xFF9333EA // Purple
        BookingStatus.VOICEMAIL -> 0xFFF97316 // Orange
    }
}

fun BookingRequest.getStatusText(): String {
    return when (safeStatus) {
        BookingStatus.PENDING -> "Pending"
        BookingStatus.SCHEDULED -> "Scheduled"
        BookingStatus.CALLING -> "Calling..."
        BookingStatus.IN_PROGRESS -> "In Progress"
        BookingStatus.SUCCESS -> "Success"
        BookingStatus.COMPLETED -> "Completed"
        BookingStatus.FAILED -> "Failed"
        BookingStatus.CANCELLED -> "Cancelled"
        BookingStatus.NO_ANSWER -> "No Answer"
        BookingStatus.CALLBACK -> "Awaiting Callback"
        BookingStatus.VOICEMAIL -> "Voicemail"
        BookingStatus.NEEDS_RETRY -> "Needs Retry"
    }
}

fun BookingRequest.getDisplayName(): String {
    return providerName ?: provider?.name ?: "Unknown Provider"
}

fun BookingRequest.getDisplayService(): String {
    return serviceType ?: requestDetails ?: "Appointment"
}
