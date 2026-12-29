package com.convention.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.convention.app.data.AppCurrency
import com.convention.app.data.ParsedBackup
import com.convention.app.ui.components.ConfirmDialog
import com.convention.app.ui.components.SectionLabel
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvBlue
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.ui.theme.ConvStrokeSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings: currency selection + offline JSON backup/restore.
 * Export uses CreateDocument, Import uses OpenDocument; importing asks for
 * confirmation (with the file's record counts) before replacing all data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ConventionViewModel,
    currency: AppCurrency,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<ParsedBackup?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            statusMessage = "Export cancelled."
        } else {
            isWorking = true
            scope.launch {
                try {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: throw IllegalStateException("Could not open the chosen file.")
                    }
                    statusMessage = "Backup exported successfully."
                } catch (error: Exception) {
                    statusMessage = "Export failed: ${error.message ?: "unknown error"}"
                } finally {
                    isWorking = false
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            statusMessage = "Import cancelled."
        } else {
            isWorking = true
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: throw IllegalStateException("Could not read the chosen file.")
                    }
                    viewModel.parseBackup(json).fold(
                        onSuccess = { parsed ->
                            pendingImport = parsed
                            statusMessage = null
                        },
                        onFailure = { error ->
                            statusMessage = "Import failed: ${error.message ?: "not a Convention backup"}"
                        }
                    )
                } catch (error: Exception) {
                    statusMessage = "Import failed: ${error.message ?: "could not read file"}"
                } finally {
                    isWorking = false
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Settings", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "CURRENCY & BACKUP",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.8.sp,
                                color = ConvMuted
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background
                    )
                )
                HorizontalDivider(color = ConvStroke, thickness = 1.dp)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
        ) {
            item { SectionLabel(left = "01 / CURRENCY", right = "APPLIES EVERYWHERE") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ConvStroke),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column {
                        AppCurrency.entries.forEachIndexed { index, option ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = ConvStrokeSoft,
                                    thickness = 1.dp,
                                    modifier = Modifier.padding(start = 16.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setCurrency(option) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            if (option == currency) ConvBlue else MaterialTheme.colorScheme.surfaceVariant,
                                            RoundedCornerShape(4.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.shortLabel,
                                        color = if (option == currency) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(option.label, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (option == currency) "Currently selected" else "Tap to select",
                                        color = ConvMuted,
                                        fontSize = 12.sp
                                    )
                                }
                                if (option == currency) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = ConvBlue)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(2.dp))
                SectionLabel(left = "02 / OFFLINE BACKUP (JSON)", right = "NO ACCOUNT NEEDED")
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ConvStroke),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Export Backup (JSON)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Saves every party, worker, daily cost, preset and archived " +
                                "settlement into one JSON file on this device.",
                            color = ConvMuted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { createDocumentLauncher.launch("convention-backup.json") },
                            enabled = !isWorking,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(3.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = ConvBlack,
                                disabledContainerColor = ConvStroke,
                                disabledContentColor = ConvMuted
                            )
                        ) {
                            Text(
                                if (isWorking) "WORKING…" else "EXPORT BACKUP (JSON)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = ConvStrokeSoft, thickness = 1.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Import Backup (JSON)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Restores a backup file. This replaces all current data " +
                                "after you confirm — nothing leaves your device.",
                            color = ConvMuted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { openDocumentLauncher.launch(arrayOf("application/json")) },
                            enabled = !isWorking,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(3.dp),
                            border = BorderStroke(1.dp, ConvStroke),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                disabledContentColor = ConvMuted
                            )
                        ) {
                            Text(
                                "IMPORT BACKUP (JSON)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        statusMessage?.let { message ->
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ConvStrokeSoft, RoundedCornerShape(3.dp))
                                    .padding(12.dp)
                            ) {
                                Text(message, color = ConvMuted, fontSize = 13.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(2.dp))
                SectionLabel(left = "03 / ABOUT")
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ConvStroke),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Convention", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Version 1.2 · Offline-first · Data stored locally in Room (database v3).",
                            color = ConvMuted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }

    pendingImport?.let { parsed ->
        ConfirmDialog(
            title = "Restore Backup?",
            message = "This backup contains ${parsed.parties.size} parties, ${parsed.workers.size} workers, " +
                "${parsed.costEntries.size} daily costs, ${parsed.presets.size} presets and " +
                "${parsed.settlements.size} settlements.\n\n" +
                "Restoring replaces ALL current data on this device. This cannot be undone " +
                "(export a backup first if unsure).",
            confirmLabel = "RESTORE BACKUP",
            confirmContainer = Color.White,
            confirmContent = ConvBlack,
            onDismiss = {
                pendingImport = null
                statusMessage = "Import cancelled."
            },
            onConfirm = {
                val backup = parsed
                pendingImport = null
                isWorking = true
                viewModel.restoreBackup(backup) { result ->
                    statusMessage = result
                    isWorking = false
                }
            }
        )
    }
}
