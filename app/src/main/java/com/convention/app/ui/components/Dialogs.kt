package com.convention.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvRed
import com.convention.app.ui.theme.ConvStroke

@Composable
private fun ConvDialog(
    eyebrow: String,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ConvStroke),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = eyebrow,
                    color = ConvMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(16.dp))
                content()
            }
        }
    }
}

@Composable
private fun ConvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    supportingText: String? = null,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(3.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.White,
            unfocusedBorderColor = ConvStroke,
            errorBorderColor = MaterialTheme.colorScheme.error
        ),
        supportingText = supportingText?.let { { Text(it) } }
    )
}

@Composable
private fun DialogActions(
    confirmLabel: String,
    confirmEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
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
        Button(
            onClick = onConfirm,
            enabled = confirmEnabled,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(3.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = ConvBlack,
                disabledContainerColor = ConvStroke,
                disabledContentColor = ConvMuted
            )
        ) {
            Text(confirmLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun AddPartyDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, memberCount: Int) -> Unit,
    eyebrow: String = "NEW PARTY",
    title: String = "Add Party",
    confirmLabel: String = "ADD PARTY",
    initialName: String = "",
    initialMemberCount: Int = 1
) {
    var name by remember { mutableStateOf(initialName) }
    var memberCountText by remember { mutableStateOf(initialMemberCount.toString()) }
    val memberCount = memberCountText.toIntOrNull()
    val countValid = (memberCount ?: 0) in 1..100
    val canSave = name.isNotBlank() && countValid

    ConvDialog(eyebrow = eyebrow, title = title, onDismiss = onDismiss) {
        ConvTextField(
            value = name,
            onValueChange = { name = it },
            label = "Party name"
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "MEMBER COUNT",
            color = ConvMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    val current = memberCount ?: 1
                    if (current > 1) memberCountText = (current - 1).toString()
                },
                enabled = (memberCount ?: 1) > 1
            ) {
                // No "Remove" icon in material-icons-core, so use a clean minus glyph.
                Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = memberCountText,
                onValueChange = { input ->
                    memberCountText = input.filter { it.isDigit() }.take(3)
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                isError = memberCountText.isNotEmpty() && !countValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(3.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = ConvStroke,
                    errorBorderColor = MaterialTheme.colorScheme.error
                ),
                supportingText = if (memberCountText.isNotEmpty() && !countValid) {
                    { Text("Enter a number between 1 and 100") }
                } else null
            )
            IconButton(
                onClick = {
                    val current = memberCount ?: 0
                    if (current < 100) memberCountText = (current + 1).toString()
                },
                enabled = (memberCount ?: 0) < 100
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Increase member count")
            }
        }
        Spacer(Modifier.height(18.dp))
        DialogActions(
            confirmLabel = confirmLabel,
            confirmEnabled = canSave,
            onDismiss = onDismiss,
            onConfirm = { onConfirm(name.trim(), memberCount ?: 1) }
        )
    }
}

@Composable
fun AddWorkerDialog(
    currencyShortLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, baseMonthlySalary: Long) -> Unit,
    eyebrow: String = "NEW WORKER",
    title: String = "Add Worker",
    confirmLabel: String = "ADD WORKER",
    initialName: String = "",
    initialBaseSalary: Long = 0L
) {
    var name by remember { mutableStateOf(initialName) }
    var salaryText by remember {
        mutableStateOf(if (initialBaseSalary > 0) initialBaseSalary.toString() else "")
    }
    // Salary is optional: blank means 0 = no base salary set.
    val salary = salaryText.toLongOrNull() ?: 0L
    val canSave = name.isNotBlank()

    ConvDialog(eyebrow = eyebrow, title = title, onDismiss = onDismiss) {
        ConvTextField(
            value = name,
            onValueChange = { name = it },
            label = "Worker name"
        )
        Spacer(Modifier.height(10.dp))
        ConvTextField(
            value = salaryText,
            onValueChange = { input -> salaryText = input.filter { it.isDigit() }.take(12) },
            label = "Base monthly salary ($currencyShortLabel)",
            keyboardType = KeyboardType.Number,
            supportingText = "Optional — leave empty if this worker has no base salary"
        )
        Spacer(Modifier.height(8.dp))
        DialogActions(
            confirmLabel = confirmLabel,
            confirmEnabled = canSave,
            onDismiss = onDismiss,
            onConfirm = { onConfirm(name.trim(), salary) }
        )
    }
}

/** Sharp confirmation dialog used for deletes and settle & clear. */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmContainer: Color = ConvRed,
    confirmContent: Color = Color.White
) {
    ConvDialog(eyebrow = "CONFIRMATION", title = title, onDismiss = onDismiss) {
        Text(
            text = message,
            color = ConvMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Spacer(Modifier.height(20.dp))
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
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(3.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmContainer,
                    contentColor = confirmContent
                )
            ) {
                Text(confirmLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}

/**
 * Create/edit dialog for a one-tap cost preset chip.
 * [onDelete] is provided only when editing an existing preset.
 */
@Composable
fun PresetDialog(
    title: String,
    currencyShortLabel: String,
    initialLabel: String = "",
    initialUnitCost: Long = 0L,
    onDismiss: () -> Unit,
    onSave: (label: String, unitCost: Long) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var label by remember { mutableStateOf(initialLabel) }
    var priceText by remember {
        mutableStateOf(if (initialUnitCost > 0) initialUnitCost.toString() else "")
    }
    val price = priceText.toLongOrNull() ?: 0L
    val canSave = label.isNotBlank() && price > 0

    ConvDialog(
        eyebrow = if (onDelete != null) "EDIT PRESET" else "NEW PRESET",
        title = title,
        onDismiss = onDismiss
    ) {
        ConvTextField(
            value = label,
            onValueChange = { label = it },
            label = "Preset label"
        )
        Spacer(Modifier.height(10.dp))
        ConvTextField(
            value = priceText,
            onValueChange = { input -> priceText = input.filter { it.isDigit() }.take(12) },
            label = "Default price ($currencyShortLabel)",
            keyboardType = KeyboardType.Number,
            isError = priceText.isNotEmpty() && price == 0L
        )
        Spacer(Modifier.height(16.dp))

        if (onDelete != null) {
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(3.dp),
                border = BorderStroke(1.dp, ConvRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ConvRed)
            ) {
                Text("DELETE PRESET", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(10.dp))
        }

        DialogActions(
            confirmLabel = "SAVE PRESET",
            confirmEnabled = canSave,
            onDismiss = onDismiss,
            onConfirm = { onSave(label.trim(), price) }
        )
    }
}
