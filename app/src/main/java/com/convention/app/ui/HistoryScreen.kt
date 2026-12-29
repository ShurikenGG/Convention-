package com.convention.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.convention.app.data.AppCurrency
import com.convention.app.data.OwnerType
import com.convention.app.data.SettlementEntity
import com.convention.app.data.SettlementSnapshot
import com.convention.app.ui.components.EmptyState
import com.convention.app.ui.components.NumberChip
import com.convention.app.ui.components.SectionLabel
import com.convention.app.ui.components.StatusTag
import com.convention.app.ui.components.ConfirmDialog
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvBlue
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvPurple
import com.convention.app.ui.theme.ConvRed
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.ui.theme.ConvStrokeSoft
import com.convention.app.ui.theme.accentForIndex
import com.convention.app.util.CurrencyFormatter
import com.convention.app.util.DateFormatting
import com.convention.app.util.PdfExporter

/**
 * Past Settlements archive. Opened from the History (list) icon in the main
 * top bar (all accounts) or from an account's detail screen (that account
 * only, when [filterOwnerId] is set). Settlements can be expanded to view
 * their snapshot items, opened as a receipt, or deleted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: ConventionViewModel,
    currency: AppCurrency,
    filterOwnerType: OwnerType? = null,
    filterOwnerId: Long? = null,
    filterTitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settlementsFlow = remember(filterOwnerType, filterOwnerId) {
        if (filterOwnerType != null && filterOwnerId != null) {
            viewModel.settlementsFlow(filterOwnerType, filterOwnerId)
        } else {
            viewModel.allSettlements
        }
    }
    val settlements by settlementsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var expandedId by remember { mutableLongStateOf(-1L) }
    var settlementToDelete by remember { mutableStateOf<SettlementEntity?>(null) }
    var receiptSettlement by remember { mutableStateOf<SettlementEntity?>(null) }

    if (receiptSettlement != null) {
        ReceiptScreen(
            data = receiptDataFromSettlement(receiptSettlement!!),
            currency = currency,
            onBack = { receiptSettlement = null }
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
                                "Past Settlements",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                filterTitle?.uppercase() ?: "SETTLEMENT ARCHIVE",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionLabel(
                    left = "01 / SETTLED & CLEARED",
                    right = if (settlements.isEmpty()) "NONE YET" else "${settlements.size} ARCHIVED"
                )
            }

            if (settlements.isEmpty()) {
                item {
                    EmptyState(
                        title = "No settlements yet",
                        message = "When you settle & clear an account, its snapshot\nis saved here with a timestamp.",
                        actionLabel = "BACK",
                        onAction = onBack
                    )
                }
            } else {
                itemsIndexed(settlements, key = { _, settlement -> settlement.id }) { index, settlement ->
                    SettlementCard(
                        settlement = settlement,
                        index = index,
                        currency = currency,
                        expanded = expandedId == settlement.id,
                        onToggleExpand = {
                            expandedId = if (expandedId == settlement.id) -1L else settlement.id
                        },
                        onViewReceipt = { receiptSettlement = settlement },
                        onDelete = { settlementToDelete = settlement }
                    )
                }
            }
        }
    }

    settlementToDelete?.let { settlement ->
        ConfirmDialog(
            title = "Delete Settlement?",
            message = "${settlement.ownerName} · ${CurrencyFormatter.format(settlement.totalAmount, currency)} · " +
                "settled ${DateFormatting.formatDateTime(settlement.settledAt)}. " +
                "This archive snapshot will be permanently deleted.",
            confirmLabel = "DELETE",
            onDismiss = { settlementToDelete = null },
            onConfirm = {
                viewModel.deleteSettlement(settlement)
                settlementToDelete = null
            }
        )
    }
}

@Composable
private fun SettlementCard(
    settlement: SettlementEntity,
    index: Int,
    currency: AppCurrency,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewReceipt: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = accentForIndex(index)
    val context = LocalContext.current
    val isParty = settlement.owner == OwnerType.PARTY
    val tagColor = if (isParty) ConvBlue else ConvPurple
    val items = remember(settlement.id, expanded) {
        if (expanded) SettlementSnapshot.toItems(settlement.snapshotJson) else emptyList()
    }
    val groups = items.groupBy { it.dateEpochDay }.entries.sortedByDescending { it.key }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ConvStroke),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumberChip(index = index, color = accent)
                Spacer(Modifier.width(8.dp))
                StatusTag(
                    text = if (isParty) "CONVENTION" else "WORKER",
                    color = tagColor
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete, modifier = Modifier.height(32.dp)) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete settlement",
                        tint = ConvRed,
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settlement.ownerName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Settled ${DateFormatting.formatDateTime(settlement.settledAt)}",
                        color = ConvMuted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = "${settlement.entryCount} ${if (settlement.entryCount == 1) "entry" else "entries"} · " +
                            DateFormatting.formatRange(settlement.dateFromEpochDay, settlement.dateToEpochDay),
                        color = ConvMuted,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "SETTLED TOTAL",
                        color = ConvMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = CurrencyFormatter.format(settlement.totalAmount, currency),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = ConvMuted
                        )
                    }
                }
            }

            if (expanded) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = ConvStrokeSoft, thickness = 1.dp)
                Spacer(Modifier.height(10.dp))

                if (!isParty && settlement.baseMonthlySalary > 0) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Base salary",
                            color = ConvMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            CurrencyFormatter.format(settlement.baseMonthlySalary, currency),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Remaining net pay",
                            color = ConvMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            CurrencyFormatter.format(settlement.baseMonthlySalary - settlement.totalAmount, currency),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                groups.forEach { (day, dayItems) ->
                    Text(
                        text = DateFormatting.formatGroupDate(day).uppercase(),
                        color = ConvMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    dayItems.sortedByDescending { it.timestamp }.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = item.description,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = CurrencyFormatter.format(item.amount, currency),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onViewReceipt,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, ConvStroke)
                    ) {
                        Text("VIEW RECEIPT", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            try {
                                val file = PdfExporter.receiptPdf(
                                    context, receiptDataFromSettlement(settlement), currency
                                )
                                PdfExporter.sharePdf(context, file, "Settlement Receipt")
                            } catch (error: Exception) {
                                android.widget.Toast.makeText(
                                    context, "PDF export failed: ${error.message}",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, ConvStroke),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("EXPORT PDF", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, ConvRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ConvRed)
                    ) {
                        Text("DELETE", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }
        }
    }
}
