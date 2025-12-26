package com.example.libraryhomework.model

sealed class LibraryError(message: String? = null, cause: Throwable? = null) : Exception(message, cause) {
    data class InsufficientStock(val categoryId: Int) : LibraryError("库存不足: $categoryId")
    data class PermissionDenied(val studentId: Int, val reason: String) : LibraryError(reason)
    data class InvalidParameter(val paramName: String, val value: Any) : LibraryError("Invalid parameter $paramName=$value")
    data class DatabaseError(val operation: String, val origin: Throwable) :
        LibraryError("Database error on $operation: ${origin.message}", origin)
}
