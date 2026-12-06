package com.gatobolso.incus_admin.feature.workspace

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
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.core.network.IncusImage
import com.gatobolso.incus_admin.core.util.Formatters

@Composable
fun ImagesTab(
    images: List<IncusImage>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    availableProfiles: List<String> = emptyList(),
    onPullRemoteImage: (remoteServer: String, alias: String, autoUpdate: Boolean, public: Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateImage: (fingerprint: String, public: Boolean, autoUpdate: Boolean, properties: Map<String, String>) -> Unit = { _, _, _, _ -> },
    onDeleteImage: (fingerprint: String) -> Unit = {},
    onCreateAlias: (fingerprint: String, aliasName: String, description: String) -> Unit = { _, _, _ -> },
    onDeleteAlias: (aliasName: String) -> Unit = {},
    onLaunchInstance: (
        name: String,
        type: String,
        description: String,
        profiles: List<String>,
        sourceFingerprint: String?,
        remoteServer: String?,
        remoteAlias: String?,
        startAfterCreate: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> }
) {
    var showPullDialog by remember { mutableStateOf(false) }
    var imageToEdit by remember { mutableStateOf<IncusImage?>(null) }
    var imageForAliases by remember { mutableStateOf<IncusImage?>(null) }
    var imageToLaunch by remember { mutableStateOf<IncusImage?>(null) }
    var imageToDelete by remember { mutableStateOf<IncusImage?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (images.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.FolderZip,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("No se encontraron imágenes locales", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Desliza hacia abajo para actualizar o descarga una imagen remota.",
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
                        Spacer(modifier = Modifier.height(4.dp))
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Imágenes locales (${images.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { showPullDialog = true }) {
                                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Descargar")
                                }
                            }
                        }
                    }

                    items(images, key = { it.fingerprint }) { img ->
                        ImageItemCard(
                            image = img,
                            onLaunch = { imageToLaunch = img },
                            onEdit = { imageToEdit = img },
                            onManageAliases = { imageForAliases = img },
                            onDelete = { imageToDelete = img }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showPullDialog = true },
            icon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
            text = { Text("Descargar imagen") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showPullDialog) {
        PullRemoteImageDialog(
            onDismiss = { showPullDialog = false },
            onConfirm = { server, alias, autoUpdate, public ->
                showPullDialog = false
                onPullRemoteImage(server, alias, autoUpdate, public)
            }
        )
    }

    imageToEdit?.let { img ->
        EditImageDialog(
            image = img,
            onDismiss = { imageToEdit = null },
            onConfirm = { public, autoUpdate, props ->
                imageToEdit = null
                onUpdateImage(img.fingerprint, public, autoUpdate, props)
            }
        )
    }

    imageForAliases?.let { img ->
        val freshImg = images.firstOrNull { it.fingerprint == img.fingerprint } ?: img
        ManageAliasesDialog(
            image = freshImg,
            onDismiss = { imageForAliases = null },
            onAddAlias = { name, desc -> onCreateAlias(freshImg.fingerprint, name, desc) },
            onDeleteAlias = { aliasName -> onDeleteAlias(aliasName) }
        )
    }

    imageToLaunch?.let { img ->
        CreateInstanceDialog(
            availableImages = images,
            availableProfiles = availableProfiles,
            preselectedImage = img,
            onDismiss = { imageToLaunch = null },
            onConfirm = { name, type, desc, profiles, fp, remoteServer, remoteAlias, start ->
                imageToLaunch = null
                onLaunchInstance(name, type, desc, profiles, fp, remoteServer, remoteAlias, start)
            }
        )
    }

    imageToDelete?.let { img ->
        val label = img.aliases.firstOrNull()?.name ?: img.fingerprint.take(12)
        AlertDialog(
            onDismissRequest = { imageToDelete = null },
            title = { Text("¿Eliminar imagen?") },
            text = { Text("Se eliminará la imagen local '$label' (${img.fingerprint.take(12)}).") },
            confirmButton = {
                TextButton(
                    onClick = {
                        imageToDelete = null
                        onDeleteImage(img.fingerprint)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { imageToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageItemCard(
    image: IncusImage,
    onLaunch: () -> Unit,
    onEdit: () -> Unit,
    onManageAliases: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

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
                    Icon(
                        Icons.Default.FolderZip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val aliasName = image.aliases.firstOrNull()?.name
                        ?: image.properties["description"]
                        ?: image.properties["os"]?.let { "$it ${image.properties["release"].orEmpty()}".trim() }
                        ?: image.fingerprint.take(12)
                    Text(
                        aliasName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            image.architecture.ifBlank { "x86_64" },
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    IconButton(onClick = onLaunch, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.RocketLaunch,
                            contentDescription = "Lanzar instancia",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Acciones", modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Lanzar instancia") },
                                leadingIcon = { Icon(Icons.Default.RocketLaunch, null) },
                                onClick = {
                                    menuExpanded = false
                                    onLaunch()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar imagen") },
                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Gestionar alias (${image.aliases.size})") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, null) },
                                onClick = {
                                    menuExpanded = false
                                    onManageAliases()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            image.properties["description"]?.takeIf { it.isNotBlank() }?.let { desc ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            if (image.type.equals("virtual-machine", true)) "VM" else "Contenedor",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
                AssistChip(
                    onClick = {},
                    label = { Text(Formatters.formatBytes(image.size), style = MaterialTheme.typography.labelSmall) }
                )
                AssistChip(
                    onClick = {},
                    label = { Text("SHA: ${image.fingerprint.take(12)}", style = MaterialTheme.typography.labelSmall) }
                )
                if (image.autoUpdate) {
                    AssistChip(
                        onClick = onEdit,
                        label = { Text("Auto-update", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                if (image.public) {
                    AssistChip(
                        onClick = onEdit,
                        label = { Text("Pública", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                if (image.aliases.isNotEmpty()) {
                    AssistChip(
                        onClick = onManageAliases,
                        label = { Text("${image.aliases.size} alias", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PullRemoteImageDialog(
    onDismiss: () -> Unit,
    onConfirm: (remoteServer: String, alias: String, autoUpdate: Boolean, public: Boolean) -> Unit
) {
    var remoteServer by remember { mutableStateOf("https://images.linuxcontainers.org") }
    var alias by remember { mutableStateOf("ubuntu/24.04") }
    var autoUpdate by remember { mutableStateOf(true) }
    var public by remember { mutableStateOf(false) }

    val presets = remember {
        listOf("ubuntu/24.04", "ubuntu/22.04", "debian/12", "alpine/3.20", "fedora/41", "archlinux")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Descargar imagen remota") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = remoteServer,
                    onValueChange = { remoteServer = it },
                    label = { Text("Servidor Simplestreams") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Imágenes populares:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = alias == preset,
                            onClick = { alias = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    label = { Text("Alias (ej. ubuntu/24.04)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Actualización automática", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoUpdate, onCheckedChange = { autoUpdate = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Imagen pública", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = public, onCheckedChange = { public = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(remoteServer.trim(), alias.trim(), autoUpdate, public) },
                enabled = remoteServer.isNotBlank() && alias.isNotBlank()
            ) {
                Text("Descargar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EditImageDialog(
    image: IncusImage,
    onDismiss: () -> Unit,
    onConfirm: (public: Boolean, autoUpdate: Boolean, properties: Map<String, String>) -> Unit
) {
    var public by remember(image) { mutableStateOf(image.public) }
    var autoUpdate by remember(image) { mutableStateOf(image.autoUpdate) }
    val propsMap = remember(image) {
        mutableStateMapOf<String, String>().apply { putAll(image.properties) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar imagen") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Imagen pública", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = public, onCheckedChange = { public = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Actualización automática", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoUpdate, onCheckedChange = { autoUpdate = it })
                }
                HorizontalDivider()
                EditableKeyValueSection(
                    title = "Propiedades",
                    entries = propsMap.toMap(),
                    onEntriesChange = { updated ->
                        propsMap.clear()
                        propsMap.putAll(updated)
                    },
                    suggestedKeys = listOf("description", "os", "release", "variant", "architecture")
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(public, autoUpdate, propsMap.toMap()) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun ManageAliasesDialog(
    image: IncusImage,
    onDismiss: () -> Unit,
    onAddAlias: (name: String, description: String) -> Unit,
    onDeleteAlias: (aliasName: String) -> Unit
) {
    var newAlias by remember { mutableStateOf("") }
    var newDescription by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alias de la imagen") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (image.aliases.isEmpty()) {
                    Text(
                        "Esta imagen no tiene alias asignados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    image.aliases.forEach { alias ->
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alias.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (alias.description.isNotBlank()) {
                                        Text(
                                            alias.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteAlias(alias.name) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Eliminar alias",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Añadir nuevo alias", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = newAlias,
                    onValueChange = { newAlias = it },
                    label = { Text("Nombre del alias") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newDescription,
                    onValueChange = { newDescription = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddAlias(newAlias.trim(), newDescription.trim())
                        newAlias = ""
                        newDescription = ""
                    },
                    enabled = newAlias.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Añadir alias")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
