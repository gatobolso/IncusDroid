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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.core.network.IncusAuthGroup
import com.gatobolso.incus_admin.core.network.IncusAuthIdentity
import com.gatobolso.incus_admin.core.network.IncusCertificate
import com.gatobolso.incus_admin.core.network.IncusIdpGroup
import com.gatobolso.incus_admin.core.network.IncusProject
import com.gatobolso.incus_admin.core.network.IncusProjectState
import com.gatobolso.incus_admin.core.network.IncusServerInfo
import com.gatobolso.incus_admin.core.util.Formatters

private val PROJECT_FEATURE_KEYS = listOf(
    "features.images" to "Imágenes propias",
    "features.profiles" to "Perfiles propios",
    "features.networks" to "Redes propias",
    "features.storage.volumes" to "Volúmenes propios",
    "features.storage.buckets" to "Buckets propios"
)

private val PROJECT_LIMIT_KEYS = listOf(
    "limits.instances" to "Límite total de instancias",
    "limits.containers" to "Límite de contenedores",
    "limits.virtual-machines" to "Límite de VMs",
    "limits.cpu" to "Límite de CPU",
    "limits.memory" to "Límite de memoria (ej. 8GiB)",
    "limits.disk" to "Límite de disco (ej. 50GiB)",
    "limits.processes" to "Límite de procesos"
)

@Composable
fun ProjectConfigTab(
    projects: List<IncusProject>,
    selectedProject: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectProject: (String) -> Unit,
    onCreateProject: (name: String, description: String, config: Map<String, String>) -> Unit,
    onUpdateProject: (projectName: String, description: String, config: Map<String, String>) -> Unit,
    onDeleteProject: (projectName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val current = projects.firstOrNull { it.name == selectedProject }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var description by remember(current) { mutableStateOf(current?.description.orEmpty()) }
    val featureState = remember(current) {
        mutableStateMapOf<String, Boolean>().apply {
            PROJECT_FEATURE_KEYS.forEach { (key, _) ->
                put(key, current?.config?.get(key)?.equals("true", ignoreCase = true) ?: false)
            }
        }
    }
    val limitState = remember(current) {
        mutableStateMapOf<String, String>().apply {
            PROJECT_LIMIT_KEYS.forEach { (key, _) ->
                put(key, current?.config?.get(key).orEmpty())
            }
        }
    }
    val knownKeys = remember {
        (PROJECT_FEATURE_KEYS.map { it.first } + PROJECT_LIMIT_KEYS.map { it.first }).toSet()
    }
    val extraConfig = remember(current) {
        mutableStateMapOf<String, String>().apply {
            current?.config?.filterKeys { it !in knownKeys }?.forEach { (k, v) -> put(k, v) }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Proyectos (${projects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nuevo")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        projects.forEach { p ->
                            FilterChip(
                                selected = p.name == selectedProject,
                                onClick = { onSelectProject(p.name) },
                                label = { Text(p.name) }
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Configuración de '$selectedProject'",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descripción") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()
                    Text("Aislamiento de características", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    PROJECT_FEATURE_KEYS.forEach { (key, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                Text(key, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = featureState[key] == true,
                                onCheckedChange = { featureState[key] = it },
                                enabled = selectedProject != "default"
                            )
                        }
                    }

                    HorizontalDivider()
                    Text("Límites de recursos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    PROJECT_LIMIT_KEYS.forEach { (key, label) ->
                        OutlinedTextField(
                            value = limitState[key].orEmpty(),
                            onValueChange = { limitState[key] = it },
                            label = { Text(label) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider()
                    EditableKeyValueSection(
                        title = "Claves adicionales",
                        entries = extraConfig.toMap(),
                        onEntriesChange = { updated ->
                            extraConfig.clear()
                            extraConfig.putAll(updated)
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedProject != "default") {
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Eliminar")
                            }
                        }
                        Button(
                            onClick = {
                                val merged = extraConfig.toMutableMap()
                                PROJECT_FEATURE_KEYS.forEach { (k, _) ->
                                    merged[k] = if (featureState[k] == true) "true" else "false"
                                }
                                PROJECT_LIMIT_KEYS.forEach { (k, _) ->
                                    val v = limitState[k]?.trim().orEmpty()
                                    if (v.isNotBlank()) merged[k] = v else merged.remove(k)
                                }
                                onUpdateProject(selectedProject, description.trim(), merged)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Guardar cambios")
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var newName by remember { mutableStateOf("") }
        var newDesc by remember { mutableStateOf("") }
        var isolateAll by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Crear proyecto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nombre del proyecto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text("Descripción") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Aislar imágenes/perfiles/volúmenes", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = isolateAll, onCheckedChange = { isolateAll = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cfg = if (isolateAll) {
                            mapOf(
                                "features.images" to "true",
                                "features.profiles" to "true",
                                "features.storage.volumes" to "true",
                                "features.storage.buckets" to "true"
                            )
                        } else emptyMap()
                        showCreateDialog = false
                        onCreateProject(newName.trim(), newDesc.trim(), cfg)
                    },
                    enabled = newName.isNotBlank()
                ) { Text("Crear") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar proyecto?") },
            text = { Text("Se eliminará el proyecto '$selectedProject'. Debe estar vacío.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteProject(selectedProject)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectUsageTab(
    selectedProject: String,
    projectState: IncusProjectState?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = projectState?.resources.orEmpty()
        .entries
        .sortedBy { it.key }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        if (resources.isEmpty()) {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No hay datos de uso disponibles para '$selectedProject'.",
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
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Spacer(Modifier.height(4.dp))
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Uso de recursos · $selectedProject",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                items(resources, key = { it.key }) { (resName, state) ->
                    val isBytes = resName.contains("memory", ignoreCase = true) ||
                        resName.contains("disk", ignoreCase = true)
                    val usageText = if (isBytes) Formatters.formatBytes(state.usage) else state.usage.toString()
                    val limitText = when {
                        state.limit < 0L -> "Sin límite"
                        isBytes -> Formatters.formatBytes(state.limit)
                        else -> state.limit.toString()
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(resName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("$usageText / $limitText", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            if (state.limit > 0L) {
                                val ratio = (state.usage.toFloat() / state.limit.toFloat()).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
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
fun PermissionsTab(
    selectedSubTab: WorkspaceTab,
    hasAccessManagement: Boolean,
    projects: List<IncusProject>,
    certificates: List<IncusCertificate>,
    authIdentities: List<IncusAuthIdentity>,
    authGroups: List<IncusAuthGroup>,
    idpGroups: List<IncusIdpGroup>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onUpdateCertificate: (fingerprint: String, name: String, restricted: Boolean, projects: List<String>) -> Unit,
    onDeleteCertificate: (fingerprint: String) -> Unit,
    onDeleteAuthIdentity: (method: String, id: String) -> Unit,
    onCreateAuthGroup: (name: String, description: String) -> Unit,
    onUpdateAuthGroup: (name: String, description: String) -> Unit,
    onDeleteAuthGroup: (name: String) -> Unit,
    onCreateIdpGroup: (name: String, groups: List<String>) -> Unit,
    onUpdateIdpGroup: (name: String, groups: List<String>) -> Unit,
    onDeleteIdpGroup: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (selectedSubTab) {
        WorkspaceTab.PERMISSIONS_GROUPS -> AuthGroupsContent(
            hasAccessManagement = hasAccessManagement,
            groups = authGroups,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateGroup = onCreateAuthGroup,
            onUpdateGroup = onUpdateAuthGroup,
            onDeleteGroup = onDeleteAuthGroup,
            modifier = modifier
        )
        WorkspaceTab.PERMISSIONS_IDP_GROUPS -> IdpGroupsContent(
            hasAccessManagement = hasAccessManagement,
            idpGroups = idpGroups,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateIdpGroup = onCreateIdpGroup,
            onUpdateIdpGroup = onUpdateIdpGroup,
            onDeleteIdpGroup = onDeleteIdpGroup,
            modifier = modifier
        )
        else -> IdentitiesAndCertsContent(
            hasAccessManagement = hasAccessManagement,
            projects = projects,
            certificates = certificates,
            identities = authIdentities,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onUpdateCertificate = onUpdateCertificate,
            onDeleteCertificate = onDeleteCertificate,
            onDeleteAuthIdentity = onDeleteAuthIdentity,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun IdentitiesAndCertsContent(
    hasAccessManagement: Boolean,
    projects: List<IncusProject>,
    certificates: List<IncusCertificate>,
    identities: List<IncusAuthIdentity>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onUpdateCertificate: (String, String, Boolean, List<String>) -> Unit,
    onDeleteCertificate: (String) -> Unit,
    onDeleteAuthIdentity: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var certToEdit by remember { mutableStateOf<IncusCertificate?>(null) }
    var certToDelete by remember { mutableStateOf<IncusCertificate?>(null) }
    var identityToDelete by remember { mutableStateOf<IncusAuthIdentity?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Certificados de cliente TLS (${certificates.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (certificates.isEmpty()) {
                item {
                    Text(
                        "No se encontraron certificados de confianza.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            } else {
                items(certificates, key = { it.fingerprint }) { cert ->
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
                                    Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        cert.name.ifBlank { cert.fingerprint.take(12) },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row {
                                    IconButton(onClick = { certToEdit = cert }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { certToDelete = cert }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Text(
                                "Huella: ${cert.fingerprint.take(24)}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AssistChip(onClick = {}, label = { Text(cert.type.ifBlank { "client" }, style = MaterialTheme.typography.labelSmall) })
                                AssistChip(
                                    onClick = { certToEdit = cert },
                                    label = { Text(if (cert.restricted) "Restringido (${cert.projects.size})" else "Acceso total", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            if (hasAccessManagement) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Identidades de acceso (${identities.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                items(identities, key = { "${it.authenticationMethod}/${it.id}" }) { identity ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(identity.name.ifBlank { identity.id }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${identity.authenticationMethod} · ${identity.type}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (identity.groups.isNotEmpty()) {
                                    Text("Grupos: ${identity.groups.joinToString()}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = { identityToDelete = identity }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    certToEdit?.let { cert ->
        var name by remember(cert) { mutableStateOf(cert.name) }
        var restricted by remember(cert) { mutableStateOf(cert.restricted) }
        var selectedProjects by remember(cert) { mutableStateOf(cert.projects) }

        AlertDialog(
            onDismissRequest = { certToEdit = null },
            title = { Text("Editar certificado") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Restringir a proyectos", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = restricted, onCheckedChange = { restricted = it })
                    }
                    if (restricted) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            projects.map { it.name }.forEach { proj ->
                                val selected = proj in selectedProjects
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedProjects = if (selected) selectedProjects - proj else selectedProjects + proj
                                    },
                                    label = { Text(proj) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        certToEdit = null
                        onUpdateCertificate(cert.fingerprint, name, restricted, if (restricted) selectedProjects else emptyList())
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { certToEdit = null }) { Text("Cancelar") }
            }
        )
    }

    certToDelete?.let { cert ->
        AlertDialog(
            onDismissRequest = { certToDelete = null },
            title = { Text("¿Eliminar certificado?") },
            text = { Text("Se revocará el certificado '${cert.name.ifBlank { cert.fingerprint.take(12) }}'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        certToDelete = null
                        onDeleteCertificate(cert.fingerprint)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { certToDelete = null }) { Text("Cancelar") } }
        )
    }

    identityToDelete?.let { identity ->
        AlertDialog(
            onDismissRequest = { identityToDelete = null },
            title = { Text("¿Eliminar identidad?") },
            text = { Text("Se eliminará '${identity.name.ifBlank { identity.id }}'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        identityToDelete = null
                        onDeleteAuthIdentity(identity.authenticationMethod, identity.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { identityToDelete = null }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthGroupsContent(
    hasAccessManagement: Boolean,
    groups: List<IncusAuthGroup>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateGroup: (name: String, description: String) -> Unit,
    onUpdateGroup: (name: String, description: String) -> Unit,
    onDeleteGroup: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var groupToEdit by remember { mutableStateOf<IncusAuthGroup?>(null) }
    var groupToDelete by remember { mutableStateOf<IncusAuthGroup?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            if (!hasAccessManagement || groups.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Group, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (!hasAccessManagement) "Gestión de acceso avanzada no habilitada (OpenFGA)"
                                    else "Sin grupos de autorización",
                                    style = MaterialTheme.typography.titleMedium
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
                            Text("Grupos de autorización (${groups.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                        }
                    }
                    items(groups, key = { it.name }) { grp ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(grp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    if (grp.description.isNotBlank()) {
                                        Text(grp.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${grp.permissions.size} permiso(s)", style = MaterialTheme.typography.labelSmall)
                                }
                                Row {
                                    IconButton(onClick = { groupToEdit = grp }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { groupToDelete = grp }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hasAccessManagement) {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Crear grupo") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Crear grupo de autorización") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { showCreate = false; onCreateGroup(name, desc) }, enabled = name.isNotBlank()) { Text("Crear") }
            },
            dismissButton = { OutlinedButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }

    groupToEdit?.let { grp ->
        var desc by remember(grp) { mutableStateOf(grp.description) }
        AlertDialog(
            onDismissRequest = { groupToEdit = null },
            title = { Text("Editar '${grp.name}'") },
            text = {
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { groupToEdit = null; onUpdateGroup(grp.name, desc) }) { Text("Guardar") }
            },
            dismissButton = { OutlinedButton(onClick = { groupToEdit = null }) { Text("Cancelar") } }
        )
    }

    groupToDelete?.let { grp ->
        AlertDialog(
            onDismissRequest = { groupToDelete = null },
            title = { Text("¿Eliminar grupo?") },
            text = { Text("Se eliminará el grupo '${grp.name}'.") },
            confirmButton = {
                TextButton(
                    onClick = { groupToDelete = null; onDeleteGroup(grp.name) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { groupToDelete = null }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun IdpGroupsContent(
    hasAccessManagement: Boolean,
    idpGroups: List<IncusIdpGroup>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateIdpGroup: (name: String, groups: List<String>) -> Unit,
    onUpdateIdpGroup: (name: String, groups: List<String>) -> Unit,
    onDeleteIdpGroup: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var groupToEdit by remember { mutableStateOf<IncusIdpGroup?>(null) }
    var groupToDelete by remember { mutableStateOf<IncusIdpGroup?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            if (!hasAccessManagement || idpGroups.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Badge, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (!hasAccessManagement) "Grupos IDP no disponibles sin access_management"
                                    else "Sin grupos IDP",
                                    style = MaterialTheme.typography.titleMedium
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
                            Text("Grupos IDP (${idpGroups.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp))
                        }
                    }
                    items(idpGroups, key = { it.name }) { grp ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(grp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row {
                                        IconButton(onClick = { groupToEdit = grp }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { groupToDelete = grp }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    grp.groups.forEach { target ->
                                        AssistChip(onClick = {}, label = { Text(target, style = MaterialTheme.typography.labelSmall) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hasAccessManagement) {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Crear grupo IDP") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var groupsText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Crear grupo IDP") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = groupsText, onValueChange = { groupsText = it }, label = { Text("Grupos destino (separados por coma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreate = false
                        val list = groupsText.split(',').map { it.trim() }.filter { it.isNotBlank() }
                        onCreateIdpGroup(name, list)
                    },
                    enabled = name.isNotBlank()
                ) { Text("Crear") }
            },
            dismissButton = { OutlinedButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }

    groupToEdit?.let { grp ->
        var groupsText by remember(grp) { mutableStateOf(grp.groups.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { groupToEdit = null },
            title = { Text("Editar grupo IDP '${grp.name}'") },
            text = {
                OutlinedTextField(value = groupsText, onValueChange = { groupsText = it }, label = { Text("Grupos destino (coma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        groupToEdit = null
                        val list = groupsText.split(',').map { it.trim() }.filter { it.isNotBlank() }
                        onUpdateIdpGroup(grp.name, list)
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { OutlinedButton(onClick = { groupToEdit = null }) { Text("Cancelar") } }
        )
    }

    groupToDelete?.let { grp ->
        AlertDialog(
            onDismissRequest = { groupToDelete = null },
            title = { Text("¿Eliminar grupo IDP?") },
            text = { Text("Se eliminará el mapeo '${grp.name}'.") },
            confirmButton = {
                TextButton(
                    onClick = { groupToDelete = null; onDeleteIdpGroup(grp.name) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { groupToDelete = null }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSettingsTab(
    serverInfo: IncusServerInfo?,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSaveConfig: (Map<String, String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialConfig = serverInfo?.config.orEmpty()
    val configMap = remember(initialConfig) {
        mutableStateMapOf<String, String>().apply { putAll(initialConfig) }
    }
    val suggestedServerKeys = remember {
        listOf(
            "core.https_address",
            "core.metrics_address",
            "images.auto_update_interval",
            "images.remote_cache_expiry",
            "images.compression_algorithm",
            "cluster.offline_threshold",
            "backups.compression_algorithm"
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Settings, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Ajustes del servidor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "PATCH /1.0 · ${configMap.size} parámetro(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val patch = mutableMapOf<String, String>()
                            initialConfig.keys.forEach { oldKey ->
                                if (oldKey !in configMap) patch[oldKey] = ""
                            }
                            patch.putAll(configMap)
                            onSaveConfig(patch)
                        }
                    ) {
                        Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar")
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    EditableKeyValueSection(
                        title = "Parámetros del demonio Incus",
                        entries = configMap.toMap(),
                        onEntriesChange = { updated ->
                            configMap.clear()
                            configMap.putAll(updated)
                        },
                        suggestedKeys = suggestedServerKeys,
                        emptyLabel = "No hay parámetros personalizados configurados."
                    )
                }
            }
        }
    }
}
