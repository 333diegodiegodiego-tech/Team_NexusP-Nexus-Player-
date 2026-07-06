package com.example.data.util

import android.content.Context
import android.provider.MediaStore
import android.util.Log
import com.example.data.model.Song
import java.io.File

object SongScanner {
    private const val tag = "SongScanner"

    fun scanDeviceSongs(context: Context, lockedPaths: Set<String>): List<Song> {
        val songsList = mutableListOf<Song>()
        
        // Scan standard MediaStore
        try {
            val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DURATION
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val cursor = context.contentResolver.query(uri, projection, selection, null, null)
            
            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val dataCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val durationCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (it.moveToNext()) {
                    val id = it.getString(idCol)
                    val title = it.getString(titleCol) ?: "Unknown Track"
                    val artist = it.getString(artistCol) ?: "Unknown Artist"
                    val path = it.getString(dataCol)
                    val duration = it.getLong(durationCol)

                    if (path != null && !lockedPaths.contains(path)) {
                        songsList.add(
                            Song(
                                id = "media_$id",
                                title = title,
                                artist = artist,
                                path = path,
                                duration = if (duration > 0) duration else 180000L,
                                isLocked = false,
                                isDemo = false
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error scanning MediaStore", e)
        }

        // Scan synthetic demo songs in app private files
        try {
            val demoDir = File(context.filesDir, "sample_music")
            if (demoDir.exists() && demoDir.isDirectory) {
                val files = demoDir.listFiles { _, name -> name.endsWith(".wav") || name.endsWith(".mp3") }
                files?.forEach { file ->
                    if (!lockedPaths.contains(file.absolutePath)) {
                        // Title from file name
                        val title = file.nameWithoutExtension.replace("_", " ")
                        songsList.add(
                            Song(
                                id = "demo_${file.name}",
                                title = title,
                                artist = "Nexus Synthesizer",
                                path = file.absolutePath,
                                duration = 12000L, // Demo files are 12 seconds
                                isLocked = false,
                                isDemo = true
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error scanning demo songs", e)
        }

        return songsList
    }
}
