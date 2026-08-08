package com.socialfeedserver.models

import java.time.Instant
import org.jetbrains.exposed.dao.id.UUIDTable
import org.jetbrains.exposed.sql.javatime.timestamp

object Tokens : UUIDTable("tokens") {
    val value = varchar("value", 255)
    val userId = reference("user_id", Users)
    val expiresAt = timestamp("expires_at")
    val createdAt = timestamp("created_at").clientDefault { Instant.now() }
}
