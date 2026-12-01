package com.echoairgroup.haven.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoairgroup.haven.data.HavenUiState
import com.echoairgroup.haven.ui.theme.HavenAccent
import com.echoairgroup.haven.ui.theme.HavenBorder
import com.echoairgroup.haven.ui.theme.HavenMuted
import com.echoairgroup.haven.ui.theme.HavenSurface
import com.echoairgroup.haven.ui.theme.HavenSurfaceRaised
import com.echoairgroup.haven.ui.theme.HavenText

@Composable
fun AddRoomDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit, busy: Boolean) {
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf("living") }
    val icons = listOf("living", "bed", "kitchen", "other")
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HavenSurface,
        title = { DialogTitle("Add a room", "Create a space in your household.") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Room name") }, singleLine = true)
                Text("Choose an icon", color = HavenMuted, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    icons.forEach { option ->
                        SelectChip(option.replaceFirstChar { it.uppercase() }, icon == option) { icon = option }
                    }
                }
            }
        },
        confirmButton = {
            PrimaryDialogButton("Add room", enabled = !busy && name.isNotBlank()) { onSave(name.trim(), icon) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = HavenMuted) } }
    )
}

@Composable
fun AddDeviceDialog(
    state: HavenUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit,
    busy: Boolean
) {
    var name by rememberSaveable { mutableStateOf("") }
    var manufacturer by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("light") }
    var roomId by rememberSaveable { mutableStateOf("") }
    var kindExpanded by remember { mutableStateOf(false) }
    var roomExpanded by remember { mutableStateOf(false) }
    val kinds = listOf("light", "tv", "speaker", "sensor", "plug", "climate", "other")
    val roomName = state.rooms.firstOrNull { it.id == roomId }?.name ?: "No room"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HavenSurface,
        title = { DialogTitle("Register a device", "Add it to your inventory first.") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Device name") }, singleLine = true)
                OutlinedTextField(manufacturer, { manufacturer = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Brand / manufacturer") }, singleLine = true)
                BoxMenu(
                    label = "Device type",
                    value = kind.replaceFirstChar { it.uppercase() },
                    expanded = kindExpanded,
                    onExpand = { kindExpanded = true },
                    onDismiss = { kindExpanded = false },
                    options = kinds.map { it to it.replaceFirstChar { char -> char.uppercase() } },
                    onSelect = { kind = it }
                )
                BoxMenu(
                    label = "Room",
                    value = roomName,
                    expanded = roomExpanded,
                    onExpand = { roomExpanded = true },
                    onDismiss = { roomExpanded = false },
                    options = listOf("" to "No room") + state.rooms.map { it.id to it.name },
                    onSelect = { roomId = it }
                )
                Text(
                    "This creates an inventory entry only. It will show as NOT LINKED until a real device integration is paired.",
                    color = HavenMuted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            PrimaryDialogButton("Register device", enabled = !busy && name.isNotBlank()) {
                onSave(name.trim(), kind, manufacturer.trim(), roomId.ifBlank { null })
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = HavenMuted) } }
    )
}

@Composable
fun AddAutomationDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit, busy: Boolean) {
    var name by rememberSaveable { mutableStateOf("") }
    var trigger by rememberSaveable { mutableStateOf("") }
    var action by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HavenSurface,
        title = { DialogTitle("New routine draft", "Describe the rule you want to create.") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Routine name") }, singleLine = true)
                OutlinedTextField(trigger, { trigger = it }, modifier = Modifier.fillMaxWidth(), label = { Text("When…") }, minLines = 2)
                OutlinedTextField(action, { action = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Then…") }, minLines = 2)
                Text("Saved as a draft. Haven will not execute it until a real automation controller is connected.", color = HavenMuted, fontSize = 10.sp, lineHeight = 15.sp)
            }
        },
        confirmButton = {
            PrimaryDialogButton("Save draft", enabled = !busy && name.isNotBlank() && trigger.isNotBlank() && action.isNotBlank()) {
                onSave(name.trim(), trigger.trim(), action.trim())
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = HavenMuted) } }
    )
}

@Composable
fun InviteDialog(state: HavenUiState, onDismiss: () -> Unit, onCreate: (String) -> Unit, busy: Boolean) {
    var role by rememberSaveable { mutableStateOf("family") }
    var expanded by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val roles = buildList {
        if (state.isOwner) add("admin" to "Administrator")
        add("family" to "Family member")
        add("guest" to "Guest")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HavenSurface,
        title = { DialogTitle("Invite someone", "Create a private, one-time household code.") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("Access level", color = HavenMuted, fontSize = 10.sp)
                BoxMenu(
                    label = "Role",
                    value = roles.firstOrNull { it.first == role }?.second ?: "Family member",
                    expanded = expanded,
                    onExpand = { expanded = true },
                    onDismiss = { expanded = false },
                    options = roles,
                    onSelect = { role = it }
                )
                if (state.inviteCode == null) {
                    Text("The code expires after seven days and can be used once. Share it only with someone you trust.", color = HavenMuted, fontSize = 10.sp, lineHeight = 15.sp)
                } else {
                    Text("Invitation code", color = HavenMuted, fontSize = 10.sp)
                    Text(state.inviteCode, color = HavenAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(state.inviteCode)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copy code", color = HavenText) }
                }
            }
        },
        confirmButton = {
            if (state.inviteCode == null) {
                PrimaryDialogButton("Create invitation", enabled = !busy) { onCreate(role) }
            } else {
                TextButton(onClick = onDismiss) { Text("Done", color = HavenAccent) }
            }
        },
        dismissButton = { if (state.inviteCode == null) TextButton(onClick = onDismiss) { Text("Cancel", color = HavenMuted) } }
    )
}

@Composable
fun ProfileDialog(state: HavenUiState, onDismiss: () -> Unit, onSave: (String) -> Unit, busy: Boolean) {
    var name by rememberSaveable(state.profileName) { mutableStateOf(state.profileName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HavenSurface,
        title = { DialogTitle("Your profile", "Choose how your name appears to your household.") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Display name") }, singleLine = true)
                Text(state.email.orEmpty(), color = HavenMuted, fontSize = 10.sp)
            }
        },
        confirmButton = {
            PrimaryDialogButton("Save changes", enabled = !busy && name.isNotBlank()) { onSave(name.trim()) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = HavenMuted) } }
    )
}

@Composable
private fun BoxMenu(
    label: String,
    value: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    Column {
        Text(label, color = HavenMuted, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        androidx.compose.foundation.layout.Box {
            OutlinedButton(onClick = onExpand, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text(value, color = HavenText, modifier = Modifier.weight(1f))
                Text("⌄", color = HavenMuted)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                options.forEach { (key, title) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = { onSelect(key); onDismiss() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    BoxMenuChip(label = label, selected = selected, onClick = onClick)
}

@Composable
private fun BoxMenuChip(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (selected) HavenAccent.copy(alpha = 0.15f) else HavenSurfaceRaised)
            .border(1.dp, if (selected) HavenAccent.copy(alpha = 0.5f) else HavenBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (selected) HavenAccent else HavenMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DialogTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = HavenText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = HavenMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun PrimaryDialogButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = HavenAccent, contentColor = Color(0xFF15200F)),
        shape = RoundedCornerShape(11.dp)
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}
