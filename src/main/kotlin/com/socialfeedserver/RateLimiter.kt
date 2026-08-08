package com.socialfeedserver

import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopping
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object RateLimiter {
    private data class Bucket(val count: Int, val windowStart: Instant, val window: Duration)

    private val buckets = ConcurrentHashMap<String, Bucket>()

    fun hit(key: String, limit: Int, window: Duration): Boolean {
        var allowed = true

        buckets.compute(key) { _, existing ->
            val now = Instant.now()

            if (existing == null || Duration.between(existing.windowStart, now) >= existing.window) {
                Bucket(count = 1, windowStart = now, window = window)
            } else if (existing.count < limit) {
                existing.copy(count = existing.count + 1)
            } else {
                allowed = false
                existing
            }
        }

        return allowed
    }

    /** Drops buckets whose window has fully elapsed, mirroring the Swift RateLimiter's TTL eviction. */
    fun evictExpired() {
        val now = Instant.now()
        buckets.entries.removeIf { (_, bucket) -> Duration.between(bucket.windowStart, now) >= bucket.window }
    }
}

/** Periodically sweeps expired RateLimiter buckets for the lifetime of the app. */
fun Application.installRateLimiterEviction(interval: Duration = Duration.ofMinutes(5)) {
    val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    scope.launch {
        while (isActive) {
            delay(interval.toMillis())
            RateLimiter.evictExpired()
        }
    }

    monitor.subscribe(ApplicationStopping) {
        scope.cancel()
    }
}
