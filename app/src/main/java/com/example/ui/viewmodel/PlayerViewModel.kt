package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.LockedSong
import com.example.data.database.PlayerDatabase
import com.example.data.database.PlayerRepository
import com.example.data.model.Song
import com.example.data.player.MusicPlayerManager
import com.example.data.util.DemoMusicGenerator
import com.example.data.util.SongScanner
import com.example.data.vault.VaultManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val tag = "PlayerViewModel"

    private val db = PlayerDatabase.getDatabase(application)
    private val repository = PlayerRepository(db.playerDao())
    val playerManager = MusicPlayerManager(application)
    private val vaultManager = VaultManager(application, repository)

    // Flow definitions from database
    val lockedSongs: StateFlow<List<LockedSong>> = repository.allLockedSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedPin: StateFlow<String?> = repository.getPinFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val themeMode: StateFlow<String> = repository.getThemeModeFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "auto")

    // Scanned device songs list
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    // Permissions statuses
    private val _storagePermissionGranted = MutableStateFlow(false)
    val storagePermissionGranted: StateFlow<Boolean> = _storagePermissionGranted.asStateFlow()

    private val _batteryOptimizationIgnored = MutableStateFlow(false)
    val batteryOptimizationIgnored: StateFlow<Boolean> = _batteryOptimizationIgnored.asStateFlow()

    private val _notificationPermissionGranted = MutableStateFlow(false)
    val notificationPermissionGranted: StateFlow<Boolean> = _notificationPermissionGranted.asStateFlow()

    // Vault screen state
    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _vaultError = MutableStateFlow<String?>(null)
    val vaultError: StateFlow<String?> = _vaultError.asStateFlow()

    init {
        checkPermissions()
        
        // Scan songs whenever the locked songs database changes or permissions change
        viewModelScope.launch {
            combine(lockedSongs, _storagePermissionGranted) { locked, _ ->
                locked
            }.collect { lockedList ->
                val lockedPaths = lockedList.map { it.originalPath }.toSet()
                _songs.value = SongScanner.scanDeviceSongs(getApplication(), lockedPaths)
            }
        }
    }

    fun checkPermissions() {
        val context = getApplication<Application>()

        // 1. Storage Permission (MANAGE_EXTERNAL_STORAGE for API 30+)
        _storagePermissionGranted.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        // 2. Battery Optimization check
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        _batteryOptimizationIgnored.value = powerManager.isIgnoringBatteryOptimizations(context.packageName)

        // 3. Post Notifications (API 33+)
        _notificationPermissionGranted.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // True by default for SDK < 33
        }
    }

    // Permission triggers
    fun requestAllStoragePermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        } else {
            // Standard runtime request should be triggered in Activity,
            // we will let the activity handle this, or check via MainActivity.
        }
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(tag, "Cannot request battery optimization bypass", e)
        }
    }

    fun requestNotificationPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Handled in UI by activity launcher
        }
    }

    // Sync or Scan Trigger
    fun forceScan() {
        viewModelScope.launch(Dispatchers.IO) {
            val lockedPaths = lockedSongs.value.map { it.originalPath }.toSet()
            val list = SongScanner.scanDeviceSongs(getApplication(), lockedPaths)
            _songs.value = list
        }
    }

    // Demo tracks generation
    fun generateDemoTracks() {
        viewModelScope.launch(Dispatchers.IO) {
            val context = getApplication<Application>()
            DemoMusicGenerator.generateSynthWav(context, "Electronic_Pulse_Demo.wav", 1)
            DemoMusicGenerator.generateSynthWav(context, "Ambient_Clouds_Demo.wav", 2)
            DemoMusicGenerator.generateSynthWav(context, "Retro_Chiptune_Demo.wav", 3)
            forceScan()
        }
    }

    // Lock and Unlock Vault File Operations
    fun lockSong(song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = vaultManager.lockSong(song)
            if (success) {
                forceScan()
            }
        }
    }

    fun unlockSong(lockedSong: LockedSong) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = vaultManager.unlockSong(lockedSong)
            if (success) {
                forceScan()
            }
        }
    }

    // Private Vault Security logic
    fun setVaultPin(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            viewModelScope.launch {
                repository.savePin(pin)
                _isVaultUnlocked.value = true
                _vaultError.value = null
            }
        } else {
            _vaultError.value = "El PIN debe tener 4 dígitos"
        }
    }

    fun unlockVault(pin: String) {
        val actualPin = savedPin.value
        if (actualPin == pin) {
            _isVaultUnlocked.value = true
            _vaultError.value = null
        } else {
            _vaultError.value = "PIN Incorrecto"
            _isVaultUnlocked.value = false
        }
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
        _vaultError.value = null
    }

    // Theme configuration
    fun saveThemePreference(mode: String) {
        viewModelScope.launch {
            repository.saveThemeMode(mode)
        }
    }

    // Determine current color scheme state (dark or light) adaptively
    fun shouldThemeBeDark(mode: String, systemDark: Boolean): Boolean {
        return when (mode) {
            "light" -> false
            "dark" -> true
            else -> { // "auto" based on device hour
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                // Nighttime between 7:00 PM and 7:00 AM (19:00 - 07:00)
                hour < 7 || hour >= 19
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerManager.release()
    }
}
