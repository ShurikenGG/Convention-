package com.convention.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvRed
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.util.CurrencyFormatter
import com.convention.app.data.AppCurrency
import com.convention.app.data.CostPresetEntity
import com.convention.app.util.DateFormatting
import java.time.LocalDate

/**
 * Shared bottom sheet for adding / editing one ledger cost.
 *
 * [partyMemberCount] is non-null only on the Convention tab: it enables the
 * "Multiply by member count (×N)" toggle. Workers never see the toggle.
 * [onSaveAndAddAnother] is provided only when adding — it saves the cost and
 * clears the description/unit-cost fields so the next one can be typed
 * immediately for the same day. [onDelete] is provided only when editing.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CostEntrySheet(
    eyebrow: String,
    title: String,
    currency: AppCurrency,
    initialDescription: String = "",
    initialUnitCost: Long = 0L,
    initialDate: LocalDate,
    partyMemberCount: Int? = null,
    initialMultiplier: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (description: String, unitCost: Long, date: LocalDate, multiply: Boolean) -> Unit,
    onSaveAndAddAnother: ((description: String, unitCost: Long, date: LocalDate, multiply: Boolean) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    presets: List<CostPresetEntity> = emptyList(),
    showPresets: Boolean = false,
    onPresetSave: ((label: String, unitCost: Long) -> Unit)? = null,
    onPresetUpdate: ((preset: CostPresetEntity, label: String, unitCost: Long) -> Unit)? = null,
    onPresetDelete: ((preset: CostPresetEntity) -> Unit)? = null
) {
    var description by remember { mutableStateOf(initialDescription) }
    var unitCostText by remember {
        mutableStateOf(if (initialUnitCost > 0) initialUnitCost.toString() else "")
    }
    var date by remember { mutableStateOf(initialDate) }
    var multiply by remember { mutableStateOf(initialMultiplier && partyMemberCount != null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var presetToEdit by remember { mutableStateOf<CostPresetEntity?>(null) }
    var showAddPreset by remember { mutableStateOf(false) }

    val unitCost = unitCostText.toLongOrNull() ?: 0L
    val canSave = description.isNotBlank() && unitCost > 0
    val effectiveAmount = if (multiply && partyMemberCount != null) {
        unitCost * partyMemberCount
    } else {
        unitCost
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = eyebrow,
                        color = ConvMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(16.dp))

            ConvTextField(
                value = description,
                onValueChange = { description = it },
                label = "Description"
            )

            Spacer(Modifier.height(10.dp))

            ConvTextField(
                value = unitCostText,
                onValueChange = { input -> unitCostText = input.filter { it.isDigit() }.take(12) },
                label = "Unit cost (${currency.shortLabel})",
                keyboardType = KeyboardType.Number,
                supportingText = "One item only — add several items for the same day",
                isError = unitCostText.isNotEmpty() && unitCost == 0L
            )

            if (showPresets) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ONE-TAP PRESETS",
                        color = ConvMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "TAP = FILL · HOLD = EDIT",
                        color = ConvMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        Row(
                            modifier = Modifier
                                .border(1.dp, ConvStroke, RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(3.dp))
                                .combinedClickable(
                                    onClick = {
                                        description = preset.label
                                        unitCostText = preset.unitCost.toString()
                                    },
                                    onLongClick = { presetToEdit = preset }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(preset.label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    CurrencyFormatter.format(preset.unitCost, currency),
                                    color = ConvMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit preset ${preset.label}",
                                tint = ConvMuted,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { presetToEdit = preset }
                            )
                        }
                    }
                    if (onPresetSave != null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.secondary,
                                        RoundedCornerShape(3.dp)
                                    )
                                    .clickable { showAddPreset = true }
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "+ PRESET",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Spacer(Modifier.height(6.dp))

            Text(
                "DATE",
                color = ConvMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ConvStroke, RoundedCornerShape(3.dp))
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateFormatting.formatLongDate(date),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "CHANGE",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }

            if (partyMemberCount != null) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ConvStroke, RoundedCornerShape(3.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Multiply by member count (×$partyMemberCount)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Unit cost will be charged ×$partyMemberCount",
                            color = ConvMuted,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = multiply,
                        onCheckedChange = { multiply = it }
                    )
                }
            }

            if (unitCost > 0) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "CHARGED TOTAL",
                        color = ConvMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = CurrencyFormatter.format(effectiveAmount, currency),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, ConvRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ConvRed)
                ) {
                    Text("DELETE COST", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, ConvStroke)
                ) {
                    Text("CANCEL", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Spacer(Modifier.width(10.dp))

                if (onSaveAndAddAnother != null) {
                    OutlinedButton(
                        onClick = {
                            if (canSave) {
                                onSaveAndAddAnother(description.trim(), unitCost, date, multiply)
                                description = ""
                                unitCostText = ""
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier.weight(1.25f),
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, ConvStroke),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            disabledContentColor = ConvMuted
                        )
                    ) {
                        Text("SAVE & ADD ANOTHER", fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                }

                Button(
                    onClick = {
                        if (canSave) onSave(description.trim(), unitCost, date, multiply)
                    },
                    enabled = canSave,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = ConvBlack,
                        disabledContainerColor = ConvStroke,
                        disabledContentColor = ConvMuted
                    )
                ) {
                    Text("SAVE", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    if (showAddPreset) {
        PresetDialog(
            title = "New Preset",
            currencyShortLabel = currency.shortLabel,
            onDismiss = { showAddPreset = false },
            onSave = { label, price ->
                onPresetSave?.invoke(label, price)
                showAddPreset = false
            }
        )
    }

    presetToEdit?.let { preset ->
        PresetDialog(
            title = "Edit Preset",
            currencyShortLabel = currency.shortLabel,
            initialLabel = preset.label,
            initialUnitCost = preset.unitCost,
            onDismiss = { presetToEdit = null },
            onSave = { label, price ->
                onPresetUpdate?.invoke(preset, label, price)
                presetToEdit = null
            },
            onDelete = {
                onPresetDelete?.invoke(preset)
                presetToEdit = null
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateFormatting.epochDayToMillisUtc(date.toEpochDay())
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            date = DateFormatting.millisUtcToLocalDate(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("CANCEL") }
            },
            colors = androidx.compose.material3.DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            DatePicker(state = pickerState)
        }
    }
}
