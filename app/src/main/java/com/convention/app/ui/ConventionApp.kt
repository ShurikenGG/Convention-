package com.convention.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.convention.app.data.AppCurrency
import com.convention.app.data.OwnerType
import com.convention.app.data.PartyEntity
import com.convention.app.data.PartyWithTotal
import com.convention.app.data.WorkerEntity
import com.convention.app.data.WorkerWithTotal
import com.convention.app.ui.components.AddPartyDialog
import com.convention.app.ui.components.AddWorkerDialog
import com.convention.app.ui.components.ConfirmDialog
import com.convention.app.ui.components.CostEntrySheet
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvBlue
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.util.PdfExporter
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConventionApp(viewModel: ConventionViewModel) {
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val parties by viewModel.parties.collectAsStateWithLifecycle()
    val workers by viewModel.workers.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Convention, 1 = Workers
    var showAddParty by remember { mutableStateOf(false) }
    var showAddWorker by remember { mutableStateOf(false) }
    var partyToEdit by remember { mutableStateOf<PartyEntity?>(null) }
    var partyToDelete by remember { mutableStateOf<PartyEntity?>(null) }
    var workerToEdit by remember { mutableStateOf<WorkerEntity?>(null) }
    var workerToDelete by remember { mutableStateOf<WorkerEntity?>(null) }

    // Detail navigation (null type = main tabs visible).
    var detailType by remember { mutableStateOf<OwnerType?>(null) }
    var detailId by remember { mutableLongStateOf(0L) }

    // Past Settlements archive (optionally filtered to one account).
    var showHistory by remember { mutableStateOf(false) }
    var historyType by remember { mutableStateOf<OwnerType?>(null) }
    var historyId by remember { mutableStateOf<Long?>(null) }
    var historyTitle by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var quickAddParty by remember { mutableStateOf<PartyWithTotal?>(null) }
    var quickAddWorker by remember { mutableStateOf<WorkerWithTotal?>(null) }

    val partyPresetsFlow = remember { viewModel.presetsFlow(OwnerType.PARTY) }
    val partyPresets by partyPresetsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val workerPresetsFlow = remember { viewModel.presetsFlow(OwnerType.WORKER) }
    val workerPresets by workerPresetsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val context = LocalContext.current
    fun exportCurrentTabPdf() {
        try {
            if (selectedTab == 0) {
                val file = PdfExporter.conventionMasterPdf(context, parties, currency)
                PdfExporter.sharePdf(context, file, "Convention Master Summary")
            } else {
                val file = PdfExporter.workersMasterPdf(context, workers, currency)
                PdfExporter.sharePdf(context, file, "Workers Master Summary")
            }
        } catch (error: Exception) {
            android.widget.Toast.makeText(
                context, "PDF export failed: ${error.message}", android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    when {
        showHistory -> {
            HistoryScreen(
                viewModel = viewModel,
                currency = currency,
                filterOwnerType = historyType,
                filterOwnerId = historyId,
                filterTitle = historyTitle,
                onBack = { showHistory = false }
            )
        }

        showSettings -> {
            SettingsScreen(
                viewModel = viewModel,
                currency = currency,
                onBack = { showSettings = false }
            )
        }

        detailType != null -> {
            DetailScreen(
                viewModel = viewModel,
                ownerType = detailType!!,
                ownerId = detailId,
                currency = currency,
                onBack = { detailType = null },
                onOpenHistory = { type, id ->
                    historyType = type
                    historyId = id
                    historyTitle = if (type == OwnerType.PARTY) {
                        parties.firstOrNull { it.party.id == id }?.party?.name
                    } else {
                        workers.firstOrNull { it.worker.id == id }?.worker?.name
                    }
                    showHistory = true
                }
            )
        }

        else -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(ConvBlue, RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "C",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Convention",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "OFFLINE WORKSPACE",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 1.8.sp,
                                            color = ConvMuted
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(onClick = { exportCurrentTabPdf() }) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = "Export tab PDF",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        historyType = null
                                        historyId = null
                                        historyTitle = null
                                        showHistory = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.List,
                                        contentDescription = "Past settlements",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(
                                        Icons.Filled.Settings,
                                        contentDescription = "Settings",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                CurrencySelector(
                                    current = currency,
                                    onSelect = viewModel::setCurrency
                                )
                                Spacer(Modifier.width(12.dp))
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                                actionIconContentColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        HorizontalDivider(color = ConvStroke, thickness = 1.dp)
                        ConventionTabs(
                            selectedTab = selectedTab,
                            onSelect = { selectedTab = it }
                        )
                        HorizontalDivider(color = ConvStroke, thickness = 1.dp)
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            if (selectedTab == 0) showAddParty = true else showAddWorker = true
                        },
                        shape = RoundedCornerShape(4.dp),
                        containerColor = Color.White,
                        contentColor = ConvBlack
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = if (selectedTab == 0) "Add party" else "Add worker"
                        )
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    when (selectedTab) {
                        0 -> ConventionScreen(
                            parties = parties,
                            currency = currency,
                            onAddParty = { showAddParty = true },
                            onPartyClick = { item ->
                                detailType = OwnerType.PARTY
                                detailId = item.party.id
                            },
                            onEditParty = { partyToEdit = it },
                            onDeleteParty = { partyToDelete = it },
                            onQuickAddParty = { quickAddParty = it }
                        )
                        else -> WorkersScreen(
                            workers = workers,
                            currency = currency,
                            onAddWorker = { showAddWorker = true },
                            onWorkerClick = { item ->
                                detailType = OwnerType.WORKER
                                detailId = item.worker.id
                            },
                            onEditWorker = { workerToEdit = it },
                            onDeleteWorker = { workerToDelete = it },
                            onQuickAddWorker = { quickAddWorker = it }
                        )
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------- main dialogs

    if (showAddParty) {
        AddPartyDialog(
            onDismiss = { showAddParty = false },
            onConfirm = { name, memberCount ->
                viewModel.addParty(name, memberCount)
                showAddParty = false
            }
        )
    }

    if (showAddWorker) {
        AddWorkerDialog(
            currencyShortLabel = currency.shortLabel,
            onDismiss = { showAddWorker = false },
            onConfirm = { name, baseSalary ->
                viewModel.addWorker(name, baseSalary)
                showAddWorker = false
            }
        )
    }

    partyToEdit?.let { party ->
        AddPartyDialog(
            eyebrow = "EDIT PARTY",
            title = "Edit Party",
            confirmLabel = "SAVE CHANGES",
            initialName = party.name,
            initialMemberCount = party.memberCount,
            onDismiss = { partyToEdit = null },
            onConfirm = { name, memberCount ->
                viewModel.updateParty(party, name, memberCount)
                partyToEdit = null
            }
        )
    }

    partyToDelete?.let { party ->
        ConfirmDialog(
            title = "Delete Party?",
            message = "${party.name} and its ledger will be permanently deleted. " +
                "Past settlement snapshots are kept in the archive.",
            confirmLabel = "DELETE",
            onDismiss = { partyToDelete = null },
            onConfirm = {
                viewModel.deleteParty(party)
                partyToDelete = null
            }
        )
    }

    workerToEdit?.let { worker ->
        AddWorkerDialog(
            currencyShortLabel = currency.shortLabel,
            eyebrow = "EDIT WORKER",
            title = "Edit Worker",
            confirmLabel = "SAVE CHANGES",
            initialName = worker.name,
            initialBaseSalary = worker.baseMonthlySalary,
            onDismiss = { workerToEdit = null },
            onConfirm = { name, baseSalary ->
                viewModel.updateWorker(worker, name, baseSalary)
                workerToEdit = null
            }
        )
    }

    workerToDelete?.let { worker ->
        ConfirmDialog(
            title = "Delete Worker?",
            message = "${worker.name} and its ledger will be permanently deleted. " +
                "Past settlement snapshots are kept in the archive.",
            confirmLabel = "DELETE",
            onDismiss = { workerToDelete = null },
            onConfirm = {
                viewModel.deleteWorker(worker)
                workerToDelete = null
            }
        )
    }

    // ------------------------------------------------------------ quick-add sheets

    quickAddParty?.let { item ->
        CostEntrySheet(
            eyebrow = "CONVENTION · QUICK ADD · ${item.party.name.uppercase()}",
            title = "Add Daily Cost",
            currency = currency,
            initialDate = LocalDate.now(),
            partyMemberCount = item.party.memberCount,
            onDismiss = { quickAddParty = null },
            onSave = { description, unitCost, date, multiply ->
                viewModel.addCost(
                    OwnerType.PARTY, item.party.id, description, unitCost, date, multiply,
                    item.party.memberCount
                )
                quickAddParty = null
            },
            onSaveAndAddAnother = { description, unitCost, date, multiply ->
                viewModel.addCost(
                    OwnerType.PARTY, item.party.id, description, unitCost, date, multiply,
                    item.party.memberCount
                )
            },
            presets = partyPresets,
            showPresets = true,
            onPresetSave = { label, price -> viewModel.addPreset(OwnerType.PARTY, label, price) },
            onPresetUpdate = { preset, label, price -> viewModel.updatePreset(preset, label, price) },
            onPresetDelete = { preset -> viewModel.deletePreset(preset) }
        )
    }

    quickAddWorker?.let { item ->
        CostEntrySheet(
            eyebrow = "WORKER · QUICK ADD · ${item.worker.name.uppercase()}",
            title = "Add Daily Cost",
            currency = currency,
            initialDate = LocalDate.now(),
            partyMemberCount = null,
            onDismiss = { quickAddWorker = null },
            onSave = { description, unitCost, date, multiply ->
                viewModel.addCost(
                    OwnerType.WORKER, item.worker.id, description, unitCost, date, multiply, 1
                )
                quickAddWorker = null
            },
            onSaveAndAddAnother = { description, unitCost, date, multiply ->
                viewModel.addCost(
                    OwnerType.WORKER, item.worker.id, description, unitCost, date, multiply, 1
                )
            },
            presets = workerPresets,
            showPresets = true,
            onPresetSave = { label, price -> viewModel.addPreset(OwnerType.WORKER, label, price) },
            onPresetUpdate = { preset, label, price -> viewModel.updatePreset(preset, label, price) },
            onPresetDelete = { preset -> viewModel.deletePreset(preset) }
        )
    }
}

@Composable
private fun ConventionTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        TabItem(text = "Convention", selected = selectedTab == 0, modifier = Modifier.weight(1f)) {
            onSelect(0)
        }
        Spacer(Modifier.width(8.dp))
        TabItem(text = "Workers", selected = selectedTab == 1, modifier = Modifier.weight(1f)) {
            onSelect(1)
        }
    }
}

@Composable
private fun TabItem(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .background(
                color = if (selected) Color.White else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(3.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.White else ConvStroke,
                shape = RoundedCornerShape(3.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = if (selected) ConvBlack else ConvMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )
    }
}

@Composable
private fun CurrencySelector(
    current: AppCurrency,
    onSelect: (AppCurrency) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .border(1.dp, ConvStroke, RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(3.dp))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = current.shortLabel,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                contentDescription = "Select currency",
                tint = ConvMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AppCurrency.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label,
                            fontWeight = if (option == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = {
                        if (option == current) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected")
                        }
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
