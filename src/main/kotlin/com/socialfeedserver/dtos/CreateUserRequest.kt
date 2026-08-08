package com.socialfeedserver.dtos

import kotlinx.serialization.Serializable

@Serializable
data class CreateUserRequest(
    val username: String,
    val displayName: String,
    val password: String,
) {
    fun validate() {
        val usernamePattern = Regex("^[a-zA-Z0-9_]{3,32}$")
        require(usernamePattern.matches(username)) {
            "username must be 3-32 characters, letters/digits/underscore only"
        }
        require(displayName.isNotBlank() && displayName.length <= 50) {
            "displayName must be 1-50 characters"
        }
        require(password.length in 8..128) {
            "password must be 8-128 characters"
        }
    }
}
