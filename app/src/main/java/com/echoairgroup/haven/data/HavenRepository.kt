package com.echoairgroup.haven.data

import com.echoairgroup.haven.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class HavenRepository {
    private val supabase = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
    ) {
        install(Auth)
        install(Postgrest)
    }

    private val weatherClient = HttpClient(Android)
    val sessionStatus get() = supabase.auth.sessionStatus

    suspend fun signIn(email: String, password: String) {
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signUp(email: String, password: String) {
        supabase.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    suspend fun signOut() {
        supabase.auth.signOut()
    }

    suspend fun createHousehold(name: String) {
        val params = buildJsonObject { put("p_name", name.trim()) }
        supabase.postgrest.rpc("create_household", params)
    }

    suspend fun createInvite(householdId: String, role: String): String {
        val params = buildJsonObject {
            put("p_household", householdId)
            put("p_role", role)
        }
        return supabase.postgrest.rpc("create_household_invite", params).decodeAs<String>()
    }

    suspend fun acceptInvite(token: String) {
        val params = buildJsonObject { put("p_token", token.trim()) }
        supabase.postgrest.rpc("accept_household_invite", params)
    }

    suspend fun householdFor(userId: String): HouseholdMembership? =
        supabase.from("household_members")
            .select(columns = Columns.raw("household_id, role, created_at, households(id, name, created_at)")) {
                filter { eq("user_id", userId) }
            }
            .decodeList<HouseholdMembership>()
            .firstOrNull()

    suspend fun profileName(userId: String): String? =
        supabase.from("profiles").select {
            filter { eq("id", userId) }
        }.decodeSingleOrNull<ProfileRecord>()?.fullName

    suspend fun rooms(householdId: String): List<RoomRecord> =
        supabase.from("rooms").select {
            filter { eq("household_id", householdId) }
            order("created_at", Order.ASCENDING)
        }.decodeList()

    suspend fun devices(householdId: String): List<DeviceRecord> =
        supabase.from("devices").select {
            filter { eq("household_id", householdId) }
            order("created_at", Order.ASCENDING)
        }.decodeList()

    suspend fun automations(householdId: String): List<AutomationDraft> =
        supabase.from("automation_drafts").select {
            filter { eq("household_id", householdId) }
            order("created_at", Order.DESCENDING)
        }.decodeList()

    suspend fun events(householdId: String): List<ActivityEvent> =
        supabase.from("activity_events").select {
            filter { eq("household_id", householdId) }
            limit(40)
            order("created_at", Order.DESCENDING)
        }.decodeList()

    suspend fun members(householdId: String): List<HouseholdMember> =
        supabase.from("household_members").select(
            columns = Columns.raw("user_id, role, created_at, profiles(full_name)")
        ) {
            filter { eq("household_id", householdId) }
            order("created_at", Order.ASCENDING)
        }.decodeList()

    suspend fun presence(householdId: String): List<MemberPresence> =
        supabase.from("member_presence").select {
            filter { eq("household_id", householdId) }
        }.decodeList()

    suspend fun energyReadings(householdId: String): List<EnergyReading> =
        supabase.from("energy_readings").select {
            filter { eq("household_id", householdId) }
            order("measured_at", Order.ASCENDING)
            limit(90)
        }.decodeList()

    suspend fun addRoom(householdId: String, name: String, icon: String) {
        supabase.from("rooms").insert(RoomInsert(householdId, name.trim(), icon))
    }

    suspend fun addDevice(
        householdId: String,
        roomId: String?,
        name: String,
        kind: String,
        manufacturer: String
    ) {
        supabase.from("devices").insert(
            DeviceInsert(
                householdId = householdId,
                roomId = roomId,
                name = name.trim(),
                kind = kind,
                manufacturer = manufacturer.trim()
            )
        )
    }

    suspend fun addAutomation(householdId: String, userId: String, name: String, trigger: String, action: String) {
        supabase.from("automation_drafts").insert(
            AutomationInsert(
                householdId = householdId,
                name = name.trim(),
                triggerDescription = trigger.trim(),
                actionDescription = action.trim(),
                createdBy = userId
            )
        )
    }

    suspend fun updatePresence(householdId: String, userId: String, presence: String) {
        supabase.from("member_presence").update(
            PresenceUpdate(presence, java.time.OffsetDateTime.now().toString())
        ) {
            filter { eq("household_id", householdId) }
            filter { eq("user_id", userId) }
        }
    }

    suspend fun updateRole(householdId: String, userId: String, role: String) {
        supabase.from("household_members").update(RoleUpdate(role)) {
            filter { eq("household_id", householdId) }
            filter { eq("user_id", userId) }
        }
    }

    suspend fun updateProfile(userId: String, fullName: String) {
        supabase.from("profiles").update(ProfileUpdate(fullName.trim())) {
            filter { eq("id", userId) }
        }
    }

    suspend fun deleteRecord(table: String, householdId: String, recordId: String) {
        require(table in setOf("rooms", "devices", "automation_drafts")) { "Unsupported record type." }
        supabase.from(table).delete {
            filter {
                eq("household_id", householdId)
                eq("id", recordId)
            }
        }
    }

    suspend fun logEvent(householdId: String, userId: String, type: String, description: String) {
        supabase.from("activity_events").insert(ActivityInsert(householdId, userId, type, description))
    }

    suspend fun weather(): WeatherNow {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=52.43661&longitude=6.23282&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=Europe%2FAmsterdam"
        val body = weatherClient.get(url).bodyAsText()
        val root = Json.parseToJsonElement(body).jsonObject
        val current = root.getValue("current").jsonObject
        val daily = root.getValue("daily").jsonObject
        fun number(key: String): Int = current.getValue(key).jsonPrimitive.content.toDouble().toInt()
        val updated = current["time"]?.jsonPrimitive?.content
            ?: DateTimeFormatter.ofPattern("HH:mm").format(Instant.now().atZone(ZoneId.of("Europe/Amsterdam")))
        return WeatherNow(
            temperature = number("temperature_2m"),
            feelsLike = number("apparent_temperature"),
            humidity = number("relative_humidity_2m"),
            wind = number("wind_speed_10m"),
            code = current["weather_code"]?.jsonPrimitive?.intOrNull ?: 0,
            high = daily.getValue("temperature_2m_max").jsonArray.first().jsonPrimitive.content.toDouble().toInt(),
            low = daily.getValue("temperature_2m_min").jsonArray.first().jsonPrimitive.content.toDouble().toInt(),
            updatedAt = updated.substringAfter('T', updated)
        )
    }
}
