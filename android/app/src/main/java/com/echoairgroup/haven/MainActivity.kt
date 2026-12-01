package com.echoairgroup.haven

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.echoairgroup.haven.data.*
import com.echoairgroup.haven.integrations.HaEntity
import com.echoairgroup.haven.integrations.HomeAssistantApi
import com.echoairgroup.haven.integrations.HaCredentials
import com.echoairgroup.haven.integrations.TokenVault
import com.echoairgroup.haven.ui.HavenTheme
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import java.time.LocalTime

private val Paper = Color(0xFFF7F6F2)
private val Panel = Color(0xFFFFFEFA)
private val Ink = Color(0xFF232722)
private val Muted = Color(0xFF81857C)
private val Line = Color(0xFFE6E5DC)
private val Green = Color(0xFF3F7658)
private val GreenDark = Color(0xFF2E5D43)
private val GreenSoft = Color(0xFFE8F0E8)
private val Orange = Color(0xFFE18A55)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { HavenTheme { HavenApp() } }
    }
}

@Composable
private fun HavenApp() {
    var authStatus by remember { mutableStateOf<SessionStatus?>(null) }
    LaunchedEffect(Unit) {
        HavenBackend.client.auth.sessionStatus.collect { authStatus = it }
    }
    when (val current = authStatus) {
        is SessionStatus.Authenticated -> {
            val userId = current.session.user?.id
            if (userId == null) LoadingView()
            else Dashboard(userId, current.session.user?.email.orEmpty())
        }
        is SessionStatus.NotAuthenticated -> AuthView()
        else -> LoadingView()
    }
}

@Composable
private fun LoadingView() {
    Box(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = Green)
            Text("Opening your home…", color = Muted)
        }
    }
}

@Composable
private fun AuthView() {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var signup by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Box(
        Modifier.fillMaxSize().background(Paper)
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 26.dp).align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Brand()
            Text("A better way to\nlive at home.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Ink)
            Text("Your rooms, devices and routines — together in one calm place.", color = Muted)
            OutlinedTextField(
                email, { email = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Email address") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            OutlinedTextField(
                password, { password = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        try {
                            if (signup) {
                                HavenBackend.client.auth.signUpWith(Email) {
                                    this.email = email.trim()
                                    this.password = password
                                }
                                snackbar.showSnackbar("Account created. Check your email if confirmation is enabled.")
                            } else {
                                HavenBackend.client.auth.signInWith(Email) {
                                    this.email = email.trim()
                                    this.password = password
                                }
                            }
                        } catch (e: Exception) {
                            snackbar.showSnackbar(e.message ?: "Sign-in failed. Check your details.")
                        } finally { busy = false }
                    }
                },
                enabled = !busy && email.contains("@") && password.length >= 8,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(if (signup) "Create account" else "Sign in", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = { signup = !signup }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (signup) "Already registered? Sign in" else "Create a new account", color = Green)
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(18.dp))
    }
}

private enum class HavenTab(val title: String) {
    HOME("Home"), ROOMS("Rooms"), DEVICES("Devices"), ROUTINES("Routines"), MORE("More")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Dashboard(userId: String, email: String) {
    val context = LocalContext.current
    val repo = remember { HouseholdRepository() }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var home by remember { mutableStateOf<Household?>(null) }
    var memberRole by remember { mutableStateOf<String?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var rooms by remember { mutableStateOf(emptyList<Room>())
    var devices by remember { mutableStateOf(emptyList<Device>()) }
    var drafts by remember { mutableStateOf(emptyList<RoutineDraft>()) }
    var activity by remember { mutableStateOf(emptyList<Activity>()) }
    var credentials by remember { mutableStateOf(TokenVault.read(context)) }
    var entities by remember { mutableStateOf(emptyList<HaEntity>()) }
    var haOnline by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(true) }
    var selected by rememberSaveable { mutableStateOf(HavenTab.HOME) }
    var inviteCode by remember { mutableStateOf<String?>(null) }
    var addRoom by remember { mutableStateOf(false) }
    var addDevice by remember { mutableStateOf(false) }
    var addDraft by remember { mutableStateOf(false) }

    suspend fun reloadHousehold() {
        busy = true
        loadError = null
        try {
            val member = repo.member(userId)
            if (member == null) {
                home = null
                memberRole = null
                rooms = emptyList()
                devices = emptyList()
                drafts = emptyList()
                activity = emptyList()
            } else {
                memberRole = member.role
                home = repo.home(member.householdId)
                rooms = repo.rooms(member.householdId)
                devices = repo.devices(member.householdId)
                drafts = repo.drafts(member.householdId)
                activity = repo.activity(member.householdId)
            }
        } catch (error: Exception) {
            loadError = error.message ?: "Household data could not be loaded."
            throw error
        } finally {
            busy = false
        }
    }

    suspend fun reloadHomeAssistant() {
        val config = credentials ?: return
        try {
            HomeAssistantApi.test(config.url, config.token)
            entities = HomeAssistantApi.states(config.url, config.token)
            haOnline = true
        } catch (_: Exception) {
            haOnline = false
            entities = emptyList()
        }
    }

    LaunchedEffect(userId) {
        try {
            reloadHousehold()
            if (credentials != null) reloadHomeAssistant()
        } catch (e: Exception) {
            loadError = e.message ?: "Could not load household data."
            snackbar.showSnackbar(loadError!!)
        }
    }

    fun connectHomeAssistant(url: String, token: String) {
        scope.launch {
            try {
                HomeAssistantApi.test(url, token)
                val result = HomeAssistantApi.states(url, token)
                TokenVault.save(context, url, token)
                credentials = HaCredentials(url.trim().trimEnd('/'), token.trim())
                entities = result
                haOnline = true
                snackbar.showSnackbar("Home Assistant connected.")
            } catch (e: Exception) {
                haOnline = false
                snackbar.showSnackbar(e.message ?: "Home Assistant connection failed.")
            }
        }
    }

    if (busy && home == null && loadError == null) { LoadingView(); return }
    if (home == null && loadError != null) {
        InitialLoadError(loadError!!) {
            scope.launch {
                try {
                    reloadHousehold()
                    if (credentials != null) reloadHomeAssistant()
                } catch (error: Exception) {
                    snackbar.showSnackbar(error.message ?: "Retry failed.")
                }
            }
        }
        return
    }
    if (home == null) {
        HouseholdSetup(
            busy = busy,
            onCreate = { name ->
                scope.launch {
                    try { repo.createHome(name); reloadHousehold() }
                    catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Could not create household.") }
                }
            },
            onJoin = { code ->
                scope.launch {
                    try { repo.join(code); reloadHousehold() }
                    catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Invitation could not be accepted.") }
                }
            }
        )
        return
    }

    Scaffold(
        containerColor = Paper,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                HavenTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab,
                        onClick = { selected = tab },
                        icon = {
                            Icon(
                                when (tab) {
                                    HavenTab.HOME -> Icons.Default.Home
                                    HavenTab.ROOMS -> Icons.Default.MeetingRoom
                                    HavenTab.DEVICES -> Icons.Default.Devices
                                    HavenTab.ROUTINES -> Icons.Default.AutoAwesome
                                    HavenTab.MORE -> Icons.Default.MoreHoriz
                                }, contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 21.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Brand()
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (haOnline) Green else Orange))
                Spacer(Modifier.width(7.dp))
                Text(if (haOnline) "CONNECTED" else "HOME CONTROL", color = if (haOnline) Green else Muted, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
            AnimatedContent(selected, label = "main-navigation") { tab ->
                when (tab) {
                    HavenTab.HOME -> HomePage(
                        home!!, rooms, devices, entities, haOnline, activity,
                        onSettings = { selected = HavenTab.MORE },
                        onDevices = { selected = HavenTab.DEVICES },
                        onRefresh = { scope.launch { reloadHousehold(); reloadHomeAssistant() } },
                        onAction = { entity, action ->
                            val cfg = credentials ?: return@HomePage
                            scope.launch {
                                try {
                                    val service = when (action) {
                                        "temp_up" -> "set_temperature"
                                        "temp_down" -> "set_temperature"
                                        else -> action
                                    }
                                    val extra = when (action) {
                                        "temp_up" -> org.json.JSONObject().put("temperature", ((entity.targetTemperature ?: 20.0) + 0.5))
                                        "temp_down" -> org.json.JSONObject().put("temperature", ((entity.targetTemperature ?: 20.0) - 0.5))
                                        else -> org.json.JSONObject()
                                    }
                                    HomeAssistantApi.service(cfg.url, cfg.token, entity.domain, service, entity.entityId, extra)
                                    reloadHomeAssistant()
                                } catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Device command failed.") }
                            }
                        }
                    )
                    HavenTab.ROOMS -> RoomsPage(rooms, devices, canManage = memberRole in setOf("owner", "admin")) { addRoom = true }
                    HavenTab.DEVICES -> DevicesPage(devices, rooms, entities, haOnline, canManage = memberRole in setOf("owner", "admin"), onAdd = { addDevice = true }) { entity, action ->
                        val cfg = credentials ?: return@DevicesPage
                        scope.launch {
                            try {
                                val service = if (action == "temp_up" || action == "temp_down") "set_temperature" else action
                                val extra = when (action) {
                                    "temp_up" -> org.json.JSONObject().put("temperature", ((entity.targetTemperature ?: 20.0) + 0.5))
                                    "temp_down" -> org.json.JSONObject().put("temperature", ((entity.targetTemperature ?: 20.0) - 0.5))
                                    else -> org.json.JSONObject()
                                }
                                HomeAssistantApi.service(cfg.url, cfg.token, entity.domain, service, entity.entityId, extra)
                                reloadHomeAssistant()
                            } catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Device command failed.") }
                        }
                    }
                    HavenTab.ROUTINES -> RoutinesPage(drafts, entities, haOnline, canManage = memberRole in setOf("owner", "admin"), onAdd = { addDraft = true }) { entity ->
                        val cfg = credentials ?: return@RoutinesPage
                        scope.launch {
                            try {
                                HomeAssistantApi.service(cfg.url, cfg.token, entity.domain, if (entity.domain == "scene") "turn_on" else "trigger", entity.entityId)
                                snackbar.showSnackbar(entity.name + " activated.")
                            } catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Could not run routine.") }
                        }
                    }
                    HavenTab.MORE -> MorePage(
                        email, home!!, memberRole ?: "family", credentials, haOnline, entities, inviteCode,
                        onConnect = { url, token -> connectHomeAssistant(url, token) },
                        onDisconnect = { TokenVault.clear(context); credentials = null; entities = emptyList(); haOnline = false },
                        onInvite = { role ->
                            scope.launch {
                                try { inviteCode = repo.invite(home!!.id, role) }
                                catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Could not create invitation.") }
                            }
                        },
                        onSignOut = { scope.launch { HavenBackend.client.auth.signOut() } },
                        onRefresh = { scope.launch { reloadHomeAssistant() } }
                    )
                }
            }
        }
    }

    if (addRoom) AddRoomDialog(
        onDismiss = { addRoom = false },
        onSave = { name, icon ->
            scope.launch {
                try { repo.addRoom(home!!.id, name, icon); reloadHousehold(); addRoom = false }
                catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Could not add room.") }
            }
        }
    )
    if (addDevice) AddDeviceDialog(rooms,
        onDismiss = { addDevice = false },
        onSave = { name, kind, maker, room ->
            scope.launch {
                try { repo.addDevice(home!!.id, room, name, kind, maker); reloadHousehold(); addDevice = false }
                catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Could not add device.") }
            }
        }
    )
    if (addDraft) AddDraftDialog(
        onDismiss = { addDraft = false },
        onSave = { name, trigger, action ->
            scope.launch {
                try { repo.addDraft(home!!.id, userId, name, trigger, action); reloadHousehold(); addDraft = false }
                catch (e: Exception) { snackbar.showSnackbar(e.message ?: "Could not save draft.") }
            }
        }
    )
}

@Composable
private fun HouseholdSetup(busy: Boolean, onCreate: (String) -> Unit, onJoin: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("Our home") }
    var code by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().background(Paper).padding(24.dp)
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Brand()
        Text("Let’s set up\nyour home.", style = MaterialTheme.typography.headlineLarge, color = Ink, fontWeight = FontWeight.Bold)
        Text("Create a household for your family, or join with an invitation code.", color = Muted)
        PanelCard {
            Text("CREATE A HOME", color = Green, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(name, { name = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Home name") }, singleLine = true)
            Button(onClick = { onCreate(name) }, enabled = !busy && name.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Create household") }
        }
        PanelCard {
            Text("JOIN A HOME", color = Green, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            OutlinedTextField(code, { code = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Invitation code") }, singleLine = true)
            OutlinedButton(onClick = { onJoin(code) }, enabled = !busy && code.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Join household") }
        }
    }
}

@Composable
private fun HomePage(
    home: Household, rooms: List<Room>, devices: List<Device>, entities: List<HaEntity>,
    online: Boolean, activity: List<Activity>, onSettings: () -> Unit, onDevices: () -> Unit,
    onRefresh: () -> Unit, onAction: (HaEntity, String) -> Unit
) {
    val controls = entities.filter { it.domain in setOf("light", "switch", "fan", "input_boolean", "media_player", "cover", "climate") }.take(8)
    LazyColumn(Modifier.fillMaxSize().background(Paper), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("YOUR HOME / OVERVIEW", color = Green, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(greeting(), color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(home.name, color = Muted)
                }
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Green) }
            }
        }
        item {
            PanelCard(green = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("HOME STATUS", color = GreenDark, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text(home.name, color = Ink, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.Home, contentDescription = null, tint = Green, modifier = Modifier.size(36.dp))
                }
                Divider(color = Color(0xFFD5E1D2))
                Row(horizontalArrangement = Arrangement.spacedBy(25.dp)) {
                    Stat(rooms.size.toString(), "ROOMS")
                    Stat(devices.size.toString(), "INVENTORY")
                    Stat(if (online) controls.size.toString() else "—", "LIVE CONTROLS")
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("Devices", "Home inventory", Icons.Default.Devices, onDevices, Modifier.weight(1f))
                QuickCard("Connect", "Home Assistant", Icons.Default.Wifi, onSettings, Modifier.weight(1f))
            }
        }
        if (online) {
            item { Heading("QUICK CONTROLS", controls.size.toString()) }
            items(controls, key = { it.entityId }) { EntityCard(it, onAction) }
        } else {
            item {
                PanelCard {
                    Text("Connect Home Assistant", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("Add your Home Assistant server to control compatible devices.", color = Muted)
                    Button(onClick = onSettings, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Set up connection") }
                }
            }
        }
        item { Heading("RECENT ACTIVITY", activity.size.toString()) }
        if (activity.isEmpty()) item { Text("Household activity will appear here as you use Haven.", color = Muted) }
        else items(activity.take(5), key = { it.id }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(31.dp).clip(CircleShape).background(Panel), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = Orange)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(it.description, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(it.eventType.replace('_', ' '), color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning."
    in 12..17 -> "Good afternoon."
    else -> "Good evening."
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, color = GreenDark, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PanelCard(modifier = modifier.clickable(onClick = onClick)) {
        Icon(icon, contentDescription = null, tint = Green)
        Text(title, color = Ink, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RoomsPage(rooms: List<Room>, devices: List<Device>, canManage: Boolean, onAdd: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().background(Paper), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PageTitle("Rooms", "Organise devices by the spaces in your home.")
            if (canManage) {
                Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Icon(Icons.Default.Add, contentDescription = null); Text("Add room") }
            } else {
                Text("Room changes are managed by a household owner or admin.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (rooms.isEmpty()) item { EmptyPanel("No rooms yet", "Add Living room, Kitchen, Bedroom or another room.") }
        items(rooms, key = { it.id }) { room ->
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = Green)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(room.name, color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(devices.count { it.roomId == room.id }.toString() + " saved devices", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun DevicesPage(devices: List<Device>, rooms: List<Room>, entities: List<HaEntity>, online: Boolean, canManage: Boolean, onAdd: () -> Unit, onAction: (HaEntity, String) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().background(Paper), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PageTitle("Devices", "Your household inventory and live devices.")
            if (canManage) {
                Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Icon(Icons.Default.Add, contentDescription = null); Text("Add device") }
            }
        }
        if (online) {
            item { Heading("LIVE HOME ASSISTANT DEVICES", entities.size.toString()) }
            items(entities.filter { it.domain in setOf("light", "switch", "fan", "input_boolean", "media_player", "cover", "climate", "sensor") }, key = { it.entityId }) { EntityCard(it, onAction) }
        } else item { EmptyPanel("No live integration", "Connect Home Assistant in More to control supported devices.") }
        item { Heading("SAVED INVENTORY", devices.size.toString()) }
        if (devices.isEmpty()) item { Text("Your inventory is empty. Add a device to keep track of it.", color = Muted) }
        items(devices, key = { it.id }) { device ->
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Devices, contentDescription = null, tint = Green)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(device.name, color = Ink, fontWeight = FontWeight.SemiBold)
                        val room = rooms.firstOrNull { it.id == device.roomId }?.name
                        Text(listOf(device.manufacturer, room).filterNotNull().filter { it.isNotBlank() }.joinToString(" · ").ifBlank { device.kind }, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("INVENTORY", color = Muted, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun EntityCard(entity: HaEntity, onAction: (HaEntity, String) -> Unit) {
    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (entity.domain) {
                    "light" -> Icons.Default.Lightbulb
                    "media_player" -> Icons.Default.Tv
                    "climate" -> Icons.Default.Thermostat
                    "cover" -> Icons.Default.Blinds
                    "sensor" -> Icons.Default.Sensors
                    else -> Icons.Default.PowerSettingsNew
                },
                contentDescription = null,
                tint = if (entity.state == "on") Green else Muted
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(entity.name, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val value = entity.state + (entity.unit?.let { " $it" } ?: "")
                Text(entity.domain.replace('_', ' ') + " · " + value, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (entity.domain in setOf("light", "switch", "fan", "input_boolean", "media_player") && entity.state in setOf("on", "off")) {
                Switch(
                    checked = entity.state == "on",
                    onCheckedChange = { onAction(entity, if (it) "turn_on" else "turn_off") }
                )
            } else if (entity.domain == "sensor" || entity.domain == "binary_sensor") {
                Text(entity.state, color = GreenDark, fontWeight = FontWeight.SemiBold)
            }
        }
        when (entity.domain) {
            "media_player" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onAction(entity, "media_play_pause") }) { Icon(Icons.Default.PlayArrow, contentDescription = null); Text("Play / pause") }
                OutlinedButton(onClick = { onAction(entity, "volume_down") }) { Icon(Icons.Default.VolumeDown, contentDescription = "Volume down") }
                OutlinedButton(onClick = { onAction(entity, "volume_up") }) { Icon(Icons.Default.VolumeUp, contentDescription = "Volume up") }
            }
            "cover" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onAction(entity, "open_cover") }) { Text("Open") }
                OutlinedButton(onClick = { onAction(entity, "stop_cover") }) { Text("Stop") }
                OutlinedButton(onClick = { onAction(entity, "close_cover") }) { Text("Close") }
            }
            "climate" -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val current = entity.currentTemperature?.let { "%.1f°".format(it) } ?: "—"
                val target = entity.targetTemperature?.let { "%.1f°".format(it) } ?: "—"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("CURRENT", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Text(current, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("TARGET", color = Muted, style = MaterialTheme.typography.labelSmall)
                        Text(target, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onAction(entity, "temp_down") }) { Icon(Icons.Default.Remove, contentDescription = "Lower temperature") }
                    FilledTonalButton(onClick = { onAction(entity, "temp_up") }) { Icon(Icons.Default.Add, contentDescription = "Raise temperature"); Text("0.5°") }
                }
            }
        }
    }
}

@Composable
private fun RoutinesPage(drafts: List<RoutineDraft>, entities: List<HaEntity>, online: Boolean, canManage: Boolean, onAdd: () -> Unit, onRun: (HaEntity) -> Unit) {
    val scenes = entities.filter { it.domain == "scene" }
    val automations = entities.filter { it.domain == "automation" }
    LazyColumn(Modifier.fillMaxSize().background(Paper), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            PageTitle("Routines", "Run real Home Assistant scenes and automations.")
            if (canManage) {
                Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Icon(Icons.Default.Add, contentDescription = null); Text("Save routine idea") }
            }
        }
        if (!online) item { EmptyPanel("Connect Home Assistant", "Live scenes and automations appear after setup.") }
        else {
            item { Heading("SCENES", scenes.size.toString()) }
            items(scenes, key = { it.entityId }) { RoutineCard(it, "Activate", onRun) }
            item { Heading("AUTOMATIONS", automations.size.toString()) }
            items(automations, key = { it.entityId }) { RoutineCard(it, "Run now", onRun) }
        }
        if (canManage) {
            item { Heading("SAVED IDEAS", drafts.size.toString()) }
            if (drafts.isEmpty()) item { Text("No routine ideas saved yet.", color = Muted) }
            items(drafts, key = { it.id }) { draft ->
                PanelCard {
                    Text(draft.name, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("WHEN · " + draft.trigger, color = Muted, style = MaterialTheme.typography.bodySmall)
                    Text("THEN · " + draft.action, color = Muted, style = MaterialTheme.typography.bodySmall)
                    Text("DRAFT ONLY", color = Orange, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(entity: HaEntity, actionText: String, onRun: (HaEntity) -> Unit) {
    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entity.name, color = Ink, fontWeight = FontWeight.SemiBold)
                Text(entity.domain + " · " + entity.state, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            FilledTonalButton(onClick = { onRun(entity) }) { Text(actionText) }
        }
    }
}

@Composable
private fun MorePage(
    email: String, home: Household, myRole: String, credentials: HaCredentials?, online: Boolean, entities: List<HaEntity>, inviteCode: String?,
    onConnect: (String, String) -> Unit, onDisconnect: () -> Unit, onInvite: (String) -> Unit,
    onSignOut: () -> Unit, onRefresh: () -> Unit
) {
    var url by remember(credentials) { mutableStateOf(credentials?.url ?: "http://homeassistant.local:8123") }
    var token by remember { mutableStateOf(credentials?.token.orEmpty()) }
    var role by rememberSaveable { mutableStateOf("family") }
    LazyColumn(Modifier.fillMaxSize().background(Paper), contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { PageTitle("More", "Connections, family access and settings.") }
        item {
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Green)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(email, color = Ink, fontWeight = FontWeight.SemiBold)
                        val roleLabel = when (myRole) {
                            "owner" -> "Owner"
                            "admin" -> "Administrator"
                            "guest" -> "Guest"
                            else -> "Family member"
                        }
                        Text(roleLabel + " · " + home.name, color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton(onClick = onSignOut) { Text("Sign out", color = Color(0xFFB64E48)) }
            }
        }
        item {
            PanelCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = Green)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Home Assistant", color = Ink, fontWeight = FontWeight.SemiBold)
                        Text(if (online) entities.size.toString() + " entities available" else "Not connected", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    if (online) Text("ONLINE", color = Green, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(url, { url = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Server address") }, singleLine = true)
                OutlinedTextField(token, { token = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Long-lived access token") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                Text("Your token is encrypted on this phone with Android Keystore. It is not stored in Supabase.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onConnect(url.trim(), token.trim()) }, enabled = url.startsWith("http") && token.isNotBlank(), modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Save & test") }
                    if (credentials != null) OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
                }
                if (online) TextButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = null); Text("Refresh devices") }
            }
        }
        if (myRole == "owner" || myRole == "admin") {
            item {
                PanelCard {
                    Text("Family access", color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("Create a one-time invitation for someone in your household.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        val allowedRoles = if (myRole == "owner") listOf("family", "admin", "guest") else listOf("family", "guest")
                        allowedRoles.forEach { value ->
                            FilterChip(selected = role == value, onClick = { role = value }, label = { Text(value.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Button(onClick = { onInvite(role) }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Create invitation") }
                    if (inviteCode != null) {
                        Text("Invitation code", color = GreenDark, fontWeight = FontWeight.Bold)
                        Text(inviteCode, color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text("Share privately. This code expires after seven days.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun InitialLoadError(message: String, onRetry: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Paper).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        PanelCard {
            Brand()
            Text("Could not open your home", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(message, color = Muted, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Text("Try again")
            }
        }
    }
}

@Composable
private fun AddRoomDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("living") }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Add a room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Room name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("living", "kitchen", "bedroom", "office").forEach { value ->
                        FilterChip(selected = icon == value, onClick = { icon = value }, label = { Text(value.replaceFirstChar { it.uppercase() }) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, icon) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddDeviceDialog(rooms: List<Room>, onDismiss: () -> Unit, onSave: (String, String, String, String?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("light") }
    var maker by remember { mutableStateOf("") }
    var room by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Add a device") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Device name") }, singleLine = true)
                OutlinedTextField(maker, { maker = it }, label = { Text("Manufacturer") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("light", "switch", "tv", "speaker", "sensor").forEach { value ->
                        FilterChip(selected = kind == value, onClick = { kind = value }, label = { Text(value.replaceFirstChar { it.uppercase() }) })
                    }
                }
                rooms.forEach { item ->
                    Row(Modifier.fillMaxWidth().clickable { room = item.id }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = room == item.id, onClick = { room = item.id })
                        Text(item.name, color = Ink)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, kind, maker, room) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddDraftDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Save a routine idea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(trigger, { trigger = it }, label = { Text("When should it happen?") })
                OutlinedTextField(action, { action = it }, label = { Text("What should happen?") })
                Text("This is a draft and does not run by itself.", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, trigger, action) }, enabled = name.isNotBlank() && trigger.isNotBlank() && action.isNotBlank()) { Text("Save draft") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(Green), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Home, contentDescription = null, tint = Color.White)
        }
        Column {
            Text("haven", color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("SMART HOME", color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PageTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Ink, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted)
    }
}

@Composable
private fun Heading(title: String, amount: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Green, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(amount, color = Muted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun PanelCard(modifier: Modifier = Modifier, green: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (green) GreenSoft else Panel),
        border = BorderStroke(1.dp, if (green) Color(0xFFDCE8D9) else Line),
        shape = RoundedCornerShape(19.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun EmptyPanel(title: String, description: String) {
    PanelCard {
        Text(title, color = Ink, fontWeight = FontWeight.SemiBold)
        Text(description, color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}
