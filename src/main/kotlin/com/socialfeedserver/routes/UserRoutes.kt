package com.socialfeedserver.routes

import at.favre.lib.crypto.bcrypt.BCrypt
import com.socialfeedserver.ConflictException
import com.socialfeedserver.dtos.CreateUserRequest
import com.socialfeedserver.dtos.UserResponse
import com.socialfeedserver.models.Users
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.exceptions.ExposedSQLException
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction

private const val BCRYPT_COST = 12
private const val POSTGRES_UNIQUE_VIOLATION = "23505"

fun Route.userRoutes() {
    post("/users") {
        val dto = call.receive<CreateUserRequest>()
        dto.validate()

        val normalizedUsername = Users.normalize(dto.username)

        val passwordHash = withContext(Dispatchers.Default) {
            BCrypt.withDefaults().hashToString(BCRYPT_COST, dto.password.toCharArray())
        }

        val userId =
            try {
                newSuspendedTransaction(Dispatchers.IO) {
                    Users.insertAndGetId {
                        it[username] = dto.username
                        it[Users.normalizedUsername] = normalizedUsername
                        it[displayName] = dto.displayName
                        it[Users.passwordHash] = passwordHash
                    }
                }
            } catch (e: ExposedSQLException) {
                if (e.sqlState == POSTGRES_UNIQUE_VIOLATION) {
                    throw ConflictException("Username is unavailable.")
                }
                throw e
            }

        call.respond(
            HttpStatusCode.Created,
            UserResponse(id = userId.value.toString(), username = dto.username, displayName = dto.displayName),
        )
    }
}
