package com.gatobolso.incus_admin.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class IncusResponse<T>(
    val type: String = "",
    val status: String = "",
    @SerialName("status_code") val statusCode: Int = 0,
    val operation: String = "",
    @SerialName("error_code") val errorCode: Int = 0,
    val error: String = "",
    val metadata: T? = null
)

@Serializable
data class IncusServerInfo(
    @SerialName("api_extensions") val apiExtensions: List<String> = emptyList(),
    @SerialName("api_status") val apiStatus: String = "",
    @SerialName("api_version") val apiVersion: String = "",
    val auth: String = "",
    @SerialName("auth_methods") val authMethods: List<String> = emptyList(),
    val public: Boolean = false,
    val environment: IncusEnvironment = IncusEnvironment(),
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusEnvironment(
    val addresses: List<String> = emptyList(),
    val architectures: List<String> = emptyList(),
    val certificate: String = "",
    @SerialName("certificate_fingerprint") val certificateFingerprint: String = "",
    val driver: String = "",
    @SerialName("driver_version") val driverVersion: String = "",
    val kernel: String = "",
    @SerialName("kernel_version") val kernelVersion: String = "",
    val os_name: String = "",
    val os_version: String = "",
    val project: String = "",
    val server: String = "",
    @SerialName("server_clustered") val serverClustered: Boolean = false,
    @SerialName("server_name") val serverName: String = "",
    @SerialName("server_version") val serverVersion: String = "",
    val storage: String = ""
)

@Serializable
data class IncusCertificatePost(
    val type: String = "client",
    val name: String = "",
    @SerialName("trust_token") val trustToken: String
)

@Serializable
data class IncusProject(
    val name: String = "",
    val description: String = "",
    val config: Map<String, String> = emptyMap(),
    @SerialName("used_by") val usedBy: List<String> = emptyList()
)

@Serializable
data class IncusInstance(
    val name: String = "",
    val type: String = "container",
    val status: String = "Stopped",
    @SerialName("status_code") val statusCode: Int = 0,
    val architecture: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("last_used_at") val lastUsedAt: String = "",
    val description: String = "",
    val location: String = "",
    val ephemeral: Boolean = false,
    val stateful: Boolean = false,
    val profiles: List<String> = emptyList(),
    val config: Map<String, String> = emptyMap(),
    val devices: Map<String, Map<String, String>> = emptyMap(),
    val state: IncusInstanceState? = null,
    val snapshots: List<IncusSnapshot> = emptyList()
) {
    val isVm: Boolean get() = type.equals("virtual-machine", ignoreCase = true)
    val isRunning: Boolean get() = status.equals("Running", ignoreCase = true)
    val isFrozen: Boolean get() = status.equals("Frozen", ignoreCase = true)

    fun primaryIps(): List<String> {
        val networks = state?.network ?: return emptyList()
        return networks.entries
            .filter { (ifName, _) -> ifName != "lo" }
            .flatMap { (_, net) ->
                net.addresses
                    .filter { it.scope.equals("global", ignoreCase = true) && it.address.isNotBlank() }
                    .map { "${it.address}/${it.netmask}" }
            }
    }
}

@Serializable
data class IncusInstanceState(
    val status: String = "",
    @SerialName("status_code") val statusCode: Int = 0,
    val cpu: IncusCpuState? = null,
    val memory: IncusMemoryState? = null,
    val disk: Map<String, IncusDiskState> = emptyMap(),
    val network: Map<String, IncusNetworkState> = emptyMap(),
    val pid: Long = 0L,
    val processes: Int = 0
)

@Serializable
data class IncusCpuState(
    val usage: Long = 0L
)

@Serializable
data class IncusMemoryState(
    val usage: Long = 0L,
    @SerialName("usage_peak") val usagePeak: Long = 0L,
    val total: Long = 0L,
    @SerialName("swap_usage") val swapUsage: Long = 0L,
    @SerialName("swap_usage_peak") val swapUsagePeak: Long = 0L
)

@Serializable
data class IncusDiskState(
    val usage: Long = 0L,
    val total: Long = 0L
)

@Serializable
data class IncusNetworkState(
    val addresses: List<IncusNetworkAddress> = emptyList(),
    val counters: IncusNetworkCounters? = null,
    val hwaddr: String = "",
    @SerialName("host_name") val hostName: String = "",
    val mtu: Int = 0,
    val state: String = "",
    val type: String = ""
)

@Serializable
data class IncusNetworkAddress(
    val family: String = "",
    val address: String = "",
    val netmask: String = "",
    val scope: String = ""
)

@Serializable
data class IncusNetworkCounters(
    @SerialName("bytes_received") val bytesReceived: Long = 0L,
    @SerialName("bytes_sent") val bytesSent: Long = 0L,
    @SerialName("packets_received") val packetsReceived: Long = 0L,
    @SerialName("packets_sent") val packetsSent: Long = 0L
)

@Serializable
data class IncusInstanceStateAction(
    val action: String,
    val timeout: Int = 30,
    val force: Boolean = false,
    val stateful: Boolean = false
)

@Serializable
data class IncusSnapshot(
    val name: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    val stateful: Boolean = false,
    val size: Long = -1L
)

@Serializable
data class IncusSnapshotCreateRequest(
    val name: String,
    val stateful: Boolean = false
)

@Serializable
data class IncusInstanceRestoreRequest(
    val restore: String,
    val stateful: Boolean = false
)

@Serializable
data class IncusOperation(
    val id: String = "",
    @SerialName("class") val opClass: String = "",
    val description: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val status: String = "",
    @SerialName("status_code") val statusCode: Int = 0,
    val resources: Map<String, List<String>> = emptyMap(),
    val metadata: JsonObject? = null,
    @SerialName("may_cancel") val mayCancel: Boolean = false,
    val err: String = "",
    val location: String = ""
)

@Serializable
data class IncusEventMessage(
    val type: String = "",
    val timestamp: String = "",
    val project: String = "",
    val location: String = "",
    val metadata: JsonElement? = null
)

@Serializable
data class IncusInstanceExecPost(
    val command: List<String>,
    @SerialName("wait-for-websocket") val waitForWebsocket: Boolean = true,
    val interactive: Boolean = true,
    val environment: Map<String, String> = mapOf("TERM" to "xterm-256color"),
    val width: Int = 80,
    val height: Int = 24
)

@Serializable
data class IncusInstanceConsolePost(
    val type: String = "console",
    val width: Int = 80,
    val height: Int = 24,
    val force: Boolean = true
)

@Serializable
data class IncusControlMessage(
    val command: String,
    val args: Map<String, String> = emptyMap(),
    val signal: Int? = null
)

data class IncusWebsocketSessionInfo(
    val operationId: String,
    val dataSecret: String,
    val controlSecret: String?
)

@Serializable
data class IncusStoragePool(
    val name: String = "",
    val driver: String = "",
    val description: String = "",
    val status: String = "",
    @SerialName("used_by") val usedBy: List<String> = emptyList(),
    val config: Map<String, String> = emptyMap(),
    val locations: List<String> = emptyList()
)

@Serializable
data class IncusStorageVolume(
    val name: String = "",
    val type: String = "custom",
    @SerialName("content_type") val contentType: String = "filesystem",
    val description: String = "",
    @SerialName("used_by") val usedBy: List<String> = emptyList(),
    val location: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusNetwork(
    val name: String = "",
    val type: String = "",
    val description: String = "",
    val status: String = "",
    val managed: Boolean = false,
    @SerialName("used_by") val usedBy: List<String> = emptyList(),
    val config: Map<String, String> = emptyMap(),
    val locations: List<String> = emptyList()
) {
    val ipv4Address: String? get() = config["ipv4.address"]
    val ipv6Address: String? get() = config["ipv6.address"]
    val isNat4: Boolean get() = config["ipv4.nat"]?.equals("true", ignoreCase = true) == true
    val isNat6: Boolean get() = config["ipv6.nat"]?.equals("true", ignoreCase = true) == true
}

@Serializable
data class IncusNetworkLease(
    val hostname: String = "",
    val hwaddr: String = "",
    val address: String = "",
    val type: String = "dynamic",
    val location: String = ""
)

@Serializable
data class IncusStorageVolumeCreatePost(
    val name: String,
    val type: String = "custom",
    @SerialName("content_type") val contentType: String = "filesystem",
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusStorageVolumePut(
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusNetworkCreatePost(
    val name: String,
    val type: String = "bridge",
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusNetworkPut(
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusStoragePoolCreatePost(
    val name: String,
    val driver: String = "dir",
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusProfile(
    val name: String = "",
    val description: String = "",
    val config: Map<String, String> = emptyMap(),
    val devices: Map<String, Map<String, String>> = emptyMap(),
    @SerialName("used_by") val usedBy: List<String> = emptyList()
)

@Serializable
data class IncusImageAlias(
    val name: String = "",
    val description: String = ""
)

@Serializable
data class IncusImage(
    val fingerprint: String = "",
    val filename: String = "",
    val type: String = "container",
    val size: Long = 0L,
    val architecture: String = "",
    val public: Boolean = false,
    @SerialName("auto_update") val autoUpdate: Boolean = false,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("uploaded_at") val uploadedAt: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    val properties: Map<String, String> = emptyMap(),
    val aliases: List<IncusImageAlias> = emptyList()
)

@Serializable
data class IncusClusterMember(
    @SerialName("server_name") val serverName: String = "",
    val url: String = "",
    val database: Boolean = false,
    val status: String = "",
    val message: String = "",
    val architecture: String = "",
    val roles: List<String> = emptyList(),
    val description: String = "",
    @SerialName("failure_domain") val failureDomain: String = "",
    val config: Map<String, String> = emptyMap(),
    val groups: List<String> = emptyList()
)

@Serializable
data class IncusWarning(
    val uuid: String = "",
    val location: String = "",
    val project: String = "",
    val type: String = "",
    val count: Int = 1,
    val severity: String = "",
    val status: String = "",
    @SerialName("first_seen_at") val firstSeenAt: String = "",
    @SerialName("last_seen_at") val lastSeenAt: String = "",
    @SerialName("last_message") val lastMessage: String = ""
)

@Serializable
data class IncusRenamePost(
    val name: String
)

@Serializable
data class IncusServerConfigPatch(
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusInstanceSource(
    val type: String = "image",
    val mode: String = "",
    val server: String = "",
    val protocol: String = "",
    val fingerprint: String = "",
    val alias: String = ""
)

@Serializable
data class IncusInstanceCreatePost(
    val name: String,
    val type: String = "container",
    val description: String = "",
    val profiles: List<String> = listOf("default"),
    val config: Map<String, String> = emptyMap(),
    val devices: Map<String, Map<String, String>> = emptyMap(),
    val source: IncusInstanceSource
)

@Serializable
data class IncusInstancePut(
    val description: String = "",
    val profiles: List<String> = emptyList(),
    val config: Map<String, String> = emptyMap(),
    val devices: Map<String, Map<String, String>> = emptyMap(),
    val ephemeral: Boolean = false
)

@Serializable
data class IncusProfilePost(
    val name: String,
    val description: String = "",
    val config: Map<String, String> = emptyMap(),
    val devices: Map<String, Map<String, String>> = emptyMap()
)

@Serializable
data class IncusProfilePut(
    val description: String = "",
    val config: Map<String, String> = emptyMap(),
    val devices: Map<String, Map<String, String>> = emptyMap()
)

@Serializable
data class IncusImagePut(
    val public: Boolean = false,
    @SerialName("auto_update") val autoUpdate: Boolean = false,
    val properties: Map<String, String> = emptyMap()
)

@Serializable
data class IncusImageAliasPost(
    val name: String,
    val target: String,
    val description: String = ""
)

@Serializable
data class IncusImagePullSource(
    val type: String = "image",
    val mode: String = "pull",
    val server: String,
    val protocol: String = "simplestreams",
    val alias: String
)

@Serializable
data class IncusImageCreatePost(
    @SerialName("auto_update") val autoUpdate: Boolean = true,
    val public: Boolean = false,
    val source: IncusImagePullSource
)

@Serializable
data class IncusNetworkAclRule(
    val action: String = "allow",
    val state: String = "enabled",
    val source: String = "",
    val destination: String = "",
    val protocol: String = "",
    @SerialName("source_port") val sourcePort: String = "",
    @SerialName("destination_port") val destinationPort: String = "",
    val description: String = ""
)

@Serializable
data class IncusNetworkAcl(
    val name: String = "",
    val description: String = "",
    val ingress: List<IncusNetworkAclRule> = emptyList(),
    val egress: List<IncusNetworkAclRule> = emptyList(),
    val config: Map<String, String> = emptyMap(),
    @SerialName("used_by") val usedBy: List<String> = emptyList()
)

@Serializable
data class IncusNetworkAclPost(
    val name: String,
    val description: String = "",
    val ingress: List<IncusNetworkAclRule> = emptyList(),
    val egress: List<IncusNetworkAclRule> = emptyList(),
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusNetworkAclPut(
    val description: String = "",
    val ingress: List<IncusNetworkAclRule> = emptyList(),
    val egress: List<IncusNetworkAclRule> = emptyList(),
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusNetworkAllocation(
    val addresses: List<String> = emptyList(),
    val hwaddr: String = "",
    val nat: Boolean = false,
    val type: String = "",
    @SerialName("used_by") val usedBy: String = ""
)

@Serializable
data class IncusStoragePoolPut(
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusStorageBucket(
    val name: String = "",
    val description: String = "",
    val location: String = "",
    val config: Map<String, String> = emptyMap(),
    @SerialName("used_by") val usedBy: List<String> = emptyList(),
    val pool: String = ""
)

@Serializable
data class IncusStorageBucketPost(
    val name: String,
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusStorageBucketPut(
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusStorageBucketKey(
    val name: String = "",
    val description: String = "",
    val role: String = "read-only",
    @SerialName("access-key") val accessKey: String = "",
    @SerialName("secret-key") val secretKey: String = ""
)

@Serializable
data class IncusStorageBucketKeyPost(
    val name: String,
    val role: String = "read-only",
    val description: String = ""
)

@Serializable
data class IncusProjectPost(
    val name: String,
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusProjectPut(
    val description: String = "",
    val config: Map<String, String> = emptyMap()
)

@Serializable
data class IncusProjectResourceState(
    val limit: Long = -1L,
    val usage: Long = 0L
)

@Serializable
data class IncusProjectState(
    val resources: Map<String, IncusProjectResourceState> = emptyMap()
)

@Serializable
data class IncusClusterMemberPut(
    val description: String = "",
    val roles: List<String> = emptyList(),
    @SerialName("failure_domain") val failureDomain: String = "",
    val config: Map<String, String> = emptyMap(),
    val groups: List<String> = emptyList()
)

@Serializable
data class IncusClusterMemberStatePost(
    val action: String,
    val mode: String = ""
)

@Serializable
data class IncusClusterGroup(
    val name: String = "",
    val description: String = "",
    val members: List<String> = emptyList()
)

@Serializable
data class IncusClusterGroupPost(
    val name: String,
    val description: String = "",
    val members: List<String> = emptyList()
)

@Serializable
data class IncusClusterGroupPut(
    val description: String = "",
    val members: List<String> = emptyList()
)

@Serializable
data class IncusWarningPut(
    val status: String
)

@Serializable
data class IncusCertificate(
    val fingerprint: String = "",
    val name: String = "",
    val type: String = "",
    val restricted: Boolean = false,
    val projects: List<String> = emptyList(),
    val certificate: String = ""
)

@Serializable
data class IncusCertificatePut(
    val name: String = "",
    val type: String = "client",
    val restricted: Boolean = false,
    val projects: List<String> = emptyList()
)

@Serializable
data class IncusAuthIdentity(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    @SerialName("authentication_method") val authenticationMethod: String = "",
    val groups: List<String> = emptyList(),
    @SerialName("tls_certificate") val tlsCertificate: String = ""
)

@Serializable
data class IncusAuthGroup(
    val name: String = "",
    val description: String = "",
    val permissions: List<JsonElement> = emptyList()
)

@Serializable
data class IncusAuthGroupPost(
    val name: String,
    val description: String = ""
)

@Serializable
data class IncusAuthGroupPut(
    val description: String = ""
)

@Serializable
data class IncusIdpGroup(
    val name: String = "",
    val groups: List<String> = emptyList()
)

@Serializable
data class IncusIdpGroupPost(
    val name: String,
    val groups: List<String> = emptyList()
)

@Serializable
data class IncusIdpGroupPut(
    val groups: List<String> = emptyList()
)



