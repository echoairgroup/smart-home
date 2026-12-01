package com.echoairgroup.haven.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class HavenUiState(
    val page: HavenPage = HavenPage.HOME,
    val authReady: Boolean = false,
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val profileName: String = "",
    val household: Household? = null,
    val role: String? = null,
    val rooms: List<RoomRecord> = emptyList(),
    val devices: List<DeviceRecord> = emptyList(),
    val automations: List<AutomationDraft> = emptyList(),
    val events: List<ActivityEvent> = emptyList(),
    val members: List<HouseholdMember> = emptyList(),
    val presence: List<MemberPresence> = emptyList(),
    val energy: List<EnergyReading> = emptyList(),
    val weather: WeatherNow? = null,
    val inviteCode: String? = null,
    val error: String? = null,
    val notice: String? = null
) {
    val canManage: Boolean get() = role == "owner" || role == "admin"
    val isOwner: Boolean get() = role == "owner"
}

class HavenViewModel : ViewModel() {
    private val repository = HavenRepository()
    private val mutableState = MutableStateFlow(HavenUiState())
    val state: StateFlow<HavenUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sessionStatus.collect { status ->
                when (status) {
                    SessionStatus.Initializing -> {
                        mutableState.update { it.copy(isLoading = true) }
                    }
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        val newUser = mutableState.value.userId != user.id
                        mutableState.update {
                            it.copy(
                                authReady = true,
                                isLoading = true,
                                userId = user.id,
                                email = user.email,
                                error = null
                            )
                        }
                        if (newUser || mutableState.value.household == null) {
                            loadForUser(user.id)
                        }
                    }
                    is SessionStatus.NotAuthenticated -> {
                        mutableState.update {
                            it.copy(
                                authReady = true,
                                isLoading = false,
                                userId = null,
                                email = null,
                                profileName = "",
                                household = null,
                                role = null,
                                rooms = emptyList(),
                                devices = emptyList(),
                                automations = emptyList(),
                                events = emptyList(),
                                members = emptyList(),
                                presence = emptyList(),
                                energy = emptyList(),
                                inviteCode = null
                            )
                        }
                    }
                    is SessionStatus.RefreshFailure -> {
                        mutableState.update {
                            it.copy(authReady = true, isLoading = false, error = "Your sign-in session could not be refreshed. Please sign in again.")
                        }
                    }
                }
            }
        }
        refreshWeather()
    }

    private suspend fun loadForUser(userId: String) {
        try {
            val membership = repository.householdFor(userId)
            val name = repository.profileName(userId).orEmpty()
            if (membership?.households == null) {
                mutableState.update {
                    it.copy(
                        isLoading = false,
                        household = null,
                        role = null,
                        profileName = name,
                        rooms = emptyList(),
                        devices = emptyList(),
                        automations = emptyList(),
                        events = emptyList(),
                        members = emptyList(),
                        presence = emptyList(),
                        energy = emptyList()
                    )
                }
                return
            }
            val household = membership.households
            mutableState.update {
                it.copy(household = household, role = membership.role, profileName = name)
            }
            refreshHouseholdData()
        } catch (error: Exception) {
            mutableState.update {
                it.copy(isLoading = false, error = error.message ?: "Could not load your home.")
            }
        }
    }

    private suspend fun refreshHouseholdData() {
        val householdId = mutableState.value.household?.id ?: return
        try {
            val rooms = repository.rooms(householdId)
            val devices = repository.devices(householdId)
            val automations = repository.automations(householdId)
            val events = repository.events(householdId)
            val members = repository.members(householdId)
            val presence = repository.presence(householdId)
            val energy = repository.energyReadings(householdId)
            mutableState.update {
                it.copy(
                    isLoading = false,
                    rooms = rooms,
                    devices = devices,
                    automations = automations,
                    events = events,
                    members = members,
                    presence = presence,
                    energy = energy,
                    error = null
                )
            }
        } catch (error: Exception) {
            mutableState.update {
                it.copy(isLoading = false, error = error.message ?: "Could not refresh your home.")
            }
        }
    }

    fun navigate(page: HavenPage) {
        mutableState.update { it.copy(page = page, inviteCode = null, error = null) }
    }

    fun clearMessages() {
        mutableState.update { it.copy(error = null, notice = null) }
    }

    fun clearInviteCode() {
        mutableState.update { it.copy(inviteCode = null) }
    }

    private fun perform(block: suspend () -> String?) {
        viewModelScope.launch {
            mutableState.update { it.copy(isBusy = true, error = null, notice = null) }
            try {
                val message = block()
                mutableState.update { it.copy(isBusy = false, notice = message) }
            } catch (error: Exception) {
                mutableState.update {
                    it.copy(isBusy = false, error = error.message ?: "Something went wrong. Please try again.")
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        perform {
            repository.signIn(email, password)
            "Signed in."
        }
    }

    fun signUp(email: String, password: String) {
        perform {
            repository.signUp(email, password)
            "Account created. Check your email if confirmation is enabled."
        }
    }

    fun signOut() {
        perform {
            repository.signOut()
            "Signed out."
        }
    }

    fun createHousehold(name: String) {
        perform {
            repository.createHousehold(name)
            mutableState.value.userId?.let { loadForUser(it) }
            "Your home has been created."
        }
    }

    fun joinHousehold(code: String) {
        perform {
            repository.acceptInvite(code)
            mutableState.value.userId?.let { loadForUser(it) }
            "You joined the household."
        }
    }

    fun refresh() {
        val userId = mutableState.value.userId ?: return
        viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, error = null) }
            loadForUser(userId)
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            runCatching { repository.weather() }
                .onSuccess { weather -> mutableState.update { it.copy(weather = weather) } }
        }
    }

    fun addRoom(name: String, icon: String) {
        val home = mutableState.value.household ?: return
        perform {
            repository.addRoom(home.id, name, icon)
            mutableState.value.userId?.let { repository.logEvent(home.id, it, "room.created", "Room added: $name") }
            refreshHouseholdData()
            "Room added."
        }
    }

    fun addDevice(name: String, kind: String, manufacturer: String, roomId: String?) {
        val home = mutableState.value.household ?: return
        perform {
            repository.addDevice(home.id, roomId, name, kind, manufacturer)
            mutableState.value.userId?.let { repository.logEvent(home.id, it, "device.added", "Device registered: $name") }
            refreshHouseholdData()
            "Device added to your inventory. It is not connected yet."
        }
    }

    fun addAutomation(name: String, trigger: String, action: String) {
        val home = mutableState.value.household ?: return
        val userId = mutableState.value.userId ?: return
        perform {
            repository.addAutomation(home.id, userId, name, trigger, action)
            repository.logEvent(home.id, userId, "automation.draft_created", "Automation draft created: $name")
            refreshHouseholdData()
            "Automation saved as a draft. It is not running."
        }
    }

    fun setPresence(value: String) {
        val home = mutableState.value.household ?: return
        val userId = mutableState.value.userId ?: return
        perform {
            repository.updatePresence(home.id, userId, value)
            refreshHouseholdData()
            if (value == "home") "Your status is set to home." else "Your status is set to away."
        }
    }

    fun invite(role: String) {
        val home = mutableState.value.household ?: return
        perform {
            val token = repository.createInvite(home.id, role)
            mutableState.update { it.copy(inviteCode = token) }
            "Invitation code created. Share it only with someone you trust."
        }
    }

    fun updateMemberRole(userId: String, role: String) {
        val home = mutableState.value.household ?: return
        perform {
            repository.updateRole(home.id, userId, role)
            refreshHouseholdData()
            "Member permissions updated."
        }
    }

    fun deleteRecord(table: String, id: String) {
        val home = mutableState.value.household ?: return
        perform {
            repository.deleteRecord(table, home.id, id)
            refreshHouseholdData()
            "Item deleted."
        }
    }

    fun updateName(name: String) {
        val userId = mutableState.value.userId ?: return
        perform {
            repository.updateProfile(userId, name)
            mutableState.update { it.copy(profileName = name.trim()) }
            "Profile updated."
        }
    }
}
