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
import com.convention.app.data.PartyEntity
import com.convention.app.data.PartyWithTotal
import com.convention.app.ui.components.EmptyState
import com.convention.app.ui.components.InitialsAvatar
import com.convention.app.ui.components.NumberChip
import com.convention.app.ui.components.SectionLabel
import com.convention.app.ui.components.StatusTag
import com.convention.app.ui.components.SummaryCard
import com.convention.app.ui.theme.ConvBlack
import com.convention.app.ui.theme.ConvBlue
import com.convention.app.ui.theme.ConvGreen
import com.convention.app.ui.theme.ConvMuted
import com.convention.app.ui.theme.ConvRed
import com.convention.app.ui.theme.ConvStroke
import com.convention.app.ui.theme.accentForIndex
import com.convention.app.util.CurrencyFormatter

@Composable
fun ConventionScreen(
    parties: List<PartyWithTotal>,
    currency: AppCurrency,
    onAddParty: () -> Unit,
    onPartyClick: (PartyWithTotal) -> Unit,
    onEditParty: (PartyEntity) -> Unit,
    onDeleteParty: (PartyEntity) -> Unit,
    onQuickAddParty: (PartyWithTotal) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val filteredParties = if (query.isBlank()) {
        parties
    } else {
        parties.filter { it.party.name.contains(query.trim(), ignoreCase = true) }
    }
    val totalAccumulatedCost = parties.sumOf { it.totalCost }
    val totalMembers = parties.sumOf { it.party.memberCount }
    val partyWord = if (parties.size == 1) "1 ACTIVE PARTY" else "${parties.size} ACTIVE PARTIES"
    val memberWord = if (totalMembers == 1) "1 MEMBER" else "$totalMembers MEMBERS"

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
                placeholder = { Text("Search parties…", color = ConvMuted) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search parties", tint = ConvMuted)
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
            SectionLabel(left = "01 / TOTAL BALANCE", right = partyWord)
        }
        item {
            SummaryCard(
                eyebrow = "COMBINED BALANCE · ALL ACTIVE PARTIES",
                amount = CurrencyFormatter.format(totalAccumulatedCost, currency),
                subtitle = "$partyWord · $memberWord",
                accent = ConvBlue
            )
        }
        item {
            Spacer(Modifier.height(2.dp))
            SectionLabel(
                left = "02 / PARTIES",
                right = when {
                    parties.isEmpty() -> "NONE YET"
                    filteredParties.isEmpty() -> "0 MATCHES"
                    else -> "${filteredParties.size} LISTED"
                }
            )
        }

        if (parties.isEmpty()) {
            item {
                EmptyState(
                    title = "No parties yet",
                    message = "Add your first party with the + button below.\nName and member count are all you need to start.",
                    actionLabel = "ADD PARTY",
                    onAction = onAddParty
                )
            }
        } else if (filteredParties.isEmpty()) {
            item {
                EmptyState(
                    title = "No matches",
                    message = "No party name matches \"${query.trim()}\".",
                    actionLabel = "CLEAR SEARCH",
                    onAction = { query = "" }
                )
            }
        } else {
            itemsIndexed(filteredParties, key = { _, item -> item.party.id }) { index, item ->
                PartyCard(
                    partyWithTotal = item,
                    index = index,
                    currency = currency,
                    onClick = { onPartyClick(item) },
                    onEdit = { onEditParty(item.party) },
                    onDelete = { onDeleteParty(item.party) },
                    onQuickAdd = { onQuickAddParty(item) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) } // clearance for the FAB
    }
}

@Composable
private fun PartyCard(
    partyWithTotal: PartyWithTotal,
    index: Int,
    currency: AppCurrency,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickAdd: () -> Unit
) {
    val party = partyWithTotal.party
    val accent = accentForIndex(index)
    var menuExpanded by remember { mutableStateOf(false) }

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
                StatusTag(text = "ACTIVE", color = ConvGreen)
                Spacer(Modifier.width(4.dp))
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.height(32.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Party options", tint = ConvMuted)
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
                InitialsAvatar(name = party.name, color = accent)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = party.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (party.memberCount == 1) "1 member" else "${party.memberCount} members",
                        color = ConvMuted,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TOTAL COST",
                        color = ConvMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = CurrencyFormatter.format(partyWithTotal.totalCost, currency),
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
                        contentDescription = "Add daily cost to ${party.name}",
                        tint = ConvBlack,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
