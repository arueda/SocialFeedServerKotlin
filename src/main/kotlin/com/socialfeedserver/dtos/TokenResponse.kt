package com.socialfeedserver.dtos

import kotlinx.serialization.Serializable

@Serializable
data class TokenResponse(
    val value: String,
    val expiresAt: String,
)
