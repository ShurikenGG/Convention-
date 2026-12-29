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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.convention.app.data.AppCurrency
import com.convention.app.data.WorkerEntity
import com.convention.app.data.WorkerWithTotal
import com.convention.app.ui.components.EmptyState
import com.convention.app.ui.components.InitialsAvatar
import com.convention.app.ui.components.NumberChip
import com.convention.app.ui.components.SectionLabel
import com.convention.app.ui.components.StatusTag
import com.convention.app.ui.components.SummaryCard
import com.convention.app.ui.theme.ConvAmber
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvGreen
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvRed
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.ui.theme.ConvStrokeSoft
import com.convention.app.ui.theme.accentForIndex
import com.convention.app.util.CurrencyFormatter

@Composable
fun WorkersScreen(
    workers: List<WorkerWithTotal>,
    currency: AppCurrency,
    onAddWorker: () -> Unit,
    onWorkerClick: (WorkerWithTotal) -> Unit,
    onEditWorker: (WorkerEntity) -> Unit,
    onDeleteWorker: (WorkerEntity) -> Unit,
    onQuickAddWorker: (WorkerWithTotal) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val filteredWorkers = if (query.isBlank()) {
        workers
    } else {
        workers.filter { it.worker.name.contains(query.trim(), ignoreCase = true) }
    }
    val totalDeductions = workers.sumOf { it.totalCost }
    val withSalary = workers.count { it.worker.baseMonthlySalary > 0 }
    val workerWord = if (workers.size == 1) "1 WORKER" else "${workers.size} WORKERS"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search workers…", color = ConvMuted) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search workers", tint = ConvMuted)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = ConvMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(3.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = ConvStroke,
                    cursorColor = Color.White
                )
            )
        }
        item {
            SectionLabel(left = "01 / TOTAL DEDUCTIONS", right = workerWord)
        }
        item {
            SummaryCard(
                eyebrow = "TOTAL CONSUMED COSTS · ALL WORKERS",
                amount = CurrencyFormatter.format(totalDeductions, currency),
                subtitle = "$workerWord · $withSalary WITH BASE SALARY",
                accent = ConvAmber
            )
        }
        item {
            Spacer(Modifier.height(2.dp))
            SectionLabel(
                left = "02 / WORKERS",
                right = when {
                    workers.isEmpty() -> "NONE YET"
                    filteredWorkers.isEmpty() -> "0 MATCHES"
                    else -> "${filteredWorkers.size} LISTED"
                }
            )
        }

        if (workers.isEmpty()) {
            item {
                EmptyState(
                    title = "No workers yet",
                    message = "Add your first worker with the + button below.\nA base monthly salary is optional.",
                    actionLabel = "ADD WORKER",
                    onAction = onAddWorker
                )
            }
        } else if (filteredWorkers.isEmpty()) {
            item {
                EmptyState(
                    title = "No matches",
                    message = "No worker name matches \"${query.trim()}\".",
                    actionLabel = "CLEAR SEARCH",
                    onAction = { query = "" }
                )
            }
        } else {
            itemsIndexed(filteredWorkers, key = { _, item -> item.worker.id }) { index, item ->
                WorkerCard(
                    workerWithTotal = item,
                    index = index,
                    currency = currency,
                    onClick = { onWorkerClick(item) },
                    onEdit = { onEditWorker(item.worker) },
                    onDelete = { onDeleteWorker(item.worker) },
                    onQuickAdd = { onQuickAddWorker(item) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) } // clearance for the FAB
    }
}

@Composable
private fun WorkerCard(
    workerWithTotal: WorkerWithTotal,
    index: Int,
    currency: AppCurrency,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickAdd: () -> Unit
) {
    val worker = workerWithTotal.worker
    val accent = accentForIndex(index)
    var menuExpanded by remember { mutableStateOf(false) }

    val hasBaseSalary = worker.baseMonthlySalary > 0
    val totalConsumed = workerWithTotal.totalCost
    val netPay = worker.baseMonthlySalary - totalConsumed

    val (tagText, tagColor) = when {
        !hasBaseSalary -> "NO BASE SALARY" to ConvMuted
        netPay < 0 -> "OVERDRAWN" to ConvAmber
        else -> "UP TO DATE" to ConvGreen
    }
    val headlineAmount = if (hasBaseSalary) netPay else totalConsumed
    val headlineLabel = if (hasBaseSalary) "REMAINING NET PAY" else "CONSUMED"
    val headlineColor = when {
        !hasBaseSalary -> MaterialTheme.colorScheme.onSurface
        netPay < 0 -> ConvAmber
        else -> ConvGreen
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ConvStroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberChip(index = index, color = accent)
                Spacer(Modifier.weight(1f))
                StatusTag(text = tagText, color = tagColor)
                Spacer(Modifier.width(4.dp))
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.height(32.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Worker options", tint = ConvMuted)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = ConvRed) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = ConvRed) },
                            colors = MenuDefaults.itemColors(textColor = ConvRed),
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsAvatar(name = worker.name, color = accent)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = worker.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (hasBaseSalary) {
                            "Base ${CurrencyFormatter.format(worker.baseMonthlySalary, currency)} / month"
                        } else {
                            "Base salary not set"
                        },
                        color = ConvMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = headlineLabel,
                        color = ConvMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.End
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = CurrencyFormatter.format(headlineAmount, currency),
                        color = headlineColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.End
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White, RoundedCornerShape(3.dp))
                        .clickable(onClick = onQuickAdd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Add daily cost to ${worker.name}",
                        tint = ConvBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = ConvStrokeSoft, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatColumn(
                    label = "CONSUMED",
                    value = CurrencyFormatter.format(totalConsumed, currency),
                    modifier = Modifier.weight(1f)
                )
                StatColumn(
                    label = "BASE SALARY",
                    value = if (hasBaseSalary) {
                        CurrencyFormatter.format(worker.baseMonthlySalary, currency)
                    } else {
                        "—"
                    },
                    modifier = Modifier.weight(1f)
                )
                StatColumn(
                    label = "NET PAY",
                    value = if (hasBaseSalary) {
                        CurrencyFormatter.format(netPay, currency)
                    } else {
                        "—"
                    },
                    valueColor = headlineColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            color = ConvMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
