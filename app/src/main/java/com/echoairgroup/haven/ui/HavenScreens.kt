package com.echoairgroup.haven.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EnergySavingsLeaf
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoairgroup.haven.data.ActivityEvent
import com.echoairgroup.haven.data.AutomationDraft
import com.echoairgroup.haven.data.DeviceRecord
import com.echoairgroup.haven.data.EnergyReading
import com.echoairgroup.haven.data.HavenPage
import com.echoairgroup.haven.data.HavenUiState
import com.echoairgroup.haven.data.HouseholdMember
import com.echoairgroup.haven.data.MemberPresence
import com.echoairgroup.haven.data.RoomRecord
import com.echoairgroup.haven.ui.theme.HavenAccent
import com.echoairgroup.haven.ui.theme.HavenBlue
import com.echoairgroup.haven.ui.theme.HavenBorder
import com.echoairgroup.haven.ui.theme.HavenMuted
import com.echoairgroup.haven.ui.theme.HavenOrange
import com.echoairgroup.haven.ui.theme.HavenRed
import com.echoairgroup.haven.ui.theme.HavenSoft
import com.echoairgroup.haven.ui.theme.HavenSurface
import com.echoairgroup.haven.ui.theme.HavenSurfaceRaised
import com.echoairgroup.haven.ui.theme.HavenText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    state: HavenUiState,
    onNavigate: (HavenPage) -> Unit,
    onRefreshWeather: () -> Unit,
    onAddRoom: () -> Unit,
    onAddDevice: () -> Unit,
    onAddAutomation: () -> Unit
) {
    val firstName = state.profileName.ifBlank { state.email.orEmpty().substringBefore("@").ifBlank { "there" } }
        .substringBefore(" ")
    Column(verticalArrangement = Arrangement.spacedBy(17.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                EyebrowLabel("YOUR HOME, IN ONE PLACE")
                Text("Good day, " + firstName + ".", color = HavenText, fontSize = 29.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.1).sp)
                Text(state.household?.name.orEmpty() + " · Private household", color = HavenMuted, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(13.dp)).background(HavenSurfaceRaised)
                    .border(1.dp, HavenBorder, RoundedCornerShape(13.dp)).padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(state.role?.uppercase() ?: "MEMBER", color = HavenAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        HeroHomeCard(state, onRefreshWeather)

        if (state.canManage) {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                QuickAction("Add room", Icons.Rounded.MeetingRoom, Modifier.weight(1f), onAddRoom)
                QuickAction("Add device", Icons.Rounded.Devices, Modifier.weight(1f), onAddDevice)
                QuickAction("New rule", Icons.Rounded.Bolt, Modifier.weight(1f), onAddAutomation)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("ROOMS", state.rooms.size.toString(), "Spaces in your home", Icons.Rounded.Home, HavenAccent, Modifier.weight(1f))
            MetricCard("DEVICES", state.devices.size.toString(), "In your inventory", Icons.Rounded.Devices, HavenBlue, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("FAMILY", state.members.size.toString(), "Household members", Icons.Rounded.Group, HavenOrange, Modifier.weight(1f))
            MetricCard("ROUTINES", state.automations.size.toString(), "Saved drafts", Icons.Rounded.Bolt, HavenAccent, Modifier.weight(1f))
        }

        SectionHeader("Around the house", "Rooms", "See all") { onNavigate(HavenPage.ROOMS) }
        if (state.rooms.isEmpty()) {
            EmptyCard(
                icon = Icons.Rounded.MeetingRoom,
                title = "Your rooms will live here",
                description = "Create rooms to organise devices and make your home easier to understand.",
                action = if (state.canManage) "Add your first room" else null,
                onAction = if (state.canManage) onAddRoom else null
            )
        } else {
            state.rooms.take(3).forEach { room ->
                RoomSummary(room, state.devices.count { it.roomId == room.id }, onClick = { onNavigate(HavenPage.ROOMS) })
            }
        }

        SectionHeader("People", "Who's home", "Manage") { onNavigate(HavenPage.FAMILY) }
        PresenceSummary(state)

        SectionHeader("Latest updates", "Activity", "View all") { onNavigate(HavenPage.ACTIVITY) }
        if (state.events.isEmpty()) {
            MutedNotice("Changes to rooms, devices and household settings will appear here.")
        } else {
            state.events.take(3).forEach { EventRow(it) }
        }
    }
}

@Composable
private fun HeroHomeCard(state: HavenUiState, onRefreshWeather: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = HavenSurface)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(Color(0xFF293D2A), Color(0xFF1A271C), Color(0xFF17201A)))
            ).padding(18.dp)
        ) {
            Box(
                Modifier.size(158.dp).align(Alignment.TopEnd).offset(25.dp, (-38).dp)
                    .clip(CircleShape).background(HavenAccent.copy(alpha = 0.08f))
            )
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(HavenAccent))
                    Spacer(Modifier.width(7.dp))
                    Text("HOME OVERVIEW", color = Color(0xFFD8E9C9), fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("HAVEN", color = Color(0xFFA8BCA2), fontSize = 9.sp, letterSpacing = 1.8.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (state.weather != null) state.weather.temperature.toString() + "°" else "--°",
                            color = HavenText,
                            fontSize = 52.sp,
                            lineHeight = 54.sp,
                            letterSpacing = (-2.5).sp,
                            fontWeight = FontWeight.Light
                        )
                        Text(state.weather?.description ?: "Weather unavailable", color = Color(0xFFD4E0D0), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            if (state.weather != null) "Feels like " + state.weather.feelsLike + "°  ·  Wind " + state.weather.wind + " km/h" else "Connect to the internet to refresh",
                            color = Color(0xFFA7B8A7),
                            fontSize = 10.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.weather?.symbol ?: "◌", color = HavenAccent, fontSize = 42.sp)
                        Text("TODAY", color = Color(0xFFB7C7B4), fontSize = 9.sp, letterSpacing = 1.2.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Heino area · Open-Meteo", color = Color(0xFF9FB09E), fontSize = 9.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onRefreshWeather) {
                        Text("Refresh", color = HavenAccent, fontSize = 11.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                        .background(Color(0x33232F25)).padding(11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    WeatherDetail("HIGH", state.weather?.high?.let { "$it°" } ?: "--")
                    WeatherDetail("LOW", state.weather?.low?.let { "$it°" } ?: "--")
                    WeatherDetail("HUMIDITY", state.weather?.let { it.humidity.toString() + "%" } ?: "--")
                    WeatherDetail("WIND", state.weather?.let { it.wind.toString() + " km/h" } ?: "--")
                }
            }
        }
    }
}

@Composable
private fun WeatherDetail(label: String, value: String) {
    Column {
        Text(label, color = Color(0xFF9CAD99), fontSize = 8.sp, letterSpacing = 1.sp)
        Text(value, color = HavenText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(15.dp)).background(HavenSurface)
            .border(1.dp, HavenBorder, RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(vertical = 13.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icon, contentDescription = null, tint = HavenAccent, modifier = Modifier.size(19.dp))
        Text(label, color = HavenText, fontSize = 9.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun MetricCard(label: String, value: String, caption: String, icon: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = HavenSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, HavenBorder)
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = HavenMuted, fontSize = 8.sp, letterSpacing = 1.2.sp, modifier = Modifier.weight(1f))
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            }
            Text(value, color = HavenText, fontSize = 27.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1).sp)
            Text(caption, color = HavenMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun RoomsScreen(state: HavenUiState, onAdd: () -> Unit, onDelete: (String, String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        PageIntro("SPACES", "Rooms", "Organise devices by the spaces in your home.", if (state.canManage) "Add room" else null, if (state.canManage) onAdd else null)
        if (state.rooms.isEmpty()) {
            EmptyCard(Icons.Rounded.MeetingRoom, "No rooms yet", "Create a room for your living room, kitchen, bedroom or workspace.", if (state.canManage) "Create a room" else null, if (state.canManage) onAdd else null)
        } else {
            state.rooms.forEach { room ->
                RoomDetailCard(room, state.devices.count { it.roomId == room.id }, state.canManage, onDelete)
            }
        }
    }
}

@Composable
fun DevicesScreen(state: HavenUiState, onAdd: () -> Unit, onDelete: (String, String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageIntro("YOUR INVENTORY", "Devices", "Keep a clear list of the technology in every room.", if (state.canManage) "Register device" else null, if (state.canManage) onAdd else null)
        val connected = state.devices.count { it.connectionState == "connected" }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallStat("REGISTERED", state.devices.size.toString(), Modifier.weight(1f))
            SmallStat("CONNECTED", connected.toString(), Modifier.weight(1f))
            SmallStat("NOT LINKED", (state.devices.size - connected).coerceAtLeast(0).toString(), Modifier.weight(1f))
        }
        if (state.devices.isEmpty()) {
            EmptyCard(Icons.Rounded.Devices, "No devices registered", "Add devices to your inventory. Haven will only show them as connected after a real integration confirms it.", if (state.canManage) "Add a device" else null, if (state.canManage) onAdd else null)
        } else {
            state.devices.forEach { DeviceDetailCard(it, state.rooms, state.canManage, onDelete) }
        }
        InfoPanel(
            title = "Device control is not simulated",
            body = "Registering a device stores its details only. Direct controls need a supported integration and successful pairing; Haven never pretends that an inventory item is online."
        )
    }
}

@Composable
fun AutomationsScreen(state: HavenUiState, onAdd: () -> Unit, onDelete: (String, String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageIntro("ROUTINES & RULES", "Automations", "Write down the routines you want to build for your home.", if (state.canManage) "New routine" else null, if (state.canManage) onAdd else null)
        InfoPanel(
            title = "Drafts only",
            body = "These rules are stored in your household. They are not executed yet. Reliable automations need a connected hub or always-on controller."
        )
        if (state.automations.isEmpty()) {
            EmptyCard(Icons.Rounded.Bolt, "No routines yet", "Create a rule with a trigger and an action. It will be saved as a draft.", if (state.canManage) "Create a routine" else null, if (state.canManage) onAdd else null)
        } else {
            state.automations.forEach { AutomationCard(it, state.canManage, onDelete) }
        }
    }
}

@Composable
fun MoreScreen(onNavigate: (HavenPage) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        EyebrowLabel("YOUR HOUSEHOLD")
        Text("Everything else.", color = HavenText, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.2).sp)
        Text("People, insights and the controls for your Haven account.", color = HavenMuted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MoreTile("Family & access", "People, roles and invites", Icons.Rounded.Group, Modifier.weight(1f)) { onNavigate(HavenPage.FAMILY) }
            MoreTile("Energy", "Real meter readings", Icons.Rounded.EnergySavingsLeaf, Modifier.weight(1f)) { onNavigate(HavenPage.ENERGY) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MoreTile("Activity", "Household history", Icons.Rounded.History, Modifier.weight(1f)) { onNavigate(HavenPage.ACTIVITY) }
            MoreTile("Settings", "Profile and privacy", Icons.Rounded.Settings, Modifier.weight(1f)) { onNavigate(HavenPage.SETTINGS) }
        }
        InfoPanel(
            title = "Built for your Nothing phone",
            body = "Haven uses a native Android interface, with a quiet dark palette, clear type and low-clutter navigation. The app does not need accessibility access, device-admin privileges or location tracking."
        )
    }
}

@Composable
fun FamilyScreen(
    state: HavenUiState,
    onInvite: () -> Unit,
    onSetPresence: (String) -> Unit,
    onUpdateRole: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageIntro(
            "HOUSEHOLD",
            "Family",
            "See who belongs to your home and manage household access.",
            if (state.canManage) "Invite member" else null,
            if (state.canManage) onInvite else null
        )
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    EyebrowLabel("YOUR PRESENCE")
                    Text("Are you home?", color = HavenText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                val current = state.presence.firstOrNull { it.userId == state.userId }?.presence ?: "unknown"
                PresenceChip("HOME", current == "home") { onSetPresence("home") }
                Spacer(Modifier.width(6.dp))
                PresenceChip("AWAY", current == "away") { onSetPresence("away") }
            }
            Spacer(Modifier.height(7.dp))
            Text("Presence is updated manually. Haven does not track GPS location.", color = HavenMuted, fontSize = 10.sp)
        }
        EyebrowLabel("MEMBERS  ·  " + state.members.size)
        if (state.members.isEmpty()) {
            EmptyCard(Icons.Rounded.Group, "No family members yet", "The household owner will appear here when the member list loads.", null, null)
        } else {
            state.members.forEach { member ->
                MemberCard(
                    member = member,
                    presence = state.presence.firstOrNull { it.userId == member.userId },
                    isCurrentUser = member.userId == state.userId,
                    canEdit = state.isOwner && member.role != "owner",
                    onUpdateRole = { onUpdateRole(member.userId, it) }
                )
            }
        }
    }
}

@Composable
fun EnergyScreen(state: HavenUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageIntro("INSIGHTS", "Energy", "Actual measurements from a connected meter or an authorised source.")
        if (state.energy.isEmpty()) {
            EmptyCard(
                Icons.Rounded.EnergySavingsLeaf,
                "No energy source connected",
                "There are no meter readings in your household yet. Haven will not invent usage, costs or savings.",
                null,
                null
            )
            InfoPanel(
                title = "What can appear here?",
                body = "When a supported energy meter is connected and writes readings to the household database, this screen can show usage over time and compare real measurements."
            )
        } else {
            val total = state.energy.sumOf { it.energyKwh }
            SectionCard {
                EyebrowLabel("RECORDED ENERGY")
                Text(String.format("%.2f kWh", total), color = HavenText, fontSize = 31.sp, fontWeight = FontWeight.SemiBold)
                Text(state.energy.size.toString() + " measurements · all recorded sources", color = HavenMuted, fontSize = 11.sp)
                Spacer(Modifier.height(17.dp))
                EnergyChart(state.energy)
            }
            state.energy.groupBy { it.sourceName }.forEach { (source, readings) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(source, color = HavenText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(readings.size.toString() + " readings", color = HavenMuted, fontSize = 10.sp)
                    }
                    Text(String.format("%.2f kWh", readings.sumOf { it.energyKwh }), color = HavenAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ActivityScreen(state: HavenUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        PageIntro("HOUSE HISTORY", "Activity", "A record of changes made by household members.")
        if (state.events.isEmpty()) {
            EmptyCard(Icons.Rounded.History, "Nothing here yet", "New rooms, device registrations and household changes will appear here.", null, null)
        } else {
            state.events.forEach { EventRow(it, showDivider = true) }
        }
    }
}

@Composable
fun SettingsScreen(state: HavenUiState, onSignOut: () -> Unit, onEditProfile: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageIntro("PREFERENCES", "Settings", "Your account, app information and privacy.")
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(HavenSurfaceRaised), contentAlignment = Alignment.Center) {
                    Text(state.profileName.firstOrNull()?.uppercase() ?: "H", color = HavenAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(state.profileName.ifBlank { "Haven member" }, color = HavenText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(state.email.orEmpty(), color = HavenMuted, fontSize = 10.sp)
                }
                TextButton(onClick = onEditProfile) { Text("Edit", color = HavenAccent) }
            }
        }
        SectionCard {
            EyebrowLabel("CONNECTED SERVICES")
            SettingRow("Cloud database", "Supabase · EU Central", true)
            SettingRow("Weather", "Open-Meteo", state.weather != null)
            SettingRow("Device integrations", "No controller paired", false)
        }
        SectionCard {
            EyebrowLabel("PRIVACY")
            Text("Haven only requests internet access in this release. Presence is manual; no location tracking, microphone or accessibility permissions are requested.", color = HavenMuted, fontSize = 11.sp, lineHeight = 17.sp)
        }
        SectionCard {
            EyebrowLabel("ABOUT")
            SettingRow("App", "Haven for Android", null)
            SettingRow("Version", "1.0.0 · early native release", null)
            SettingRow("Household", state.household?.name.orEmpty(), null)
        }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(49.dp)) {
            Text("Sign out", color = HavenRed, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String, connected: Boolean?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = HavenText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(value, color = HavenMuted, fontSize = 10.sp)
        }
        if (connected != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (connected) HavenAccent else HavenSoft))
        }
    }
}

@Composable
private fun PresenceSummary(state: HavenUiState) {
    if (state.members.isEmpty()) {
        MutedNotice("Household members will appear after they join using an invitation code.")
    } else {
        SectionCard {
            state.members.take(4).forEach { member ->
                val personPresence = state.presence.firstOrNull { it.userId == member.userId }
                val name = member.profiles?.fullName?.ifBlank { null } ?: if (member.userId == state.userId) "You" else "Household member"
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(HavenSurfaceRaised), contentAlignment = Alignment.Center) {
                        Text(name.firstOrNull()?.uppercase() ?: "•", color = HavenAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name + if (member.userId == state.userId) " · YOU" else "", color = HavenText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(personPresence?.presence?.let(::presenceLabel) ?: "Not set", color = HavenMuted, fontSize = 10.sp)
                    }
                    PresenceDot(personPresence?.presence ?: "unknown")
                }
            }
        }
    }
}

@Composable
private fun PresenceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(9.dp))
            .background(if (selected) HavenAccent.copy(alpha = 0.16f) else HavenSurfaceRaised)
            .border(1.dp, if (selected) HavenAccent.copy(alpha = 0.6f) else HavenBorder, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (selected) HavenAccent else HavenMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun MemberCard(
    member: HouseholdMember,
    presence: MemberPresence?,
    isCurrentUser: Boolean,
    canEdit: Boolean,
    onUpdateRole: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val name = member.profiles?.fullName?.ifBlank { null } ?: if (isCurrentUser) "You" else "Household member"
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(HavenSurfaceRaised), contentAlignment = Alignment.Center) {
                Text(name.firstOrNull()?.uppercase() ?: "H", color = HavenAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name + if (isCurrentUser) " · YOU" else "", color = HavenText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(roleLabel(member.role) + " · " + presenceLabel(presence?.presence ?: "unknown"), color = HavenMuted, fontSize = 10.sp)
            }
            PresenceDot(presence?.presence ?: "unknown")
            if (canEdit) {
                Box {
                    IconButton(onClick = { expanded = true }) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "Member options", tint = HavenMuted)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        listOf("admin", "family", "guest").forEach { role ->
                            DropdownMenuItem(
                                text = { Text("Set as " + roleLabel(role)) },
                                onClick = { expanded = false; onUpdateRole(role) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomSummary(room: RoomRecord, devices: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(HavenSurface)
            .border(1.dp, HavenBorder, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RoomIcon(room.icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(room.name, color = HavenText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(if (devices == 1) "1 device" else "$devices devices", color = HavenMuted, fontSize = 10.sp)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = HavenSoft)
    }
}

@Composable
private fun RoomDetailCard(room: RoomRecord, devices: Int, canManage: Boolean, onDelete: (String, String) -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoomIcon(room.icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(room.name, color = HavenText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(if (devices == 1) "1 registered device" else "$devices registered devices", color = HavenMuted, fontSize = 10.sp)
            }
            if (canManage) {
                IconButton(onClick = { onDelete(room.id, room.name) }) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Room options", tint = HavenMuted)
                }
            }
        }
        Text("Devices are grouped here as inventory until an integration is paired.", color = HavenMuted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun RoomIcon(icon: String) {
    val vector = when (icon) {
        "bed" -> Icons.Rounded.Bed
        "kitchen" -> Icons.Rounded.Kitchen
        "living" -> Icons.Rounded.Home
        else -> Icons.Rounded.MeetingRoom
    }
    Box(Modifier.size(39.dp).clip(RoundedCornerShape(12.dp)).background(HavenAccent.copy(alpha = 0.11f)), contentAlignment = Alignment.Center) {
        Icon(vector, contentDescription = null, tint = HavenAccent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DeviceDetailCard(device: DeviceRecord, rooms: List<RoomRecord>, canManage: Boolean, onDelete: (String, String) -> Unit) {
    val icon = deviceIcon(device.kind)
    val room = rooms.firstOrNull { it.id == device.roomId }?.name ?: "No room"
    val connected = device.connectionState == "connected"
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(HavenSurfaceRaised), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = if (connected) HavenAccent else HavenBlue, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(device.name, color = HavenText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(listOf(device.manufacturer, room).filter { it.isNotBlank() }.joinToString(" · "), color = HavenMuted, fontSize = 10.sp)
            }
            Box(Modifier.clip(CircleShape).background(if (connected) HavenAccent.copy(alpha = 0.15f) else HavenSurfaceRaised).padding(horizontal = 9.dp, vertical = 5.dp)) {
                Text(if (connected) "CONNECTED" else "NOT LINKED", color = if (connected) HavenAccent else HavenMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Inventory record · " + device.kind, color = HavenMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
            if (canManage) {
                TextButton(onClick = { onDelete(device.id, device.name) }) { Text("Remove", color = HavenRed, fontSize = 10.sp) }
            }
        }
    }
}

@Composable
private fun AutomationCard(rule: AutomationDraft, canManage: Boolean, onDelete: (String, String) -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(HavenOrange.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = HavenOrange, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(rule.name, color = HavenText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("DRAFT · NOT RUNNING", color = HavenOrange, fontSize = 8.sp, letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold)
            }
            if (canManage) {
                IconButton(onClick = { onDelete(rule.id, rule.name) }) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Routine options", tint = HavenMuted)
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        RuleLine("WHEN", rule.triggerDescription)
        Spacer(Modifier.height(6.dp))
        RuleLine("THEN", rule.actionDescription)
    }
}

@Composable
private fun RuleLine(label: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(label, color = HavenAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.width(45.dp).padding(top = 2.dp))
        Text(description, color = HavenMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun MoreTile(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.height(142.dp).clip(RoundedCornerShape(19.dp)).background(HavenSurface)
            .border(1.dp, HavenBorder, RoundedCornerShape(19.dp)).clickable(onClick = onClick).padding(15.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(HavenAccent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = HavenAccent, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, color = HavenText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = HavenMuted, fontSize = 9.sp, lineHeight = 13.sp)
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(13.dp)).background(HavenSurfaceRaised).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(label, color = HavenMuted, fontSize = 8.sp, letterSpacing = 0.7.sp)
        Text(value, color = HavenText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoPanel(title: String, body: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(HavenBlue.copy(alpha = 0.08f))
            .border(1.dp, HavenBlue.copy(alpha = 0.22f), RoundedCornerShape(16.dp)).padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.Info, contentDescription = null, tint = HavenBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = HavenText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, color = HavenMuted, fontSize = 10.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun EmptyCard(icon: ImageVector, title: String, description: String, action: String?, onAction: (() -> Unit)?) {
    SectionCard {
        Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(50.dp).clip(RoundedCornerShape(16.dp)).background(HavenAccent.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = HavenAccent, modifier = Modifier.size(24.dp))
                }
                Text(title, color = HavenText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = HavenMuted, fontSize = 10.sp, lineHeight = 16.sp)
                if (action != null && onAction != null) {
                    Button(
                        onClick = onAction,
                        colors = ButtonDefaults.buttonColors(containerColor = HavenAccent, contentColor = Color(0xFF15200F))
                    ) { Text(action, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun MutedNotice(text: String) {
    Text(text, color = HavenMuted, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
}

@Composable
private fun SectionHeader(eyebrow: String, title: String, action: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            EyebrowLabel(eyebrow)
            Text(title, color = HavenText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = onClick) {
            Text(action + "  ›", color = HavenAccent, fontSize = 10.sp)
        }
    }
}

@Composable
private fun PageIntro(eyebrow: String, title: String, description: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        EyebrowLabel(eyebrow)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = HavenText, fontSize = 29.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.1).sp, modifier = Modifier.weight(1f))
            if (action != null && onAction != null) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = HavenAccent, contentColor = Color(0xFF15200F)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(action, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(description, color = HavenMuted, fontSize = 11.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun EyebrowLabel(text: String) {
    Text(text, color = HavenMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.55.sp)
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = HavenSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, HavenBorder)
    ) {
        Column(Modifier.padding(15.dp), content = content)
    }
}

@Composable
private fun EventRow(event: ActivityEvent, showDivider: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(HavenSurfaceRaised), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = HavenBlue, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(event.description, color = HavenText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(formatDate(event.createdAt), color = HavenMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun PresenceDot(value: String) {
    val color = when (value) {
        "home" -> HavenAccent
        "away" -> HavenBlue
        else -> HavenSoft
    }
    Box(Modifier.size(9.dp).clip(CircleShape).background(color))
}

@Composable
private fun EnergyChart(readings: List<EnergyReading>) {
    if (readings.size < 2) {
        Text("A trend appears after at least two measurements.", color = HavenMuted, fontSize = 10.sp)
        return
    }
    val values = readings.map { it.energyKwh }
    val minValue = values.minOrNull() ?: 0.0
    val maxValue = values.maxOrNull() ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        val range = (maxValue - minValue).coerceAtLeast(0.01)
        val points = values.mapIndexed { index, value ->
            Offset(
                x = size.width * index / (values.size - 1).toFloat(),
                y = size.height - ((value - minValue) / range).toFloat() * (size.height - 14f) - 7f
            )
        }
        val fillPath = Path().apply {
            moveTo(points.first().x, size.height)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, size.height)
            close()
        }
        drawPath(fillPath, color = HavenAccent.copy(alpha = 0.10f))
        for (index in 0 until points.lastIndex) {
            drawLine(HavenAccent, points[index], points[index + 1], strokeWidth = 4f)
        }
        points.forEach { drawCircle(HavenAccent, radius = 4f, center = it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("EARLIER", color = HavenMuted, fontSize = 8.sp, letterSpacing = 1.sp)
        Text("LATEST", color = HavenMuted, fontSize = 8.sp, letterSpacing = 1.sp)
    }
}

private fun deviceIcon(kind: String): ImageVector = when (kind.lowercase()) {
    "light" -> Icons.Rounded.Lightbulb
    "tv" -> Icons.Rounded.Tv
    "speaker" -> Icons.Rounded.Speaker
    "sensor" -> Icons.Rounded.Sensors
    "plug" -> Icons.Rounded.Bolt
    "climate" -> Icons.Rounded.Thermostat
    else -> Icons.Rounded.Devices
}

private fun roleLabel(role: String): String = when (role) {
    "owner" -> "Owner"
    "admin" -> "Administrator"
    "family" -> "Family member"
    "guest" -> "Guest"
    else -> role.replaceFirstChar { it.uppercase() }
}

private fun presenceLabel(presence: String): String = when (presence) {
    "home" -> "At home"
    "away" -> "Away"
    else -> "Not set"
}

private fun formatDate(value: String): String = runCatching {
    val instant = Instant.parse(value)
    DateTimeFormatter.ofPattern("d MMM · HH:mm").withZone(ZoneId.systemDefault()).format(instant)
}.getOrDefault(value)
