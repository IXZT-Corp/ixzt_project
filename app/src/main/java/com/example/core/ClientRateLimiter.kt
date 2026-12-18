package com.example.core

/**
 * Lightweight client-side anti-spam & burst rate limiter keyed by action/resource.
 * Pure Kotlin so it is deterministic and testable on JVM without Android stubs.
 */
class ClientRateLimiter {
    private val lock = Any()
    private val lastActionAtMs = mutableMapOf<String, Long>()
    private val recentWindowTimestamps = mutableMapOf<String, ArrayDeque<Long>>()

    /**
     * Checks whether [key] may execute at [nowMs].
     * Returns 0L when allowed (and records the attempt), or remaining wait time in ms when throttled.
     */
    fun checkAndRecord(
        key: String,
        minIntervalMs: Long,
        maxInWindow: Int = Int.MAX_VALUE,
        windowMs: Long = 10_000L,
        nowMs: Long = System.currentTimeMillis()
    ): Long = synchronized(lock) {
        val prevAt = lastActionAtMs[key]
        if (prevAt != null && minIntervalMs > 0L) {
            val elapsed = nowMs - prevAt
            if (elapsed in 0 until minIntervalMs) {
                return minIntervalMs - elapsed
            }
        }

        val queue = recentWindowTimestamps.getOrPut(key) { ArrayDeque() }
        if (windowMs > 0L && maxInWindow < Int.MAX_VALUE) {
            val cutoff = nowMs - windowMs
            while (queue.isNotEmpty() && queue.first() <= cutoff) {
                queue.removeFirst()
            }
            if (queue.size >= maxInWindow) {
                val oldest = queue.first()
                return (oldest + windowMs - nowMs).coerceAtLeast(1L)
            }
        }

        lastActionAtMs[key] = nowMs
        if (maxInWindow < Int.MAX_VALUE) {
            queue.addLast(nowMs)
        }
        return 0L
    }

    fun reset(key: String? = null) = synchronized(lock) {
        if (key == null) {
            lastActionAtMs.clear()
            recentWindowTimestamps.clear()
        } else {
            lastActionAtMs.remove(key)
            recentWindowTimestamps.remove(key)
        }
    }
}
