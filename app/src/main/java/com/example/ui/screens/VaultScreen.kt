package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.LockedSong
import com.example.data.model.Song
import com.example.ui.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    viewModel: PlayerViewModel,
    onNavigateToPlayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lockedSongs by viewModel.lockedSongs.collectAsState()
    val savedPin by viewModel.savedPin.collectAsState()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsState()
    val vaultError by viewModel.vaultError.collectAsState()

    var enteredPin by remember { mutableStateOf("") }
    var settingNewPin by remember { mutableStateOf("") }
    var confirmNewPin by remember { mutableStateOf("") }
    var setupStep by remember { mutableStateOf(1) } // 1: set pin, 2: confirm pin

    var showUnlockDialogForSong by remember { mutableStateOf<LockedSong?>(null) }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            "Bóveda Privada",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            "Archivos privados y protegidos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    if (isVaultUnlocked) {
                        IconButton(onClick = { viewModel.lockVault() }) {
                            Icon(Icons.Default.Lock, contentDescription = "Cerrar bóveda")
                        }
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )

            if (savedPin == null) {
                // PIN Setup Flow
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (setupStep == 1) "Configura tu PIN de seguridad" else "Confirma tu PIN",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (setupStep == 1) 
                                "Crea un PIN de 4 dígitos para proteger tus canciones privadas de accesos no autorizados." 
                                else "Escribe el PIN de nuevo para guardarlo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Progress Indicator / Circles
                        val currentPinInput = if (setupStep == 1) settingNewPin else confirmNewPin
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(bottom = 32.dp)
                        ) {
                            repeat(4) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx < currentPinInput.length) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                            }
                        }

                        // Keypad for pin setting
                        PinKeypad(
                            pinValue = currentPinInput,
                            onPinChange = { newVal ->
                                if (setupStep == 1) {
                                    settingNewPin = newVal
                                    if (newVal.length == 4) {
                                        setupStep = 2
                                    }
                                } else {
                                    confirmNewPin = newVal
                                    if (newVal.length == 4) {
                                        if (settingNewPin == confirmNewPin) {
                                            viewModel.setVaultPin(confirmNewPin)
                                        } else {
                                            // Reset confirmation
                                            confirmNewPin = ""
                                            setupStep = 1
                                            settingNewPin = ""
                                            // Trigger short vibration or message
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            } else if (!isVaultUnlocked) {
                // PIN Entry Authentication Lock
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Bóveda Bloqueada",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Introduce tu PIN de 4 dígitos para ver y reproducir tus pistas seguras.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (vaultError != null) {
                            Text(
                                text = vaultError!!,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }

                        // Code representation dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(bottom = 32.dp)
                        ) {
                            repeat(4) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx < enteredPin.length) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                )
                            }
                        }

                        // Keypad
                        PinKeypad(
                            pinValue = enteredPin,
                            onPinChange = { newVal ->
                                enteredPin = newVal
                                if (newVal.length == 4) {
                                    viewModel.unlockVault(newVal)
                                    enteredPin = ""
                                }
                            }
                        )
                    }
                }
            } else {
                // UNLOCKED: List Private / Vault Songs
                if (lockedSongs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                "La bóveda está vacía",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Para proteger canciones, ve a la Biblioteca de música, haz clic en el icono de candado al lado de cualquier pista y confirma para enviarla aquí.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 80.dp, top = 8.dp)
                    ) {
                        items(lockedSongs, key = { it.id }) { lockedSong ->
                            val privateFile = java.io.File(context.filesDir, "vault/${lockedSong.vaultFileName}")
                            
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = lockedSong.title,
                                        fontWeight = FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = "${lockedSong.artist} • ${formatMs(lockedSong.duration)}",
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.Shield,
                                            contentDescription = "Protegida",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                },
                                trailingContent = {
                                    IconButton(
                                        onClick = { showUnlockDialogForSong = lockedSong },
                                        modifier = Modifier.testTag("unlock_song_${lockedSong.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.LockOpen,
                                            contentDescription = "Desbloquear",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        // Play song directly from private storage!
                                        val song = Song(
                                            id = "vault_${lockedSong.id}",
                                            title = lockedSong.title,
                                            artist = lockedSong.artist,
                                            path = privateFile.absolutePath,
                                            duration = lockedSong.duration,
                                            isLocked = true,
                                            isDemo = false
                                        )
                                        // Set locked songs list as the playing list
                                        val playlist = lockedSongs.map { l ->
                                            val file = java.io.File(context.filesDir, "vault/${l.vaultFileName}")
                                            Song(
                                                id = "vault_${l.id}",
                                                title = l.title,
                                                artist = l.artist,
                                                path = file.absolutePath,
                                                duration = l.duration,
                                                isLocked = true,
                                                isDemo = false
                                            )
                                        }
                                        viewModel.playerManager.setPlaylist(playlist, playlist.indexOf(song))
                                        viewModel.playerManager.playSong(song)
                                        onNavigateToPlayer()
                                    }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Unlock Confirmation Dialog
    if (showUnlockDialogForSong != null) {
        AlertDialog(
            onDismissRequest = { showUnlockDialogForSong = null },
            icon = { Icon(Icons.Default.LockOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("¿Desbloquear canción?") },
            text = { 
                Text("La canción \"${showUnlockDialogForSong!!.title}\" será restaurada a su almacenamiento externo público para que vuelva a estar visible en la biblioteca general y otras aplicaciones.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.unlockSong(showUnlockDialogForSong!!)
                        showUnlockDialogForSong = null
                    }
                ) {
                    Text("Desbloquear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockDialogForSong = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// Security Keypad Composable
@Composable
fun PinKeypad(
    pinValue: String,
    onPinChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(0.8f),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "⌫")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                row.forEach { char ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.2f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (char == "C" || char == "⌫") MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable {
                                when (char) {
                                    "⌫" -> {
                                        if (pinValue.isNotEmpty()) {
                                            onPinChange(pinValue.dropLast(1))
                                        }
                                    }
                                    "C" -> {
                                        onPinChange("")
                                    }
                                    else -> {
                                        if (pinValue.length < 4) {
                                            onPinChange(pinValue + char)
                                        }
                                    }
                                }
                            }
                            .testTag("keypad_key_$char"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    return String.format("%02d:%02d", minutes, seconds)
}
