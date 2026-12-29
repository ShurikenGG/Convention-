package com.convention.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.convention.app.data.AppCurrency
import com.convention.app.data.OwnerType
import com.convention.app.data.SettlementEntity
import com.convention.app.data.SettlementSnapshot
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.util.CurrencyFormatter
import com.convention.app.util.DateFormatting
import com.convention.app.util.PdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** One itemised line on a receipt. */
data class ReceiptItem(
    val description: String,
    val unitCost: Long,
    val amount: Long,
    val multiplierApplied: Boolean,
    val appliedMultiplier: Int,
    val dateEpochDay: Long
)

/** Everything the paper receipt needs — built from a live ledger or a settlement snapshot. */
data class ReceiptData(
    val accountName: String,
    val ownerType: OwnerType,
    val memberCount: Int,
    val baseMonthlySalary: Long,
    val items: List<ReceiptItem>,
    val footerText: String
) {
    val total: Long get() = items.sumOf { it.amount }
    val dateFrom: Long? get() = items.minOfOrNull { it.dateEpochDay }
    val dateTo: Long? get() = items.maxOfOrNull { it.dateEpochDay }
}

fun receiptDataFromSettlement(settlement: SettlementEntity): ReceiptData {
    val items = SettlementSnapshot.toItems(settlement.snapshotJson).map { item ->
        ReceiptItem(
            description = item.description,
            unitCost = item.unitCost,
            amount = item.amount,
            multiplierApplied = item.multiplierApplied,
            appliedMultiplier = item.appliedMultiplier,
            dateEpochDay = item.dateEpochDay
        )
    }
    return ReceiptData(
        accountName = settlement.ownerName,
        ownerType = settlement.owner,
        memberCount = settlement.memberCount,
        baseMonthlySalary = settlement.baseMonthlySalary,
        items = items,
        footerText = "Settled ${DateFormatting.formatDateTime(settlement.settledAt)}"
    )
}

/**
 * Paper-style receipt preview: white paper on the dark background,
 * app title, account, date range, items grouped by date and the grand
 * total (plus base salary / remaining net pay for workers).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    data: ReceiptData,
    currency: AppCurrency,
    onBack: () -> Unit
) {
    val paper = Color(0xFFFAF7F0)
    val ink = Color(0xFF14181F)
    val faint = Color(0xFF6B7280)
    val line = Color(0xFFD8D2C4)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    fun generateReceiptFile(): File? = try {
        PdfExporter.receiptPdf(context, data, currency)
    } catch (error: Exception) {
        android.widget.Toast.makeText(
            context, "PDF export failed: ${error.message}", android.widget.Toast.LENGTH_LONG
        ).show()
        null
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pendingSaveFile
        pendingSaveFile = null
        if (uri != null && file != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            file.inputStream().use { input -> input.copyTo(out) }
                        } ?: throw IllegalStateException("Could not open destination")
                    }
                    android.widget.Toast.makeText(context, "PDF saved", android.widget.Toast.LENGTH_SHORT).show()
                } catch (error: Exception) {
                    android.widget.Toast.makeText(
                        context, "Save failed: ${error.message}", android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Chronological order on paper: oldest day first.
    val groups = data.items
        .groupBy { it.dateEpochDay }
        .entries
        .sortedBy { it.key }
        .map { (day, dayItems) -> day to dayItems.sortedBy { it.description } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "Receipt",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "PAPER PREVIEW",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.8.sp,
                                color = com.convention.app.ui.theme.ConvMuted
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(3.dp),
                colors = CardDefaults.cardColors(containerColor = paper),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                ) {
                    Text(
                        text = "CONVENTION",
                        color = ink,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (data.ownerType == OwnerType.PARTY) "PARTY RECEIPT" else "WORKER RECEIPT",
                        color = faint,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(18.dp))
                    DashedLine(line)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = data.accountName,
                        color = ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DateFormatting.formatRange(data.dateFrom, data.dateTo),
                        color = faint,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (data.ownerType == OwnerType.PARTY && data.memberCount > 0) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (data.memberCount == 1) "1 member" else "${data.memberCount} members",
                            color = faint,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    DashedLine(line)

                    if (groups.isEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "No costs recorded yet.",
                            color = faint,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        groups.forEach { (day, dayItems) ->
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = DateFormatting.formatGroupDate(day),
                                    color = ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = CurrencyFormatter.format(dayItems.sumOf { it.amount }, currency),
                                    color = ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            dayItems.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.description, color = ink, fontSize = 13.sp)
                                        val detail = if (item.multiplierApplied) {
                                            "Unit ${CurrencyFormatter.format(item.unitCost, currency)} × ${item.appliedMultiplier}"
                                        } else {
                                            "Unit ${CurrencyFormatter.format(item.unitCost, currency)}"
                                        }
                                        Text(detail, color = faint, fontSize = 10.sp)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = CurrencyFormatter.format(item.amount, currency),
                                        color = ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    DashedLine(line)
                    Spacer(Modifier.height(12.dp))

                    if (data.ownerType == OwnerType.WORKER && data.baseMonthlySalary > 0) {
                        ReceiptTotalRow("Base salary", data.baseMonthlySalary, currency, ink, faint, bold = false)
                        Spacer(Modifier.height(4.dp))
                        ReceiptTotalRow("Total consumed", data.total, currency, ink, faint, bold = false)
                        Spacer(Modifier.height(4.dp))
                        ReceiptTotalRow(
                            "Remaining net pay",
                            data.baseMonthlySalary - data.total,
                            currency, ink, faint, bold = true
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "GRAND TOTAL",
                            color = ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.6.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = CurrencyFormatter.format(data.total, currency),
                            color = ink,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    DashedLine(line)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = data.footerText,
                        color = faint,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Thank you",
                        color = faint,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, ConvStroke),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("CLOSE", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        val file = generateReceiptFile()
                        if (file != null) {
                            pendingSaveFile = file
                            savePdfLauncher.launch(file.name)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, ConvStroke),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("SAVE PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1)
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        generateReceiptFile()?.let { file ->
                            try {
                                PdfExporter.sharePdf(context, file, "Convention Receipt")
                            } catch (error: Exception) {
                                android.widget.Toast.makeText(
                                    context, "Sharing failed: ${error.message}", android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1.15f),
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = ConvBlack
                    )
                ) {
                    Text("EXPORT PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, maxLines = 1)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DashedLine(color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        repeat(28) {
            Box(
                Modifier
                    .width(8.dp)
                    .height(1.dp)
                    .background(color)
            )
            Spacer(Modifier.width(2.dp))
        }
    }
}

@Composable
private fun ReceiptTotalRow(
    label: String,
    amount: Long,
    currency: AppCurrency,
    ink: Color,
    faint: Color,
    bold: Boolean
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = if (bold) ink else faint,
            fontSize = 13.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = CurrencyFormatter.format(amount, currency),
            color = ink,
            fontSize = 13.sp,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }
}
