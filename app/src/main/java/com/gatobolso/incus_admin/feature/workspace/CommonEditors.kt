package com.gatobolso.incus_admin.feature.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.core.network.IncusImage

@Composable
fun EditableKeyValueSection(
    title: String,
    entries: Map<String, String>,
    onEntriesChange: (Map<String, String>) -> Unit,
    modifier: Modifier = Modifier,
    suggestedKeys: List<String> = emptyList(),
    emptyLabel: String = "Sin claves configuradas",
    excludePrefix: String? = null
) {
    var editingKey by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val visibleEntries = remember(entries, excludePrefix) {
        entries.entries
            .filter { excludePrefix == null || !it.key.startsWith(excludePrefix) }
            .sortedBy { it.key }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$title (${visibleEntries.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Añadir")
            }
        }

        if (visibleEntries.isEmpty()) {
            Text(
                text = emptyLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            visibleEntries.forEach { (k, v) ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = k,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = v.ifBlank { "\"\"" },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { editingKey = k },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Editar",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val updated = entries.toMutableMap()
                                    updated.remove(k)
                                    onEntriesChange(updated)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Eliminar",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        KeyValueEntryDialog(
            title = "Añadir clave",
            initialKey = "",
            initialValue = "",
            keyEditable = true,
            suggestedKeys = suggestedKeys.filter { it !in entries },
            onDismiss = { showAddDialog = false },
            onConfirm = { k, v ->
                val updated = entries.toMutableMap()
                updated[k.trim()] = v
                onEntriesChange(updated)
                showAddDialog = false
            }
        )
    }

    editingKey?.let { keyToEdit ->
        KeyValueEntryDialog(
            title = "Editar clave",
            initialKey = keyToEdit,
            initialValue = entries[keyToEdit].orEmpty(),
            keyEditable = false,
            suggestedKeys = emptyList(),
            onDismiss = { editingKey = null },
            onConfirm = { _, v ->
                val updated = entries.toMutableMap()
                updated[keyToEdit] = v
                onEntriesChange(updated)
                editingKey = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyValueEntryDialog(
    title: String,
    initialKey: String,
    initialValue: String,
    keyEditable: Boolean,
    suggestedKeys: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (key: String, value: String) -> Unit
) {
    var key by remember(initialKey) { mutableStateOf(initialKey) }
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = key,
                    onValueChange = { if (keyEditable) key = it },
                    enabled = keyEditable,
                    label = { Text("Clave") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (keyEditable && suggestedKeys.isNotEmpty()) {
                    Text(
                        "Sugerencias:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        suggestedKeys.take(10).forEach { sug ->
                            FilterChip(
                                selected = key == sug,
                                onClick = { key = sug },
                                label = { Text(sug, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Valor") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(key.trim(), value) },
                enabled = key.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun EditableDevicesSection(
    devices: Map<String, Map<String, String>>,
    onDevicesChange: (Map<String, Map<String, String>>) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingDeviceName by remember { mutableStateOf<String?>(null) }

    val sortedDevices = remember(devices) {
        devices.entries.sortedBy { it.key }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dispositivos (${sortedDevices.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Añadir")
            }
        }

        if (sortedDevices.isEmpty()) {
            Text(
                text = "Sin dispositivos definidos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            sortedDevices.forEach { (devName, props) ->
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = devName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val devType = props["type"].orEmpty()
                                if (devType.isNotBlank()) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = devType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingDeviceName = devName },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val updated = devices.toMutableMap()
                                        updated.remove(devName)
                                        onDevicesChange(updated)
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Eliminar",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        props.entries
                            .filter { it.key != "type" }
                            .sortedBy { it.key }
                            .forEach { (k, v) ->
                                Text(
                                    text = "$k = $v",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DeviceEditorDialog(
            title = "Añadir dispositivo",
            initialName = "",
            initialProps = mapOf("type" to "disk"),
            nameEditable = true,
            onDismiss = { showAddDialog = false },
            onConfirm = { devName, props ->
                val updated = devices.toMutableMap()
                updated[devName] = props
                onDevicesChange(updated)
                showAddDialog = false
            }
        )
    }

    editingDeviceName?.let { devName ->
        DeviceEditorDialog(
            title = "Editar dispositivo '$devName'",
            initialName = devName,
            initialProps = devices[devName].orEmpty(),
            nameEditable = false,
            onDismiss = { editingDeviceName = null },
            onConfirm = { _, props ->
                val updated = devices.toMutableMap()
                updated[devName] = props
                onDevicesChange(updated)
                editingDeviceName = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceEditorDialog(
    title: String,
    initialName: String,
    initialProps: Map<String, String>,
    nameEditable: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, props: Map<String, String>) -> Unit
) {
    var devName by remember(initialName) { mutableStateOf(initialName) }
    var devType by remember(initialProps) { mutableStateOf(initialProps["type"] ?: "disk") }
    val propsMap = remember(initialProps) {
        mutableStateMapOf<String, String>().apply {
            initialProps.filterKeys { it != "type" }.forEach { (k, v) -> put(k, v) }
        }
    }

    val suggestedProps = remember(devType) {
        when (devType) {
            "disk" -> listOf("path", "pool", "source", "size", "readonly", "shift")
            "nic" -> listOf("network", "nictype", "parent", "hwaddr", "ipv4.address", "ipv6.address")
            "proxy" -> listOf("listen", "connect", "bind", "nat")
            "gpu" -> listOf("gputype", "id", "pci", "gid", "mode")
            "unix-char", "unix-block" -> listOf("path", "source", "major", "minor", "uid", "gid", "mode")
            else -> listOf("path", "source")
        }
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = devName,
                    onValueChange = { if (nameEditable) devName = it },
                    enabled = nameEditable,
                    label = { Text("Nombre del dispositivo (ej. root, eth0, data)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tipo:", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("disk", "nic", "proxy", "gpu", "unix-char", "tpm").forEach { t ->
                        FilterChip(
                            selected = devType == t,
                            onClick = { devType = t },
                            label = { Text(t, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = devType,
                    onValueChange = { devType = it },
                    label = { Text("Tipo personalizado") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                EditableKeyValueSection(
                    title = "Propiedades",
                    entries = propsMap.toMap(),
                    onEntriesChange = { updated ->
                        propsMap.clear()
                        propsMap.putAll(updated)
                    },
                    suggestedKeys = suggestedProps,
                    emptyLabel = "Añade las propiedades del dispositivo"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = propsMap.toMutableMap()
                    if (devType.isNotBlank()) result["type"] = devType.trim()
                    onConfirm(devName.trim(), result)
                },
                enabled = devName.isNotBlank() && devType.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSelectorChips(
    availableProfiles: List<String>,
    selectedProfiles: List<String>,
    onSelectionChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val allOptions = remember(availableProfiles, selectedProfiles) {
        (availableProfiles + selectedProfiles).distinct()
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Perfiles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (allOptions.isEmpty()) {
            Text(
                "No hay perfiles disponibles (se aplicará 'default').",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                allOptions.forEach { prof ->
                    val checked = prof in selectedProfiles
                    FilterChip(
                        selected = checked,
                        onClick = {
                            val next = if (checked) {
                                selectedProfiles - prof
                            } else {
                                selectedProfiles + prof
                            }
                            onSelectionChange(next)
                        },
                        label = { Text(prof, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateInstanceDialog(
    availableImages: List<IncusImage>,
    availableProfiles: List<String>,
    preselectedImage: IncusImage? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        type: String,
        description: String,
        profiles: List<String>,
        sourceFingerprint: String?,
        remoteServer: String?,
        remoteAlias: String?,
        startAfterCreate: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember(preselectedImage) {
        mutableStateOf(
            if (preselectedImage?.type.equals("virtual-machine", ignoreCase = true)) {
                "virtual-machine"
            } else {
                "container"
            }
        )
    }
    var description by remember { mutableStateOf("") }
    var useLocalImage by remember(preselectedImage, availableImages) {
        mutableStateOf(preselectedImage != null || availableImages.isNotEmpty())
    }
    var selectedFingerprint by remember(preselectedImage, availableImages) {
        mutableStateOf(preselectedImage?.fingerprint ?: availableImages.firstOrNull()?.fingerprint.orEmpty())
    }
    var remoteServer by remember { mutableStateOf("https://images.linuxcontainers.org") }
    var remoteAlias by remember { mutableStateOf("ubuntu/24.04") }
    var selectedProfiles by remember(availableProfiles) {
        mutableStateOf(
            if ("default" in availableProfiles || availableProfiles.isEmpty()) listOf("default")
            else listOf(availableProfiles.first())
        )
    }
    var startAfterCreate by remember { mutableStateOf(true) }

    val remotePresets = remember {
        listOf("ubuntu/24.04", "ubuntu/22.04", "debian/12", "alpine/3.20", "fedora/41", "archlinux")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear instancia") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la instancia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tipo de instancia:", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = type == "container", onClick = { type = "container" })
                    Text("Contenedor", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(12.dp))
                    RadioButton(selected = type == "virtual-machine", onClick = { type = "virtual-machine" })
                    Text("VM", style = MaterialTheme.typography.bodyMedium)
                }

                HorizontalDivider()
                Text("Origen de imagen:", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = useLocalImage,
                        onClick = { if (availableImages.isNotEmpty()) useLocalImage = true },
                        enabled = availableImages.isNotEmpty()
                    )
                    Text("Imagen local (${availableImages.size})", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    RadioButton(selected = !useLocalImage, onClick = { useLocalImage = false })
                    Text("Remota", style = MaterialTheme.typography.bodySmall)
                }

                if (useLocalImage && availableImages.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableImages.forEach { img ->
                            val label = img.aliases.firstOrNull()?.name
                                ?: img.properties["description"]?.take(26)
                                ?: img.properties["os"]?.let { "$it ${img.properties["release"].orEmpty()}".trim() }
                                ?: img.fingerprint.take(12)
                            FilterChip(
                                selected = selectedFingerprint == img.fingerprint,
                                onClick = { selectedFingerprint = img.fingerprint },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = remoteServer,
                        onValueChange = { remoteServer = it },
                        label = { Text("Servidor Simplestreams") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        remotePresets.forEach { preset ->
                            FilterChip(
                                selected = remoteAlias == preset,
                                onClick = { remoteAlias = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = remoteAlias,
                        onValueChange = { remoteAlias = it },
                        label = { Text("Alias de imagen (ej. ubuntu/24.04)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()
                ProfileSelectorChips(
                    availableProfiles = availableProfiles,
                    selectedProfiles = selectedProfiles,
                    onSelectionChange = { selectedProfiles = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Iniciar al crear", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = startAfterCreate, onCheckedChange = { startAfterCreate = it })
                }
            }
        },
        confirmButton = {
            val validSource = if (useLocalImage) selectedFingerprint.isNotBlank() else remoteAlias.isNotBlank()
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        type,
                        description.trim(),
                        selectedProfiles.ifEmpty { listOf("default") },
                        if (useLocalImage) selectedFingerprint else null,
                        if (!useLocalImage) remoteServer.trim() else null,
                        if (!useLocalImage) remoteAlias.trim() else null,
                        startAfterCreate
                    )
                },
                enabled = name.isNotBlank() && validSource
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
