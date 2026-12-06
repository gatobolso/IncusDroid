package com.gatobolso.incus_admin.core.network

import android.util.Log
import com.gatobolso.incus_admin.core.model.ServerCertInfo
import com.gatobolso.incus_admin.core.model.ServerProfile
import com.gatobolso.incus_admin.core.security.findServerTrustException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.BufferedSink
import okio.source
import java.io.InputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed interface ProbeResult {
    data class Success(val serverInfo: IncusServerInfo) : ProbeResult
    data class NeedsTrustApproval(val certInfo: ServerCertInfo) : ProbeResult
    data class FingerprintMismatch(val certInfo: ServerCertInfo) : ProbeResult
    data class Error(val message: String) : ProbeResult
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class TrustError(val certInfo: ServerCertInfo, val isMismatch: Boolean) : ApiResult<Nothing>
    data class Error(val message: String) : ApiResult<Nothing>
}

class IncusApiClient(
    private val clientFactory: IncusHttpClientFactory
) {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun probeServer(
        baseUrl: String,
        pinnedFingerprintHex: String?,
        clientCertAlias: String?
    ): ProbeResult = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trimEnd('/')
        val client = clientFactory.createClient(pinnedFingerprintHex, clientCertAlias)
        val request = Request.Builder()
            .url("$cleanUrl/1.0")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    Log.e(TAG, "probeServer failed ($cleanUrl): $err")
                    return@withContext ProbeResult.Error(err)
                }
                val parsed = json.decodeFromString<IncusResponse<IncusServerInfo>>(body)
                val info = parsed.metadata
                    ?: return@withContext ProbeResult.Error("Respuesta vacía de /1.0")
                ProbeResult.Success(info)
            }
        } catch (t: Throwable) {
            val trustEx = t.findServerTrustException()
            if (trustEx != null) {
                if (trustEx.isMismatch) {
                    ProbeResult.FingerprintMismatch(trustEx.certInfo)
                } else {
                    ProbeResult.NeedsTrustApproval(trustEx.certInfo)
                }
            } else {
                Log.e(TAG, "probeServer exception ($cleanUrl)", t)
                ProbeResult.Error(t.localizedMessage ?: t::class.simpleName.orEmpty())
            }
        }
    }

    suspend fun enrollWithTrustToken(
        baseUrl: String,
        pinnedFingerprintHex: String,
        clientCertAlias: String,
        clientName: String,
        trustToken: String
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trimEnd('/')
        val client = clientFactory.createClient(pinnedFingerprintHex, clientCertAlias)
        val payload = json.encodeToString(
            IncusCertificatePost(
                type = "client",
                name = clientName,
                trustToken = trustToken.trim()
            )
        )

        val request = Request.Builder()
            .url("$cleanUrl/1.0/certificates")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error("No se pudo registrar el certificado: $err")
                }
                ApiResult.Success(Unit)
            }
        } catch (t: Throwable) {
            val trustEx = t.findServerTrustException()
            if (trustEx != null) {
                ApiResult.TrustError(trustEx.certInfo, trustEx.isMismatch)
            } else {
                ApiResult.Error(t.localizedMessage ?: "Error al registrar el certificado")
            }
        }
    }

    suspend fun fetchServerInfo(server: ServerProfile): ApiResult<IncusServerInfo> =
        executeJsonGet(server, "/1.0", "Respuesta vacía de /1.0")

    suspend fun fetchProjects(server: ServerProfile): ApiResult<List<IncusProject>> =
        executeJsonGet<List<IncusProject>>(server, "/1.0/projects?recursion=1")
            .let { result ->
                when (result) {
                    is ApiResult.Success -> result
                    is ApiResult.TrustError -> result
                    is ApiResult.Error -> result
                }
            }

    suspend fun fetchInstances(
        server: ServerProfile,
        project: String
    ): ApiResult<List<IncusInstance>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(server, "/1.0/instances?project=$encodedProject&recursion=2")
    }

    suspend fun fetchInstance(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<IncusInstance> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        return executeJsonGet(
            server,
            "/1.0/instances/$encodedName?project=$encodedProject&recursion=1",
            "Instancia no encontrada"
        )
    }

    suspend fun fetchInstanceState(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<IncusInstanceState> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        return executeJsonGet(
            server,
            "/1.0/instances/$encodedName/state?project=$encodedProject",
            "Estado de instancia no disponible"
        )
    }

    suspend fun fetchMetrics(
        server: ServerProfile,
        target: String? = null
    ): ApiResult<Map<InstanceMetricKey, InstanceMetrics>> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val cleanTarget = target?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("none", ignoreCase = true)
        }
        val pathAndQuery = if (cleanTarget != null) {
            "/1.0/metrics?target=${encodeSegment(cleanTarget)}"
        } else {
            "/1.0/metrics"
        }
        val url = "${server.baseUrl.trimEnd('/')}$pathAndQuery"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                ApiResult.Success(IncusMetricsParser.parse(body))
            }
        } catch (t: Throwable) {
            Log.e(TAG, "GET $pathAndQuery failed", t)
            mapThrowable(t, "Error al obtener métricas")
        }
    }

    suspend fun performInstanceAction(
        server: ServerProfile,
        project: String,
        name: String,
        action: String,
        force: Boolean = false,
        timeout: Int = 30
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(
            IncusInstanceStateAction(
                action = action,
                timeout = timeout,
                force = force,
                stateful = false
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/instances/$encodedName/state?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun fetchSnapshots(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<List<IncusSnapshot>> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        return executeJsonGet(
            server,
            "/1.0/instances/$encodedName/snapshots?project=$encodedProject&recursion=1"
        )
    }

    suspend fun createSnapshot(
        server: ServerProfile,
        project: String,
        name: String,
        snapshotName: String,
        stateful: Boolean
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(
            IncusSnapshotCreateRequest(
                name = snapshotName.trim(),
                stateful = stateful
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/instances/$encodedName/snapshots?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun restoreSnapshot(
        server: ServerProfile,
        project: String,
        name: String,
        snapshotName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(
            IncusInstanceRestoreRequest(
                restore = snapshotName,
                stateful = false
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/instances/$encodedName?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteSnapshot(
        server: ServerProfile,
        project: String,
        name: String,
        snapshotName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val encodedSnap = encodeSegment(snapshotName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/instances/$encodedName/snapshots/$encodedSnap?project=$encodedProject",
            body = null
        )
    }

    suspend fun fetchInstanceLogFiles(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<List<String>> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        return executeJsonGet(
            server,
            "/1.0/instances/$encodedName/logs?project=$encodedProject"
        )
    }

    suspend fun fetchInstanceLogContent(
        server: ServerProfile,
        project: String,
        logPath: String
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val cleanBase = server.baseUrl.trimEnd('/')
        val normalizedPath = if (logPath.startsWith("/")) logPath else "/$logPath"
        val separator = if ('?' in normalizedPath) "&" else "?"
        val url = "$cleanBase$normalizedPath${separator}project=${encodeSegment(project)}"

        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                ApiResult.Success(body)
            }
        } catch (t: Throwable) {
            mapThrowable(t, "Error al obtener log")
        }
    }

    suspend fun fetchOperations(
        server: ServerProfile,
        project: String
    ): ApiResult<List<IncusOperation>> {
        val encodedProject = encodeSegment(project)
        return when (
            val res = executeJsonGet<Map<String, List<IncusOperation>>>(
                server,
                "/1.0/operations?project=$encodedProject&recursion=1"
            )
        ) {
            is ApiResult.Success -> {
                val flattened = res.data.values
                    .flatten()
                    .sortedByDescending { it.updatedAt.ifBlank { it.createdAt } }
                ApiResult.Success(flattened)
            }
            is ApiResult.TrustError -> res
            is ApiResult.Error -> res
        }
    }

    suspend fun fetchStoragePools(
        server: ServerProfile,
        project: String = "default"
    ): ApiResult<List<IncusStoragePool>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(
            server,
            "/1.0/storage-pools?project=$encodedProject&recursion=1"
        )
    }

    suspend fun fetchStoragePoolVolumes(
        server: ServerProfile,
        poolName: String,
        project: String = "default"
    ): ApiResult<List<IncusStorageVolume>> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        return executeJsonGet(
            server,
            "/1.0/storage-pools/$encodedPool/volumes?project=$encodedProject&recursion=1"
        )
    }

    suspend fun fetchNetworks(
        server: ServerProfile,
        project: String = "default"
    ): ApiResult<List<IncusNetwork>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(
            server,
            "/1.0/networks?project=$encodedProject&recursion=1"
        )
    }

    suspend fun fetchNetworkLeases(
        server: ServerProfile,
        networkName: String,
        project: String = "default"
    ): ApiResult<List<IncusNetworkLease>> {
        val encodedProject = encodeSegment(project)
        val encodedNet = encodeSegment(networkName)
        return executeJsonGet(
            server,
            "/1.0/networks/$encodedNet/leases?project=$encodedProject"
        )
    }

    suspend fun createStorageVolume(
        server: ServerProfile,
        poolName: String,
        project: String,
        volumeName: String,
        type: String = "custom",
        contentType: String = "filesystem",
        size: String? = null,
        description: String = ""
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedType = encodeSegment(type)
        val config = mutableMapOf<String, String>()
        if (!size.isNullOrBlank()) config["size"] = size.trim()

        val payload = json.encodeToString(
            IncusStorageVolumeCreatePost(
                name = volumeName.trim(),
                type = type,
                contentType = contentType,
                description = description.trim(),
                config = config
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/volumes/$encodedType?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateStorageVolume(
        server: ServerProfile,
        poolName: String,
        project: String,
        volumeName: String,
        type: String = "custom",
        size: String? = null,
        description: String = ""
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedType = encodeSegment(type)
        val encodedVol = encodeSegment(volumeName)
        val config = mutableMapOf<String, String>()
        if (!size.isNullOrBlank()) config["size"] = size.trim()

        val payload = json.encodeToString(
            IncusStorageVolumePut(
                description = description.trim(),
                config = config
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/volumes/$encodedType/$encodedVol?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteStorageVolume(
        server: ServerProfile,
        poolName: String,
        project: String,
        volumeName: String,
        type: String = "custom"
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedType = encodeSegment(type)
        val encodedVol = encodeSegment(volumeName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/volumes/$encodedType/$encodedVol?project=$encodedProject",
            body = null
        )
    }

    suspend fun createNetwork(
        server: ServerProfile,
        project: String,
        networkName: String,
        type: String = "bridge",
        description: String = "",
        ipv4Address: String? = null,
        ipv4Nat: Boolean = true,
        ipv6Address: String? = null,
        ipv6Nat: Boolean = false
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val config = mutableMapOf<String, String>()
        if (!ipv4Address.isNullOrBlank()) config["ipv4.address"] = ipv4Address.trim()
        if (ipv4Nat) config["ipv4.nat"] = "true" else config["ipv4.nat"] = "false"
        if (!ipv6Address.isNullOrBlank()) config["ipv6.address"] = ipv6Address.trim()
        if (ipv6Nat) config["ipv6.nat"] = "true" else config["ipv6.nat"] = "false"

        val payload = json.encodeToString(
            IncusNetworkCreatePost(
                name = networkName.trim(),
                type = type,
                description = description.trim(),
                config = config
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/networks?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateNetwork(
        server: ServerProfile,
        project: String,
        networkName: String,
        description: String = "",
        ipv4Address: String? = null,
        ipv4Nat: Boolean = true,
        ipv6Address: String? = null,
        ipv6Nat: Boolean = false,
        extraConfig: Map<String, String> = emptyMap()
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedNet = encodeSegment(networkName)
        val config = extraConfig.toMutableMap()
        if (!ipv4Address.isNullOrBlank()) config["ipv4.address"] = ipv4Address.trim()
        config["ipv4.nat"] = if (ipv4Nat) "true" else "false"
        if (!ipv6Address.isNullOrBlank()) config["ipv6.address"] = ipv6Address.trim()
        config["ipv6.nat"] = if (ipv6Nat) "true" else "false"

        val payload = json.encodeToString(
            IncusNetworkPut(
                description = description.trim(),
                config = config
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/networks/$encodedNet?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteNetwork(
        server: ServerProfile,
        project: String,
        networkName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedNet = encodeSegment(networkName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/networks/$encodedNet?project=$encodedProject",
            body = null
        )
    }

    suspend fun fetchNetworkAcls(
        server: ServerProfile,
        project: String = "default"
    ): ApiResult<List<IncusNetworkAcl>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(server, "/1.0/network-acls?project=$encodedProject&recursion=1")
    }

    suspend fun createNetworkAcl(
        server: ServerProfile,
        project: String,
        acl: IncusNetworkAclPost
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val payload = json.encodeToString(acl)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/network-acls?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateNetworkAcl(
        server: ServerProfile,
        project: String,
        name: String,
        acl: IncusNetworkAclPut
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(acl)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/network-acls/$encodedName?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteNetworkAcl(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/network-acls/$encodedName?project=$encodedProject",
            body = null
        )
    }

    suspend fun fetchNetworkAllocations(
        server: ServerProfile,
        project: String = "default"
    ): ApiResult<List<IncusNetworkAllocation>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(server, "/1.0/network-allocations?project=$encodedProject&recursion=1")
    }

    suspend fun createStoragePool(
        server: ServerProfile,
        project: String,
        name: String,
        driver: String = "dir",
        source: String? = null,
        size: String? = null,
        description: String = ""
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val config = mutableMapOf<String, String>()
        if (!source.isNullOrBlank()) config["source"] = source.trim()
        if (!size.isNullOrBlank()) config["size"] = size.trim()

        val payload = json.encodeToString(
            IncusStoragePoolCreatePost(
                name = name.trim(),
                driver = driver.trim(),
                description = description.trim(),
                config = config
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/storage-pools?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateStoragePool(
        server: ServerProfile,
        poolName: String,
        description: String,
        config: Map<String, String>
    ): ApiResult<Unit> {
        val encodedPool = encodeSegment(poolName)
        val payload = json.encodeToString(
            IncusStoragePoolPut(
                description = description.trim(),
                config = config
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/storage-pools/$encodedPool",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteStoragePool(
        server: ServerProfile,
        poolName: String
    ): ApiResult<Unit> {
        val encodedPool = encodeSegment(poolName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/storage-pools/$encodedPool",
            body = null
        )
    }

    suspend fun renameStorageVolume(
        server: ServerProfile,
        poolName: String,
        project: String,
        type: String,
        oldName: String,
        newName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedType = encodeSegment(type)
        val encodedVol = encodeSegment(oldName)
        val payload = json.encodeToString(IncusRenamePost(name = newName.trim()))
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/volumes/$encodedType/$encodedVol?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun uploadIsoVolume(
        server: ServerProfile,
        poolName: String,
        project: String,
        isoName: String,
        contentLength: Long,
        openStream: () -> InputStream?
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val baseClient = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val uploadClient = baseClient.newBuilder()
            .writeTimeout(10, TimeUnit.MINUTES)
            .readTimeout(10, TimeUnit.MINUTES)
            .build()
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val url = "${server.baseUrl.trimEnd('/')}/1.0/storage-pools/$encodedPool/volumes/custom?project=$encodedProject"
        val body = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength(): Long = contentLength
            override fun writeTo(sink: BufferedSink) {
                val stream = openStream() ?: throw IllegalStateException("No se pudo abrir el archivo ISO")
                stream.use { input ->
                    sink.writeAll(input.source())
                }
            }
        }
        val request = Request.Builder()
            .url(url)
            .header("X-Incus-name", isoName.trim())
            .header("X-Incus-type", "iso")
            .post(body)
            .build()

        try {
            val operationPath: String? = uploadClient.newCall(request).execute().use { response ->
                val respBody = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(respBody) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                val parsed = runCatching {
                    json.decodeFromString<IncusResponse<JsonElement>>(respBody)
                }.getOrNull()
                if (parsed != null && parsed.type == "async" && parsed.operation.isNotBlank()) {
                    parsed.operation
                } else {
                    null
                }
            }
            if (operationPath != null) {
                when (val waitRes = waitForOperation(server, operationPath, timeoutSeconds = 300)) {
                    is ApiResult.Success -> ApiResult.Success(Unit)
                    is ApiResult.TrustError -> waitRes
                    is ApiResult.Error -> waitRes
                }
            } else {
                ApiResult.Success(Unit)
            }
        } catch (t: Throwable) {
            mapThrowable(t, "Error al subir ISO")
        }
    }

    suspend fun fetchStorageBuckets(
        server: ServerProfile,
        poolName: String,
        project: String = "default"
    ): ApiResult<List<IncusStorageBucket>> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        return when (
            val res = executeJsonGet<List<IncusStorageBucket>>(
                server,
                "/1.0/storage-pools/$encodedPool/buckets?project=$encodedProject&recursion=1"
            )
        ) {
            is ApiResult.Success -> ApiResult.Success(res.data.map { it.copy(pool = poolName) })
            is ApiResult.TrustError -> res
            is ApiResult.Error -> res
        }
    }

    suspend fun createStorageBucket(
        server: ServerProfile,
        poolName: String,
        project: String,
        name: String,
        description: String = "",
        config: Map<String, String> = emptyMap()
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val payload = json.encodeToString(
            IncusStorageBucketPost(name = name.trim(), description = description.trim(), config = config)
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/buckets?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateStorageBucket(
        server: ServerProfile,
        poolName: String,
        project: String,
        bucketName: String,
        description: String,
        config: Map<String, String>
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedBucket = encodeSegment(bucketName)
        val payload = json.encodeToString(
            IncusStorageBucketPut(description = description.trim(), config = config)
        )
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/buckets/$encodedBucket?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteStorageBucket(
        server: ServerProfile,
        poolName: String,
        project: String,
        bucketName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedBucket = encodeSegment(bucketName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/buckets/$encodedBucket?project=$encodedProject",
            body = null
        )
    }

    suspend fun fetchStorageBucketKeys(
        server: ServerProfile,
        poolName: String,
        project: String,
        bucketName: String
    ): ApiResult<List<IncusStorageBucketKey>> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedBucket = encodeSegment(bucketName)
        return executeJsonGet(
            server,
            "/1.0/storage-pools/$encodedPool/buckets/$encodedBucket/keys?project=$encodedProject&recursion=1"
        )
    }

    suspend fun createStorageBucketKey(
        server: ServerProfile,
        poolName: String,
        project: String,
        bucketName: String,
        keyName: String,
        role: String,
        description: String
    ): ApiResult<IncusStorageBucketKey> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedBucket = encodeSegment(bucketName)
        val url = "${server.baseUrl.trimEnd('/')}/1.0/storage-pools/$encodedPool/buckets/$encodedBucket/keys?project=$encodedProject"
        val payload = json.encodeToString(
            IncusStorageBucketKeyPost(name = keyName.trim(), role = role, description = description.trim())
        )
        val request = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(jsonMediaType))
            .build()
        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    return@withContext ApiResult.Error(parseIncusError(body) ?: "HTTP ${response.code}")
                }
                val parsed = json.decodeFromString<IncusResponse<IncusStorageBucketKey>>(body)
                val key = parsed.metadata
                    ?: return@withContext ApiResult.Error("Clave creada pero sin metadatos")
                ApiResult.Success(key)
            }
        } catch (t: Throwable) {
            mapThrowable(t, "Error al crear clave de bucket")
        }
    }

    suspend fun deleteStorageBucketKey(
        server: ServerProfile,
        poolName: String,
        project: String,
        bucketName: String,
        keyName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedPool = encodeSegment(poolName)
        val encodedBucket = encodeSegment(bucketName)
        val encodedKey = encodeSegment(keyName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/storage-pools/$encodedPool/buckets/$encodedBucket/keys/$encodedKey?project=$encodedProject",
            body = null
        )
    }

    suspend fun createInstance(
        server: ServerProfile,
        project: String,
        payloadObj: IncusInstanceCreatePost
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val payload = json.encodeToString(payloadObj)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/instances?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateInstance(
        server: ServerProfile,
        project: String,
        name: String,
        payloadObj: IncusInstancePut
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(payloadObj)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/instances/$encodedName?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun renameInstance(
        server: ServerProfile,
        project: String,
        oldName: String,
        newName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(oldName)
        val payload = json.encodeToString(IncusRenamePost(name = newName.trim()))
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/instances/$encodedName?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteInstance(
        server: ServerProfile,
        project: String,
        name: String,
        force: Boolean = false
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val forceParam = if (force) "&force=1" else ""
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/instances/$encodedName?project=$encodedProject$forceParam",
            body = null
        )
    }

    suspend fun fetchProfiles(
        server: ServerProfile,
        project: String = "default"
    ): ApiResult<List<IncusProfile>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(
            server,
            "/1.0/profiles?project=$encodedProject&recursion=1"
        )
    }

    suspend fun createProfile(
        server: ServerProfile,
        project: String,
        profile: IncusProfilePost
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val payload = json.encodeToString(profile)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/profiles?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateProfile(
        server: ServerProfile,
        project: String,
        name: String,
        profile: IncusProfilePut
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(profile)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/profiles/$encodedName?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun renameProfile(
        server: ServerProfile,
        project: String,
        oldName: String,
        newName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(oldName)
        val payload = json.encodeToString(IncusRenamePost(name = newName.trim()))
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/profiles/$encodedName?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteProfile(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/profiles/$encodedName?project=$encodedProject",
            body = null
        )
    }

    suspend fun fetchImages(
        server: ServerProfile,
        project: String = "default"
    ): ApiResult<List<IncusImage>> {
        val encodedProject = encodeSegment(project)
        return executeJsonGet(
            server,
            "/1.0/images?project=$encodedProject&recursion=1"
        )
    }

    suspend fun updateImage(
        server: ServerProfile,
        project: String,
        fingerprint: String,
        imagePut: IncusImagePut
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedFp = encodeSegment(fingerprint)
        val payload = json.encodeToString(imagePut)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/images/$encodedFp?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteImage(
        server: ServerProfile,
        project: String,
        fingerprint: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedFp = encodeSegment(fingerprint)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/images/$encodedFp?project=$encodedProject",
            body = null
        )
    }

    suspend fun createImageAlias(
        server: ServerProfile,
        project: String,
        fingerprint: String,
        aliasName: String,
        description: String = ""
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val payload = json.encodeToString(
            IncusImageAliasPost(
                name = aliasName.trim(),
                target = fingerprint,
                description = description.trim()
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/images/aliases?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteImageAlias(
        server: ServerProfile,
        project: String,
        aliasName: String
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val encodedAlias = encodeSegment(aliasName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/images/aliases/$encodedAlias?project=$encodedProject",
            body = null
        )
    }

    suspend fun pullRemoteImage(
        server: ServerProfile,
        project: String,
        remoteServer: String,
        protocol: String = "simplestreams",
        alias: String,
        autoUpdate: Boolean = true,
        public: Boolean = false
    ): ApiResult<Unit> {
        val encodedProject = encodeSegment(project)
        val payload = json.encodeToString(
            IncusImageCreatePost(
                autoUpdate = autoUpdate,
                public = public,
                source = IncusImagePullSource(
                    server = remoteServer.trim(),
                    protocol = protocol,
                    alias = alias.trim()
                )
            )
        )
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/images?project=$encodedProject",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun createProject(
        server: ServerProfile,
        project: IncusProjectPost
    ): ApiResult<Unit> {
        val payload = json.encodeToString(project)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/projects",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateProject(
        server: ServerProfile,
        projectName: String,
        projectPut: IncusProjectPut
    ): ApiResult<Unit> {
        val encodedName = encodeSegment(projectName)
        val payload = json.encodeToString(projectPut)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/projects/$encodedName",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteProject(
        server: ServerProfile,
        projectName: String
    ): ApiResult<Unit> {
        val encodedName = encodeSegment(projectName)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/projects/$encodedName",
            body = null
        )
    }

    suspend fun fetchProjectState(
        server: ServerProfile,
        projectName: String
    ): ApiResult<IncusProjectState> {
        val encodedName = encodeSegment(projectName)
        return executeJsonGet(server, "/1.0/projects/$encodedName/state")
    }

    suspend fun fetchClusterMembers(
        server: ServerProfile
    ): ApiResult<List<IncusClusterMember>> {
        return executeJsonGet(
            server,
            "/1.0/cluster/members?recursion=1"
        )
    }

    suspend fun updateClusterMember(
        server: ServerProfile,
        memberName: String,
        memberPut: IncusClusterMemberPut
    ): ApiResult<Unit> {
        val encodedName = encodeSegment(memberName)
        val payload = json.encodeToString(memberPut)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/cluster/members/$encodedName",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun postClusterMemberState(
        server: ServerProfile,
        memberName: String,
        action: String,
        mode: String = ""
    ): ApiResult<Unit> {
        val encodedName = encodeSegment(memberName)
        val payload = json.encodeToString(IncusClusterMemberStatePost(action = action, mode = mode))
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/cluster/members/$encodedName/state",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun fetchClusterGroups(
        server: ServerProfile
    ): ApiResult<List<IncusClusterGroup>> {
        return executeJsonGet(server, "/1.0/cluster/groups?recursion=1")
    }

    suspend fun createClusterGroup(
        server: ServerProfile,
        group: IncusClusterGroupPost
    ): ApiResult<Unit> {
        val payload = json.encodeToString(group)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/cluster/groups",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateClusterGroup(
        server: ServerProfile,
        name: String,
        group: IncusClusterGroupPut
    ): ApiResult<Unit> {
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(group)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/cluster/groups/$encodedName",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteClusterGroup(
        server: ServerProfile,
        name: String
    ): ApiResult<Unit> {
        val encodedName = encodeSegment(name)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/cluster/groups/$encodedName",
            body = null
        )
    }

    suspend fun cancelOperation(
        server: ServerProfile,
        operationId: String
    ): ApiResult<Unit> {
        val encodedId = encodeSegment(operationId)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/operations/$encodedId",
            body = null
        )
    }

    suspend fun fetchWarnings(
        server: ServerProfile
    ): ApiResult<List<IncusWarning>> {
        return executeJsonGet(
            server,
            "/1.0/warnings?recursion=1"
        )
    }

    suspend fun updateWarningStatus(
        server: ServerProfile,
        uuid: String,
        status: String
    ): ApiResult<Unit> {
        val encodedUuid = encodeSegment(uuid)
        val payload = json.encodeToString(IncusWarningPut(status = status))
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/warnings/$encodedUuid",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteWarning(
        server: ServerProfile,
        uuid: String
    ): ApiResult<Unit> {
        val encodedUuid = encodeSegment(uuid)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/warnings/$encodedUuid",
            body = null
        )
    }

    suspend fun fetchCertificates(
        server: ServerProfile
    ): ApiResult<List<IncusCertificate>> {
        return executeJsonGet(server, "/1.0/certificates?recursion=1")
    }

    suspend fun updateCertificate(
        server: ServerProfile,
        fingerprint: String,
        certPut: IncusCertificatePut
    ): ApiResult<Unit> {
        val encodedFp = encodeSegment(fingerprint)
        val payload = json.encodeToString(certPut)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/certificates/$encodedFp",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteCertificate(
        server: ServerProfile,
        fingerprint: String
    ): ApiResult<Unit> {
        val encodedFp = encodeSegment(fingerprint)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/certificates/$encodedFp",
            body = null
        )
    }

    suspend fun fetchAuthIdentities(
        server: ServerProfile
    ): ApiResult<List<IncusAuthIdentity>> {
        return executeJsonGet(server, "/1.0/auth/identities?recursion=1")
    }

    suspend fun deleteAuthIdentity(
        server: ServerProfile,
        method: String,
        id: String
    ): ApiResult<Unit> {
        val encMethod = encodeSegment(method)
        val encId = encodeSegment(id)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/auth/identities/$encMethod/$encId",
            body = null
        )
    }

    suspend fun fetchAuthGroups(
        server: ServerProfile
    ): ApiResult<List<IncusAuthGroup>> {
        return executeJsonGet(server, "/1.0/auth/groups?recursion=1")
    }

    suspend fun createAuthGroup(
        server: ServerProfile,
        group: IncusAuthGroupPost
    ): ApiResult<Unit> {
        val payload = json.encodeToString(group)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/auth/groups",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateAuthGroup(
        server: ServerProfile,
        name: String,
        group: IncusAuthGroupPut
    ): ApiResult<Unit> {
        val encName = encodeSegment(name)
        val payload = json.encodeToString(group)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/auth/groups/$encName",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteAuthGroup(
        server: ServerProfile,
        name: String
    ): ApiResult<Unit> {
        val encName = encodeSegment(name)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/auth/groups/$encName",
            body = null
        )
    }

    suspend fun fetchIdpGroups(
        server: ServerProfile
    ): ApiResult<List<IncusIdpGroup>> {
        return executeJsonGet(server, "/1.0/auth/identity-provider-groups?recursion=1")
    }

    suspend fun createIdpGroup(
        server: ServerProfile,
        group: IncusIdpGroupPost
    ): ApiResult<Unit> {
        val payload = json.encodeToString(group)
        return executeAsyncMutation(
            server = server,
            method = "POST",
            pathAndQuery = "/1.0/auth/identity-provider-groups",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun updateIdpGroup(
        server: ServerProfile,
        name: String,
        group: IncusIdpGroupPut
    ): ApiResult<Unit> {
        val encName = encodeSegment(name)
        val payload = json.encodeToString(group)
        return executeAsyncMutation(
            server = server,
            method = "PUT",
            pathAndQuery = "/1.0/auth/identity-provider-groups/$encName",
            body = payload.toRequestBody(jsonMediaType)
        )
    }

    suspend fun deleteIdpGroup(
        server: ServerProfile,
        name: String
    ): ApiResult<Unit> {
        val encName = encodeSegment(name)
        return executeAsyncMutation(
            server = server,
            method = "DELETE",
            pathAndQuery = "/1.0/auth/identity-provider-groups/$encName",
            body = null
        )
    }

    suspend fun updateServerConfig(
        server: ServerProfile,
        config: Map<String, String>
    ): ApiResult<Unit> {
        val payload = json.encodeToString(IncusServerConfigPatch(config = config))
        return executeAsyncMutation(
            server = server,
            method = "PATCH",
            pathAndQuery = "/1.0",
            body = payload.toRequestBody(jsonMediaType)
        )
    }



    fun openEventsWebSocket(
        server: ServerProfile,
        listener: WebSocketListener
    ): WebSocket {
        val baseClient = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val wsClient = baseClient.newBuilder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build()
        val url = "${server.baseUrl.trimEnd('/')}/1.0/events?type=operation,lifecycle&all-projects=true"
        val request = Request.Builder().url(url).build()
        return wsClient.newWebSocket(request, listener)
    }

    suspend fun startExecSession(
        server: ServerProfile,
        project: String,
        name: String,
        command: List<String>,
        width: Int = 80,
        height: Int = 24
    ): ApiResult<IncusWebsocketSessionInfo> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(
            IncusInstanceExecPost(
                command = command,
                waitForWebsocket = true,
                interactive = true,
                environment = mapOf("TERM" to "xterm-256color"),
                width = width,
                height = height
            )
        )
        return createWebsocketOperation(
            server = server,
            pathAndQuery = "/1.0/instances/$encodedName/exec?project=$encodedProject",
            payloadJson = payload
        )
    }

    suspend fun startConsoleSession(
        server: ServerProfile,
        project: String,
        name: String,
        type: String,
        width: Int = 80,
        height: Int = 24,
        force: Boolean = true
    ): ApiResult<IncusWebsocketSessionInfo> {
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val payload = json.encodeToString(
            IncusInstanceConsolePost(
                type = type,
                width = if (type == "vga") 0 else width,
                height = if (type == "vga") 0 else height,
                force = force
            )
        )
        return createWebsocketOperation(
            server = server,
            pathAndQuery = "/1.0/instances/$encodedName/console?project=$encodedProject",
            payloadJson = payload
        )
    }

    fun openOperationWebSocket(
        server: ServerProfile,
        operationId: String,
        secret: String,
        listener: WebSocketListener
    ): WebSocket {
        val baseClient = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val wsClient = baseClient.newBuilder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
        val url = "${server.baseUrl.trimEnd('/')}/1.0/operations/${encodeSegment(operationId)}/websocket?secret=${encodeSegment(secret)}"
        val request = Request.Builder().url(url).build()
        return wsClient.newWebSocket(request, listener)
    }

    suspend fun fetchVgaScreenshot(
        server: ServerProfile,
        project: String,
        name: String
    ): ApiResult<ByteArray> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val encodedProject = encodeSegment(project)
        val encodedName = encodeSegment(name)
        val url = "${server.baseUrl.trimEnd('/')}/1.0/instances/$encodedName/console?type=vga&project=$encodedProject"
        val request = Request.Builder().url(url).get().build()

        try {
            client.newCall(request).execute().use { response ->
                val bytes = response.body.bytes()
                if (!response.isSuccessful) {
                    val err = parseIncusError(bytes.decodeToString()) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                ApiResult.Success(bytes)
            }
        } catch (t: Throwable) {
            mapThrowable(t, "Error al obtener captura VGA")
        }
    }

    private suspend fun createWebsocketOperation(
        server: ServerProfile,
        pathAndQuery: String,
        payloadJson: String
    ): ApiResult<IncusWebsocketSessionInfo> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val url = "${server.baseUrl.trimEnd('/')}$pathAndQuery"
        val request = Request.Builder()
            .url(url)
            .post(payloadJson.toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                val parsed = json.decodeFromString<IncusResponse<IncusOperation>>(body)
                val op = parsed.metadata
                    ?: return@withContext ApiResult.Error("Respuesta vacía al abrir sesión interactiva")
                val opId = op.id.ifBlank {
                    parsed.operation.substringAfterLast('/').substringBefore('?')
                }
                val fdsObj = op.metadata?.get("fds")?.jsonObject
                val dataSecret = fdsObj?.get("0")?.jsonPrimitive?.contentOrNull
                val controlSecret = fdsObj?.get("control")?.jsonPrimitive?.contentOrNull

                if (opId.isBlank() || dataSecret.isNullOrBlank()) {
                    return@withContext ApiResult.Error("Incus no devolvió credenciales WebSocket válidas")
                }
                ApiResult.Success(
                    IncusWebsocketSessionInfo(
                        operationId = opId,
                        dataSecret = dataSecret,
                        controlSecret = controlSecret
                    )
                )
            }
        } catch (t: Throwable) {
            Log.e(TAG, "POST $pathAndQuery failed", t)
            mapThrowable(t, "Error iniciando sesión WebSocket")
        }
    }

    private suspend inline fun <reified T> executeJsonGet(
        server: ServerProfile,
        pathAndQuery: String,
        emptyMessage: String = "Respuesta vacía de Incus"
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val url = "${server.baseUrl.trimEnd('/')}$pathAndQuery"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                val parsed = json.decodeFromString<IncusResponse<T>>(body)
                val metadata = parsed.metadata
                    ?: return@withContext ApiResult.Error(emptyMessage)
                ApiResult.Success(metadata)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "GET $pathAndQuery failed", t)
            mapThrowable(t, "Error de conexión")
        }
    }

    private suspend fun executeAsyncMutation(
        server: ServerProfile,
        method: String,
        pathAndQuery: String,
        body: RequestBody?
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val client = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val url = "${server.baseUrl.trimEnd('/')}$pathAndQuery"
        val request = Request.Builder()
            .url(url)
            .method(method, body)
            .build()

        try {
            val operationPath: String? = client.newCall(request).execute().use { response ->
                val respBody = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(respBody) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                val parsed = runCatching {
                    json.decodeFromString<IncusResponse<JsonElement>>(respBody)
                }.getOrNull()

                if (parsed != null && parsed.type == "async" && parsed.operation.isNotBlank()) {
                    parsed.operation
                } else {
                    null
                }
            }

            if (operationPath != null) {
                when (val waitResult = waitForOperation(server, operationPath)) {
                    is ApiResult.Success -> ApiResult.Success(Unit)
                    is ApiResult.TrustError -> waitResult
                    is ApiResult.Error -> waitResult
                }
            } else {
                ApiResult.Success(Unit)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "$method $pathAndQuery failed", t)
            mapThrowable(t, "Error al ejecutar operación")
        }
    }

    suspend fun waitForOperation(
        server: ServerProfile,
        operationPath: String,
        timeoutSeconds: Int = 60
    ): ApiResult<IncusOperation> = withContext(Dispatchers.IO) {
        val baseClient = clientFactory.createClient(server.serverFingerprintSha256, server.certAlias)
        val waitClient = baseClient.newBuilder()
            .readTimeout((timeoutSeconds + 15).toLong(), TimeUnit.SECONDS)
            .build()

        val waitUrl = buildOperationWaitUrl(server.baseUrl, operationPath, timeoutSeconds)
        val request = Request.Builder()
            .url(waitUrl)
            .get()
            .build()

        try {
            waitClient.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val err = parseIncusError(body) ?: "HTTP ${response.code}"
                    return@withContext ApiResult.Error(err)
                }
                val parsed = json.decodeFromString<IncusResponse<IncusOperation>>(body)
                val op = parsed.metadata
                    ?: return@withContext ApiResult.Error("Respuesta vacía de operación")
                if (op.err.isNotBlank() || (op.statusCode != 0 && op.statusCode != 200)) {
                    val msg = op.err.ifBlank { "Operación fallida (${op.status}: ${op.statusCode})" }
                    return@withContext ApiResult.Error(msg)
                }
                ApiResult.Success(op)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "waitForOperation $operationPath failed", t)
            mapThrowable(t, "Error esperando operación")
        }
    }

    private fun buildOperationWaitUrl(
        baseUrl: String,
        operationPath: String,
        timeoutSeconds: Int
    ): String {
        val cleanBase = baseUrl.trimEnd('/')
        val cleanOp = operationPath.trim()
        val rawPath = cleanOp.substringBefore('?')
        val query = cleanOp.substringAfter('?', missingDelimiterValue = "")
        val basePath = if (rawPath.startsWith("http://") || rawPath.startsWith("https://")) {
            rawPath.trimEnd('/')
        } else {
            val rel = if (rawPath.startsWith("/")) rawPath else "/$rawPath"
            "$cleanBase${rel.trimEnd('/')}"
        }
        val waitBase = if (basePath.endsWith("/wait")) basePath else "$basePath/wait"
        return if (query.isBlank()) {
            "$waitBase?timeout=$timeoutSeconds"
        } else {
            "$waitBase?$query&timeout=$timeoutSeconds"
        }
    }

    private fun mapThrowable(t: Throwable, fallback: String): ApiResult<Nothing> {
        val trustEx = t.findServerTrustException()
        return if (trustEx != null) {
            ApiResult.TrustError(trustEx.certInfo, trustEx.isMismatch)
        } else {
            ApiResult.Error(t.localizedMessage ?: fallback)
        }
    }

    private fun parseIncusError(body: String): String? {
        if (body.isBlank()) return null
        return runCatching {
            val generic = json.decodeFromString<IncusResponse<JsonElement>>(body)
            generic.error.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun encodeSegment(value: String): String {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }

    companion object {
        private const val TAG = "IncusApiClient"
    }
}
