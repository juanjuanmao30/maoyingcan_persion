package com.example.libraryhomework.session

object SessionManager {
    var currentStudentId: Int? = null
    var rememberCredentials: Boolean = false
    var autoLoginEnabled: Boolean = false

    fun clear() {
        currentStudentId = null
        rememberCredentials = false
        autoLoginEnabled = false
    }
}
