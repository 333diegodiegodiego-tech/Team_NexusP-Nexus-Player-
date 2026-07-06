package com.example.data.player

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.example.data.model.Song
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class MusicPlayerManager(private val context: Context) {

    private val tag = "MusicPlayerManager"
    private var mediaPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    // State flows for UI tracking
    private val _currentSong = MutableStateFlow<Song?>(null)
    val currentSong: StateFlow<Song?> = _currentSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _playlist = MutableStateFlow<List<Song>>(emptyList())
    val playlist: StateFlow<List<Song>> = _playlist.asStateFlow()

    private var queueIndex = -1

    private val _isShuffle = MutableStateFlow(false)
    val isShuffle: StateFlow<Boolean> = _isShuffle.asStateFlow()

    private val _isRepeat = MutableStateFlow(false) // Toggle between repeat list vs no repeat
    val isRepeat: StateFlow<Boolean> = _isRepeat.asStateFlow()

    init {
        initializeMediaPlayer()
    }

    private fun initializeMediaPlayer() {
        mediaPlayer = MediaPlayer().apply {
            setOnCompletionListener {
                handlePlaybackCompletion()
            }
            setOnErrorListener { mp, what, extra ->
                Log.e(tag, "MediaPlayer Error what=$what extra=$extra")
                _isPlaying.value = false
                stopProgressTracker()
                false
            }
        }
    }

    fun setPlaylist(songs: List<Song>, startIndex: Int = 0) {
        _playlist.value = songs
        if (songs.isNotEmpty()) {
            val safeIndex = startIndex.coerceIn(songs.indices)
            queueIndex = safeIndex
            loadSong(songs[safeIndex])
        }
    }

    fun playSong(song: Song) {
        val index = _playlist.value.indexOfFirst { it.id == song.id }
        if (index != -1) {
            queueIndex = index
            loadSong(song, playImmediately = true)
        } else {
            // Add to current playlist and play
            val newList = _playlist.value.toMutableList()
            newList.add(song)
            _playlist.value = newList
            queueIndex = newList.lastIndex
            loadSong(song, playImmediately = true)
        }
    }

    private fun loadSong(song: Song, playImmediately: Boolean = false) {
        try {
            stopProgressTracker()
            mediaPlayer?.apply {
                reset()
                // Set data source
                setDataSource(song.path)
                prepare()
                _currentSong.value = song
                _currentPosition.value = 0L
                
                if (playImmediately) {
                    start()
                    _isPlaying.value = true
                    startProgressTracker()
                } else {
                    _isPlaying.value = false
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error loading song: ${song.title}", e)
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        val current = _currentSong.value ?: return

        if (player.isPlaying) {
            player.pause()
            _isPlaying.value = false
            stopProgressTracker()
        } else {
            player.start()
            _isPlaying.value = true
            startProgressTracker()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let {
            it.seekTo(positionMs.toInt())
            _currentPosition.value = positionMs
        }
    }

    fun next() {
        val songs = _playlist.value
        if (songs.isEmpty()) return

        if (_isShuffle.value) {
            queueIndex = songs.indices.random()
        } else {
            queueIndex = (queueIndex + 1) % songs.size
        }
        
        loadSong(songs[queueIndex], playImmediately = true)
    }

    fun previous() {
        val songs = _playlist.value
        if (songs.isEmpty()) return

        queueIndex = if (queueIndex - 1 < 0) {
            songs.size - 1
        } else {
            queueIndex - 1
        }

        loadSong(songs[queueIndex], playImmediately = true)
    }

    fun toggleShuffle() {
        _isShuffle.value = !_isShuffle.value
    }

    fun toggleRepeat() {
        _isRepeat.value = !_isRepeat.value
    }

    private fun handlePlaybackCompletion() {
        if (_isRepeat.value) {
            // Restart current song
            val current = _currentSong.value
            if (current != null) {
                loadSong(current, playImmediately = true)
            }
        } else {
            next()
        }
    }

    private fun startProgressTracker() {
        stopProgressTracker()
        progressJob = scope.launch {
            while (isActive) {
                mediaPlayer?.let {
                    if (it.isPlaying) {
                        _currentPosition.value = it.currentPosition.toLong()
                    }
                }
                delay(200)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopProgressTracker()
        mediaPlayer?.release()
        mediaPlayer = null
        scope.cancel()
    }
}
