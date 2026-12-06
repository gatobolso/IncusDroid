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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.core.network.IncusClusterGroup
import com.gatobolso.incus_admin.core.network.IncusClusterMember
import com.gatobolso.incus_admin.core.network.IncusServerInfo

@Composable
fun ClusteringTab(
    selectedSubTab: WorkspaceTab,
    isClustered: Boolean,
    serverInfo: IncusServerInfo?,
    members: List<IncusClusterMember>,
    clusterGroups: List<IncusClusterGroup>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onUpdateMember: (
        memberName: String,
        description: String,
        roles: List<String>,
        failureDomain: String,
        config: Map<String, String>,
        groups: List<String>
    ) -> Unit = { _, _, _, _, _, _ -> },
    onMemberStateAction: (memberName: String, action: String) -> Unit = { _, _ -> },
    onCreateGroup: (name: String, description: String, members: List<String>) -> Unit = { _, _, _ -> },
    onUpdateGroup: (name: String, description: String, members: List<String>) -> Unit = { _, _, _ -> },
    onDeleteGroup: (name: String) -> Unit = {}
) {
    when (selectedSubTab) {
        WorkspaceTab.CLUSTER_GROUPS -> ClusterGroupsContent(
            isClustered = isClustered,
            members = members,
            groups = clusterGroups,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateGroup = onCreateGroup,
            onUpdateGroup = onUpdateGroup,
            onDeleteGroup = onDeleteGroup,
            modifier = modifier
        )
        else -> ClusterMembersContent(
            isClustered = isClustered,
            serverInfo = serverInfo,
            members = members,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onUpdateMember = onUpdateMember,
            onMemberStateAction = onMemberStateAction,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ClusterMembersContent(
    isClustered: Boolean,
    serverInfo: IncusServerInfo?,
    members: List<IncusClusterMember>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onUpdateMember: (String, String, List<String>, String, Map<String, String>, List<String>) -> Unit,
    onMemberStateAction: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var memberToEdit by remember { mutableStateOf<IncusClusterMember?>(null) }
    var pendingStateAction by remember { mutableStateOf<Pair<IncusClusterMember, String>?>(null) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        if (!isClustered || members.isEmpty()) {
            val env = serverInfo?.environment
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Dns, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    env?.serverName?.ifBlank { "Servidor Incus" } ?: "Servidor Incus",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                "Modo standalone (sin clúster). Este nodo opera de forma independiente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (env != null) {
                                HorizontalDivider()
                                Text("Versión: Incus ${env.serverVersion}", style = MaterialTheme.typography.bodySmall)
                                if (env.os_name.isNotBlank()) {
                                    Text("SO: ${env.os_name} ${env.os_version}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (env.kernelVersion.isNotBlank()) {
                                    Text("Kernel: ${env.kernelVersion}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (env.architectures.isNotEmpty()) {
                                    Text("Arquitecturas: ${env.architectures.joinToString()}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (env.addresses.isNotEmpty()) {
                                    Text(
                                        "Direcciones: ${env.addresses.joinToString()}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                        }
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
                    Spacer(modifier = Modifier.height(4.dp))
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Miembros del clúster (${members.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                items(members, key = { it.serverName }) { member ->
                    val isEvacuated = member.status.equals("Evacuated", ignoreCase = true)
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
                                    Icon(Icons.Default.Dns, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(member.serverName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = if (isEvacuated) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            member.status.ifBlank { "ONLINE" },
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(onClick = { memberToEdit = member }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar nodo", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            if (member.description.isNotBlank()) {
                                Text(member.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (member.url.isNotBlank()) {
                                Text("URL: ${member.url}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (member.database) {
                                    AssistChip(onClick = {}, label = { Text("Database", style = MaterialTheme.typography.labelSmall) })
                                }
                                if (member.architecture.isNotBlank()) {
                                    AssistChip(onClick = {}, label = { Text(member.architecture, style = MaterialTheme.typography.labelSmall) })
                                }
                                if (member.failureDomain.isNotBlank()) {
                                    AssistChip(onClick = {}, label = { Text("Dominio: ${member.failureDomain}", style = MaterialTheme.typography.labelSmall) })
                                }
                                member.roles.forEach { role ->
                                    AssistChip(onClick = {}, label = { Text("Rol: $role", style = MaterialTheme.typography.labelSmall) })
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (isEvacuated) {
                                    OutlinedButton(onClick = { pendingStateAction = member to "restore" }) {
                                        Icon(Icons.Default.Restore, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restaurar nodo")
                                    }
                                } else {
                                    OutlinedButton(onClick = { pendingStateAction = member to "evacuate" }) {
                                        Icon(Icons.Default.WarningAmber, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Evacuar nodo")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    memberToEdit?.let { member ->
        EditClusterMemberDialog(
            member = member,
            onDismiss = { memberToEdit = null },
            onConfirm = { desc, roles, failureDomain, config ->
                memberToEdit = null
                onUpdateMember(member.serverName, desc, roles, failureDomain, config, member.groups)
            }
        )
    }

    pendingStateAction?.let { (member, action) ->
        AlertDialog(
            onDismissRequest = { pendingStateAction = null },
            title = { Text(if (action == "evacuate") "¿Evacuar nodo?" else "¿Restaurar nodo?") },
            text = {
                Text(
                    if (action == "evacuate") {
                        "Se migrarán o detendrán las instancias del nodo '${member.serverName}'."
                    } else {
                        "Se restaurará el nodo '${member.serverName}' al estado normal."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingStateAction = null
                        onMemberStateAction(member.serverName, action)
                    }
                ) { Text(if (action == "evacuate") "Evacuar" else "Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingStateAction = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditClusterMemberDialog(
    member: IncusClusterMember,
    onDismiss: () -> Unit,
    onConfirm: (description: String, roles: List<String>, failureDomain: String, config: Map<String, String>) -> Unit
) {
    var description by remember(member) { mutableStateOf(member.description) }
    var failureDomain by remember(member) { mutableStateOf(member.failureDomain) }
    var rolesText by remember(member) { mutableStateOf(member.roles.joinToString(", ")) }
    val configMap = remember(member) {
        mutableStateMapOf<String, String>().apply { putAll(member.config) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar miembro '${member.serverName}'") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = failureDomain, onValueChange = { failureDomain = it }, label = { Text("Dominio de fallo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rolesText, onValueChange = { rolesText = it }, label = { Text("Roles (separados por coma)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                HorizontalDivider()
                EditableKeyValueSection(
                    title = "Configuración del nodo",
                    entries = configMap.toMap(),
                    onEntriesChange = { updated ->
                        configMap.clear()
                        configMap.putAll(updated)
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val roles = rolesText.split(',').map { it.trim() }.filter { it.isNotBlank() }
                    onConfirm(description.trim(), roles, failureDomain.trim(), configMap.toMap())
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ClusterGroupsContent(
    isClustered: Boolean,
    members: List<IncusClusterMember>,
    groups: List<IncusClusterGroup>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateGroup: (name: String, description: String, members: List<String>) -> Unit,
    onUpdateGroup: (name: String, description: String, members: List<String>) -> Unit,
    onDeleteGroup: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var groupToEdit by remember { mutableStateOf<IncusClusterGroup?>(null) }
    var groupToDelete by remember { mutableStateOf<IncusClusterGroup?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (!isClustered || groups.isEmpty()) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Hub, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (!isClustered) "Clúster no habilitado" else "Sin grupos de clúster",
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Grupos de clúster (${groups.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    items(groups, key = { it.name }) { grp ->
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
                                        Icon(Icons.Default.GroupWork, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(grp.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Row {
                                        IconButton(onClick = { groupToEdit = grp }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                                        }
                                        if (grp.name != "default") {
                                            IconButton(onClick = { groupToDelete = grp }, modifier = Modifier.size(30.dp)) {
                                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                                if (grp.description.isNotBlank()) {
                                    Text(grp.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    grp.members.forEach { m ->
                                        AssistChip(onClick = {}, label = { Text(m, style = MaterialTheme.typography.labelSmall) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isClustered) {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text("Crear grupo") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            )
        }
    }

    val allMemberNames = remember(members) { members.map { it.serverName } }

    if (showCreateDialog) {
        ClusterGroupDialog(
            title = "Crear grupo de clúster",
            initialName = "",
            initialDescription = "",
            initialMembers = emptyList(),
            availableMembers = allMemberNames,
            nameEditable = true,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, mems ->
                showCreateDialog = false
                onCreateGroup(name, desc, mems)
            }
        )
    }

    groupToEdit?.let { grp ->
        ClusterGroupDialog(
            title = "Editar grupo '${grp.name}'",
            initialName = grp.name,
            initialDescription = grp.description,
            initialMembers = grp.members,
            availableMembers = allMemberNames,
            nameEditable = false,
            onDismiss = { groupToEdit = null },
            onConfirm = { _, desc, mems ->
                groupToEdit = null
                onUpdateGroup(grp.name, desc, mems)
            }
        )
    }

    groupToDelete?.let { grp ->
        AlertDialog(
            onDismissRequest = { groupToDelete = null },
            title = { Text("¿Eliminar grupo?") },
            text = { Text("Se eliminará el grupo de clúster '${grp.name}'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        groupToDelete = null
                        onDeleteGroup(grp.name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { groupToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClusterGroupDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialMembers: List<String>,
    availableMembers: List<String>,
    nameEditable: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, members: List<String>) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var selectedMembers by remember(initialMembers) { mutableStateOf(initialMembers) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (nameEditable) name = it },
                    enabled = nameEditable,
                    label = { Text("Nombre del grupo") },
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
                if (availableMembers.isNotEmpty()) {
                    Text("Miembros:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableMembers.forEach { m ->
                            val selected = m in selectedMembers
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedMembers = if (selected) selectedMembers - m else selectedMembers + m
                                },
                                label = { Text(m) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), description.trim(), selectedMembers) },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
