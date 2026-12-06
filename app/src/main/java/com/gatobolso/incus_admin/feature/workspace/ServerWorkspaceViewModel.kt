package com.gatobolso.incus_admin.feature.workspace

import android.app.Application
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gatobolso.incus_admin.R
import com.gatobolso.incus_admin.core.AppContainer
import com.gatobolso.incus_admin.core.model.ServerProfile
import com.gatobolso.incus_admin.core.network.ApiResult
import com.gatobolso.incus_admin.core.network.EventsConnectionState
import com.gatobolso.incus_admin.core.network.IncusAuthGroup
import com.gatobolso.incus_admin.core.network.IncusAuthGroupPost
import com.gatobolso.incus_admin.core.network.IncusAuthGroupPut
import com.gatobolso.incus_admin.core.network.IncusAuthIdentity
import com.gatobolso.incus_admin.core.network.IncusCertificate
import com.gatobolso.incus_admin.core.network.IncusCertificatePut
import com.gatobolso.incus_admin.core.network.IncusClusterGroup
import com.gatobolso.incus_admin.core.network.IncusClusterGroupPost
import com.gatobolso.incus_admin.core.network.IncusClusterGroupPut
import com.gatobolso.incus_admin.core.network.IncusClusterMember
import com.gatobolso.incus_admin.core.network.IncusClusterMemberPut
import com.gatobolso.incus_admin.core.network.IncusEventMessage
import com.gatobolso.incus_admin.core.network.IncusIdpGroup
import com.gatobolso.incus_admin.core.network.IncusIdpGroupPost
import com.gatobolso.incus_admin.core.network.IncusIdpGroupPut
import com.gatobolso.incus_admin.core.network.IncusImage
import com.gatobolso.incus_admin.core.network.IncusImagePut
import com.gatobolso.incus_admin.core.network.IncusInstance
import com.gatobolso.incus_admin.core.network.IncusInstanceCreatePost
import com.gatobolso.incus_admin.core.network.IncusInstanceSource
import com.gatobolso.incus_admin.core.network.IncusNetwork
import com.gatobolso.incus_admin.core.network.IncusNetworkAcl
import com.gatobolso.incus_admin.core.network.IncusNetworkAclPost
import com.gatobolso.incus_admin.core.network.IncusNetworkAclPut
import com.gatobolso.incus_admin.core.network.IncusNetworkAclRule
import com.gatobolso.incus_admin.core.network.IncusNetworkAllocation
import com.gatobolso.incus_admin.core.network.IncusNetworkLease
import com.gatobolso.incus_admin.core.network.IncusOperation
import com.gatobolso.incus_admin.core.network.IncusProfile
import com.gatobolso.incus_admin.core.network.IncusProfilePost
import com.gatobolso.incus_admin.core.network.IncusProfilePut
import com.gatobolso.incus_admin.core.network.IncusProject
import com.gatobolso.incus_admin.core.network.IncusProjectPost
import com.gatobolso.incus_admin.core.network.IncusProjectPut
import com.gatobolso.incus_admin.core.network.IncusProjectState
import com.gatobolso.incus_admin.core.network.IncusServerInfo
import com.gatobolso.incus_admin.core.network.IncusStorageBucket
import com.gatobolso.incus_admin.core.network.IncusStorageBucketKey
import com.gatobolso.incus_admin.core.network.IncusStoragePool
import com.gatobolso.incus_admin.core.network.IncusStorageVolume
import com.gatobolso.incus_admin.core.network.IncusWarning
import com.gatobolso.incus_admin.core.network.InstanceMetrics
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import java.io.InputStream

enum class WorkspaceTab(
    val label: String,
    @param:DrawableRes val iconRes: Int
) {
    OVERVIEW("Resumen", R.drawable.ic_incus_nav_overview),
    INSTANCES("Instancias", R.drawable.ic_incus_nav_instances),
    PROFILES("Perfiles", R.drawable.ic_incus_nav_profiles),
    NETWORKS("Redes", R.drawable.ic_incus_nav_network),
    NETWORK_ACLS("ACLs", R.drawable.ic_incus_nav_network),
    NETWORK_IPAM("IPAM", R.drawable.ic_incus_nav_network),
    STORAGE_POOLS("Pools", R.drawable.ic_incus_nav_storage),
    STORAGE_VOLUMES("Volúmenes", R.drawable.ic_incus_nav_storage),
    STORAGE_BUCKETS("Buckets", R.drawable.ic_incus_nav_storage),
    STORAGE_CUSTOM_ISOS("ISOs personalizadas", R.drawable.ic_incus_nav_storage),
    IMAGES("Imágenes locales", R.drawable.ic_incus_nav_images),
    PROJECT_CONFIG("Configuración", R.drawable.ic_incus_nav_config),
    PROJECT_USAGE("Uso", R.drawable.ic_incus_nav_usage),
    CLUSTER_MEMBERS("Miembros", R.drawable.ic_incus_nav_clustering),
    CLUSTER_GROUPS("Grupos de clúster", R.drawable.ic_incus_nav_clustering),
    OPERATIONS("Operaciones", R.drawable.ic_incus_nav_operations),
    WARNINGS("Advertencias", R.drawable.ic_incus_nav_warnings),
    PERMISSIONS_IDENTITIES("Identidades", R.drawable.ic_incus_nav_permissions),
    PERMISSIONS_GROUPS("Grupos de auth", R.drawable.ic_incus_nav_permissions),
    PERMISSIONS_IDP_GROUPS("Grupos IDP", R.drawable.ic_incus_nav_permissions),
    SERVER_SETTINGS("Ajustes", R.drawable.ic_incus_nav_settings)
}

enum class InstanceFilter(val label: String) {
    ALL("Todas"),
    VMS("VMs"),
    CONTAINERS("Contenedores"),
    RUNNING("Activas"),
    STOPPED("Detenidas")
}

data class ServerWorkspaceUiState(
    val server: ServerProfile? = null,
    val serverInfo: IncusServerInfo? = null,
    val projects: List<IncusProject> = emptyList(),
    val selectedProject: String = "default",
    val projectState: IncusProjectState? = null,
    val instances: List<IncusInstance> = emptyList(),
    val instanceMetrics: Map<String, InstanceMetrics> = emptyMap(),
    val storagePools: List<IncusStoragePool> = emptyList(),
    val storageVolumes: Map<String, List<IncusStorageVolume>> = emptyMap(),
    val storageBuckets: List<IncusStorageBucket> = emptyList(),
    val bucketKeys: Map<String, List<IncusStorageBucketKey>> = emptyMap(),
    val networks: List<IncusNetwork> = emptyList(),
    val networkLeases: Map<String, List<IncusNetworkLease>> = emptyMap(),
    val networkAcls: List<IncusNetworkAcl> = emptyList(),
    val networkAllocations: List<IncusNetworkAllocation> = emptyList(),
    val profiles: List<IncusProfile> = emptyList(),
    val images: List<IncusImage> = emptyList(),
    val clusterMembers: List<IncusClusterMember> = emptyList(),
    val clusterGroups: List<IncusClusterGroup> = emptyList(),
    val warnings: List<IncusWarning> = emptyList(),
    val operations: List<IncusOperation> = emptyList(),
    val certificates: List<IncusCertificate> = emptyList(),
    val authIdentities: List<IncusAuthIdentity> = emptyList(),
    val authGroups: List<IncusAuthGroup> = emptyList(),
    val idpGroups: List<IncusIdpGroup> = emptyList(),
    val hasAccessManagement: Boolean = false,
    val recentEvents: List<IncusEventMessage> = emptyList(),
    val eventsState: EventsConnectionState = EventsConnectionState.DISCONNECTED,
    val selectedTab: WorkspaceTab = WorkspaceTab.OVERVIEW,
    val searchQuery: String = "",
    val selectedFilter: InstanceFilter = InstanceFilter.ALL,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val busyInstances: Set<String> = emptySet(),
    val errorMessage: String? = null,
    val snackbarMessage: String? = null
) {
    val filteredInstances: List<IncusInstance>
        get() {
            val q = searchQuery.trim().lowercase()
            return instances
                .filter { inst ->
                    val matchesFilter = when (selectedFilter) {
                        InstanceFilter.ALL -> true
                        InstanceFilter.VMS -> inst.isVm
                        InstanceFilter.CONTAINERS -> !inst.isVm
                        InstanceFilter.RUNNING -> inst.isRunning
                        InstanceFilter.STOPPED -> !inst.isRunning
                    }
                    val matchesSearch = q.isEmpty() ||
                        inst.name.lowercase().contains(q) ||
                        inst.description.lowercase().contains(q) ||
                        inst.location.lowercase().contains(q) ||
                        inst.primaryIps().any { it.lowercase().contains(q) }
                    matchesFilter && matchesSearch
                }
                .sortedWith(
                    compareByDescending<IncusInstance> { it.isRunning }
                        .thenBy { it.name.lowercase() }
                )
        }
}

class ServerWorkspaceViewModel(application: Application) : AndroidViewModel(application) {

    private val container = AppContainer.get(application)
    private val repository = container.serverRepository
    private val apiClient = container.apiClient
    private val eventsManager = container.eventsManager

    private val _uiState = MutableStateFlow(ServerWorkspaceUiState())
    val uiState: StateFlow<ServerWorkspaceUiState> = _uiState.asStateFlow()

    private var boundServerId: String? = null
    private var debouncedRefreshJob: Job? = null

    init {
        viewModelScope.launch {
            eventsManager.connectionState.collect { connState ->
                _uiState.update { it.copy(eventsState = connState) }
            }
        }
        viewModelScope.launch {
            eventsManager.recentEvents.collect { events ->
                _uiState.update { it.copy(recentEvents = events) }
            }
        }
        viewModelScope.launch {
            eventsManager.events.collect { event ->
                val state = _uiState.value
                if (state.server == null) return@collect
                if (event.project.isBlank() || event.project == state.selectedProject) {
                    scheduleLiveRefresh()
                }
            }
        }
    }

    fun bindServer(serverId: String) {
        if (boundServerId == serverId && _uiState.value.server != null) {
            return
        }
        boundServerId = serverId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val profile = repository.getServer(serverId)
            if (profile == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No se encontró el servidor guardado."
                    )
                }
                return@launch
            }
            repository.setActiveServer(serverId)
            _uiState.update {
                it.copy(
                    server = profile,
                    selectedProject = profile.defaultProject.ifBlank { "default" }
                )
            }
            eventsManager.ensureConnected(profile)
            loadInitialData(profile)
        }
    }

    fun selectTab(tab: WorkspaceTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectFilter(filter: InstanceFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectProject(projectName: String) {
        val server = _uiState.value.server ?: return
        if (projectName == _uiState.value.selectedProject) return
        _uiState.update {
            it.copy(
                selectedProject = projectName,
                isRefreshing = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            refreshProjectData(server, projectName, showRefreshing = true)
        }
    }

    fun refresh(silent: Boolean = false) {
        val state = _uiState.value
        val server = state.server ?: return
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            }
            val infoRes = apiClient.fetchServerInfo(server)
            val projectsRes = apiClient.fetchProjects(server)
            _uiState.update { cur ->
                cur.copy(
                    serverInfo = (infoRes as? ApiResult.Success)?.data ?: cur.serverInfo,
                    projects = (projectsRes as? ApiResult.Success)?.data ?: cur.projects
                )
            }
            refreshProjectData(server, state.selectedProject, showRefreshing = !silent)
        }
    }

    fun reconnectEvents() {
        eventsManager.reconnectNow()
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun runMutation(
        successMessage: String,
        errorPrefix: String,
        reloadServerMeta: Boolean = false,
        block: suspend (ServerProfile, String) -> ApiResult<Unit>
    ) {
        val state = _uiState.value
        val server = state.server ?: return
        val project = state.selectedProject
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val result = block(server, project)
            _uiState.update { it.copy(isMutating = false) }
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = successMessage) }
                    if (reloadServerMeta) {
                        val infoRes = apiClient.fetchServerInfo(server)
                        val projectsRes = apiClient.fetchProjects(server)
                        _uiState.update { cur ->
                            cur.copy(
                                serverInfo = (infoRes as? ApiResult.Success)?.data ?: cur.serverInfo,
                                projects = (projectsRes as? ApiResult.Success)?.data ?: cur.projects
                            )
                        }
                    }
                    refreshProjectData(server, _uiState.value.selectedProject, showRefreshing = false)
                }
                is ApiResult.TrustError -> {
                    _uiState.update {
                        it.copy(errorMessage = "Huella TLS del servidor cambiada (${result.certInfo.formattedFingerprint}).")
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(snackbarMessage = "$errorPrefix: ${result.message}") }
                }
            }
        }
    }

    // ---- Instances ----

    fun performInstanceAction(
        instanceName: String,
        action: String,
        force: Boolean = false
    ) {
        val state = _uiState.value
        val server = state.server ?: return
        val project = state.selectedProject

        viewModelScope.launch {
            _uiState.update { it.copy(busyInstances = it.busyInstances + instanceName) }
            val result = apiClient.performInstanceAction(
                server = server,
                project = project,
                name = instanceName,
                action = action,
                force = force
            )
            _uiState.update { it.copy(busyInstances = it.busyInstances - instanceName) }
            when (result) {
                is ApiResult.Success -> {
                    val label = when {
                        action == "start" -> "Instancia $instanceName iniciada"
                        action == "stop" && force -> "Instancia $instanceName detenida (forzado)"
                        action == "stop" -> "Instancia $instanceName detenida"
                        action == "restart" -> "Instancia $instanceName reiniciada"
                        action == "freeze" -> "Instancia $instanceName congelada"
                        action == "unfreeze" -> "Instancia $instanceName reanudada"
                        else -> "Acción '$action' completada en $instanceName"
                    }
                    _uiState.update { it.copy(snackbarMessage = label) }
                    refreshProjectData(server, project, showRefreshing = false)
                }
                is ApiResult.TrustError -> {
                    _uiState.update {
                        it.copy(errorMessage = "Huella TLS del servidor cambiada (${result.certInfo.formattedFingerprint}).")
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(snackbarMessage = "Error en $instanceName: ${result.message}")
                    }
                }
            }
        }
    }

    fun createInstance(
        name: String,
        type: String,
        description: String,
        profiles: List<String>,
        sourceFingerprint: String?,
        remoteServer: String?,
        remoteAlias: String?,
        startAfterCreate: Boolean
    ) {
        val source = if (!sourceFingerprint.isNullOrBlank()) {
            IncusInstanceSource(type = "image", fingerprint = sourceFingerprint.trim())
        } else {
            IncusInstanceSource(
                type = "image",
                mode = "pull",
                server = (remoteServer ?: "https://images.linuxcontainers.org").trim(),
                protocol = "simplestreams",
                alias = (remoteAlias ?: "ubuntu/24.04").trim()
            )
        }
        val payload = IncusInstanceCreatePost(
            name = name.trim(),
            type = type,
            description = description.trim(),
            profiles = profiles.ifEmpty { listOf("default") },
            source = source
        )
        val state = _uiState.value
        val server = state.server ?: return
        val project = state.selectedProject
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val res = apiClient.createInstance(server, project, payload)
            if (res is ApiResult.Success && startAfterCreate) {
                apiClient.performInstanceAction(server, project, name.trim(), "start")
            }
            _uiState.update { it.copy(isMutating = false) }
            when (res) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(snackbarMessage = "Instancia '${name.trim()}' creada.") }
                    refreshProjectData(server, project, showRefreshing = false)
                }
                is ApiResult.TrustError -> _uiState.update { it.copy(errorMessage = "Huella TLS cambiada") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = "Error al crear instancia: ${res.message}") }
            }
        }
    }

    fun deleteInstance(name: String, force: Boolean = false) = runMutation(
        successMessage = "Instancia '$name' eliminada.",
        errorPrefix = "Error al eliminar instancia"
    ) { server, project ->
        apiClient.deleteInstance(server, project, name, force)
    }

    // ---- Profiles ----

    fun createProfile(
        name: String,
        description: String,
        config: Map<String, String>,
        devices: Map<String, Map<String, String>>
    ) = runMutation(
        successMessage = "Perfil '${name.trim()}' creado.",
        errorPrefix = "Error al crear perfil"
    ) { server, project ->
        apiClient.createProfile(
            server,
            project,
            IncusProfilePost(name.trim(), description.trim(), config, devices)
        )
    }

    fun updateProfile(
        name: String,
        description: String,
        config: Map<String, String>,
        devices: Map<String, Map<String, String>>
    ) = runMutation(
        successMessage = "Perfil '$name' actualizado.",
        errorPrefix = "Error al actualizar perfil"
    ) { server, project ->
        apiClient.updateProfile(
            server,
            project,
            name,
            IncusProfilePut(description.trim(), config, devices)
        )
    }

    fun renameProfile(oldName: String, newName: String) = runMutation(
        successMessage = "Perfil renombrado a '${newName.trim()}'.",
        errorPrefix = "Error al renombrar perfil"
    ) { server, project ->
        apiClient.renameProfile(server, project, oldName, newName)
    }

    fun deleteProfile(name: String) = runMutation(
        successMessage = "Perfil '$name' eliminado.",
        errorPrefix = "Error al eliminar perfil"
    ) { server, project ->
        apiClient.deleteProfile(server, project, name)
    }

    // ---- Images ----

    fun updateImage(
        fingerprint: String,
        public: Boolean,
        autoUpdate: Boolean,
        properties: Map<String, String>
    ) = runMutation(
        successMessage = "Imagen actualizada.",
        errorPrefix = "Error al actualizar imagen"
    ) { server, project ->
        apiClient.updateImage(
            server,
            project,
            fingerprint,
            IncusImagePut(public = public, autoUpdate = autoUpdate, properties = properties)
        )
    }

    fun deleteImage(fingerprint: String) = runMutation(
        successMessage = "Imagen eliminada.",
        errorPrefix = "Error al eliminar imagen"
    ) { server, project ->
        apiClient.deleteImage(server, project, fingerprint)
    }

    fun createImageAlias(fingerprint: String, aliasName: String, description: String = "") = runMutation(
        successMessage = "Alias '${aliasName.trim()}' añadido.",
        errorPrefix = "Error al crear alias"
    ) { server, project ->
        apiClient.createImageAlias(server, project, fingerprint, aliasName, description)
    }

    fun deleteImageAlias(aliasName: String) = runMutation(
        successMessage = "Alias '$aliasName' eliminado.",
        errorPrefix = "Error al eliminar alias"
    ) { server, project ->
        apiClient.deleteImageAlias(server, project, aliasName)
    }

    fun pullRemoteImage(
        remoteServer: String,
        alias: String,
        autoUpdate: Boolean,
        public: Boolean
    ) = runMutation(
        successMessage = "Imagen '$alias' descargada.",
        errorPrefix = "Error al descargar imagen"
    ) { server, project ->
        apiClient.pullRemoteImage(
            server = server,
            project = project,
            remoteServer = remoteServer,
            alias = alias,
            autoUpdate = autoUpdate,
            public = public
        )
    }

    // ---- Storage ----

    fun createStoragePool(
        poolName: String,
        driver: String = "dir",
        source: String? = null,
        size: String? = null,
        description: String = ""
    ) = runMutation(
        successMessage = "Storage Pool '$poolName' creado.",
        errorPrefix = "Error al crear pool"
    ) { server, project ->
        apiClient.createStoragePool(server, project, poolName, driver, source, size, description)
    }

    fun updateStoragePool(
        poolName: String,
        description: String,
        config: Map<String, String>
    ) = runMutation(
        successMessage = "Pool '$poolName' actualizado.",
        errorPrefix = "Error al actualizar pool"
    ) { server, _ ->
        apiClient.updateStoragePool(server, poolName, description, config)
    }

    fun deleteStoragePool(poolName: String) = runMutation(
        successMessage = "Pool '$poolName' eliminado.",
        errorPrefix = "Error al eliminar pool"
    ) { server, _ ->
        apiClient.deleteStoragePool(server, poolName)
    }

    fun createStorageVolume(
        poolName: String,
        volumeName: String,
        type: String = "custom",
        contentType: String = "filesystem",
        size: String? = null,
        description: String = ""
    ) = runMutation(
        successMessage = "Volumen '$volumeName' creado correctamente.",
        errorPrefix = "Error al crear volumen"
    ) { server, project ->
        apiClient.createStorageVolume(server, poolName, project, volumeName, type, contentType, size, description)
    }

    fun updateStorageVolume(
        poolName: String,
        volumeName: String,
        type: String = "custom",
        size: String? = null,
        description: String = ""
    ) = runMutation(
        successMessage = "Volumen '$volumeName' actualizado.",
        errorPrefix = "Error al actualizar volumen"
    ) { server, project ->
        apiClient.updateStorageVolume(server, poolName, project, volumeName, type, size, description)
    }

    fun renameStorageVolume(
        poolName: String,
        type: String,
        oldName: String,
        newName: String
    ) = runMutation(
        successMessage = "Volumen renombrado a '${newName.trim()}'.",
        errorPrefix = "Error al renombrar volumen"
    ) { server, project ->
        apiClient.renameStorageVolume(server, poolName, project, type, oldName, newName)
    }

    fun deleteStorageVolume(
        poolName: String,
        volumeName: String,
        type: String = "custom"
    ) = runMutation(
        successMessage = "Volumen '$volumeName' eliminado.",
        errorPrefix = "Error al eliminar volumen"
    ) { server, project ->
        apiClient.deleteStorageVolume(server, poolName, project, volumeName, type)
    }

    fun uploadIsoVolume(
        poolName: String,
        isoName: String,
        contentLength: Long,
        openStream: () -> InputStream?
    ) = runMutation(
        successMessage = "ISO '$isoName' subida.",
        errorPrefix = "Error al subir ISO"
    ) { server, project ->
        apiClient.uploadIsoVolume(server, poolName, project, isoName, contentLength, openStream)
    }

    fun createStorageBucket(
        poolName: String,
        name: String,
        description: String,
        config: Map<String, String>
    ) = runMutation(
        successMessage = "Bucket '$name' creado.",
        errorPrefix = "Error al crear bucket"
    ) { server, project ->
        apiClient.createStorageBucket(server, poolName, project, name, description, config)
    }

    fun updateStorageBucket(
        poolName: String,
        bucketName: String,
        description: String,
        config: Map<String, String>
    ) = runMutation(
        successMessage = "Bucket '$bucketName' actualizado.",
        errorPrefix = "Error al actualizar bucket"
    ) { server, project ->
        apiClient.updateStorageBucket(server, poolName, project, bucketName, description, config)
    }

    fun deleteStorageBucket(poolName: String, bucketName: String) = runMutation(
        successMessage = "Bucket '$bucketName' eliminado.",
        errorPrefix = "Error al eliminar bucket"
    ) { server, project ->
        apiClient.deleteStorageBucket(server, poolName, project, bucketName)
    }

    fun createStorageBucketKey(
        poolName: String,
        bucketName: String,
        keyName: String,
        role: String,
        description: String,
        onCreated: (IncusStorageBucketKey) -> Unit = {}
    ) {
        val state = _uiState.value
        val server = state.server ?: return
        val project = state.selectedProject
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val res = apiClient.createStorageBucketKey(server, poolName, project, bucketName, keyName, role, description)
            _uiState.update { it.copy(isMutating = false) }
            when (res) {
                is ApiResult.Success -> {
                    onCreated(res.data)
                    _uiState.update { it.copy(snackbarMessage = "Clave '${res.data.name}' creada.") }
                    refreshProjectData(server, project, showRefreshing = false)
                }
                is ApiResult.TrustError -> _uiState.update { it.copy(errorMessage = "Huella TLS cambiada") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = "Error al crear clave: ${res.message}") }
            }
        }
    }

    fun deleteStorageBucketKey(poolName: String, bucketName: String, keyName: String) = runMutation(
        successMessage = "Clave '$keyName' eliminada.",
        errorPrefix = "Error al eliminar clave"
    ) { server, project ->
        apiClient.deleteStorageBucketKey(server, poolName, project, bucketName, keyName)
    }

    // ---- Networks & ACLs ----

    fun createNetwork(
        networkName: String,
        type: String = "bridge",
        description: String = "",
        ipv4Address: String? = null,
        ipv4Nat: Boolean = true,
        ipv6Address: String? = null,
        ipv6Nat: Boolean = false
    ) = runMutation(
        successMessage = "Red '$networkName' creada.",
        errorPrefix = "Error al crear red"
    ) { server, project ->
        apiClient.createNetwork(server, project, networkName, type, description, ipv4Address, ipv4Nat, ipv6Address, ipv6Nat)
    }

    fun updateNetwork(
        networkName: String,
        description: String = "",
        ipv4Address: String? = null,
        ipv4Nat: Boolean = true,
        ipv6Address: String? = null,
        ipv6Nat: Boolean = false,
        extraConfig: Map<String, String> = emptyMap()
    ) = runMutation(
        successMessage = "Red '$networkName' actualizada.",
        errorPrefix = "Error al actualizar red"
    ) { server, project ->
        apiClient.updateNetwork(server, project, networkName, description, ipv4Address, ipv4Nat, ipv6Address, ipv6Nat, extraConfig)
    }

    fun deleteNetwork(networkName: String) = runMutation(
        successMessage = "Red '$networkName' eliminada.",
        errorPrefix = "Error al eliminar red"
    ) { server, project ->
        apiClient.deleteNetwork(server, project, networkName)
    }

    fun createNetworkAcl(
        name: String,
        description: String,
        ingress: List<IncusNetworkAclRule>,
        egress: List<IncusNetworkAclRule>
    ) = runMutation(
        successMessage = "ACL '${name.trim()}' creada.",
        errorPrefix = "Error al crear ACL"
    ) { server, project ->
        apiClient.createNetworkAcl(
            server,
            project,
            IncusNetworkAclPost(name.trim(), description.trim(), ingress, egress)
        )
    }

    fun updateNetworkAcl(
        name: String,
        description: String,
        ingress: List<IncusNetworkAclRule>,
        egress: List<IncusNetworkAclRule>,
        config: Map<String, String> = emptyMap()
    ) = runMutation(
        successMessage = "ACL '$name' actualizada.",
        errorPrefix = "Error al actualizar ACL"
    ) { server, project ->
        apiClient.updateNetworkAcl(
            server,
            project,
            name,
            IncusNetworkAclPut(description.trim(), ingress, egress, config)
        )
    }

    fun deleteNetworkAcl(name: String) = runMutation(
        successMessage = "ACL '$name' eliminada.",
        errorPrefix = "Error al eliminar ACL"
    ) { server, project ->
        apiClient.deleteNetworkAcl(server, project, name)
    }

    // ---- Projects ----

    fun createProject(name: String, description: String, config: Map<String, String>) {
        val state = _uiState.value
        val server = state.server ?: return
        val cleanName = name.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val res = apiClient.createProject(server, IncusProjectPost(cleanName, description.trim(), config))
            _uiState.update { it.copy(isMutating = false) }
            when (res) {
                is ApiResult.Success -> {
                    val projectsRes = apiClient.fetchProjects(server)
                    val projects = (projectsRes as? ApiResult.Success)?.data ?: _uiState.value.projects
                    _uiState.update {
                        it.copy(
                            projects = projects,
                            selectedProject = cleanName,
                            snackbarMessage = "Proyecto '$cleanName' creado."
                        )
                    }
                    refreshProjectData(server, cleanName, showRefreshing = false)
                }
                is ApiResult.TrustError -> _uiState.update { it.copy(errorMessage = "Huella TLS cambiada") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = "Error al crear proyecto: ${res.message}") }
            }
        }
    }

    fun updateProject(projectName: String, description: String, config: Map<String, String>) = runMutation(
        successMessage = "Proyecto '$projectName' actualizado.",
        errorPrefix = "Error al actualizar proyecto",
        reloadServerMeta = true
    ) { server, _ ->
        apiClient.updateProject(server, projectName, IncusProjectPut(description.trim(), config))
    }

    fun deleteProject(projectName: String) {
        val state = _uiState.value
        val server = state.server ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            val res = apiClient.deleteProject(server, projectName)
            _uiState.update { it.copy(isMutating = false) }
            when (res) {
                is ApiResult.Success -> {
                    val projectsRes = apiClient.fetchProjects(server)
                    val projects = (projectsRes as? ApiResult.Success)?.data.orEmpty()
                    val nextProj = projects.firstOrNull()?.name ?: "default"
                    _uiState.update {
                        it.copy(
                            projects = projects,
                            selectedProject = nextProj,
                            snackbarMessage = "Proyecto '$projectName' eliminado."
                        )
                    }
                    refreshProjectData(server, nextProj, showRefreshing = false)
                }
                is ApiResult.TrustError -> _uiState.update { it.copy(errorMessage = "Huella TLS cambiada") }
                is ApiResult.Error -> _uiState.update { it.copy(snackbarMessage = "Error al eliminar proyecto: ${res.message}") }
            }
        }
    }

    // ---- Clustering ----

    fun updateClusterMember(
        memberName: String,
        description: String,
        roles: List<String>,
        failureDomain: String,
        config: Map<String, String>,
        groups: List<String>
    ) = runMutation(
        successMessage = "Nodo '$memberName' actualizado.",
        errorPrefix = "Error al actualizar nodo"
    ) { server, _ ->
        apiClient.updateClusterMember(
            server,
            memberName,
            IncusClusterMemberPut(description.trim(), roles, failureDomain.trim(), config, groups)
        )
    }

    fun postClusterMemberState(memberName: String, action: String) = runMutation(
        successMessage = "Acción '$action' ejecutada en '$memberName'.",
        errorPrefix = "Error en acción de nodo"
    ) { server, _ ->
        apiClient.postClusterMemberState(server, memberName, action)
    }

    fun createClusterGroup(name: String, description: String, members: List<String>) = runMutation(
        successMessage = "Grupo '${name.trim()}' creado.",
        errorPrefix = "Error al crear grupo"
    ) { server, _ ->
        apiClient.createClusterGroup(server, IncusClusterGroupPost(name.trim(), description.trim(), members))
    }

    fun updateClusterGroup(name: String, description: String, members: List<String>) = runMutation(
        successMessage = "Grupo '$name' actualizado.",
        errorPrefix = "Error al actualizar grupo"
    ) { server, _ ->
        apiClient.updateClusterGroup(server, name, IncusClusterGroupPut(description.trim(), members))
    }

    fun deleteClusterGroup(name: String) = runMutation(
        successMessage = "Grupo '$name' eliminado.",
        errorPrefix = "Error al eliminar grupo"
    ) { server, _ ->
        apiClient.deleteClusterGroup(server, name)
    }

    // ---- Operations & Warnings ----

    fun cancelOperation(operationId: String) = runMutation(
        successMessage = "Operación cancelada.",
        errorPrefix = "No se pudo cancelar operación"
    ) { server, _ ->
        apiClient.cancelOperation(server, operationId)
    }

    fun updateWarningStatus(uuid: String, status: String) = runMutation(
        successMessage = if (status == "acknowledged") "Advertencia marcada como leída." else "Advertencia reabierta.",
        errorPrefix = "Error al actualizar advertencia"
    ) { server, _ ->
        apiClient.updateWarningStatus(server, uuid, status)
    }

    fun deleteWarning(uuid: String) = runMutation(
        successMessage = "Advertencia eliminada.",
        errorPrefix = "Error al eliminar advertencia"
    ) { server, _ ->
        apiClient.deleteWarning(server, uuid)
    }

    // ---- Permissions & Certificates ----

    fun updateCertificate(
        fingerprint: String,
        name: String,
        restricted: Boolean,
        projects: List<String>
    ) = runMutation(
        successMessage = "Certificado actualizado.",
        errorPrefix = "Error al actualizar certificado"
    ) { server, _ ->
        apiClient.updateCertificate(
            server,
            fingerprint,
            IncusCertificatePut(name = name.trim(), restricted = restricted, projects = projects)
        )
    }

    fun deleteCertificate(fingerprint: String) = runMutation(
        successMessage = "Certificado eliminado.",
        errorPrefix = "Error al eliminar certificado"
    ) { server, _ ->
        apiClient.deleteCertificate(server, fingerprint)
    }

    fun deleteAuthIdentity(method: String, id: String) = runMutation(
        successMessage = "Identidad eliminada.",
        errorPrefix = "Error al eliminar identidad"
    ) { server, _ ->
        apiClient.deleteAuthIdentity(server, method, id)
    }

    fun createAuthGroup(name: String, description: String) = runMutation(
        successMessage = "Grupo de auth '${name.trim()}' creado.",
        errorPrefix = "Error al crear grupo"
    ) { server, _ ->
        apiClient.createAuthGroup(server, IncusAuthGroupPost(name.trim(), description.trim()))
    }

    fun updateAuthGroup(name: String, description: String) = runMutation(
        successMessage = "Grupo '$name' actualizado.",
        errorPrefix = "Error al actualizar grupo"
    ) { server, _ ->
        apiClient.updateAuthGroup(server, name, IncusAuthGroupPut(description.trim()))
    }

    fun deleteAuthGroup(name: String) = runMutation(
        successMessage = "Grupo '$name' eliminado.",
        errorPrefix = "Error al eliminar grupo"
    ) { server, _ ->
        apiClient.deleteAuthGroup(server, name)
    }

    fun createIdpGroup(name: String, groups: List<String>) = runMutation(
        successMessage = "Grupo IDP '${name.trim()}' creado.",
        errorPrefix = "Error al crear grupo IDP"
    ) { server, _ ->
        apiClient.createIdpGroup(server, IncusIdpGroupPost(name.trim(), groups))
    }

    fun updateIdpGroup(name: String, groups: List<String>) = runMutation(
        successMessage = "Grupo IDP '$name' actualizado.",
        errorPrefix = "Error al actualizar grupo IDP"
    ) { server, _ ->
        apiClient.updateIdpGroup(server, name, IncusIdpGroupPut(groups))
    }

    fun deleteIdpGroup(name: String) = runMutation(
        successMessage = "Grupo IDP '$name' eliminado.",
        errorPrefix = "Error al eliminar grupo IDP"
    ) { server, _ ->
        apiClient.deleteIdpGroup(server, name)
    }

    // ---- Server Settings ----

    fun updateServerConfig(config: Map<String, String>) = runMutation(
        successMessage = "Ajustes del servidor actualizados.",
        errorPrefix = "Error al guardar ajustes",
        reloadServerMeta = true
    ) { server, _ ->
        apiClient.updateServerConfig(server, config)
    }

    private fun scheduleLiveRefresh() {
        debouncedRefreshJob?.cancel()
        debouncedRefreshJob = viewModelScope.launch {
            delay(450.milliseconds)
            val state = _uiState.value
            val server = state.server ?: return@launch
            refreshProjectData(server, state.selectedProject, showRefreshing = false)
        }
    }

    private suspend fun loadInitialData(server: ServerProfile) = coroutineScope {
        val infoDeferred = async { apiClient.fetchServerInfo(server) }
        val projectsDeferred = async { apiClient.fetchProjects(server) }

        val infoRes = infoDeferred.await()
        val projectsRes = projectsDeferred.await()

        val projects = (projectsRes as? ApiResult.Success)?.data.orEmpty()
        val currentSelected = _uiState.value.selectedProject
        val effectiveProject = when {
            projects.any { it.name == currentSelected } -> currentSelected
            projects.isNotEmpty() -> projects.first().name
            else -> currentSelected
        }

        val initialError = when {
            infoRes is ApiResult.TrustError -> "Huella del servidor cambiada (${infoRes.certInfo.formattedFingerprint})."
            infoRes is ApiResult.Error -> infoRes.message
            projectsRes is ApiResult.Error -> projectsRes.message
            else -> null
        }

        _uiState.update {
            it.copy(
                serverInfo = (infoRes as? ApiResult.Success)?.data ?: it.serverInfo,
                projects = projects,
                selectedProject = effectiveProject,
                errorMessage = initialError
            )
        }

        refreshProjectData(server, effectiveProject, showRefreshing = false)
        _uiState.update { it.copy(isLoading = false) }
    }

    private suspend fun refreshProjectData(
        server: ServerProfile,
        project: String,
        showRefreshing: Boolean
    ) = coroutineScope {
        val serverInfo = _uiState.value.serverInfo
        val isClustered = serverInfo?.environment?.serverClustered == true
        val supportsAuth = serverInfo?.apiExtensions?.contains("access_management") == true

        val instancesDeferred = async { apiClient.fetchInstances(server, project) }
        val opsDeferred = async { apiClient.fetchOperations(server, project) }
        val storagePoolsDeferred = async { apiClient.fetchStoragePools(server, project) }
        val networksDeferred = async { apiClient.fetchNetworks(server, project) }
        val networkAclsDeferred = async { apiClient.fetchNetworkAcls(server, project) }
        val networkAllocDeferred = async { apiClient.fetchNetworkAllocations(server, project) }
        val profilesDeferred = async { apiClient.fetchProfiles(server, project) }
        val imagesDeferred = async { apiClient.fetchImages(server, project) }
        val projectStateDeferred = async { apiClient.fetchProjectState(server, project) }
        val clusterDeferred = async { apiClient.fetchClusterMembers(server) }
        val clusterGroupsDeferred = async { apiClient.fetchClusterGroups(server) }
        val warningsDeferred = async { apiClient.fetchWarnings(server) }
        val certsDeferred = async { apiClient.fetchCertificates(server) }
        val authIdDeferred = if (supportsAuth) async { apiClient.fetchAuthIdentities(server) } else null
        val authGrpDeferred = if (supportsAuth) async { apiClient.fetchAuthGroups(server) } else null
        val idpGrpDeferred = if (supportsAuth) async { apiClient.fetchIdpGroups(server) } else null
        val singleMetricsDeferred = if (!isClustered) {
            async { apiClient.fetchMetrics(server, target = null) }
        } else {
            null
        }

        val instancesRes = instancesDeferred.await()
        val opsRes = opsDeferred.await()
        val storagePoolsRes = storagePoolsDeferred.await()
        val networksRes = networksDeferred.await()
        val aclsRes = networkAclsDeferred.await()
        val allocRes = networkAllocDeferred.await()
        val profilesRes = profilesDeferred.await()
        val imagesRes = imagesDeferred.await()
        val projStateRes = projectStateDeferred.await()
        val clusterRes = clusterDeferred.await()
        val clusterGroupsRes = clusterGroupsDeferred.await()
        val warningsRes = warningsDeferred.await()
        val certsRes = certsDeferred.await()
        val authIdRes = authIdDeferred?.await()
        val authGrpRes = authGrpDeferred?.await()
        val idpGrpRes = idpGrpDeferred?.await()
        val rawSingleMetrics = (singleMetricsDeferred?.await() as? ApiResult.Success)?.data

        val pools = (storagePoolsRes as? ApiResult.Success)?.data
        val volumesMap: Map<String, List<IncusStorageVolume>>? = pools?.let { poolList ->
            poolList.map { pool ->
                async {
                    val vols = (apiClient.fetchStoragePoolVolumes(server, pool.name, project) as? ApiResult.Success)?.data.orEmpty()
                    pool.name to vols
                }
            }.awaitAll().toMap()
        }

        val bucketsList: List<IncusStorageBucket>? = pools?.let { poolList ->
            poolList.map { pool ->
                async {
                    (apiClient.fetchStorageBuckets(server, pool.name, project) as? ApiResult.Success)?.data.orEmpty()
                }
            }.awaitAll().flatten()
        }

        val bucketKeysMap: Map<String, List<IncusStorageBucketKey>>? = if (!bucketsList.isNullOrEmpty()) {
            bucketsList.map { bucket ->
                async {
                    val keys = (apiClient.fetchStorageBucketKeys(server, bucket.pool, project, bucket.name) as? ApiResult.Success)?.data.orEmpty()
                    "${bucket.pool}/${bucket.name}" to keys
                }
            }.awaitAll().toMap()
        } else if (bucketsList != null) emptyMap() else null

        val nets = (networksRes as? ApiResult.Success)?.data
        val leasesMap: Map<String, List<IncusNetworkLease>>? = if (nets != null) {
            nets.filter { it.managed }.map { net ->
                async {
                    val leases = (apiClient.fetchNetworkLeases(server, net.name, project) as? ApiResult.Success)?.data.orEmpty()
                    net.name to leases
                }
            }.awaitAll().toMap()
        } else null

        val instances = (instancesRes as? ApiResult.Success)?.data
        val nextMetrics: Map<String, InstanceMetrics>? = if (instances != null) {
            val clusterTargets = instances
                .map { it.location.trim() }
                .filter { it.isNotEmpty() && !it.equals("none", ignoreCase = true) }
                .distinct()
            if (clusterTargets.isNotEmpty()) {
                val perNodeMaps = clusterTargets.map { target ->
                    async {
                        (apiClient.fetchMetrics(server, target) as? ApiResult.Success)?.data.orEmpty()
                    }
                }.awaitAll()
                buildMap {
                    perNodeMaps.forEach { map ->
                        map.forEach { (key, value) ->
                            if (key.project == project) put(key.name, value)
                        }
                    }
                }
            } else {
                rawSingleMetrics
                    ?.filterKeys { it.project == project }
                    ?.mapKeys { it.key.name }
            }
        } else {
            null
        }

        _uiState.update { current ->
            val nextError = when (instancesRes) {
                is ApiResult.TrustError -> "Huella TLS cambiada (${instancesRes.certInfo.formattedFingerprint})."
                is ApiResult.Error -> instancesRes.message
                is ApiResult.Success -> null
            }
            current.copy(
                instances = instances ?: current.instances,
                instanceMetrics = nextMetrics ?: current.instanceMetrics,
                storagePools = pools ?: current.storagePools,
                storageVolumes = volumesMap ?: current.storageVolumes,
                storageBuckets = bucketsList ?: current.storageBuckets,
                bucketKeys = bucketKeysMap ?: current.bucketKeys,
                networks = nets ?: current.networks,
                networkLeases = leasesMap ?: current.networkLeases,
                networkAcls = (aclsRes as? ApiResult.Success)?.data ?: current.networkAcls,
                networkAllocations = (allocRes as? ApiResult.Success)?.data ?: current.networkAllocations,
                profiles = (profilesRes as? ApiResult.Success)?.data ?: current.profiles,
                images = (imagesRes as? ApiResult.Success)?.data ?: current.images,
                projectState = (projStateRes as? ApiResult.Success)?.data ?: current.projectState,
                clusterMembers = (clusterRes as? ApiResult.Success)?.data ?: current.clusterMembers,
                clusterGroups = (clusterGroupsRes as? ApiResult.Success)?.data ?: current.clusterGroups,
                warnings = (warningsRes as? ApiResult.Success)?.data ?: current.warnings,
                operations = (opsRes as? ApiResult.Success)?.data ?: current.operations,
                certificates = (certsRes as? ApiResult.Success)?.data ?: current.certificates,
                authIdentities = (authIdRes as? ApiResult.Success)?.data ?: current.authIdentities,
                authGroups = (authGrpRes as? ApiResult.Success)?.data ?: current.authGroups,
                idpGroups = (idpGrpRes as? ApiResult.Success)?.data ?: current.idpGroups,
                hasAccessManagement = supportsAuth,
                isRefreshing = !showRefreshing && current.isRefreshing,
                errorMessage = nextError
            )
        }
    }
}
