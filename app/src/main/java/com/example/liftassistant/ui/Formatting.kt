package com.example.liftassistant.ui

/** "1h 5m" or "45m": how long a workout took. */
fun formatDuration(durationMillis: Long): String {
    val totalMinutes = durationMillis / 1000 / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
