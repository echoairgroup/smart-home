package com.echoairgroup.haven.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Household(
    val id: String,
    val name: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class HouseholdMembership(
    @SerialName("household_id") val householdId: String,
    val role: String,
    @SerialName("created_at") val createdAt: String = "",
    val households: Household? = null
)

@Serializable
data class RoomRecord(
    val id: String,
    @SerialName("household_id") val householdId: String,
    val name: String,
    val icon: String = "other",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class DeviceRecord(
    val id: String,
    @SerialName("household_id") val householdId: String,
    @SerialName("room_id") val roomId: String? = null,
    val name: String,
    val kind: String = "other",
    val manufacturer: String = "",
    val integration: String = "manual",
    @SerialName("connection_state") val connectionState: String = "not_connected",
    @SerialName("external_id") val externalId: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AutomationDraft(
    val id: String,
    @SerialName("household_id") val householdId: String,
    val name: String,
    @SerialName("trigger_description") val triggerDescription: String,
    @SerialName("action_description") val actionDescription: String,
    val enabled: Boolean = false,
    @SerialName("created_by") val createdBy: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ActivityEvent(
    val id: String,
    @SerialName("household_id") val householdId: String,
    @SerialName("actor_id") val actorId: String? = null,
    @SerialName("event_type") val eventType: String,
    val description: String,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class HouseholdMember(
    @SerialName("user_id") val userId: String,
    val role: String,
    @SerialName("created_at") val createdAt: String = "",
    val profiles: ProfileRecord? = null
)

@Serializable
data class ProfileRecord(
    @SerialName("full_name") val fullName: String = ""
)

@Serializable
data class MemberPresence(
    @SerialName("household_id") val householdId: String,
    @SerialName("user_id") val userId: String,
    val presence: String = "unknown",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class EnergyReading(
    val id: String,
    @SerialName("household_id") val householdId: String,
    @SerialName("source_name") val sourceName: String,
    @SerialName("energy_kwh") val energyKwh: Double,
    @SerialName("measured_at") val measuredAt: String
)

@Serializable
data class RoomInsert(
    @SerialName("household_id") val householdId: String,
    val name: String,
    val icon: String
)

@Serializable
data class DeviceInsert(
    @SerialName("household_id") val householdId: String,
    @SerialName("room_id") val roomId: String?,
    val name: String,
    val kind: String,
    val manufacturer: String,
    val integration: String = "manual",
    @SerialName("connection_state") val connectionState: String = "not_connected"
)

@Serializable
data class AutomationInsert(
    @SerialName("household_id") val householdId: String,
    val name: String,
    @SerialName("trigger_description") val triggerDescription: String,
    @SerialName("action_description") val actionDescription: String,
    val enabled: Boolean = false,
    @SerialName("created_by") val createdBy: String
)

@Serializable
data class ActivityInsert(
    @SerialName("household_id") val householdId: String,
    @SerialName("actor_id") val actorId: String,
    @SerialName("event_type") val eventType: String,
    val description: String
)

@Serializable
data class PresenceUpdate(
    val presence: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class RoleUpdate(val role: String)

@Serializable
data class ProfileUpdate(
    @SerialName("full_name") val fullName: String
)

@Serializable
data class WeatherNow(
    val temperature: Int,
    val feelsLike: Int,
    val humidity: Int,
    val wind: Int,
    val code: Int,
    val high: Int,
    val low: Int,
    val updatedAt: String
) {
    val description: String
        get() = when (code) {
            0 -> "Clear sky"
            1, 2 -> "Mostly clear"
            3 -> "Cloudy"
            45, 48 -> "Fog"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing drizzle"
            61, 63, 65 -> "Rain"
            66, 67 -> "Freezing rain"
            71, 73, 75, 77 -> "Snow"
            80, 81, 82 -> "Rain showers"
            85, 86 -> "Snow showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Weather available"
        }

    val symbol: String
        get() = when (code) {
            0 -> "☀"
            1, 2 -> "◐"
            3, 45, 48 -> "☁"
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "☂"
            71, 73, 75, 77, 85, 86 -> "❄"
            95, 96, 99 -> "ϟ"
            else -> "◌"
        }
    }
}

enum class HavenPage(val label: String) {
    HOME("Home"),
    ROOMS("Rooms"),
    DEVICES("Devices"),
    AUTOMATIONS("Routines"),
    MORE("More"),
    FAMILY("Family"),
    ENERGY("Energy"),
    ACTIVITY("Activity"),
    SETTINGS("Settings")
}
