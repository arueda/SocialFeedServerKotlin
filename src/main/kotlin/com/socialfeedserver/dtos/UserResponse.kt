package com.socialfeedserver.dtos

import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val id: String,
    val username: String,
    val displayName: String,
)
