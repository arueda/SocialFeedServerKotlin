package com.socialfeedserver

import com.socialfeedserver.models.Tokens
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.bearer
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction

data class TokenPrincipal(val tokenId: UUID, val userId: UUID)

const val TOKEN_AUTH = "auth-token"

fun Application.installTokenAuth() {
    install(Authentication) {
        bearer(TOKEN_AUTH) {
            authenticate { credential ->
                val row =
                    newSuspendedTransaction(Dispatchers.IO) {
                        Tokens.selectAll().where { Tokens.value eq credential.token }.singleOrNull()
                    }

                if (row != null && row[Tokens.expiresAt] > Instant.now()) {
                    TokenPrincipal(tokenId = row[Tokens.id].value, userId = row[Tokens.userId].value)
                } else {
                    null
                }
            }
        }
    }
}
