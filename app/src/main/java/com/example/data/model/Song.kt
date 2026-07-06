package com.example.data.model

data class Song(
    val id: String,          // Unique ID (either MediaStore ID or LockedSong database ID)
    val title: String,
    val artist: String,
    val path: String,        // Path to the file
    val duration: Long,      // Duration in ms
    val isLocked: Boolean = false,
    val isDemo: Boolean = false
) {
    val durationFormatted: String
        get() {
            val seconds = (duration / 1000) % 60
            val minutes = (duration / (1000 * 60)) % 60
            val hours = (duration / (1000 * 60 * 60))
            return if (hours > 0) {
                String.format("%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
}
