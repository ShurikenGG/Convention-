package com.convention.app.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.convention.app.data.AppCurrency
import com.convention.app.data.CostEntryEntity
import com.convention.app.data.OwnerType
import com.convention.app.data.PartyEntity
import com.convention.app.data.WorkerEntity
import com.convention.app.ui.components.AddPartyDialog
import com.convention.app.ui.components.AddWorkerDialog
import com.convention.app.ui.components.ConfirmDialog
import com.convention.app.ui.components.CostEntrySheet
import com.convention.app.ui.components.EmptyState
import com.convention.app.ui.components.InitialsAvatar
import com.convention.app.ui.components.SectionLabel
import com.convention.app.ui.components.StatusTag
import com.convention.app.ui.theme.ConvAmber
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvBlue
import com.convention.app.ui.theme.ConvGreen
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvPurple
import com.convention.app.ui.theme.ConvRed
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.ui.theme.ConvStrokeSoft
import com.convention.app.ui.theme.accentForIndex
import com.convention.app.util.CurrencyFormatter
import com.convention.app.util.DateFormatting
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Account detail screen for one party (Convention) or worker (Workers):
 * header summary, a ledger of cost entries grouped by day with daily
 * subtotals, and three bottom actions — Add Daily Cost, View Receipt and
 * Settle & Clear. Costs can be edited/deleted individually, whole days can
 * be deleted, and destructive ledger actions offer a 5-second Undo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: ConventionViewModel,
    ownerType: OwnerType,
    ownerId: Long,
    currency: AppCurrency,
    onBack: () -> Unit,
    onOpenHistory: (OwnerType, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val isParty = ownerType == OwnerType.PARTY

    val partyFlow = remember(ownerType, ownerId) {
        if (isParty) viewModel.partyFlow(ownerId) else flowOf(null)
    }
    val workerFlow = remember(ownerType, ownerId) {
        if (!isParty) viewModel.workerFlow(ownerId) else flowOf(null)
    }
    val party by partyFlow.collectAsStateWithLifecycle(initialValue = null)
    val worker by workerFlow.collectAsStateWithLifecycle(initialValue = null)

    val entriesFlow = remember(ownerType, ownerId) { viewModel.entriesFlow(ownerType, ownerId) }
    val entries by entriesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val presetsFlow = remember(ownerType) { viewModel.presetsFlow(ownerType) }
    val presets by presetsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val accountName = party?.name ?: worker?.name ?: ""
    val memberCount = party?.memberCount ?: 0
    val baseSalary = worker?.baseMonthlySalary ?: 0L
    val total = entries.sumOf { it.amount }
    val hasEntries = entries.isNotEmpty()
    val accent = if (isParty) ConvBlue else ConvPurple

    // Newest day first; entries inside a day keep DAO order (newest first).
    val dayGroups: List<Pair<Long, List<CostEntryEntity>>> = remember(entries) {
        entries.groupBy { it.dateEpochDay }.entries
            .sortedByDescending { it.key }
            .map { it.key to it.value }
    }

    var showMenu by remember { mutableStateOf(false) }
    var showAddCost by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<CostEntryEntity?>(null) }
    var showEditAccount by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }
    var showSettleConfirm by remember { mutableStateOf(false) }
    var showReceipt by remember { mutableStateOf(false) }
    var dayToDelete by remember { mutableStateOf<Pair<Long, List<CostEntryEntity>>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showUndo(message: String, restore: () -> Unit) {
        scope.launch {
            // Material3 only offers Short (~4s) / Long (~10s); dismiss at 5s to match the spec.
            val timer = launch {
                delay(5_000)
                snackbarHostState.currentSnackbarData?.let { snackbarHostState.dismissSnackbar(it) }
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Long
            )
            timer.cancel()
            if (result == SnackbarResult.ActionPerformed) restore()
        }
    }

    if (showReceipt) {
        ReceiptScreen(
            data = ReceiptData(
                accountName = accountName,
                ownerType = ownerType,
                memberCount = memberCount,
                baseMonthlySalary = baseSalary,
                items = entries.map { entry ->
                    ReceiptItem(
                        description = entry.description,
                        unitCost = entry.unitCost,
                        amount = entry.amount,
                        multiplierApplied = entry.multiplierApplied,
                        appliedMultiplier = entry.appliedMultiplier,
                        dateEpochDay = entry.dateEpochDay
                    )
                },
                footerText = "Generated ${DateFormatting.formatDateTime(System.currentTimeMillis())}"
            ),
            currency = currency,
            onBack = { showReceipt = false }
        )
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = accountName.ifEmpty { "Account" },
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isParty) {
                                    "PARTY · ${if (memberCount == 1) "1 MEMBER" else "$memberCount MEMBERS"}"
                                } else {
                                    "WORKER"
                                },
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
                    actions = {
                        IconButton(onClick = { onOpenHistory(ownerType, ownerId) }) {
                            Icon(Icons.Filled.List, contentDescription = "Past settlements")
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Account options")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showEditAccount = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = ConvRed) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = ConvRed)
                                    },
                                    colors = MenuDefaults.itemColors(textColor = ConvRed),
                                    onClick = {
                                        showMenu = false
                                        showDeleteAccount = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background
                    )
                )
                HorizontalDivider(color = ConvStroke, thickness = 1.dp)
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = Color.White,
                    contentColor = ConvBlack,
                    actionColor = ConvBlue
                )
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = ConvStroke, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAddCost = true },
                        modifier = Modifier.weight(1.15f),
                        shape = RoundedCornerShape(3.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = ConvBlack
                        )
                    ) {
                        Text(
                            "ADD DAILY COST",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showReceipt = true },
                        enabled = hasEntries,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, ConvStroke),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            disabledContentColor = ConvMuted
                        )
                    ) {
                        Text(
                            "VIEW RECEIPT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showSettleConfirm = true },
                        enabled = hasEntries,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, ConvAmber),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = ConvAmber,
                            disabledContentColor = ConvMuted
                        )
                    ) {
                        Text(
                            "SETTLE & CLEAR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionLabel(left = "01 / ACCOUNT SUMMARY", right = if (isParty) "CONVENTION" else "WORKER")
            }
            item {
                DetailHeaderCard(
                    isParty = isParty,
                    accountName = accountName,
                    memberCount = memberCount,
                    baseSalary = baseSalary,
                    total = total,
                    entryCount = entries.size,
                    accent = accent,
                    currency = currency
                )
            }
            item {
                Spacer(Modifier.height(2.dp))
                SectionLabel(
                    left = "02 / DAILY LEDGER",
                    right = if (hasEntries) "${entries.size} ${if (entries.size == 1) "ENTRY" else "ENTRIES"}" else "EMPTY"
                )
            }

            if (!hasEntries) {
                item {
                    EmptyState(
                        title = "No costs yet",
                        message = "Tap ADD DAILY COST to log the first item.\nSeveral costs can share the same day.",
                        actionLabel = "ADD DAILY COST",
                        onAction = { showAddCost = true }
                    )
                }
            } else {
                items(dayGroups, key = { it.first }) { (dateEpochDay, dayEntries) ->
                    DayGroupCard(
                        dateEpochDay = dateEpochDay,
                        dayEntries = dayEntries,
                        accent = accent,
                        currency = currency,
                        onEntryClick = { entryToEdit = it },
                        onDeleteDay = { dayToDelete = dateEpochDay to dayEntries }
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------- add / edit cost

    if (showAddCost) {
        CostEntrySheet(
            eyebrow = if (isParty) "CONVENTION · NEW COST" else "WORKER · NEW COST",
            title = "Add Daily Cost",
            currency = currency,
            initialDate = LocalDate.now(),
            partyMemberCount = if (isParty) memberCount else null,
            onDismiss = { showAddCost = false },
            onSave = { description, unitCost, date, multiply ->
                viewModel.addCost(ownerType, ownerId, description, unitCost, date, multiply, memberCount)
                showAddCost = false
            },
            onSaveAndAddAnother = { description, unitCost, date, multiply ->
                viewModel.addCost(ownerType, ownerId, description, unitCost, date, multiply, memberCount)
            },
            presets = presets,
            showPresets = true,
            onPresetSave = { label, price -> viewModel.addPreset(ownerType, label, price) },
            onPresetUpdate = { preset, label, price -> viewModel.updatePreset(preset, label, price) },
            onPresetDelete = { preset -> viewModel.deletePreset(preset) }
        )
    }

    entryToEdit?.let { entry ->
        CostEntrySheet(
            eyebrow = "LEDGER ENTRY",
            title = "Edit Cost",
            currency = currency,
            initialDescription = entry.description,
            initialUnitCost = entry.unitCost,
            initialDate = LocalDate.ofEpochDay(entry.dateEpochDay),
            partyMemberCount = if (isParty) memberCount else null,
            initialMultiplier = entry.multiplierApplied,
            onDismiss = { entryToEdit = null },
            onSave = { description, unitCost, date, multiply ->
                viewModel.updateCost(entry, description, unitCost, date, multiply, memberCount)
                entryToEdit = null
            },
            onDelete = {
                val deleted = entry
                entryToEdit = null
                viewModel.deleteCost(deleted)
                showUndo("Cost deleted") { viewModel.restoreCosts(listOf(deleted)) }
            }
        )
    }

    // ------------------------------------------------------------ edit account

    if (showEditAccount && party != null) {
        val current = party as PartyEntity
        AddPartyDialog(
            eyebrow = "EDIT PARTY",
            title = "Edit Party",
            confirmLabel = "SAVE CHANGES",
            initialName = current.name,
            initialMemberCount = current.memberCount,
            onDismiss = { showEditAccount = false },
            onConfirm = { name, count ->
                viewModel.updateParty(current, name, count)
                showEditAccount = false
            }
        )
    }

    if (showEditAccount && worker != null) {
        val current = worker as WorkerEntity
        AddWorkerDialog(
            currencyShortLabel = currency.shortLabel,
            eyebrow = "EDIT WORKER",
            title = "Edit Worker",
            confirmLabel = "SAVE CHANGES",
            initialName = current.name,
            initialBaseSalary = current.baseMonthlySalary,
            onDismiss = { showEditAccount = false },
            onConfirm = { name, salary ->
                viewModel.updateWorker(current, name, salary)
                showEditAccount = false
            }
        )
    }

    // ------------------------------------------------------------------ confirms

    if (showDeleteAccount) {
        ConfirmDialog(
            title = if (isParty) "Delete Party?" else "Delete Worker?",
            message = "$accountName and its ${entries.size} ledger ${if (entries.size == 1) "entry" else "entries"} " +
                "will be permanently deleted. Past settlement snapshots are kept.",
            confirmLabel = "DELETE",
            onDismiss = { showDeleteAccount = false },
            onConfirm = {
                showDeleteAccount = false
                if (isParty) {
                    party?.let { viewModel.deleteParty(it) }
                } else {
                    worker?.let { viewModel.deleteWorker(it) }
                }
                onBack()
            }
        )
    }

    dayToDelete?.let { (dateEpochDay, dayEntries) ->
        ConfirmDialog(
            title = "Delete Entire Day?",
            message = "All ${dayEntries.size} ${if (dayEntries.size == 1) "entry" else "entries"} logged on " +
                "${DateFormatting.formatGroupDate(dateEpochDay)} " +
                "(${CurrencyFormatter.format(dayEntries.sumOf { it.amount }, currency)}) will be deleted.",
            confirmLabel = "DELETE DAY",
            onDismiss = { dayToDelete = null },
            onConfirm = {
                val deleted = dayEntries
                dayToDelete = null
                viewModel.deleteCosts(deleted)
                showUndo("Day deleted") { viewModel.restoreCosts(deleted) }
            }
        )
    }

    if (showSettleConfirm) {
        ConfirmDialog(
            title = "Settle & Clear?",
            message = "A timestamped snapshot of ${entries.size} ${if (entries.size == 1) "entry" else "entries"} " +
                "totalling ${CurrencyFormatter.format(total, currency)} will be saved to Past Settlements " +
                "and this ledger will be reset to zero.",
            confirmLabel = "SETTLE & CLEAR",
            confirmContainer = Color.White,
            confirmContent = ConvBlack,
            onDismiss = { showSettleConfirm = false },
            onConfirm = {
                val capturedEntries = entries
                val capturedName = accountName
                val capturedMembers = memberCount
                val capturedBase = baseSalary
                showSettleConfirm = false
                scope.launch {
                    val settlement = viewModel.settleAccount(
                        ownerType = ownerType,
                        ownerId = ownerId,
                        ownerName = capturedName,
                        memberCount = capturedMembers,
                        baseMonthlySalary = capturedBase,
                        entries = capturedEntries
                    )
                    showUndo("Account settled & cleared") {
                        viewModel.undoSettlement(settlement, capturedEntries)
                    }
                }
            }
        )
    }
}

@Composable
private fun DetailHeaderCard(
    isParty: Boolean,
    accountName: String,
    memberCount: Int,
    baseSalary: Long,
    total: Long,
    entryCount: Int,
    accent: Color,
    currency: AppCurrency
) {
    val hasBaseSalary = !isParty && baseSalary > 0
    val netPay = baseSalary - total
    val headlineAmount = when {
        isParty -> total
        hasBaseSalary -> netPay
        else -> total
    }
    val headlineLabel = when {
        isParty -> "TOTAL ACCUMULATED COST"
        hasBaseSalary -> "REMAINING NET PAY"
        else -> "TOTAL CONSUMED COSTS"
    }
    val headlineColor = if (!isParty && hasBaseSalary && netPay < 0) {
        ConvAmber
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ConvStroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = accountName, color = accent)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = accountName.ifEmpty { "Account" },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isParty) {
                            if (memberCount == 1) "1 member" else "$memberCount members"
                        } else if (hasBaseSalary) {
                            "Base ${CurrencyFormatter.format(baseSalary, currency)} / month"
                        } else {
                            "No base salary set"
                        },
                        color = ConvMuted,
                        fontSize = 13.sp
                    )
                }
                if (isParty) {
                    StatusTag(text = "ACTIVE", color = ConvGreen)
                } else {
                    val (tagText, tagColor) = when {
                        !hasBaseSalary -> "NO BASE SALARY" to ConvMuted
                        netPay < 0 -> "OVERDRAWN" to ConvAmber
                        else -> "UP TO DATE" to ConvGreen
                    }
                    StatusTag(text = tagText, color = tagColor)
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                headlineLabel,
                color = ConvMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = CurrencyFormatter.format(headlineAmount, currency),
                color = headlineColor,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = ConvStrokeSoft, thickness = 1.dp)
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                if (isParty) {
                    val perMember = if (memberCount > 0) total / memberCount else 0L
                    DetailStat(
                        label = "MEMBERS",
                        value = memberCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    DetailStat(
                        label = "PER MEMBER",
                        value = CurrencyFormatter.format(perMember, currency),
                        modifier = Modifier.weight(1f)
                    )
                    DetailStat(
                        label = "ENTRIES",
                        value = entryCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    DetailStat(
                        label = "BASE SALARY",
                        value = if (hasBaseSalary) CurrencyFormatter.format(baseSalary, currency) else "—",
                        modifier = Modifier.weight(1f)
                    )
                    DetailStat(
                        label = "CONSUMED",
                        value = CurrencyFormatter.format(total, currency),
                        modifier = Modifier.weight(1f)
                    )
                    DetailStat(
                        label = "NET PAY",
                        value = if (hasBaseSalary) CurrencyFormatter.format(netPay, currency) else "—",
                        valueColor = headlineColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier) {
        Text(
            label,
            color = ConvMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DayGroupCard(
    dateEpochDay: Long,
    dayEntries: List<CostEntryEntity>,
    accent: Color,
    currency: AppCurrency,
    onEntryClick: (CostEntryEntity) -> Unit,
    onDeleteDay: () -> Unit
) {
    val daySubtotal = dayEntries.sumOf { it.amount }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = DateFormatting.formatGroupDate(dateEpochDay),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = CurrencyFormatter.format(daySubtotal, currency),
                color = ConvMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onDeleteDay, modifier = Modifier.size(34.dp)) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete entire day",
                    tint = ConvRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ConvStroke),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column {
                dayEntries.forEachIndexed { index, entry ->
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
                            .clickable { onEntryClick(entry) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .background(accentForIndex(index), RoundedCornerShape(2.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.description,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            val unitDetail = if (entry.multiplierApplied) {
                                "Unit ${CurrencyFormatter.format(entry.unitCost, currency)} × ${entry.appliedMultiplier}"
                            } else {
                                "Unit ${CurrencyFormatter.format(entry.unitCost, currency)}"
                            }
                            Text(
                                text = "${DateFormatting.formatTime(entry.timestamp)} · $unitDetail",
                                color = ConvMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = CurrencyFormatter.format(entry.amount, currency),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
