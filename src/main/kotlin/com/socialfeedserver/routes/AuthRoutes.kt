package com.socialfeedserver.routes

import at.favre.lib.crypto.bcrypt.BCrypt
import com.socialfeedserver.IpRateLimitPlugin
import com.socialfeedserver.RateLimiter
import com.socialfeedserver.TOKEN_AUTH
import com.socialfeedserver.TokenPrincipal
import com.socialfeedserver.TooManyRequestsException
import com.socialfeedserver.UnauthorizedException
import com.socialfeedserver.dtos.LoginRequest
import com.socialfeedserver.dtos.TokenResponse
import com.socialfeedserver.dtos.UserResponse
import com.socialfeedserver.models.Tokens
import com.socialfeedserver.models.Users
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction

private const val BCRYPT_COST = 12
private const val TOKEN_LIFETIME_DAYS = 30L
private const val USERNAME_ATTEMPT_LIMIT = 5
private val USERNAME_ATTEMPT_WINDOW: Duration = Duration.ofMinutes(15)
private val DUMMY_PASSWORD_HASH =
    BCrypt.withDefaults().hashToString(BCRYPT_COST, "dummy-password-for-timing-safety".toCharArray())

fun Route.authRoutes() {
    route("/login") {
        install(IpRateLimitPlugin) {
            limit = 10
            window = Duration.ofMinutes(15)
        }

        post {
            val dto = call.receive<LoginRequest>()
            val normalizedUsername = Users.normalize(dto.username)

            if (!RateLimiter.hit("login:$normalizedUsername", USERNAME_ATTEMPT_LIMIT, USERNAME_ATTEMPT_WINDOW)) {
                throw TooManyRequestsException()
            }

            val userRow =
                newSuspendedTransaction(Dispatchers.IO) {
                    Users.selectAll().where { Users.normalizedUsername eq normalizedUsername }.singleOrNull()
                }

            val hashToVerify = userRow?.get(Users.passwordHash) ?: DUMMY_PASSWORD_HASH
            val isValidPassword =
                withContext(Dispatchers.Default) {
                    BCrypt.verifyer().verify(dto.password.toCharArray(), hashToVerify).verified
                }

            if (userRow == null || !isValidPassword) {
                throw UnauthorizedException()
            }

            val tokenBytes = ByteArray(32)
            SecureRandom().nextBytes(tokenBytes)
            val tokenValue = Base64.getEncoder().encodeToString(tokenBytes)
            val expiresAt = Instant.now().plus(TOKEN_LIFETIME_DAYS, ChronoUnit.DAYS)

            newSuspendedTransaction(Dispatchers.IO) {
                Tokens.insert {
                    it[value] = tokenValue
                    it[userId] = userRow[Users.id]
                    it[Tokens.expiresAt] = expiresAt
                }
            }

            call.respond(TokenResponse(value = tokenValue, expiresAt = expiresAt.toString()))
        }
    }

    authenticate(TOKEN_AUTH) {
        post("/logout") {
            val principal = call.principal<TokenPrincipal>() ?: throw UnauthorizedException()

            newSuspendedTransaction(Dispatchers.IO) {
                // deleteWhere's lambda receiver is the table, not ISqlExpressionBuilder, so `eq`
                // needs eb brought into scope explicitly (see NOTES.md).
                Tokens.deleteWhere { eb -> eb.run { Tokens.id eq principal.tokenId } }
            }

            call.respond(HttpStatusCode.NoContent)
        }

        get("/me") {
            val principal = call.principal<TokenPrincipal>() ?: throw UnauthorizedException()

            val userRow =
                newSuspendedTransaction(Dispatchers.IO) {
                    Users.selectAll().where { Users.id eq principal.userId }.singleOrNull()
                } ?: throw UnauthorizedException()

            call.respond(
                UserResponse(
                    id = userRow[Users.id].value.toString(),
                    username = userRow[Users.username],
                    displayName = userRow[Users.displayName],
                ),
            )
        }
    }
}
