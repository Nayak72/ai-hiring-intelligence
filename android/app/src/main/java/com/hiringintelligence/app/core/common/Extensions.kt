package com.hiringintelligence.app.core.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Utility extension functions used throughout the app.
 */

private val outputFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault())

/** Format an ISO datetime string to a human-readable date. */
fun String.toDisplayDate(): String {
    return try {
        // Parse ISO-8601 format (handles timezone offsets like Z, +00:00, etc.)
        val instant = Instant.parse(this)
        val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
        localDate.format(outputFormatter)
    } catch (e: DateTimeParseException) {
        // Fallback: try parsing common API date formats
        try {
            // Handle format without timezone: yyyy-MM-dd'T'HH:mm:ss
            val instant = Instant.parse(this + "Z")
            val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
            localDate.format(outputFormatter)
        } catch (e2: Exception) {
            // Last resort: just show the date portion
            this.take(10)
        }
    } catch (e: Exception) {
        this.take(10)
    }
}

/** Format a float score (0.0 - 1.0) to a percentage string. */
fun Float.toPercentString(): String {
    return "${(this * 100).toInt()}%"
}

/** Truncate a string to a maximum length with ellipsis. */
fun String.truncate(maxLength: Int = 100): String {
    return if (this.length > maxLength) this.take(maxLength - 3) + "..." else this
}
