package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ControlMode
import com.example.model.ControllerProfile
import com.example.model.GameEntry
import com.example.model.GamingMode
import com.example.ui.components.ModeBadge
import com.example.ui.theme.CarbonContainer
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonOutline
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HyperPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun ProfilesScreen(
    profiles: List<ControllerProfile>,
    games: List<GameEntry>,
    activeProfileId: String,
    onEditProfile: (ControllerProfile) -> Unit,
    onSetActiveProfile: (ControllerProfile) -> Unit,
    onCreateProfile: (String, GamingMode, ControlMode, GameEntry?) -> Unit,
    onDuplicateProfile: (ControllerProfile) -> Unit,
    onRenameProfile: (String, String) -> Unit,
    onDeleteProfile: (ControllerProfile) -> Unit,
    buildExportProfileJson: (ControllerProfile) -> String,
    buildFullBackupJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ControllerProfile?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
        pendingExportJson = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!raw.isNullOrBlank()) {
                onImportJson(raw)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Game Profiles", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                Text(
                    "${profiles.size} saved layouts & presets",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("create_profile_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Backup & Restore Bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val json = buildFullBackupJson()
                        pendingExportJson = json
                        val launched = runCatching { exportLauncher.launch("pulsedeck_backup.json") }.isSuccess
                        if (!launched) {
                            clipboard.setText(AnnotatedString(json))
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("backup_all_btn")
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("Backup", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val launched = runCatching {
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    }.isSuccess
                    if (!launched) {
                        showPasteJsonDialog = true
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("import_profile_btn")
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = HyperPurple, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("Restore", maxLines = 1)
            }
            OutlinedButton(
                onClick = { showPasteJsonDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("paste_json_btn")
            ) {
                Icon(Icons.Rounded.Code, contentDescription = "Paste JSON", tint = NeonCyan, modifier = Modifier.size(17.dp))
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(profiles, key = { it.id }) { profile ->
                val isCurrent = profile.id == activeProfileId
                Surface(
                    color = CarbonElevated,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) NeonCyan else CarbonOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(profile.gamingMode.displayName)
                                        if (!profile.gameName.isNullOrBlank()) append(" • ${profile.gameName}")
                                        append(" • ${profile.buttons.size} btns")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            ModeBadge(mode = profile.controlMode)
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onEditProfile(profile) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CarbonContainer,
                                        contentColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit")
                                }
                                Button(
                                    onClick = { onSetActiveProfile(profile) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isCurrent) EmeraldReady.copy(alpha = 0.2f) else NeonCyan.copy(alpha = 0.18f),
                                        contentColor = if (isCurrent) EmeraldReady else NeonCyan
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    if (isCurrent) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(if (isCurrent) "Active" else "Activate")
                                }
                            }

                            Row {
                                IconButton(onClick = { renameTarget = profile }) {
                                    Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = TextSecondary)
                                }
                                IconButton(onClick = { onDuplicateProfile(profile) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = TextSecondary)
                                }
                                IconButton(onClick = {
                                    pendingExportJson = buildExportProfileJson(profile)
                                    val safeFile = profile.name.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                                    exportLauncher.launch("${safeFile}_pulsedeck.json")
                                }) {
                                    Icon(Icons.Rounded.FileUpload, contentDescription = "Export JSON", tint = NeonCyan)
                                }
                                if (!profile.isBuiltInPreset) {
                                    IconButton(onClick = { onDeleteProfile(profile) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = CrimsonAlert)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var selectedMode by remember { mutableStateOf(GamingMode.CUSTOM) }
        var selectedControlMode by remember { mutableStateOf(ControlMode.TOUCH_MAPPING) }
        var selectedGame by remember { mutableStateOf<GameEntry?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = CarbonElevated,
            title = { Text("Create Controller Profile", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile Name") },
                        placeholder = { Text("e.g., Free Fire Rush Layout") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Control System", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedControlMode == ControlMode.NATIVE_CONTROLLER,
                            onClick = { selectedControlMode = ControlMode.NATIVE_CONTROLLER },
                            label = { Text("Native") }
                        )
                        FilterChip(
                            selected = selectedControlMode == ControlMode.TOUCH_MAPPING,
                            onClick = { selectedControlMode = ControlMode.TOUCH_MAPPING },
                            label = { Text("Touch Map") }
                        )
                    }
                    Text("Gaming Mode Preset", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GamingMode.entries) { m ->
                            FilterChip(
                                selected = selectedMode == m,
                                onClick = {
                                    selectedMode = m
                                    selectedControlMode = m.recommendedControlMode
                                },
                                label = { Text(m.displayName) }
                            )
                        }
                    }
                    if (games.isNotEmpty()) {
                        Text("Bind to Game (Optional)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedGame == null,
                                    onClick = { selectedGame = null },
                                    label = { Text("Global") }
                                )
                            }
                            items(games) { g ->
                                FilterChip(
                                    selected = selectedGame?.packageName == g.packageName,
                                    onClick = { selectedGame = g },
                                    label = { Text(g.displayName) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProfile(name, selectedMode, selectedControlMode, selectedGame)
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = CarbonElevated,
            title = { Text("Rename Profile", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameProfile(target.id, newName)
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showPasteJsonDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteJsonDialog = false },
            containerColor = CarbonElevated,
            title = { Text("Import or Copy Profile JSON", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("Paste PulseDeck JSON") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val backup = buildFullBackupJson()
                                clipboard.setText(AnnotatedString(backup))
                                jsonInput = backup
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy All Profiles Backup JSON")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (jsonInput.isNotBlank()) {
                            onImportJson(jsonInput)
                        }
                        showPasteJsonDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
                ) {
                    Text("Import", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteJsonDialog = false }) { Text("Cancel") }
            }
        )
    }
}
