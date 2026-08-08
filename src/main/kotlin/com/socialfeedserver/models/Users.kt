package com.socialfeedserver.models

import java.time.Instant
import org.jetbrains.exposed.dao.id.UUIDTable
import org.jetbrains.exposed.sql.javatime.timestamp

object Users : UUIDTable("users") {
    val username = varchar("username", 255)
    val normalizedUsername = varchar("normalized_username", 255)
    val displayName = varchar("display_name", 255)
    val passwordHash = varchar("password_hash", 255)
    val createdAt = timestamp("created_at").clientDefault { Instant.now() }

    fun normalize(username: String): String =
        username.trim().lowercase()
}
