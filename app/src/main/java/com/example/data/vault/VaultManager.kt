package com.example.data.vault

import android.content.Context
import android.os.Environment
import android.util.Log
import com.example.data.database.LockedSong
import com.example.data.database.PlayerRepository
import com.example.data.model.Song
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

class VaultManager(
    private val context: Context,
    private val repository: PlayerRepository
) {
    private val tag = "VaultManager"

    private val vaultDir: File
        get() {
            val dir = File(context.filesDir, "vault")
            if (!dir.exists()) {
                dir.mkdirs()
            }
            return dir
        }

    suspend fun lockSong(song: Song): Boolean {
        val originalFile = File(song.path)
        if (!originalFile.exists()) {
            Log.e(tag, "Source song file does not exist: ${song.path}")
            return false
        }

        val extension = originalFile.extension
        val vaultFileName = "locked_${System.currentTimeMillis()}.${if (extension.isEmpty()) "mp3" else extension}"
        val destFile = File(vaultDir, vaultFileName)

        try {
            // Copy file bytes
            copyFile(originalFile, destFile)
            
            // Register in database
            val lockedSong = LockedSong(
                originalPath = song.path,
                fileName = originalFile.name,
                title = song.title,
                artist = song.artist,
                duration = song.duration,
                vaultFileName = vaultFileName
            )
            repository.insertLockedSong(lockedSong)

            // Delete original file
            val deleted = originalFile.delete()
            if (!deleted) {
                Log.w(tag, "Failed to delete original file: ${song.path}, but song was copied to vault.")
            }
            return true
        } catch (e: Exception) {
            Log.e(tag, "Error locking song: ${song.title}", e)
            // Cleanup dest if failed
            if (destFile.exists()) {
                destFile.delete()
            }
            return false
        }
    }

    suspend fun unlockSong(lockedSong: LockedSong): Boolean {
        val vaultFile = File(vaultDir, lockedSong.vaultFileName)
        if (!vaultFile.exists()) {
            Log.e(tag, "Vault file does not exist: ${vaultFile.absolutePath}")
            return false
        }

        // Determine destination path. Fallback to /storage/emulated/0/Music if original path is not writable or parent is missing
        var destFile = File(lockedSong.originalPath)
        val parentDir = destFile.parentFile
        if (parentDir == null || !parentDir.exists()) {
            val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val appMusicDir = File(musicDir, "NexusPlayer_Unlocked")
            if (!appMusicDir.exists()) {
                appMusicDir.mkdirs()
            }
            destFile = File(appMusicDir, lockedSong.fileName)
        }

        try {
            // Ensure destination directory exists
            destFile.parentFile?.let {
                if (!it.exists()) it.mkdirs()
            }

            // Copy file bytes back
            copyFile(vaultFile, destFile)

            // Delete vault file
            vaultFile.delete()

            // Remove database entry
            repository.deleteLockedSongById(lockedSong.id)

            return true
        } catch (e: Exception) {
            Log.e(tag, "Error unlocking song: ${lockedSong.title}", e)
            return false
        }
    }

    @Throws(IOException::class)
    private fun copyFile(src: File, dst: File) {
        FileInputStream(src).use { inStream ->
            FileOutputStream(dst).use { outStream ->
                val buffer = ByteArray(4096)
                var bytesRead: Int
                while (inStream.read(buffer).also { bytesRead = it } != -1) {
                    outStream.write(buffer, 0, bytesRead)
                }
            }
        }
    }
}
