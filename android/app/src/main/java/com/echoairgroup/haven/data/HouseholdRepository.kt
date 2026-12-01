package com.echoairgroup.haven.data

import com.echoairgroup.haven.HavenBackend
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable data class Member(val id: String, @SerialName("household_id") val householdId: String, @SerialName("user_id") val userId: String, val role: String, @SerialName("created_at") val createdAt: String)
@Serializable data class Household(val id: String, val name: String, @SerialName("created_by") val createdBy: String, @SerialName("created_at") val createdAt: String)
@Serializable data class Room(val id: String, @SerialName("household_id") val householdId: String, val name: String, val icon: String, @SerialName("created_at") val createdAt: String)
@Serializable data class Device(val id: String, @SerialName("household_id") val householdId: String, @SerialName("room_id") val roomId: String? = null, val name: String, val kind: String, val manufacturer: String, val integration: String, @SerialName("connection_state") val connectionState: String, @SerialName("external_id") val externalId: String? = null, @SerialName("created_at") val createdAt: String)
@Serializable data class RoutineDraft(val id: String, @SerialName("household_id") val householdId: String, val name: String, @SerialName("trigger_description") val trigger: String, @SerialName("action_description") val action: String, val enabled: Boolean, @SerialName("created_by") val createdBy: String, @SerialName("created_at") val createdAt: String)
@Serializable data class Activity(val id: String, @SerialName("household_id") val householdId: String, @SerialName("actor_id") val actorId: String? = null, @SerialName("event_type") val eventType: String, val description: String, @SerialName("created_at") val createdAt: String)
@Serializable data class RoomInsert(@SerialName("household_id") val householdId: String, val name: String, val icon: String)
@Serializable data class DeviceInsert(@SerialName("household_id") val householdId: String, @SerialName("room_id") val roomId: String?, val name: String, val kind: String, val manufacturer: String, val integration: String = "manual", @SerialName("connection_state") val connectionState: String = "not_connected")
@Serializable data class DraftInsert(@SerialName("household_id") val householdId: String, val name: String, @SerialName("trigger_description") val trigger: String, @SerialName("action_description") val action: String, val enabled: Boolean = false, @SerialName("created_by") val createdBy: String)

class HouseholdRepository {
    private val client = HavenBackend.client
    suspend fun member(userId: String): Member? = client.from("household_members").select {
        filter { eq("user_id", userId) }
    }.decodeSingleOrNull<Member>()
    suspend fun home(id: String): Household = client.from("households").select {
        filter { eq("id", id) }
    }.decodeSingle<Household>()
    suspend fun rooms(id: String): List<Room> = client.from("rooms").select {
        filter { eq("household_id", id) }
    }.decodeList<Room>()
    suspend fun devices(id: String): List<Device> = client.from("devices").select {
        filter { eq("household_id", id) }
    }.decodeList<Device>()
    suspend fun drafts(id: String): List<RoutineDraft> = client.from("automation_drafts").select {
        filter { eq("household_id", id) }
    }.decodeList<RoutineDraft>()
    suspend fun activity(id: String): List<Activity> = client.from("activity_events").select {
        filter { eq("household_id", id) }
        limit(10)
    }.decodeList<Activity>()
    suspend fun createHome(name: String): String = client.postgrest.rpc("create_household", buildJsonObject {
        put("p_name", name.trim())
    }).decodeAs<String>()
    suspend fun join(code: String): String = client.postgrest.rpc("accept_household_invite", buildJsonObject {
        put("p_token", code.trim())
    }).decodeAs<String>()
    suspend fun invite(homeId: String, role: String): String = client.postgrest.rpc("create_household_invite", buildJsonObject {
        put("p_household", homeId); put("p_role", role)
    }).decodeAs<String>()
    suspend fun addRoom(homeId: String, name: String, icon: String) {
        client.from("rooms").insert(RoomInsert(homeId, name.trim(), icon))
    }
    suspend fun addDevice(homeId: String, roomId: String?, name: String, kind: String, maker: String) {
        client.from("devices").insert(DeviceInsert(homeId, roomId, name.trim(), kind, maker.trim()))
    }
    suspend fun addDraft(homeId: String, userId: String, name: String, trigger: String, action: String) {
        client.from("automation_drafts").insert(DraftInsert(homeId, name.trim(), trigger.trim(), action.trim(), false, userId))
    }
}
