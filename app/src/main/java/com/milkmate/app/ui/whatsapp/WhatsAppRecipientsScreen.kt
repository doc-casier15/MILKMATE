package com.milkmate.app.ui.whatsapp

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.milkmate.app.data.local.entity.WhatsAppRecipientEntity
import com.milkmate.app.ui.components.EmptyState
import com.milkmate.app.ui.components.MilkMateCard
import com.milkmate.app.ui.components.PillTag
import com.milkmate.app.ui.components.SectionTitle
import com.milkmate.app.ui.theme.Danger
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.ui.theme.Success
import com.milkmate.app.util.DateUtils
import com.milkmate.app.util.Formatters

private val WhatsAppGreen = Color(0xFF25D366)

@Composable
fun WhatsAppRecipientsScreen(
    onBack: () -> Unit,
    viewModel: WhatsAppViewModel = hiltViewModel()
) {
    val recipients by viewModel.recipients.collectAsStateWithLifecycle()
    val history by viewModel.shareHistory.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<WhatsAppRecipientEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<WhatsAppRecipientEntity?>(null) }

    if (showEditor) {
        RecipientDialog(
            initial = editing,
            onDismiss = { showEditor = false; editing = null },
            onSave = { viewModel.save(it); showEditor = false; editing = null }
        )
    }

    pendingDelete?.let { recipient ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete recipient?") },
            text = { Text("Remove ${recipient.name} from your saved WhatsApp recipients?") },
            confirmButton = { TextButton(onClick = { viewModel.delete(recipient); pendingDelete = null }) { Text("Delete", color = Danger) } },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("WhatsApp Sharing", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = WhatsAppGreen,
                contentColor = Color.White
            ) { Icon(Icons.Filled.Add, contentDescription = "Add recipient") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
        ) {
            item {
                MilkMateCard {
                    Text(
                        "Sharing opens WhatsApp with a pre-filled message. MilkMate never sends messages automatically and never claims delivery - you press send yourself.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(Spacing.md))
                SectionTitle("Saved Recipients")
                Spacer(Modifier.height(Spacing.sm))
            }

            if (recipients.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Person,
                        title = "No recipients saved",
                        subtitle = "Save the WhatsApp numbers you share payment summaries with.",
                        actionText = "Add Recipient",
                        onAction = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(recipients, key = { it.id }) { recipient ->
                    Column(Modifier.padding(bottom = Spacing.xs)) {
                        MilkMateCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WhatsAppGreen.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Filled.Person, contentDescription = null, tint = WhatsAppGreen, modifier = Modifier.size(20.dp)) }
                                Spacer(Modifier.width(Spacing.sm))
                                Column(Modifier.weight(1f)) {
                                    Text(recipient.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(recipient.number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (recipient.isDefault) PillTag("DEFAULT", Success)
                                IconButton(onClick = { editing = recipient; showEditor = true }) { Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary) }
                                IconButton(onClick = { pendingDelete = recipient }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Danger) }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(Spacing.md))
                SectionTitle("Sharing History")
                Spacer(Modifier.height(Spacing.sm))
            }

            if (history.isEmpty()) {
                item {
                    MilkMateCard {
                        Text("No shares yet. Shared payment summaries will be logged here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(history, key = { it.id }) { share ->
                    Column(Modifier.padding(bottom = Spacing.xs)) {
                        MilkMateCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "${share.vendorName.ifBlank { "Summary" }} • ${Formatters.money(share.amount)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "To ${share.recipientName.ifBlank { "contact" }} • ${DateUtils.formatDisplay(share.sharedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteShare(share.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Danger) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(Spacing.xxl)) }
        }
    }
}

@Composable
private fun RecipientDialog(
    initial: WhatsAppRecipientEntity?,
    onDismiss: () -> Unit,
    onSave: (WhatsAppRecipientEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var number by remember { mutableStateOf(initial?.number ?: "") }
    var isDefault by remember { mutableStateOf(initial?.isDefault ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Recipient" else "Edit Recipient") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it; error = null }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(Spacing.xs))
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it; error = null },
                    label = { Text("WhatsApp number (with country code)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(Spacing.sm))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                    Spacer(Modifier.width(Spacing.xs))
                    Text("Use as default recipient", style = MaterialTheme.typography.bodyMedium)
                }
                error?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) { error = "Name is required"; return@TextButton }
                if (number.filter { it.isDigit() }.length < 6) { error = "Enter a valid number"; return@TextButton }
                onSave((initial ?: WhatsAppRecipientEntity(name = name, number = number)).copy(name = name, number = number, isDefault = isDefault))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
