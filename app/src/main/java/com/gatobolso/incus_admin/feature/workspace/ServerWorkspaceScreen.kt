package com.gatobolso.incus_admin.feature.workspace

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.R
import com.gatobolso.incus_admin.core.model.AppThemeMode
import com.gatobolso.incus_admin.core.network.EventsConnectionState
import com.gatobolso.incus_admin.core.network.IncusEventMessage
import com.gatobolso.incus_admin.core.network.IncusInstance
import com.gatobolso.incus_admin.core.network.IncusNetworkAclRule
import com.gatobolso.incus_admin.core.network.IncusOperation
import com.gatobolso.incus_admin.core.network.IncusStorageBucketKey
import com.gatobolso.incus_admin.core.util.Formatters
import com.gatobolso.incus_admin.feature.console.ConsoleMode
import com.gatobolso.incus_admin.ui.theme.IncusMobileTheme
import kotlinx.coroutines.launch
import java.io.InputStream

private enum class DrawerAccordionGroup {
    NETWORKING,
    STORAGE,
    IMAGES,
    CLUSTERING,
    PERMISSIONS
}

private fun accordionGroupFor(tab: WorkspaceTab): DrawerAccordionGroup? = when (tab) {
    WorkspaceTab.NETWORKS, WorkspaceTab.NETWORK_ACLS, WorkspaceTab.NETWORK_IPAM -> DrawerAccordionGroup.NETWORKING
    WorkspaceTab.STORAGE_POOLS, WorkspaceTab.STORAGE_VOLUMES, WorkspaceTab.STORAGE_BUCKETS, WorkspaceTab.STORAGE_CUSTOM_ISOS -> DrawerAccordionGroup.STORAGE
    WorkspaceTab.IMAGES -> DrawerAccordionGroup.IMAGES
    WorkspaceTab.CLUSTER_MEMBERS, WorkspaceTab.CLUSTER_GROUPS -> DrawerAccordionGroup.CLUSTERING
    WorkspaceTab.PERMISSIONS_IDENTITIES, WorkspaceTab.PERMISSIONS_GROUPS, WorkspaceTab.PERMISSIONS_IDP_GROUPS -> DrawerAccordionGroup.PERMISSIONS
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerWorkspaceScreen(
    uiState: ServerWorkspaceUiState,
    onBackToServers: () -> Unit,
    onSelectTab: (WorkspaceTab) -> Unit,
    onSelectProject: (String) -> Unit,
    onRefresh: () -> Unit,
    onReconnectEvents: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (InstanceFilter) -> Unit,
    onInstanceClick: (IncusInstance) -> Unit,
    onOpenConsole: (instance: IncusInstance, mode: ConsoleMode) -> Unit,
    onInstanceAction: (instanceName: String, action: String, force: Boolean) -> Unit,
    onCreateInstance: (
        name: String,
        type: String,
        description: String,
        profiles: List<String>,
        sourceFingerprint: String?,
        remoteServer: String?,
        remoteAlias: String?,
        startAfterCreate: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteInstance: (instanceName: String, force: Boolean) -> Unit = { _, _ -> },
    onCreateProfile: (name: String, description: String, config: Map<String, String>, devices: Map<String, Map<String, String>>) -> Unit = { _, _, _, _ -> },
    onUpdateProfile: (name: String, description: String, config: Map<String, String>, devices: Map<String, Map<String, String>>) -> Unit = { _, _, _, _ -> },
    onRenameProfile: (oldName: String, newName: String) -> Unit = { _, _ -> },
    onDeleteProfile: (name: String) -> Unit = {},
    onPullRemoteImage: (remoteServer: String, alias: String, autoUpdate: Boolean, public: Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateImage: (fingerprint: String, public: Boolean, autoUpdate: Boolean, properties: Map<String, String>) -> Unit = { _, _, _, _ -> },
    onDeleteImage: (fingerprint: String) -> Unit = {},
    onCreateImageAlias: (fingerprint: String, aliasName: String, description: String) -> Unit = { _, _, _ -> },
    onDeleteImageAlias: (aliasName: String) -> Unit = {},
    onCreatePool: (name: String, driver: String, source: String?, size: String?, description: String) -> Unit = { _, _, _, _, _ -> },
    onUpdatePool: (poolName: String, description: String, config: Map<String, String>) -> Unit = { _, _, _ -> },
    onDeletePool: (poolName: String) -> Unit = {},
    onCreateVolume: (poolName: String, name: String, type: String, contentType: String, size: String?, description: String) -> Unit = { _, _, _, _, _, _ -> },
    onEditVolume: (poolName: String, name: String, type: String, size: String?, description: String) -> Unit = { _, _, _, _, _ -> },
    onRenameVolume: (poolName: String, type: String, oldName: String, newName: String) -> Unit = { _, _, _, _ -> },
    onDeleteVolume: (poolName: String, name: String, type: String) -> Unit = { _, _, _ -> },
    onUploadIso: (poolName: String, isoName: String, contentLength: Long, openStream: () -> InputStream?) -> Unit = { _, _, _, _ -> },
    onCreateBucket: (poolName: String, name: String, description: String, config: Map<String, String>) -> Unit = { _, _, _, _ -> },
    onUpdateBucket: (poolName: String, bucketName: String, description: String, config: Map<String, String>) -> Unit = { _, _, _, _ -> },
    onDeleteBucket: (poolName: String, bucketName: String) -> Unit = { _, _ -> },
    onCreateBucketKey: (poolName: String, bucketName: String, keyName: String, role: String, description: String, onCreated: (IncusStorageBucketKey) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteBucketKey: (poolName: String, bucketName: String, keyName: String) -> Unit = { _, _, _ -> },
    onCreateNetwork: (name: String, type: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onEditNetwork: (name: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean, extraConfig: Map<String, String>) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteNetwork: (name: String) -> Unit = {},
    onCreateNetworkAcl: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>) -> Unit = { _, _, _, _ -> },
    onUpdateNetworkAcl: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>, config: Map<String, String>) -> Unit = { _, _, _, _, _ -> },
    onDeleteNetworkAcl: (name: String) -> Unit = {},
    onCreateProject: (name: String, description: String, config: Map<String, String>) -> Unit = { _, _, _ -> },
    onUpdateProject: (projectName: String, description: String, config: Map<String, String>) -> Unit = { _, _, _ -> },
    onDeleteProject: (projectName: String) -> Unit = {},
    onUpdateClusterMember: (memberName: String, description: String, roles: List<String>, failureDomain: String, config: Map<String, String>, groups: List<String>) -> Unit = { _, _, _, _, _, _ -> },
    onClusterMemberStateAction: (memberName: String, action: String) -> Unit = { _, _ -> },
    onCreateClusterGroup: (name: String, description: String, members: List<String>) -> Unit = { _, _, _ -> },
    onUpdateClusterGroup: (name: String, description: String, members: List<String>) -> Unit = { _, _, _ -> },
    onDeleteClusterGroup: (name: String) -> Unit = {},
    onCancelOperation: (operationId: String) -> Unit = {},
    onUpdateWarningStatus: (uuid: String, status: String) -> Unit = { _, _ -> },
    onDeleteWarning: (uuid: String) -> Unit = {},
    onUpdateCertificate: (fingerprint: String, name: String, restricted: Boolean, projects: List<String>) -> Unit = { _, _, _, _ -> },
    onDeleteCertificate: (fingerprint: String) -> Unit = {},
    onDeleteAuthIdentity: (method: String, id: String) -> Unit = { _, _ -> },
    onCreateAuthGroup: (name: String, description: String) -> Unit = { _, _ -> },
    onUpdateAuthGroup: (name: String, description: String) -> Unit = { _, _ -> },
    onDeleteAuthGroup: (name: String) -> Unit = {},
    onCreateIdpGroup: (name: String, groups: List<String>) -> Unit = { _, _ -> },
    onUpdateIdpGroup: (name: String, groups: List<String>) -> Unit = { _, _ -> },
    onDeleteIdpGroup: (name: String) -> Unit = {},
    onSaveServerConfig: (Map<String, String>) -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onSelectTheme: (AppThemeMode) -> Unit = {},
    onDismissSnackbar: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    val expandedGroups = remember {
        mutableStateMapOf(
            DrawerAccordionGroup.NETWORKING to false,
            DrawerAccordionGroup.STORAGE to false,
            DrawerAccordionGroup.IMAGES to false,
            DrawerAccordionGroup.CLUSTERING to false,
            DrawerAccordionGroup.PERMISSIONS to false
        )
    }

    LaunchedEffect(uiState.selectedTab) {
        accordionGroupFor(uiState.selectedTab)?.let { grp ->
            expandedGroups[grp] = true
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onDismissSnackbar()
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Seleccionar tema") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTheme(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = {
                                    onSelectTheme(mode)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(mode.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    val isClustered = uiState.serverInfo?.environment?.serverClustered == true

    fun selectTabAndClose(tab: WorkspaceTab) {
        onSelectTab(tab)
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(304.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Dns,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.server?.name ?: "Servidor Incus",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val baseUrl = uiState.server?.baseUrl.orEmpty()
                                    if (baseUrl.isNotBlank()) {
                                        Text(
                                            text = baseUrl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = "Proyecto activo: ${uiState.selectedProject}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(Modifier.height(8.dp))

                    // Project-scoped section (matching Web UI sidebar)
                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.OVERVIEW,
                        selected = uiState.selectedTab == WorkspaceTab.OVERVIEW,
                        badgeCount = 0,
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.OVERVIEW) }
                    )
                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.INSTANCES,
                        selected = uiState.selectedTab == WorkspaceTab.INSTANCES,
                        badgeCount = uiState.instances.size,
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.INSTANCES) }
                    )
                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.PROFILES,
                        selected = uiState.selectedTab == WorkspaceTab.PROFILES,
                        badgeCount = uiState.profiles.size,
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.PROFILES) }
                    )

                    DrawerAccordionHeader(
                        label = "Redes",
                        iconRes = R.drawable.ic_incus_nav_network,
                        expanded = expandedGroups[DrawerAccordionGroup.NETWORKING] == true,
                        badgeCount = uiState.networks.size,
                        hasActiveChild = accordionGroupFor(uiState.selectedTab) == DrawerAccordionGroup.NETWORKING,
                        onToggle = {
                            expandedGroups[DrawerAccordionGroup.NETWORKING] =
                                !(expandedGroups[DrawerAccordionGroup.NETWORKING] ?: false)
                        }
                    ) {
                        WorkspaceDrawerSubItem(
                            label = "Redes",
                            selected = uiState.selectedTab == WorkspaceTab.NETWORKS,
                            onClick = { selectTabAndClose(WorkspaceTab.NETWORKS) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "ACLs",
                            selected = uiState.selectedTab == WorkspaceTab.NETWORK_ACLS,
                            onClick = { selectTabAndClose(WorkspaceTab.NETWORK_ACLS) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "IPAM",
                            selected = uiState.selectedTab == WorkspaceTab.NETWORK_IPAM,
                            onClick = { selectTabAndClose(WorkspaceTab.NETWORK_IPAM) }
                        )
                    }

                    DrawerAccordionHeader(
                        label = "Almacenamiento",
                        iconRes = R.drawable.ic_incus_nav_storage,
                        expanded = expandedGroups[DrawerAccordionGroup.STORAGE] == true,
                        badgeCount = uiState.storagePools.size,
                        hasActiveChild = accordionGroupFor(uiState.selectedTab) == DrawerAccordionGroup.STORAGE,
                        onToggle = {
                            expandedGroups[DrawerAccordionGroup.STORAGE] =
                                !(expandedGroups[DrawerAccordionGroup.STORAGE] ?: false)
                        }
                    ) {
                        WorkspaceDrawerSubItem(
                            label = "Pools",
                            selected = uiState.selectedTab == WorkspaceTab.STORAGE_POOLS,
                            onClick = { selectTabAndClose(WorkspaceTab.STORAGE_POOLS) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "Volúmenes",
                            selected = uiState.selectedTab == WorkspaceTab.STORAGE_VOLUMES,
                            onClick = { selectTabAndClose(WorkspaceTab.STORAGE_VOLUMES) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "Buckets",
                            selected = uiState.selectedTab == WorkspaceTab.STORAGE_BUCKETS,
                            onClick = { selectTabAndClose(WorkspaceTab.STORAGE_BUCKETS) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "ISOs personalizadas",
                            selected = uiState.selectedTab == WorkspaceTab.STORAGE_CUSTOM_ISOS,
                            onClick = { selectTabAndClose(WorkspaceTab.STORAGE_CUSTOM_ISOS) }
                        )
                    }

                    DrawerAccordionHeader(
                        label = "Imágenes",
                        iconRes = R.drawable.ic_incus_nav_images,
                        expanded = expandedGroups[DrawerAccordionGroup.IMAGES] == true,
                        badgeCount = uiState.images.size,
                        hasActiveChild = accordionGroupFor(uiState.selectedTab) == DrawerAccordionGroup.IMAGES,
                        onToggle = {
                            expandedGroups[DrawerAccordionGroup.IMAGES] =
                                !(expandedGroups[DrawerAccordionGroup.IMAGES] ?: false)
                        }
                    ) {
                        WorkspaceDrawerSubItem(
                            label = "Imágenes locales",
                            selected = uiState.selectedTab == WorkspaceTab.IMAGES,
                            onClick = { selectTabAndClose(WorkspaceTab.IMAGES) }
                        )
                    }

                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.PROJECT_CONFIG,
                        selected = uiState.selectedTab == WorkspaceTab.PROJECT_CONFIG,
                        badgeCount = 0,
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.PROJECT_CONFIG) }
                    )
                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.PROJECT_USAGE,
                        selected = uiState.selectedTab == WorkspaceTab.PROJECT_USAGE,
                        badgeCount = 0,
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.PROJECT_USAGE) }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    // System section (matching Web UI bottom section)
                    DrawerAccordionHeader(
                        label = "Clúster",
                        iconRes = R.drawable.ic_incus_nav_clustering,
                        expanded = expandedGroups[DrawerAccordionGroup.CLUSTERING] == true,
                        badgeCount = 0,
                        hasActiveChild = accordionGroupFor(uiState.selectedTab) == DrawerAccordionGroup.CLUSTERING,
                        onToggle = {
                            expandedGroups[DrawerAccordionGroup.CLUSTERING] =
                                !(expandedGroups[DrawerAccordionGroup.CLUSTERING] ?: false)
                        }
                    ) {
                        WorkspaceDrawerSubItem(
                            label = if (isClustered) "Miembros" else "Servidor",
                            selected = uiState.selectedTab == WorkspaceTab.CLUSTER_MEMBERS,
                            onClick = { selectTabAndClose(WorkspaceTab.CLUSTER_MEMBERS) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "Grupos de clúster",
                            selected = uiState.selectedTab == WorkspaceTab.CLUSTER_GROUPS,
                            onClick = { selectTabAndClose(WorkspaceTab.CLUSTER_GROUPS) }
                        )
                    }

                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.OPERATIONS,
                        selected = uiState.selectedTab == WorkspaceTab.OPERATIONS,
                        badgeCount = uiState.operations.count { it.status.equals("Running", true) },
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.OPERATIONS) }
                    )
                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.WARNINGS,
                        selected = uiState.selectedTab == WorkspaceTab.WARNINGS,
                        badgeCount = uiState.warnings.size,
                        isAlertBadge = true,
                        onClick = { selectTabAndClose(WorkspaceTab.WARNINGS) }
                    )

                    DrawerAccordionHeader(
                        label = "Permisos",
                        iconRes = R.drawable.ic_incus_nav_permissions,
                        expanded = expandedGroups[DrawerAccordionGroup.PERMISSIONS] == true,
                        badgeCount = 0,
                        hasActiveChild = accordionGroupFor(uiState.selectedTab) == DrawerAccordionGroup.PERMISSIONS,
                        onToggle = {
                            expandedGroups[DrawerAccordionGroup.PERMISSIONS] =
                                !(expandedGroups[DrawerAccordionGroup.PERMISSIONS] ?: false)
                        }
                    ) {
                        WorkspaceDrawerSubItem(
                            label = "Identidades",
                            selected = uiState.selectedTab == WorkspaceTab.PERMISSIONS_IDENTITIES,
                            onClick = { selectTabAndClose(WorkspaceTab.PERMISSIONS_IDENTITIES) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "Grupos de auth",
                            selected = uiState.selectedTab == WorkspaceTab.PERMISSIONS_GROUPS,
                            onClick = { selectTabAndClose(WorkspaceTab.PERMISSIONS_GROUPS) }
                        )
                        WorkspaceDrawerSubItem(
                            label = "Grupos IDP",
                            selected = uiState.selectedTab == WorkspaceTab.PERMISSIONS_IDP_GROUPS,
                            onClick = { selectTabAndClose(WorkspaceTab.PERMISSIONS_IDP_GROUPS) }
                        )
                    }

                    WorkspaceDrawerItem(
                        tab = WorkspaceTab.SERVER_SETTINGS,
                        selected = uiState.selectedTab == WorkspaceTab.SERVER_SETTINGS,
                        badgeCount = 0,
                        isAlertBadge = false,
                        onClick = { selectTabAndClose(WorkspaceTab.SERVER_SETTINGS) }
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )

                    NavigationDrawerItem(
                        icon = { Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null) },
                        label = { Text(text = "Conexiones", fontWeight = FontWeight.Medium) },
                        selected = false,
                        shape = CircleShape,
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                onBackToServers()
                            }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    val topTitle = if (uiState.selectedTab == WorkspaceTab.CLUSTER_MEMBERS && !isClustered) {
                        "Servidor"
                    } else {
                        uiState.selectedTab.label
                    }
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Abrir menú")
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = topTitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable(enabled = uiState.projects.isNotEmpty()) {
                                                projectMenuExpanded = true
                                            }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${uiState.server?.name ?: "Servidor"} · ${uiState.selectedProject}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (uiState.projects.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Cambiar proyecto",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = projectMenuExpanded,
                                        onDismissRequest = { projectMenuExpanded = false }
                                    ) {
                                        uiState.projects.forEach { proj ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(proj.name, fontWeight = FontWeight.Medium)
                                                        if (proj.description.isNotBlank()) {
                                                            Text(
                                                                proj.description,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                },
                                                trailingIcon = {
                                                    if (proj.name == uiState.selectedProject) {
                                                        Icon(Icons.Default.Check, contentDescription = null)
                                                    }
                                                },
                                                onClick = {
                                                    projectMenuExpanded = false
                                                    onSelectProject(proj.name)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        actions = {
                            LiveEventsBadge(
                                state = uiState.eventsState,
                                onClick = onReconnectEvents
                            )
                            Box {
                                IconButton(onClick = { overflowMenuExpanded = true }) {
                                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Más opciones")
                                }
                                DropdownMenu(
                                    expanded = overflowMenuExpanded,
                                    onDismissRequest = { overflowMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Cambiar tema (${themeMode.label})") },
                                        leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
                                        onClick = {
                                            overflowMenuExpanded = false
                                            showThemeDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    )
                    if (uiState.isMutating) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (uiState.selectedTab) {
                    WorkspaceTab.OVERVIEW -> OverviewTab(
                        selectedProject = uiState.selectedProject,
                        projectObj = uiState.projects.firstOrNull { it.name == uiState.selectedProject },
                        serverInfo = uiState.serverInfo,
                        instances = uiState.instances,
                        storagePools = uiState.storagePools,
                        storageVolumes = uiState.storageVolumes,
                        warnings = uiState.warnings,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onNavigateToTab = onSelectTab,
                        onOpenConnections = onBackToServers
                    )
                    WorkspaceTab.INSTANCES -> InstancesTab(
                        uiState = uiState,
                        onSearchQueryChange = onSearchQueryChange,
                        onFilterSelected = onFilterSelected,
                        onRefresh = onRefresh,
                        onInstanceClick = onInstanceClick,
                        onOpenConsole = onOpenConsole,
                        onInstanceAction = onInstanceAction,
                        onCreateInstance = onCreateInstance,
                        onDeleteInstance = onDeleteInstance
                    )
                    WorkspaceTab.PROFILES -> ProfilesTab(
                        profiles = uiState.profiles,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onCreateProfile = onCreateProfile,
                        onUpdateProfile = onUpdateProfile,
                        onRenameProfile = onRenameProfile,
                        onDeleteProfile = onDeleteProfile
                    )
                    WorkspaceTab.NETWORKS, WorkspaceTab.NETWORK_ACLS, WorkspaceTab.NETWORK_IPAM -> NetworkTab(
                        selectedSubTab = uiState.selectedTab,
                        networks = uiState.networks,
                        networkLeases = uiState.networkLeases,
                        networkAcls = uiState.networkAcls,
                        networkAllocations = uiState.networkAllocations,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onCreateNetwork = onCreateNetwork,
                        onEditNetwork = onEditNetwork,
                        onDeleteNetwork = onDeleteNetwork,
                        onCreateAcl = onCreateNetworkAcl,
                        onUpdateAcl = onUpdateNetworkAcl,
                        onDeleteAcl = onDeleteNetworkAcl
                    )
                    WorkspaceTab.STORAGE_POOLS,
                    WorkspaceTab.STORAGE_VOLUMES,
                    WorkspaceTab.STORAGE_BUCKETS,
                    WorkspaceTab.STORAGE_CUSTOM_ISOS ->
                        StorageTab(
                        selectedSubTab = uiState.selectedTab,
                        storagePools = uiState.storagePools,
                        storageVolumes = uiState.storageVolumes,
                        storageBuckets = uiState.storageBuckets,
                        bucketKeys = uiState.bucketKeys,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onCreatePool = onCreatePool,
                        onUpdatePool = onUpdatePool,
                        onDeletePool = onDeletePool,
                        onCreateVolume = onCreateVolume,
                        onEditVolume = onEditVolume,
                        onRenameVolume = onRenameVolume,
                        onDeleteVolume = onDeleteVolume,
                        onUploadIso = onUploadIso,
                        onCreateBucket = onCreateBucket,
                        onUpdateBucket = onUpdateBucket,
                        onDeleteBucket = onDeleteBucket,
                        onCreateBucketKey = onCreateBucketKey,
                        onDeleteBucketKey = onDeleteBucketKey
                    )
                    WorkspaceTab.IMAGES -> ImagesTab(
                        images = uiState.images,
                        availableProfiles = uiState.profiles.map { it.name },
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onPullRemoteImage = onPullRemoteImage,
                        onUpdateImage = onUpdateImage,
                        onDeleteImage = onDeleteImage,
                        onCreateAlias = onCreateImageAlias,
                        onDeleteAlias = onDeleteImageAlias,
                        onLaunchInstance = onCreateInstance
                    )
                    WorkspaceTab.PROJECT_CONFIG -> ProjectConfigTab(
                        projects = uiState.projects,
                        selectedProject = uiState.selectedProject,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onSelectProject = onSelectProject,
                        onCreateProject = onCreateProject,
                        onUpdateProject = onUpdateProject,
                        onDeleteProject = onDeleteProject
                    )
                    WorkspaceTab.PROJECT_USAGE -> ProjectUsageTab(
                        selectedProject = uiState.selectedProject,
                        projectState = uiState.projectState,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh
                    )
                    WorkspaceTab.CLUSTER_MEMBERS, WorkspaceTab.CLUSTER_GROUPS -> ClusteringTab(
                        selectedSubTab = uiState.selectedTab,
                        isClustered = isClustered,
                        serverInfo = uiState.serverInfo,
                        members = uiState.clusterMembers,
                        clusterGroups = uiState.clusterGroups,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onUpdateMember = onUpdateClusterMember,
                        onMemberStateAction = onClusterMemberStateAction,
                        onCreateGroup = onCreateClusterGroup,
                        onUpdateGroup = onUpdateClusterGroup,
                        onDeleteGroup = onDeleteClusterGroup
                    )
                    WorkspaceTab.OPERATIONS -> ActivityTab(
                        operations = uiState.operations,
                        recentEvents = uiState.recentEvents,
                        agentPort = uiState.server?.agentPort,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onCancelOperation = onCancelOperation
                    )
                    WorkspaceTab.WARNINGS -> WarningsTab(
                        warnings = uiState.warnings,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onUpdateWarningStatus = onUpdateWarningStatus,
                        onDeleteWarning = onDeleteWarning
                    )
                    WorkspaceTab.PERMISSIONS_IDENTITIES,
                    WorkspaceTab.PERMISSIONS_GROUPS,
                    WorkspaceTab.PERMISSIONS_IDP_GROUPS -> PermissionsTab(
                        selectedSubTab = uiState.selectedTab,
                        hasAccessManagement = uiState.hasAccessManagement,
                        projects = uiState.projects,
                        certificates = uiState.certificates,
                        authIdentities = uiState.authIdentities,
                        authGroups = uiState.authGroups,
                        idpGroups = uiState.idpGroups,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onUpdateCertificate = onUpdateCertificate,
                        onDeleteCertificate = onDeleteCertificate,
                        onDeleteAuthIdentity = onDeleteAuthIdentity,
                        onCreateAuthGroup = onCreateAuthGroup,
                        onUpdateAuthGroup = onUpdateAuthGroup,
                        onDeleteAuthGroup = onDeleteAuthGroup,
                        onCreateIdpGroup = onCreateIdpGroup,
                        onUpdateIdpGroup = onUpdateIdpGroup,
                        onDeleteIdpGroup = onDeleteIdpGroup
                    )
                    WorkspaceTab.SERVER_SETTINGS -> ServerSettingsTab(
                        serverInfo = uiState.serverInfo,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRefresh,
                        onSaveConfig = onSaveServerConfig
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerAccordionHeader(
    label: String,
    @DrawableRes iconRes: Int,
    expanded: Boolean,
    badgeCount: Int,
    hasActiveChild: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        },
        label = {
            Text(
                text = label,
                fontWeight = if (hasActiveChild) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        badge = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (badgeCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        selected = false,
        onClick = onToggle,
        shape = CircleShape,
        colors = NavigationDrawerItemDefaults.colors(
            unselectedIconColor = if (hasActiveChild) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = if (hasActiveChild) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )

    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Column(modifier = Modifier.padding(start = 20.dp)) {
            content()
        }
    }
}

@Composable
private fun WorkspaceDrawerSubItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier
            .padding(NavigationDrawerItemDefaults.ItemPadding)
            .height(42.dp)
    )
}

@Composable
private fun WorkspaceDrawerItem(
    tab: WorkspaceTab,
    selected: Boolean,
    badgeCount: Int,
    isAlertBadge: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                painter = painterResource(tab.iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        },
        label = {
            Text(
                text = tab.label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        badge = if (badgeCount > 0) {
            {
                Surface(
                    shape = CircleShape,
                    color = when {
                        isAlertBadge -> MaterialTheme.colorScheme.errorContainer
                        selected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = when {
                        isAlertBadge -> MaterialTheme.colorScheme.onErrorContainer
                        selected -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        } else {
            null
        },
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}

@Composable
private fun LiveEventsBadge(
    state: EventsConnectionState,
    onClick: () -> Unit
) {
    val (dotColor, label) = when (state) {
        EventsConnectionState.CONNECTED -> Color(0xFF2E7D32) to "En vivo"
        EventsConnectionState.CONNECTING -> Color(0xFFEF6C00) to "Conectando"
        EventsConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline to "Offline"
    }

    Surface(
        onClick = onClick,
        color = dotColor.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.padding(end = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor
            )
        }
    }
}

@Composable
private fun ActivityTab(
    operations: List<IncusOperation>,
    recentEvents: List<IncusEventMessage>,
    agentPort: Int?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCancelOperation: (operationId: String) -> Unit
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column {
                            Text(
                                "Restauración de backups del servidor",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                if (agentPort != null) {
                                    "Agente configurado en puerto :$agentPort. Se integrará en la fase final."
                                } else {
                                    "El agente ligero para restaurar backups locales se integrará en la fase final."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Operaciones del proyecto (${operations.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (operations.isEmpty()) {
                item {
                    Text(
                        text = "Sin operaciones activas ni recientes registradas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(operations, key = { it.id.ifBlank { it.createdAt + it.description } }) { op ->
                    OperationCard(op = op, onCancel = { onCancelOperation(op.id) })
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    text = "Eventos en tiempo real (/1.0/events · ${recentEvents.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (recentEvents.isEmpty()) {
                item {
                    Text(
                        text = "Esperando eventos WebSocket del servidor Incus...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(recentEvents) { event ->
                    EventCard(event)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun OperationCard(
    op: IncusOperation,
    onCancel: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = op.description.ifBlank { op.opClass.ifBlank { "Operación" } },
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(status = op.status)
            }
            if (op.err.isNotBlank()) {
                Text(
                    text = op.err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Actualizado: ${Formatters.formatIsoDate(op.updatedAt.ifBlank { op.createdAt })}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (op.mayCancel && op.status.equals("Running", ignoreCase = true) && op.id.isNotBlank()) {
                    TextButton(onClick = onCancel) {
                        Icon(Icons.Default.Cancel, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Cancelar", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventCard(event: IncusEventMessage) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${event.type.uppercase()}${if (event.project.isNotBlank()) " · ${event.project}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = Formatters.formatIsoDate(event.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val summary = event.metadata?.toString()?.take(180).orEmpty()
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WorkspaceDrawerMenuPreview() {
    IncusMobileTheme(themeMode = AppThemeMode.DARK, dynamicColor = false) {
        Surface {
            Column(modifier = Modifier.width(304.dp).padding(vertical = 12.dp)) {
                WorkspaceDrawerItem(
                    tab = WorkspaceTab.OVERVIEW,
                    selected = false,
                    badgeCount = 0,
                    isAlertBadge = false,
                    onClick = {}
                )
                WorkspaceDrawerItem(
                    tab = WorkspaceTab.INSTANCES,
                    selected = false,
                    badgeCount = 5,
                    isAlertBadge = false,
                    onClick = {}
                )
                WorkspaceDrawerItem(
                    tab = WorkspaceTab.PROFILES,
                    selected = true,
                    badgeCount = 2,
                    isAlertBadge = false,
                    onClick = {}
                )
                DrawerAccordionHeader(
                    label = "Redes",
                    iconRes = R.drawable.ic_incus_nav_network,
                    expanded = true,
                    badgeCount = 3,
                    hasActiveChild = false,
                    onToggle = {}
                ) {
                    WorkspaceDrawerSubItem(label = "Redes", selected = false, onClick = {})
                    WorkspaceDrawerSubItem(label = "ACLs", selected = false, onClick = {})
                    WorkspaceDrawerSubItem(label = "IPAM", selected = false, onClick = {})
                }
            }
        }
    }
}
