package com.gatobolso.incus_admin.feature.workspace

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.core.network.IncusStorageBucket
import com.gatobolso.incus_admin.core.network.IncusStorageBucketKey
import com.gatobolso.incus_admin.core.network.IncusStoragePool
import com.gatobolso.incus_admin.core.network.IncusStorageVolume
import java.io.InputStream

@Composable
fun StorageTab(
    selectedSubTab: WorkspaceTab,
    storagePools: List<IncusStoragePool>,
    storageVolumes: Map<String, List<IncusStorageVolume>>,
    storageBuckets: List<IncusStorageBucket>,
    bucketKeys: Map<String, List<IncusStorageBucketKey>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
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
    onDeleteBucketKey: (poolName: String, bucketName: String, keyName: String) -> Unit = { _, _, _ -> }
) {
    when (selectedSubTab) {
        WorkspaceTab.STORAGE_VOLUMES -> StorageVolumesContent(
            storagePools = storagePools,
            storageVolumes = storageVolumes,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateVolume = onCreateVolume,
            onEditVolume = onEditVolume,
            onRenameVolume = onRenameVolume,
            onDeleteVolume = onDeleteVolume,
            modifier = modifier
        )
        WorkspaceTab.STORAGE_BUCKETS -> StorageBucketsContent(
            storagePools = storagePools,
            storageBuckets = storageBuckets,
            bucketKeys = bucketKeys,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateBucket = onCreateBucket,
            onUpdateBucket = onUpdateBucket,
            onDeleteBucket = onDeleteBucket,
            onCreateBucketKey = onCreateBucketKey,
            onDeleteBucketKey = onDeleteBucketKey,
            modifier = modifier
        )
        WorkspaceTab.STORAGE_CUSTOM_ISOS -> StorageCustomIsosContent(
            storagePools = storagePools,
            storageVolumes = storageVolumes,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onUploadIso = onUploadIso,
            onDeleteVolume = onDeleteVolume,
            modifier = modifier
        )
        else -> StoragePoolsContent(
            storagePools = storagePools,
            storageVolumes = storageVolumes,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreatePool = onCreatePool,
            onUpdatePool = onUpdatePool,
            onDeletePool = onDeletePool,
            onCreateVolume = onCreateVolume,
            onEditVolume = onEditVolume,
            onRenameVolume = onRenameVolume,
            onDeleteVolume = onDeleteVolume,
            modifier = modifier
        )
    }
}

@Composable
private fun StoragePoolsContent(
    storagePools: List<IncusStoragePool>,
    storageVolumes: Map<String, List<IncusStorageVolume>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreatePool: (name: String, driver: String, source: String?, size: String?, description: String) -> Unit,
    onUpdatePool: (poolName: String, description: String, config: Map<String, String>) -> Unit,
    onDeletePool: (poolName: String) -> Unit,
    onCreateVolume: (poolName: String, name: String, type: String, contentType: String, size: String?, description: String) -> Unit,
    onEditVolume: (poolName: String, name: String, type: String, size: String?, description: String) -> Unit,
    onRenameVolume: (poolName: String, type: String, oldName: String, newName: String) -> Unit,
    onDeleteVolume: (poolName: String, name: String, type: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreatePoolDialog by remember { mutableStateOf(false) }
    var poolToEdit by remember { mutableStateOf<IncusStoragePool?>(null) }
    var poolToDelete by remember { mutableStateOf<IncusStoragePool?>(null) }
    var showCreateDialogForPool by remember { mutableStateOf<String?>(null) }
    var volumeToEdit by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }
    var volumeToRename by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }
    var volumeToDelete by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (storagePools.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Storage, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text("No se encontraron Storage Pools", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Desliza hacia abajo para actualizar o crea un pool nuevo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                val totalVolumes = storageVolumes.values.sumOf { it.size }
                val drivers = storagePools.map { it.driver }.distinct().filter { it.isNotBlank() }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Storage, null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Storage Pools (${storagePools.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$totalVolumes volúmenes · Drivers: ${drivers.joinToString()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { showCreatePoolDialog = true }) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Nuevo", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    items(storagePools, key = { it.name }) { pool ->
                        val volumes = storageVolumes[pool.name].orEmpty()
                        CompactStoragePoolCard(
                            pool = pool,
                            volumes = volumes,
                            onEditPoolClick = { poolToEdit = pool },
                            onDeletePoolClick = { poolToDelete = pool },
                            onCreateVolumeClick = { showCreateDialogForPool = pool.name },
                            onEditVolumeClick = { vol -> volumeToEdit = pool.name to vol },
                            onRenameVolumeClick = { vol -> volumeToRename = pool.name to vol },
                            onDeleteVolumeClick = { vol -> volumeToDelete = pool.name to vol }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreatePoolDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Crear pool") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showCreatePoolDialog) {
        CreateStoragePoolDialog(
            onDismiss = { showCreatePoolDialog = false },
            onConfirm = { name, driver, source, size, desc ->
                onCreatePool(name, driver, source, size, desc)
                showCreatePoolDialog = false
            }
        )
    }

    poolToEdit?.let { pool ->
        EditStoragePoolDialog(
            pool = pool,
            onDismiss = { poolToEdit = null },
            onConfirm = { desc, config ->
                poolToEdit = null
                onUpdatePool(pool.name, desc, config)
            }
        )
    }

    poolToDelete?.let { pool ->
        AlertDialog(
            onDismissRequest = { poolToDelete = null },
            title = { Text("¿Eliminar Storage Pool?") },
            text = { Text("Se eliminará el pool '${pool.name}'. Debe estar vacío para poder eliminarse.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        poolToDelete = null
                        onDeletePool(pool.name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { poolToDelete = null }) { Text("Cancelar") }
            }
        )
    }

    showCreateDialogForPool?.let { poolName ->
        CreateVolumeDialog(
            availablePools = listOf(poolName),
            initialPool = poolName,
            onDismiss = { showCreateDialogForPool = null },
            onConfirm = { selectedPool, name, type, contentType, size, desc ->
                onCreateVolume(selectedPool, name, type, contentType, size, desc)
                showCreateDialogForPool = null
            }
        )
    }

    volumeToEdit?.let { (poolName, vol) ->
        EditVolumeDialog(
            volume = vol,
            onDismiss = { volumeToEdit = null },
            onConfirm = { size, desc ->
                onEditVolume(poolName, vol.name, vol.type, size, desc)
                volumeToEdit = null
            }
        )
    }

    volumeToRename?.let { (poolName, vol) ->
        RenameVolumeDialog(
            volume = vol,
            onDismiss = { volumeToRename = null },
            onConfirm = { newName ->
                volumeToRename = null
                onRenameVolume(poolName, vol.type, vol.name, newName)
            }
        )
    }

    volumeToDelete?.let { (poolName, vol) ->
        AlertDialog(
            onDismissRequest = { volumeToDelete = null },
            title = { Text("Eliminar volumen") },
            text = { Text("¿Seguro que deseas eliminar el volumen '${vol.name}'? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteVolume(poolName, vol.name, vol.type)
                        volumeToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { volumeToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactStoragePoolCard(
    pool: IncusStoragePool,
    volumes: List<IncusStorageVolume>,
    onEditPoolClick: () -> Unit,
    onDeletePoolClick: () -> Unit,
    onCreateVolumeClick: () -> Unit,
    onEditVolumeClick: (IncusStorageVolume) -> Unit,
    onRenameVolumeClick: (IncusStorageVolume) -> Unit,
    onDeleteVolumeClick: (IncusStorageVolume) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedVolumeFilter by remember { mutableStateOf("all") }

    val filteredVolumes = remember(volumes, selectedVolumeFilter) {
        when (selectedVolumeFilter) {
            "custom" -> volumes.filter { it.type == "custom" }
            "container" -> volumes.filter { it.type == "container" }
            "vm" -> volumes.filter { it.type == "virtual-machine" }
            "image" -> volumes.filter { it.type == "image" }
            else -> volumes
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = pool.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = pool.driver.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditPoolClick, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar pool", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDeletePoolClick, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar pool", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = onCreateVolumeClick, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Crear volumen", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expanded) "Colapsar" else "Expandir"
                        )
                    }
                }
            }

            if (pool.description.isNotBlank()) {
                Text(pool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val source = pool.config["source"]
                if (!source.isNullOrBlank()) {
                    AssistChip(
                        onClick = {},
                        label = { Text("Fuente: $source", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Default.SdStorage, null, modifier = Modifier.size(14.dp)) }
                    )
                }

                val size = pool.config["size"]
                if (!size.isNullOrBlank()) {
                    AssistChip(
                        onClick = {},
                        label = { Text("Tamaño: $size", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Default.Storage, null, modifier = Modifier.size(14.dp)) }
                    )
                }

                AssistChip(
                    onClick = { expanded = !expanded },
                    label = { Text("${volumes.size} volúmenes", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.FolderZip, null, modifier = Modifier.size(14.dp)) }
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Volúmenes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onCreateVolumeClick) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Añadir", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (volumes.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            FilterChip(
                                selected = selectedVolumeFilter == "all",
                                onClick = { selectedVolumeFilter = "all" },
                                label = { Text("Todos (${volumes.size})", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = selectedVolumeFilter == "custom",
                                onClick = { selectedVolumeFilter = "custom" },
                                label = { Text("Custom (${volumes.count { it.type == "custom" }})", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = selectedVolumeFilter == "container",
                                onClick = { selectedVolumeFilter = "container" },
                                label = { Text("Contenedor (${volumes.count { it.type == "container" }})", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = selectedVolumeFilter == "vm",
                                onClick = { selectedVolumeFilter = "vm" },
                                label = { Text("VM (${volumes.count { it.type == "virtual-machine" }})", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (filteredVolumes.isEmpty()) {
                        Text(
                            text = if (volumes.isEmpty()) "No hay volúmenes en este pool." else "No hay volúmenes para el filtro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            filteredVolumes.forEach { vol ->
                                CompactVolumeItemCard(
                                    poolName = null,
                                    volume = vol,
                                    onEditClick = { onEditVolumeClick(vol) },
                                    onRenameClick = { onRenameVolumeClick(vol) },
                                    onDeleteClick = { onDeleteVolumeClick(vol) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StorageVolumesContent(
    storagePools: List<IncusStoragePool>,
    storageVolumes: Map<String, List<IncusStorageVolume>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateVolume: (poolName: String, name: String, type: String, contentType: String, size: String?, description: String) -> Unit,
    onEditVolume: (poolName: String, name: String, type: String, size: String?, description: String) -> Unit,
    onRenameVolume: (poolName: String, type: String, oldName: String, newName: String) -> Unit,
    onDeleteVolume: (poolName: String, name: String, type: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterType by remember { mutableStateOf("all") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var volumeToEdit by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }
    var volumeToRename by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }
    var volumeToDelete by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }

    val allVolumes = remember(storageVolumes) {
        storageVolumes.entries.flatMap { (poolName, vols) ->
            vols.filter { !it.contentType.equals("iso", ignoreCase = true) }
                .map { poolName to it }
        }
    }
    val filtered = remember(allVolumes, filterType) {
        if (filterType == "all") allVolumes else allVolumes.filter { it.second.type == filterType }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = filterType == "all", onClick = { filterType = "all" }, label = { Text("Todos (${allVolumes.size})") })
                FilterChip(selected = filterType == "custom", onClick = { filterType = "custom" }, label = { Text("Custom (${allVolumes.count { it.second.type == "custom" }})") })
                FilterChip(selected = filterType == "container", onClick = { filterType = "container" }, label = { Text("Contenedor (${allVolumes.count { it.second.type == "container" }})") })
                FilterChip(selected = filterType == "virtual-machine", onClick = { filterType = "virtual-machine" }, label = { Text("VM (${allVolumes.count { it.second.type == "virtual-machine" }})") })
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 64.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No hay volúmenes que mostrar.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { (pool, v) -> "$pool/${v.type}/${v.name}" }) { (pool, vol) ->
                            CompactVolumeItemCard(
                                poolName = pool,
                                volume = vol,
                                onEditClick = { volumeToEdit = pool to vol },
                                onRenameClick = { volumeToRename = pool to vol },
                                onDeleteClick = { volumeToDelete = pool to vol }
                            )
                        }
                    }
                }
            }
        }

        if (storagePools.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Crear volumen") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    if (showCreateDialog && storagePools.isNotEmpty()) {
        CreateVolumeDialog(
            availablePools = storagePools.map { it.name },
            initialPool = storagePools.first().name,
            onDismiss = { showCreateDialog = false },
            onConfirm = { pool, name, type, contentType, size, desc ->
                showCreateDialog = false
                onCreateVolume(pool, name, type, contentType, size, desc)
            }
        )
    }

    volumeToEdit?.let { (pool, vol) ->
        EditVolumeDialog(
            volume = vol,
            onDismiss = { volumeToEdit = null },
            onConfirm = { size, desc ->
                volumeToEdit = null
                onEditVolume(pool, vol.name, vol.type, size, desc)
            }
        )
    }

    volumeToRename?.let { (pool, vol) ->
        RenameVolumeDialog(
            volume = vol,
            onDismiss = { volumeToRename = null },
            onConfirm = { newName ->
                volumeToRename = null
                onRenameVolume(pool, vol.type, vol.name, newName)
            }
        )
    }

    volumeToDelete?.let { (pool, vol) ->
        AlertDialog(
            onDismissRequest = { volumeToDelete = null },
            title = { Text("Eliminar volumen") },
            text = { Text("¿Eliminar '${vol.name}' del pool '$pool'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        volumeToDelete = null
                        onDeleteVolume(pool, vol.name, vol.type)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { volumeToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CompactVolumeItemCard(
    poolName: String?,
    volume: IncusStorageVolume,
    onEditClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = when (volume.type) {
                        "virtual-machine" -> Icons.Default.Memory
                        "container" -> Icons.Default.Layers
                        "image" -> Icons.Default.FolderZip
                        else -> Icons.Default.SdStorage
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = volume.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = volume.type,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    val size = volume.config["size"]
                    val descStr = listOfNotNull(
                        poolName?.let { "Pool: $it" },
                        size?.let { "Tamaño: $it" },
                        volume.contentType.takeIf { it.isNotBlank() }?.let { "Formato: $it" }
                    ).joinToString(" · ")

                    if (descStr.isNotBlank()) {
                        Text(
                            text = descStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEditClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                }
                if (volume.type == "custom") {
                    IconButton(onClick = onRenameClick, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.DriveFileRenameOutline, contentDescription = "Renombrar", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StorageBucketsContent(
    storagePools: List<IncusStoragePool>,
    storageBuckets: List<IncusStorageBucket>,
    bucketKeys: Map<String, List<IncusStorageBucketKey>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateBucket: (poolName: String, name: String, description: String, config: Map<String, String>) -> Unit,
    onUpdateBucket: (poolName: String, bucketName: String, description: String, config: Map<String, String>) -> Unit,
    onDeleteBucket: (poolName: String, bucketName: String) -> Unit,
    onCreateBucketKey: (poolName: String, bucketName: String, keyName: String, role: String, description: String, onCreated: (IncusStorageBucketKey) -> Unit) -> Unit,
    onDeleteBucketKey: (poolName: String, bucketName: String, keyName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var bucketToEdit by remember { mutableStateOf<IncusStorageBucket?>(null) }
    var bucketToDelete by remember { mutableStateOf<IncusStorageBucket?>(null) }
    var bucketForKeys by remember { mutableStateOf<IncusStorageBucket?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (storageBuckets.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Inventory2, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text("No hay buckets S3", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Desliza hacia abajo o crea un bucket en un pool compatible.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Storage Buckets (${storageBuckets.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    items(storageBuckets, key = { "${it.pool}/${it.name}" }) { bucket ->
                        val keys = bucketKeys["${bucket.pool}/${bucket.name}"].orEmpty()
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Inventory2, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(bucket.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Row {
                                        IconButton(onClick = { bucketForKeys = bucket }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Key, contentDescription = "Claves", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { bucketToEdit = bucket }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { bucketToDelete = bucket }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (bucket.description.isNotBlank()) {
                                    Text(bucket.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AssistChip(onClick = {}, label = { Text("Pool: ${bucket.pool}", style = MaterialTheme.typography.labelSmall) })
                                    bucket.config["size"]?.takeIf { it.isNotBlank() }?.let {
                                        AssistChip(onClick = {}, label = { Text("Cuota: $it", style = MaterialTheme.typography.labelSmall) })
                                    }
                                    AssistChip(onClick = { bucketForKeys = bucket }, label = { Text("${keys.size} claves", style = MaterialTheme.typography.labelSmall) })
                                }
                            }
                        }
                    }
                }
            }
        }

        if (storagePools.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Crear bucket") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    if (showCreateDialog && storagePools.isNotEmpty()) {
        BucketEditorDialog(
            title = "Crear bucket",
            availablePools = storagePools.map { it.name },
            initialPool = storagePools.first().name,
            initialName = "",
            initialDescription = "",
            initialConfig = emptyMap(),
            isCreate = true,
            onDismiss = { showCreateDialog = false },
            onConfirm = { pool, name, desc, cfg ->
                showCreateDialog = false
                onCreateBucket(pool, name, desc, cfg)
            }
        )
    }

    bucketToEdit?.let { bucket ->
        BucketEditorDialog(
            title = "Editar bucket '${bucket.name}'",
            availablePools = listOf(bucket.pool),
            initialPool = bucket.pool,
            initialName = bucket.name,
            initialDescription = bucket.description,
            initialConfig = bucket.config,
            isCreate = false,
            onDismiss = { bucketToEdit = null },
            onConfirm = { _, _, desc, cfg ->
                bucketToEdit = null
                onUpdateBucket(bucket.pool, bucket.name, desc, cfg)
            }
        )
    }

    bucketToDelete?.let { bucket ->
        AlertDialog(
            onDismissRequest = { bucketToDelete = null },
            title = { Text("¿Eliminar bucket?") },
            text = { Text("Se eliminará el bucket '${bucket.name}' del pool '${bucket.pool}'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        bucketToDelete = null
                        onDeleteBucket(bucket.pool, bucket.name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { bucketToDelete = null }) { Text("Cancelar") }
            }
        )
    }

    bucketForKeys?.let { bucket ->
        val keys = bucketKeys["${bucket.pool}/${bucket.name}"].orEmpty()
        BucketKeysDialog(
            bucket = bucket,
            keys = keys,
            onDismiss = { bucketForKeys = null },
            onCreateKey = { keyName, role, desc, onCreated ->
                onCreateBucketKey(bucket.pool, bucket.name, keyName, role, desc, onCreated)
            },
            onDeleteKey = { keyName ->
                onDeleteBucketKey(bucket.pool, bucket.name, keyName)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BucketEditorDialog(
    title: String,
    availablePools: List<String>,
    initialPool: String,
    initialName: String,
    initialDescription: String,
    initialConfig: Map<String, String>,
    isCreate: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (pool: String, name: String, description: String, config: Map<String, String>) -> Unit
) {
    var pool by remember(initialPool) { mutableStateOf(initialPool) }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    val configMap = remember(initialConfig) {
        mutableStateMapOf<String, String>().apply { putAll(initialConfig) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isCreate && availablePools.size > 1) {
                    Text("Pool:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availablePools.forEach { p ->
                            FilterChip(selected = pool == p, onClick = { pool = p }, label = { Text(p) })
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (isCreate) name = it },
                    enabled = isCreate,
                    label = { Text("Nombre del bucket") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                EditableKeyValueSection(
                    title = "Configuración",
                    entries = configMap.toMap(),
                    onEntriesChange = { updated ->
                        configMap.clear()
                        configMap.putAll(updated)
                    },
                    suggestedKeys = listOf("size")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pool, name.trim(), description.trim(), configMap.toMap()) },
                enabled = name.isNotBlank() && pool.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun BucketKeysDialog(
    bucket: IncusStorageBucket,
    keys: List<IncusStorageBucketKey>,
    onDismiss: () -> Unit,
    onCreateKey: (keyName: String, role: String, description: String, onCreated: (IncusStorageBucketKey) -> Unit) -> Unit,
    onDeleteKey: (keyName: String) -> Unit
) {
    val context = LocalContext.current
    var keyName by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("read-only") }
    var description by remember { mutableStateOf("") }
    var newlyCreatedKey by remember { mutableStateOf<IncusStorageBucketKey?>(null) }

    fun copy(label: String, text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Claves S3 · ${bucket.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                newlyCreatedKey?.let { created ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Clave creada (guarda el secret):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Access: ${created.accessKey}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.weight(1f))
                                IconButton(onClick = { copy("Access Key", created.accessKey) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Secret: ${created.secretKey}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.weight(1f))
                                IconButton(onClick = { copy("Secret Key", created.secretKey) }, modifier = Modifier.size(26.dp)) {
                                    Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                if (keys.isEmpty()) {
                    Text("Sin claves registradas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    keys.forEach { k ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${k.name} (${k.role})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (k.accessKey.isNotBlank()) {
                                        Text("Access: ${k.accessKey}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                                    }
                                }
                                IconButton(onClick = { onDeleteKey(k.name) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Text("Crear clave", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = keyName, onValueChange = { keyName = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = role == "read-only", onClick = { role = "read-only" })
                    Text("read-only", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    RadioButton(selected = role == "admin", onClick = { role = "admin" })
                    Text("admin", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateKey(keyName.trim(), role, description.trim()) { created ->
                            newlyCreatedKey = created
                        }
                        keyName = ""
                        description = ""
                    },
                    enabled = keyName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Crear clave")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StorageCustomIsosContent(
    storagePools: List<IncusStoragePool>,
    storageVolumes: Map<String, List<IncusStorageVolume>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onUploadIso: (poolName: String, isoName: String, contentLength: Long, openStream: () -> InputStream?) -> Unit,
    onDeleteVolume: (poolName: String, name: String, type: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showUploadDialog by remember { mutableStateOf(false) }
    var targetPoolForUpload by remember(storagePools) { mutableStateOf(storagePools.firstOrNull()?.name.orEmpty()) }
    var isoNameInput by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedSize by remember { mutableLongStateOf(-1L) }
    var isoToDelete by remember { mutableStateOf<Pair<String, IncusStorageVolume>?>(null) }

    val isoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        val fileName = cursor.getString(nameIdx).orEmpty()
                        isoNameInput = fileName.removeSuffix(".iso").ifBlank { fileName }
                    }
                    if (sizeIdx >= 0) {
                        selectedSize = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
    }

    val isos = remember(storageVolumes) {
        storageVolumes.entries.flatMap { (pool, vols) ->
            vols.filter { it.contentType.equals("iso", ignoreCase = true) }.map { pool to it }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (isos.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Album, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text("Sin ISOs personalizadas", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Sube una imagen ISO para arrancarla en tus máquinas virtuales.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "ISOs personalizadas (${isos.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    items(isos, key = { (pool, v) -> "$pool/${v.name}" }) { (pool, vol) ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Album, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(vol.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        val sizeTxt = vol.config["size"]?.let { " · $it" }.orEmpty()
                                        Text("Pool: $pool$sizeTxt · ${vol.usedBy.size} usos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { isoToDelete = pool to vol }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar ISO", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (storagePools.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = {
                    if (targetPoolForUpload.isBlank()) targetPoolForUpload = storagePools.first().name
                    selectedUri = null
                    isoNameInput = ""
                    selectedSize = -1L
                    showUploadDialog = true
                },
                icon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                text = { Text("Subir ISO") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    if (showUploadDialog && storagePools.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            title = { Text("Subir ISO personalizada") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (storagePools.size > 1) {
                        Text("Pool de destino:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            storagePools.forEach { p ->
                                FilterChip(
                                    selected = targetPoolForUpload == p.name,
                                    onClick = { targetPoolForUpload = p.name },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { isoLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (selectedUri == null) "Seleccionar archivo .iso" else "Archivo seleccionado")
                    }
                    OutlinedTextField(
                        value = isoNameInput,
                        onValueChange = { isoNameInput = it },
                        label = { Text("Nombre de la ISO en Incus") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = selectedUri ?: return@Button
                        val pool = targetPoolForUpload.ifBlank { storagePools.first().name }
                        val name = isoNameInput.trim()
                        showUploadDialog = false
                        onUploadIso(pool, name, selectedSize) {
                            context.contentResolver.openInputStream(uri)
                        }
                    },
                    enabled = selectedUri != null && isoNameInput.isNotBlank()
                ) { Text("Subir") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showUploadDialog = false }) { Text("Cancelar") }
            }
        )
    }

    isoToDelete?.let { (pool, vol) ->
        AlertDialog(
            onDismissRequest = { isoToDelete = null },
            title = { Text("¿Eliminar ISO?") },
            text = { Text("Se eliminará la ISO '${vol.name}' del pool '$pool'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        isoToDelete = null
                        onDeleteVolume(pool, vol.name, vol.type)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { isoToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateVolumeDialog(
    availablePools: List<String>,
    initialPool: String,
    onDismiss: () -> Unit,
    onConfirm: (poolName: String, name: String, type: String, contentType: String, size: String?, description: String) -> Unit
) {
    var selectedPool by remember(initialPool) { mutableStateOf(initialPool) }
    var name by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("10GiB") }
    var contentType by remember { mutableStateOf("filesystem") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear volumen") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (availablePools.size > 1) {
                    Text("Pool:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availablePools.forEach { p ->
                            FilterChip(selected = selectedPool == p, onClick = { selectedPool = p }, label = { Text(p) })
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del volumen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = size,
                    onValueChange = { size = it },
                    label = { Text("Tamaño (ej. 10GiB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Formato de contenido:", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = contentType == "filesystem", onClick = { contentType = "filesystem" })
                    Text("Filesystem", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(selected = contentType == "block", onClick = { contentType = "block" })
                    Text("Block", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(selectedPool, name, "custom", contentType, size.ifBlank { null }, description)
                    }
                },
                enabled = name.isNotBlank() && selectedPool.isNotBlank()
            ) { Text("Crear") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EditVolumeDialog(
    volume: IncusStorageVolume,
    onDismiss: () -> Unit,
    onConfirm: (size: String?, description: String) -> Unit
) {
    var size by remember(volume) { mutableStateOf(volume.config["size"].orEmpty()) }
    var description by remember(volume) { mutableStateOf(volume.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar volumen '${volume.name}'") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = size,
                    onValueChange = { size = it },
                    label = { Text("Tamaño (ej. 20GiB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(size.ifBlank { null }, description) }) { Text("Guardar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun RenameVolumeDialog(
    volume: IncusStorageVolume,
    onDismiss: () -> Unit,
    onConfirm: (newName: String) -> Unit
) {
    var newName by remember(volume) { mutableStateOf(volume.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renombrar volumen") },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Nuevo nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(newName.trim()) },
                enabled = newName.isNotBlank() && newName.trim() != volume.name
            ) { Text("Renombrar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateStoragePoolDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, driver: String, source: String?, size: String?, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var driver by remember { mutableStateOf("dir") }
    var source by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear Storage Pool") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del pool (ej. pool2)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Driver de almacenamiento:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("dir", "zfs", "btrfs", "lvm", "ceph").forEach { d ->
                        FilterChip(selected = driver == d, onClick = { driver = d }, label = { Text(d.uppercase(), style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Fuente / Ruta / Zpool (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = size, onValueChange = { size = it }, label = { Text("Tamaño (ej. 50GiB, opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, driver, source.ifBlank { null }, size.ifBlank { null }, description)
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Crear") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EditStoragePoolDialog(
    pool: IncusStoragePool,
    onDismiss: () -> Unit,
    onConfirm: (description: String, config: Map<String, String>) -> Unit
) {
    var description by remember(pool) { mutableStateOf(pool.description) }
    val configMap = remember(pool) {
        mutableStateMapOf<String, String>().apply { putAll(pool.config) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar pool '${pool.name}'") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                EditableKeyValueSection(
                    title = "Configuración del pool",
                    entries = configMap.toMap(),
                    onEntriesChange = { updated ->
                        configMap.clear()
                        configMap.putAll(updated)
                    },
                    suggestedKeys = listOf("size", "source", "volume.size", "rsync.compression")
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(description.trim(), configMap.toMap()) }) { Text("Guardar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
