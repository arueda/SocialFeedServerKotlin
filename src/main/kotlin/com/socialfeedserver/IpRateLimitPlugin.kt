package com.socialfeedserver

import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.plugins.origin
import java.time.Duration

class IpRateLimitConfig {
    var limit: Int = 10
    var window: Duration = Duration.ofMinutes(15)
}

val IpRateLimitPlugin =
    createRouteScopedPlugin("IpRateLimitPlugin", ::IpRateLimitConfig) {
        onCall { call ->
            val key = call.request.origin.remoteHost
            if (!RateLimiter.hit(key, pluginConfig.limit, pluginConfig.window)) {
                throw TooManyRequestsException()
            }
        }
    }
