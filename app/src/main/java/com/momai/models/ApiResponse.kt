package com.momai.models

import com.google.gson.annotations.SerializedName

/**
 * Generic API response wrapper for all backend responses
 */
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val message: String? = null,
    val error: String? = null,
    val errors: Map<String, String>? = null
)

/**
 * Error response from the API
 */
data class ApiError(
    val success: Boolean = false,
    val message: String,
    val error: String? = null,
    val errors: Map<String, String>? = null,
    val statusCode: Int? = null
)

/**
 * Pagination metadata
 */
data class PaginationMeta(
    val page: Int,
    val limit: Int,
    val total: Int,
    val totalPages: Int
)

/**
 * Paginated response wrapper
 */
data class PaginatedResponse<T>(
    val data: List<T>,
    val meta: PaginationMeta
)

/**
 * Success response with message only
 */
data class MessageResponse(
    val success: Boolean = true,
    val message: String = ""
)

/**
 * Refresh token response
 */
data class RefreshTokenResponse(
    val token: String = "",
    val refreshToken: String = ""
)

/**
 * Result wrapper for handling success/failure states
 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val exception: Exception, val message: String? = null) : Result<Nothing>()
    object Loading : Result<Nothing>()
}

/**
 * Exception types for API errors
 */
sealed class ApiException(message: String) : Exception(message) {
    class NetworkException(message: String = "Network error occurred") : ApiException(message)
    class UnauthorizedException(message: String = "Unauthorized access") : ApiException(message)
    class NotFoundException(message: String = "Resource not found") : ApiException(message)
    class ServerException(message: String = "Server error occurred") : ApiException(message)
    class ValidationException(
        message: String = "Validation failed",
        val errors: Map<String, String>? = null
    ) : ApiException(message)
    class UnknownException(message: String = "Unknown error occurred") : ApiException(message)
}

/**
 * Helper function to handle API responses
 */
fun <T> ApiResponse<T>.toResult(): Result<T> {
    return if (success && data != null) {
        Result.Success(data)
    } else {
        Result.Error(
            ApiException.UnknownException(error ?: message ?: "Unknown error"),
            message
        )
    }
}

/**
 * Extension to map Result type
 */
fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> {
    return when (this) {
        is Result.Success -> Result.Success(transform(data))
        is Result.Error -> Result.Error(exception, message)
        is Result.Loading -> Result.Loading
    }
}

/**
 * Extension to handle Result states
 */
inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) {
        action(data)
    }
    return this
}

inline fun <T> Result<T>.onError(action: (Exception, String?) -> Unit): Result<T> {
    if (this is Result.Error) {
        action(exception, message)
    }
    return this
}

inline fun <T> Result<T>.onLoading(action: () -> Unit): Result<T> {
    if (this is Result.Loading) {
        action()
    }
    return this
}
