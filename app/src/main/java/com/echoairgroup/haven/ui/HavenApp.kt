package com.echoairgroup.haven.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.echoairgroup.haven.data.HavenPage
import com.echoairgroup.haven.data.HavenUiState
import com.echoairgroup.haven.data.HavenViewModel
import com.echoairgroup.haven.ui.theme.HavenAccent
import com.echoairgroup.haven.ui.theme.HavenBackground
import com.echoairgroup.haven.ui.theme.HavenBorder
import com.echoairgroup.haven.ui.theme.HavenMuted
import com.echoairgroup.haven.ui.theme.HavenSurface
import com.echoairgroup.haven.ui.theme.HavenSurfaceRaised
import com.echoairgroup.haven.ui.theme.HavenText

@Composable
fun HavenApp(viewModel: HavenViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    when {
        !state.authReady && state.isLoading -> LoadingScreen()
        state.userId == null -> AuthScreen(
            busy = state.isBusy,
            error = state.error,
            notice = state.notice,
            onSignIn = viewModel::signIn,
            onSignUp = viewModel::signUp
        )
        state.household == null -> HouseholdSetupScreen(
            state = state,
            onCreate = viewModel::createHousehold,
            onJoin = viewModel::joinHousehold,
            onSignOut = viewModel::signOut
        )
        else -> HavenMainShell(
            state = state,
            snackbar = snackbar,
            onNavigate = viewModel::navigate,
            onRefresh = viewModel::refresh,
            onRefreshWeather = viewModel::refreshWeather,
            onAddRoom = viewModel::addRoom,
            onAddDevice = viewModel::addDevice,
            onAddAutomation = viewModel::addAutomation,
            onSetPresence = viewModel::setPresence,
            onInvite = viewModel::invite,
            onUpdateRole = viewModel::updateMemberRole,
            onDelete = viewModel::deleteRecord,
            onUpdateName = viewModel::updateName,
            onSignOut = viewModel::signOut,
            onClearInvite = viewModel::clearInviteCode,
            onClearMessages = viewModel::clearMessages
        )
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(HavenBackground),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BrandMark(size = 64.dp)
            Text("haven", color = HavenText, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp)
            Text("SMART HOME", color = HavenMuted, fontSize = 10.sp, letterSpacing = 3.sp)
            CircularProgressIndicator(color = HavenAccent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun AuthScreen(
    busy: Boolean,
    error: String?,
    notice: String?,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String) -> Unit
) {
    var createAccount by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxSize().background(HavenBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            BrandMark(size = 56.dp)
            Spacer(Modifier.height(24.dp))
            Eyebrow(if (createAccount) "YOUR HOME STARTS HERE" else "WELCOME HOME")
            Text(
                if (createAccount) "Create your Haven." else "Your home,\nin control.",
                color = HavenText,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                letterSpacing = (-1.8).sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "A calmer way to understand and organise your connected home.",
                color = HavenMuted,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
            Spacer(Modifier.height(30.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Email address") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            if (createAccount) {
                Spacer(Modifier.height(8.dp))
                Text("Use at least 8 characters. Supabase may ask you to confirm your email.", color = HavenMuted, fontSize = 11.sp)
            }
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                MessageBanner(error, isError = true)
            }
            if (!notice.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                MessageBanner(notice, isError = false)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    if (createAccount) onSignUp(email, password) else onSignIn(email, password)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                enabled = !busy && email.contains("@") && password.length >= 8,
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HavenAccent, contentColor = Color(0xFF15200F))
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF15200F), strokeWidth = 2.dp)
                else Text(if (createAccount) "Create account" else "Sign in", fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = { createAccount = !createAccount },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    if (createAccount) "Already have an account? Sign in" else "New to Haven? Create an account",
                    color = HavenAccent,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(30.dp))
            Text("PRIVATE BY DESIGN  ·  HOUSEHOLD DATA PROTECTED BY SUPABASE", color = Color(0xFF6F7D70), fontSize = 9.sp, letterSpacing = 1.1.sp)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun HouseholdSetupScreen(
    state: HavenUiState,
    onCreate: (String) -> Unit,
    onJoin: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var householdName by rememberSaveable { mutableStateOf("Home") }
    var inviteCode by rememberSaveable { mutableStateOf("") }
    Box(
        modifier = Modifier.fillMaxSize().background(HavenBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            BrandMark(56.dp)
            Spacer(Modifier.height(24.dp))
            Eyebrow("ONE LAST STEP")
            Text("Set up your\nhome space.", color = HavenText, fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.5).sp)
            Spacer(Modifier.height(9.dp))
            Text("Create a private household, or join one with an invitation code from its owner.", color = HavenMuted, fontSize = 13.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(26.dp))
            SectionCard {
                Text("Create a new household", color = HavenText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(householdName, { householdName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Household name") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onCreate(householdName) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !state.isBusy && householdName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = HavenAccent, contentColor = Color(0xFF15200F))
                ) { Text("Create home", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(14.dp))
            SectionCard {
                Text("Join an existing household", color = HavenText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(5.dp))
                Text("Invitation codes can only be used once and expire after seven days.", color = HavenMuted, fontSize = 11.sp, lineHeight = 16.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(inviteCode, { inviteCode = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Invitation code") }, singleLine = true)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { onJoin(inviteCode) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    enabled = !state.isBusy && inviteCode.length >= 20
                ) { Text("Join household", color = HavenText) }
            }
            if (!state.error.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                MessageBanner(state.error, true)
            }
            if (!state.notice.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                MessageBanner(state.notice, false)
            }
            TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Sign out", color = HavenMuted)
            }
        }
        if (state.isBusy) {
            Box(Modifier.fillMaxSize().background(Color(0x66000000)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HavenAccent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HavenMainShell(
    state: HavenUiState,
    snackbar: SnackbarHostState,
    onNavigate: (HavenPage) -> Unit,
    onRefresh: () -> Unit,
    onRefreshWeather: () -> Unit,
    onAddRoom: (String, String) -> Unit,
    onAddDevice: (String, String, String, String?) -> Unit,
    onAddAutomation: (String, String, String) -> Unit,
    onSetPresence: (String) -> Unit,
    onInvite: (String) -> Unit,
    onUpdateRole: (String, String) -> Unit,
    onDelete: (String, String) -> Unit,
    onUpdateName: (String) -> Unit,
    onSignOut: () -> Unit,
    onClearInvite: () -> Unit,
    onClearMessages: () -> Unit
) {
    LaunchedEffect(state.error, state.notice) {
        val message = state.error ?: state.notice
        if (!message.isNullOrBlank()) {
            snackbar.showSnackbar(message)
            onClearMessages()
        }
    }
    var showRoomDialog by rememberSaveable { mutableStateOf(false) }
    var showDeviceDialog by rememberSaveable { mutableStateOf(false) }
    var showAutomationDialog by rememberSaveable { mutableStateOf(false) }
    var showInviteDialog by rememberSaveable { mutableStateOf(false) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<DeleteTarget?>(null) }

    val primaryPages = listOf(HavenPage.HOME, HavenPage.ROOMS, HavenPage.DEVICES, HavenPage.AUTOMATIONS, HavenPage.MORE)
    val selectedRoot = when (state.page) {
        HavenPage.FAMILY, HavenPage.ENERGY, HavenPage.ACTIVITY, HavenPage.SETTINGS -> HavenPage.MORE
        else -> state.page
    }

    Scaffold(
        containerColor = HavenBackground,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.page !in primaryPages) {
                    IconButton(onClick = { onNavigate(HavenPage.MORE) }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = HavenText)
                    }
                } else {
                    BrandMark(34.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("haven", color = HavenText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp)
                    Text(state.page.label.uppercase(), color = HavenMuted, fontSize = 9.sp, letterSpacing = 1.6.sp)
                }
                IconButton(onClick = onRefresh, enabled = !state.isLoading) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = HavenMuted)
                }
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(HavenSurfaceRaised)
                        .border(1.dp, HavenBorder, CircleShape)
                        .clickable { showProfileDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        state.profileName.ifBlank { state.email.orEmpty() }.firstOrNull()?.uppercase() ?: "H",
                        color = HavenAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF111713),
                contentColor = HavenText,
                windowInsets = WindowInsets.navigationBars
            ) {
                primaryPages.forEach { page ->
                    NavigationBarItem(
                        selected = selectedRoot == page,
                        onClick = { onNavigate(page) },
                        icon = { Icon(pageIcon(page), contentDescription = page.label, modifier = Modifier.size(21.dp)) },
                        label = { Text(page.label, fontSize = 10.sp, maxLines = 1) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = state.page,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "haven-page"
            ) { page ->
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 13.dp)
                ) {
                    when (page) {
                        HavenPage.HOME -> HomeScreen(
                            state, onNavigate, onRefreshWeather,
                            { showRoomDialog = true }, { showDeviceDialog = true }, { showAutomationDialog = true }
                        )
                        HavenPage.ROOMS -> RoomsScreen(state, onAdd = { showRoomDialog = true }, onDelete = { id, name -> deleteTarget = DeleteTarget("rooms", id, name) })
                        HavenPage.DEVICES -> DevicesScreen(state, onAdd = { showDeviceDialog = true }, onDelete = { id, name -> deleteTarget = DeleteTarget("devices", id, name) })
                        HavenPage.AUTOMATIONS -> AutomationsScreen(state, onAdd = { showAutomationDialog = true }, onDelete = { id, name -> deleteTarget = DeleteTarget("automation_drafts", id, name) })
                        HavenPage.MORE -> MoreScreen(onNavigate)
                        HavenPage.FAMILY -> FamilyScreen(state, onInvite = { showInviteDialog = true }, onSetPresence = onSetPresence, onUpdateRole = onUpdateRole)
                        HavenPage.ENERGY -> EnergyScreen(state)
                        HavenPage.ACTIVITY -> ActivityScreen(state)
                        HavenPage.SETTINGS -> SettingsScreen(state, onSignOut, { showProfileDialog = true })
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("HAVEN  ·  YOUR HOME, IN ONE PLACE", color = Color(0xFF6F7D70), fontSize = 9.sp, letterSpacing = 1.1.sp)
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (state.isLoading || state.isBusy) {
                Box(Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 2.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = HavenAccent, strokeWidth = 2.dp)
                }
            }
        }
    }

    if (showRoomDialog) AddRoomDialog(onDismiss = { showRoomDialog = false }, onSave = { name, icon -> onAddRoom(name, icon); showRoomDialog = false }, busy = state.isBusy)
    if (showDeviceDialog) AddDeviceDialog(state, onDismiss = { showDeviceDialog = false }, onSave = { name, kind, manufacturer, roomId -> onAddDevice(name, kind, manufacturer, roomId); showDeviceDialog = false }, busy = state.isBusy)
    if (showAutomationDialog) AddAutomationDialog(onDismiss = { showAutomationDialog = false }, onSave = { name, trigger, action -> onAddAutomation(name, trigger, action); showAutomationDialog = false }, busy = state.isBusy)
    if (showInviteDialog) InviteDialog(state, onDismiss = { showInviteDialog = false; onClearInvite() }, onCreate = onInvite, busy = state.isBusy)
    if (showProfileDialog) ProfileDialog(state, onDismiss = { showProfileDialog = false }, onSave = { onUpdateName(it); showProfileDialog = false }, busy = state.isBusy)
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = HavenSurface,
            title = { Text("Delete " + target.name + "?", color = HavenText) },
            text = { Text("This cannot be undone. Related records will follow the database's configured delete rules.", color = HavenMuted) },
            confirmButton = {
                Button(
                    onClick = { onDelete(target.table, target.id); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE28B83), contentColor = Color(0xFF241312))
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = HavenMuted) } }
        )
    }
}

private data class DeleteTarget(val table: String, val id: String, val name: String)

@Composable
private fun BrandMark(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.linearGradient(listOf(Color(0xFF273628), Color(0xFF151D16))))
            .border(1.dp, Color(0xFF4A6048), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.Home, contentDescription = "Haven", tint = HavenAccent, modifier = Modifier.size(size * 0.58f))
    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(text, color = HavenMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = HavenSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, HavenBorder)
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
private fun MessageBanner(message: String, isError: Boolean) {
    val tint = if (isError) Color(0xFFE6A39A) else HavenAccent
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.10f)).border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(message, color = tint, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

private fun pageIcon(page: HavenPage): ImageVector = when (page) {
    HavenPage.HOME -> Icons.Rounded.Home
    HavenPage.ROOMS -> Icons.Rounded.MeetingRoom
    HavenPage.DEVICES -> Icons.Rounded.Devices
    HavenPage.AUTOMATIONS -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.MoreHoriz
}
