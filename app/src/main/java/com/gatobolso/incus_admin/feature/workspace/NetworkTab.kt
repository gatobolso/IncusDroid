package com.gatobolso.incus_admin.feature.workspace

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateListOf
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
import com.gatobolso.incus_admin.core.network.IncusNetwork
import com.gatobolso.incus_admin.core.network.IncusNetworkAcl
import com.gatobolso.incus_admin.core.network.IncusNetworkAclRule
import com.gatobolso.incus_admin.core.network.IncusNetworkAllocation
import com.gatobolso.incus_admin.core.network.IncusNetworkLease

@Composable
fun NetworkTab(
    selectedSubTab: WorkspaceTab,
    networks: List<IncusNetwork>,
    networkLeases: Map<String, List<IncusNetworkLease>>,
    networkAcls: List<IncusNetworkAcl>,
    networkAllocations: List<IncusNetworkAllocation>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateNetwork: (name: String, type: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onEditNetwork: (name: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean, extraConfig: Map<String, String>) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteNetwork: (name: String) -> Unit = {},
    onCreateAcl: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>) -> Unit = { _, _, _, _ -> },
    onUpdateAcl: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>, config: Map<String, String>) -> Unit = { _, _, _, _, _ -> },
    onDeleteAcl: (name: String) -> Unit = {}
) {
    when (selectedSubTab) {
        WorkspaceTab.NETWORK_ACLS -> NetworkAclsContent(
            acls = networkAcls,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateAcl = onCreateAcl,
            onUpdateAcl = onUpdateAcl,
            onDeleteAcl = onDeleteAcl,
            modifier = modifier
        )
        WorkspaceTab.NETWORK_IPAM -> NetworkIpamContent(
            allocations = networkAllocations,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier
        )
        else -> NetworksListContent(
            networks = networks,
            networkLeases = networkLeases,
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            onCreateNetwork = onCreateNetwork,
            onEditNetwork = onEditNetwork,
            onDeleteNetwork = onDeleteNetwork,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NetworksListContent(
    networks: List<IncusNetwork>,
    networkLeases: Map<String, List<IncusNetworkLease>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateNetwork: (name: String, type: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean) -> Unit,
    onEditNetwork: (name: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean, extraConfig: Map<String, String>) -> Unit,
    onDeleteNetwork: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var networkToEdit by remember { mutableStateOf<IncusNetwork?>(null) }
    var networkToDelete by remember { mutableStateOf<IncusNetwork?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (networks.isEmpty()) {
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
                                    imageVector = Icons.Default.Hub,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("No se encontraron redes", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Desliza hacia abajo para actualizar o crea una red nueva.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                val managedCount = networks.count { it.managed }
                val totalLeases = networkLeases.values.sumOf { it.size }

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
                                    Icon(
                                        imageVector = Icons.Default.Hub,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Redes e Interfaces (${networks.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$managedCount gestionada(s) · $totalLeases lease(s) DHCP",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { showCreateDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Nueva", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    items(networks, key = { it.name }) { net ->
                        val leases = networkLeases[net.name].orEmpty()
                        CompactNetworkCard(
                            network = net,
                            leases = leases,
                            onEditClick = { networkToEdit = net },
                            onDeleteClick = { networkToDelete = net }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Crear red") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showCreateDialog) {
        CreateNetworkDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, type, desc, ipv4, ipv4Nat, ipv6, ipv6Nat ->
                onCreateNetwork(name, type, desc, ipv4, ipv4Nat, ipv6, ipv6Nat)
                showCreateDialog = false
            }
        )
    }

    networkToEdit?.let { net ->
        EditNetworkDialog(
            network = net,
            onDismiss = { networkToEdit = null },
            onConfirm = { desc, ipv4, ipv4Nat, ipv6, ipv6Nat, extraConfig ->
                onEditNetwork(net.name, desc, ipv4, ipv4Nat, ipv6, ipv6Nat, extraConfig)
                networkToEdit = null
            }
        )
    }

    networkToDelete?.let { net ->
        AlertDialog(
            onDismissRequest = { networkToDelete = null },
            title = { Text("Eliminar red") },
            text = { Text("¿Seguro que deseas eliminar la red '${net.name}'? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNetwork(net.name)
                        networkToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { networkToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactNetworkCard(
    network: IncusNetwork,
    leases: List<IncusNetworkLease>,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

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
                        text = network.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (network.managed) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = network.type.ifBlank { "interface" }.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (network.managed) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (network.managed) {
                        IconButton(onClick = onEditClick, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar red",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDeleteClick, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Eliminar red",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expanded) "Colapsar" else "Expandir"
                            )
                        }
                    }
                }
            }

            if (network.description.isNotBlank()) {
                Text(
                    network.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = {},
                    label = { Text(if (network.managed) "Gestionada" else "No gestionada", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (network.managed) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (network.managed) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                )

                val ipv4 = network.ipv4Address
                if (!ipv4.isNullOrBlank() && ipv4 != "none") {
                    AssistChip(
                        onClick = {},
                        label = { Text("IPv4: $ipv4" + if (network.isNat4) " (NAT)" else "", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Public, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }

                val ipv6 = network.ipv6Address
                if (!ipv6.isNullOrBlank() && ipv6 != "none") {
                    AssistChip(
                        onClick = {},
                        label = { Text("IPv6: $ipv6" + if (network.isNat6) " (NAT)" else "", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Public, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }

                if (network.managed) {
                    AssistChip(
                        onClick = { expanded = !expanded },
                        label = { Text("${leases.size} leases DHCP", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Lan, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded && network.managed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(
                        text = "Concesiones DHCP (Leases)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (leases.isEmpty()) {
                        Text(
                            text = "No hay concesiones DHCP activas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            leases.forEach { lease ->
                                CompactLeaseItemCard(lease = lease)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactLeaseItemCard(lease: IncusNetworkLease) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Router,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = lease.hostname.ifBlank { "Host desconocido" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "IP: ${lease.address} · MAC: ${lease.hwaddr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = if (lease.type == "static") MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = lease.type.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (lease.type == "static") MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun CreateNetworkDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("bridge") }
    var ipv4Address by remember { mutableStateOf("10.0.10.1/24") }
    var ipv4Nat by remember { mutableStateOf(true) }
    var ipv6Address by remember { mutableStateOf("none") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear nueva red") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la red (ej. incusbr1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tipo de red:", style = MaterialTheme.typography.labelMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = type == "bridge", onClick = { type = "bridge" })
                    Text("Bridge", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(selected = type == "ovn", onClick = { type = "ovn" })
                    Text("OVN", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = ipv4Address,
                    onValueChange = { ipv4Address = it },
                    label = { Text("Dirección IPv4 (ej. 10.0.10.1/24)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ipv4Nat, onCheckedChange = { ipv4Nat = it })
                    Text("Activar IPv4 NAT", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = ipv6Address,
                    onValueChange = { ipv6Address = it },
                    label = { Text("Dirección IPv6 (ej. auto o none)") },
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, type, description, ipv4Address.ifBlank { null }, ipv4Nat, ipv6Address.ifBlank { null }, false)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EditNetworkDialog(
    network: IncusNetwork,
    onDismiss: () -> Unit,
    onConfirm: (description: String, ipv4: String?, ipv4Nat: Boolean, ipv6: String?, ipv6Nat: Boolean, extraConfig: Map<String, String>) -> Unit
) {
    var ipv4Address by remember(network) { mutableStateOf(network.ipv4Address.orEmpty()) }
    var ipv4Nat by remember(network) { mutableStateOf(network.isNat4) }
    var ipv6Address by remember(network) { mutableStateOf(network.ipv6Address.orEmpty()) }
    var ipv6Nat by remember(network) { mutableStateOf(network.isNat6) }
    var description by remember(network) { mutableStateOf(network.description) }
    val excludedKeys = remember { setOf("ipv4.address", "ipv4.nat", "ipv6.address", "ipv6.nat") }
    val extraConfig = remember(network) {
        mutableStateMapOf<String, String>().apply {
            network.config.filterKeys { it !in excludedKeys }.forEach { (k, v) -> put(k, v) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar red '${network.name}'") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = ipv4Address,
                    onValueChange = { ipv4Address = it },
                    label = { Text("Dirección IPv4") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ipv4Nat, onCheckedChange = { ipv4Nat = it })
                    Text("Activar IPv4 NAT", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = ipv6Address,
                    onValueChange = { ipv6Address = it },
                    label = { Text("Dirección IPv6") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ipv6Nat, onCheckedChange = { ipv6Nat = it })
                    Text("Activar IPv6 NAT", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                EditableKeyValueSection(
                    title = "Configuración avanzada",
                    entries = extraConfig.toMap(),
                    onEntriesChange = { updated ->
                        extraConfig.clear()
                        extraConfig.putAll(updated)
                    },
                    suggestedKeys = listOf("dns.domain", "dns.mode", "ipv4.dhcp", "ipv4.dhcp.ranges", "bridge.mtu", "security.acls")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        description,
                        ipv4Address.ifBlank { null },
                        ipv4Nat,
                        ipv6Address.ifBlank { null },
                        ipv6Nat,
                        extraConfig.toMap()
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NetworkAclsContent(
    acls: List<IncusNetworkAcl>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onCreateAcl: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>) -> Unit,
    onUpdateAcl: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>, config: Map<String, String>) -> Unit,
    onDeleteAcl: (name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var aclToEdit by remember { mutableStateOf<IncusNetworkAcl?>(null) }
    var aclToDelete by remember { mutableStateOf<IncusNetworkAcl?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (acls.isEmpty()) {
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
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Sin ACLs de red", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Desliza hacia abajo o crea una lista de control de acceso.",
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ACLs de red (${acls.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                TextButton(onClick = { showCreateDialog = true }) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Nueva")
                                }
                            }
                        }
                    }

                    items(acls, key = { it.name }) { acl ->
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
                                        Icon(Icons.Default.Security, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(acl.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Row {
                                        IconButton(onClick = { aclToEdit = acl }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { aclToDelete = acl }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (acl.description.isNotBlank()) {
                                    Text(acl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AssistChip(onClick = { aclToEdit = acl }, label = { Text("${acl.ingress.size} ingress", style = MaterialTheme.typography.labelSmall) })
                                    AssistChip(onClick = { aclToEdit = acl }, label = { Text("${acl.egress.size} egress", style = MaterialTheme.typography.labelSmall) })
                                    AssistChip(onClick = {}, label = { Text("${acl.usedBy.size} usos", style = MaterialTheme.typography.labelSmall) })
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateDialog = true },
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Crear ACL") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showCreateDialog) {
        AclEditorDialog(
            title = "Crear ACL",
            initialName = "",
            initialDescription = "",
            initialIngress = emptyList(),
            initialEgress = emptyList(),
            nameEditable = true,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, ingress, egress ->
                showCreateDialog = false
                onCreateAcl(name, desc, ingress, egress)
            }
        )
    }

    aclToEdit?.let { acl ->
        AclEditorDialog(
            title = "Editar ACL '${acl.name}'",
            initialName = acl.name,
            initialDescription = acl.description,
            initialIngress = acl.ingress,
            initialEgress = acl.egress,
            nameEditable = false,
            onDismiss = { aclToEdit = null },
            onConfirm = { _, desc, ingress, egress ->
                aclToEdit = null
                onUpdateAcl(acl.name, desc, ingress, egress, acl.config)
            }
        )
    }

    aclToDelete?.let { acl ->
        AlertDialog(
            onDismissRequest = { aclToDelete = null },
            title = { Text("¿Eliminar ACL?") },
            text = { Text("Se eliminará la ACL '${acl.name}'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        aclToDelete = null
                        onDeleteAcl(acl.name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { aclToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun AclEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialIngress: List<IncusNetworkAclRule>,
    initialEgress: List<IncusNetworkAclRule>,
    nameEditable: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, ingress: List<IncusNetworkAclRule>, egress: List<IncusNetworkAclRule>) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    val ingress = remember(initialIngress) { mutableStateListOf<IncusNetworkAclRule>().apply { addAll(initialIngress) } }
    val egress = remember(initialEgress) { mutableStateListOf<IncusNetworkAclRule>().apply { addAll(initialEgress) } }
    var editingRuleTarget by remember { mutableStateOf<Pair<Boolean, Int?>?>(null) } // (isIngress, index or null for new)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (nameEditable) name = it },
                    enabled = nameEditable,
                    label = { Text("Nombre de ACL") },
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
                AclRulesSection(
                    title = "Reglas Ingress (${ingress.size})",
                    rules = ingress,
                    onAdd = { editingRuleTarget = true to null },
                    onEdit = { idx -> editingRuleTarget = true to idx },
                    onDelete = { idx -> ingress.removeAt(idx) }
                )

                HorizontalDivider()
                AclRulesSection(
                    title = "Reglas Egress (${egress.size})",
                    rules = egress,
                    onAdd = { editingRuleTarget = false to null },
                    onEdit = { idx -> editingRuleTarget = false to idx },
                    onDelete = { idx -> egress.removeAt(idx) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), description.trim(), ingress.toList(), egress.toList()) },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )

    editingRuleTarget?.let { (isIngress, idx) ->
        val list = if (isIngress) ingress else egress
        val initialRule = if (idx != null) list[idx] else IncusNetworkAclRule()
        AclRuleDialog(
            title = if (isIngress) "Regla Ingress" else "Regla Egress",
            initialRule = initialRule,
            onDismiss = { editingRuleTarget = null },
            onConfirm = { rule ->
                if (idx != null) list[idx] = rule else list.add(rule)
                editingRuleTarget = null
            }
        )
    }
}

@Composable
private fun AclRulesSection(
    title: String,
    rules: List<IncusNetworkAclRule>,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onAdd) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Añadir")
            }
        }
        if (rules.isEmpty()) {
            Text("Sin reglas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            rules.forEachIndexed { idx, r ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${r.action.uppercase()} (${r.state}) · ${r.protocol.ifBlank { "any" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${r.source.ifBlank { "*" }}:${r.sourcePort.ifBlank { "*" }} → ${r.destination.ifBlank { "*" }}:${r.destinationPort.ifBlank { "*" }}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (r.description.isNotBlank()) {
                                Text(r.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row {
                            IconButton(onClick = { onEdit(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = { onDelete(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AclRuleDialog(
    title: String,
    initialRule: IncusNetworkAclRule,
    onDismiss: () -> Unit,
    onConfirm: (IncusNetworkAclRule) -> Unit
) {
    var action by remember(initialRule) { mutableStateOf(initialRule.action.ifBlank { "allow" }) }
    var state by remember(initialRule) { mutableStateOf(initialRule.state.ifBlank { "enabled" }) }
    var protocol by remember(initialRule) { mutableStateOf(initialRule.protocol) }
    var source by remember(initialRule) { mutableStateOf(initialRule.source) }
    var sourcePort by remember(initialRule) { mutableStateOf(initialRule.sourcePort) }
    var destination by remember(initialRule) { mutableStateOf(initialRule.destination) }
    var destinationPort by remember(initialRule) { mutableStateOf(initialRule.destinationPort) }
    var description by remember(initialRule) { mutableStateOf(initialRule.description) }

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
                Text("Acción:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("allow", "reject", "drop").forEach { a ->
                        FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a) })
                    }
                }
                Text("Estado:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("enabled", "logged", "disabled").forEach { s ->
                        FilterChip(selected = state == s, onClick = { state = s }, label = { Text(s) })
                    }
                }
                Text("Protocolo:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("", "tcp", "udp", "icmp4", "icmp6").forEach { p ->
                        FilterChip(selected = protocol == p, onClick = { protocol = p }, label = { Text(p.ifBlank { "any" }) })
                    }
                }
                OutlinedTextField(value = source, onValueChange = { source = it }, label = { Text("Origen (CIDR o grupo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourcePort, onValueChange = { sourcePort = it }, label = { Text("Puerto origen (ej. 80,443)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = destination, onValueChange = { destination = it }, label = { Text("Destino (CIDR o grupo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = destinationPort, onValueChange = { destinationPort = it }, label = { Text("Puerto destino (ej. 80,443)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        IncusNetworkAclRule(
                            action = action,
                            state = state,
                            source = source.trim(),
                            destination = destination.trim(),
                            protocol = protocol.trim(),
                            sourcePort = sourcePort.trim(),
                            destinationPort = destinationPort.trim(),
                            description = description.trim()
                        )
                    )
                }
            ) { Text("Aceptar") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NetworkIpamContent(
    allocations: List<IncusNetworkAllocation>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(allocations, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) allocations
        else allocations.filter { alloc ->
            alloc.usedBy.lowercase().contains(q) ||
                alloc.hwaddr.lowercase().contains(q) ||
                alloc.type.lowercase().contains(q) ||
                alloc.addresses.any { it.lowercase().contains(q) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            singleLine = true,
            placeholder = { Text("Filtrar por IP, MAC o recurso...") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { search = "" }) {
                        Icon(Icons.Default.Close, "Limpiar")
                    }
                }
            }
        )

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
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Lan, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
                                Spacer(Modifier.height(12.dp))
                                Text("Sin asignaciones IPAM", style = MaterialTheme.typography.titleMedium)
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Asignaciones IPAM (${filtered.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    items(filtered, key = { "${it.usedBy}|${it.hwaddr}|${it.addresses.joinToString()}" }) { alloc ->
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
                                    Text(
                                        text = alloc.addresses.joinToString(", ").ifBlank { "-" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (alloc.type.isNotBlank()) {
                                            Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text(alloc.type, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                        if (alloc.nat) {
                                            Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.tertiaryContainer) {
                                                Text("NAT", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }
                                if (alloc.hwaddr.isNotBlank()) {
                                    Text("MAC: ${alloc.hwaddr}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (alloc.usedBy.isNotBlank()) {
                                    Text("Recurso: ${alloc.usedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
