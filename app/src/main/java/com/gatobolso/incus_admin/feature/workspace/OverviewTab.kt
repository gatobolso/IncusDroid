package com.gatobolso.incus_admin.feature.workspace

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gatobolso.incus_admin.core.network.IncusInstance
import com.gatobolso.incus_admin.core.network.IncusProject
import com.gatobolso.incus_admin.core.network.IncusServerInfo
import com.gatobolso.incus_admin.core.network.IncusStoragePool
import com.gatobolso.incus_admin.core.network.IncusStorageVolume
import com.gatobolso.incus_admin.core.network.IncusWarning

@Composable
fun OverviewTab(
    selectedProject: String,
    projectObj: IncusProject?,
    serverInfo: IncusServerInfo?,
    instances: List<IncusInstance>,
    storagePools: List<IncusStoragePool>,
    storageVolumes: Map<String, List<IncusStorageVolume>>,
    warnings: List<IncusWarning>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onNavigateToTab: (WorkspaceTab) -> Unit,
    modifier: Modifier = Modifier,
    onOpenConnections: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val env = serverInfo?.environment

    val vmCount = instances.count { it.isVm }
    val containerCount = instances.count { !it.isVm }
    val runningCount = instances.count { it.isRunning }
    val stoppedCount = instances.count { !it.isRunning && !it.isFrozen }
    val frozenCount = instances.count { it.isFrozen }
    val errorCount = instances.count { it.status.equals("Error", ignoreCase = true) }

    val totalVolumes = storageVolumes.values.sumOf { it.size }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Card: Project
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Proyecto · $selectedProject",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("NOMBRE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(selectedProject, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Column(modifier = Modifier.weight(1.5f)) {
                            Text("DESCRIPCIÓN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                projectObj?.description?.ifBlank { "Proyecto por defecto Incus" } ?: "Proyecto por defecto Incus",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Column(modifier = Modifier.weight(0.8f)) {
                            Text("INSTANCIAS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(instances.size.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onNavigateToTab(WorkspaceTab.PROJECT_CONFIG) }) {
                            Text("Configuración", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { onNavigateToTab(WorkspaceTab.INSTANCES) }) {
                            Text("Ver instancias", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 2. Card: Server
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Dns,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Servidor (${env?.serverName?.ifBlank { "incus" } ?: "incus"})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Incus v${env?.serverVersion ?: "1.0"} · Kernel ${env?.kernelVersion?.take(20) ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!env?.os_name.isNullOrBlank()) {
                        Text(
                            text = "${env.os_name} ${env.os_version} · Driver ${env.driver.ifBlank { "-" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onNavigateToTab(WorkspaceTab.SERVER_SETTINGS) }) {
                            Text("Ajustes", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = onOpenConnections) {
                            Text("Conexiones", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 3. Card: Instances Status Breakdown
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Instancias (${instances.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "$vmCount VMs · $containerCount contenedores",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DonutStatusChart(
                            running = runningCount,
                            stopped = stoppedCount,
                            frozen = frozenCount,
                            error = errorCount,
                            modifier = Modifier.size(90.dp)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusRow(label = "Activas", count = runningCount, dotColor = Color(0xFF2E7D32))
                            StatusRow(label = "Detenidas", count = stoppedCount, dotColor = Color(0xFF757575))
                            StatusRow(label = "Congeladas", count = frozenCount, dotColor = Color(0xFF0288D1))
                            StatusRow(label = "Error", count = errorCount, dotColor = Color(0xFFD32F2F))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onNavigateToTab(WorkspaceTab.INSTANCES) }) {
                            Text("Lista de instancias", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 4. Card: Storage
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Almacenamiento",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${storagePools.size} pool(s) · $totalVolumes volúmenes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    storagePools.forEach { pool ->
                        val vols = storageVolumes[pool.name].orEmpty()
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(pool.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("${vols.size} volúmenes · Driver: ${pool.driver}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { 0.35f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onNavigateToTab(WorkspaceTab.STORAGE_POOLS) }) {
                            Text("Ver pools", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 5. Card: Warnings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Advertencias (${warnings.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (warnings.isEmpty()) {
                        Text(
                            text = "Sin advertencias activas en este servidor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        warnings.take(3).forEach { warn ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(warn.type.ifBlank { "Advertencia" }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(warn.lastMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.errorContainer) {
                                    Text(warn.severity.ifBlank { "low" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onNavigateToTab(WorkspaceTab.WARNINGS) }) {
                                Text("Ver todas", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, count: Int, dotColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(8.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = dotColor
            ) {}
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(count.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DonutStatusChart(
    running: Int,
    stopped: Int,
    frozen: Int,
    error: Int,
    modifier: Modifier = Modifier
) {
    val total = (running + stopped + frozen + error).coerceAtLeast(1)
    val runningSweep = (running.toFloat() / total) * 360f
    val stoppedSweep = (stopped.toFloat() / total) * 360f
    val frozenSweep = (frozen.toFloat() / total) * 360f
    val errorSweep = (error.toFloat() / total) * 360f

    val greenColor = Color(0xFF2E7D32)
    val greyColor = Color(0xFF757575)
    val blueColor = Color(0xFF0288D1)
    val redColor = Color(0xFFD32F2F)

    Canvas(modifier = modifier) {
        val strokeWidth = 22f
        val diameter = size.minDimension - strokeWidth
        val topLeftOffset = Offset(strokeWidth / 2, strokeWidth / 2)
        val arcSize = Size(diameter, diameter)

        var startAngle = -90f
        if (running > 0) {
            drawArc(color = greenColor, startAngle = startAngle, sweepAngle = runningSweep, useCenter = false, topLeft = topLeftOffset, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Butt))
            startAngle += runningSweep
        }
        if (stopped > 0) {
            drawArc(color = greyColor, startAngle = startAngle, sweepAngle = stoppedSweep, useCenter = false, topLeft = topLeftOffset, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Butt))
            startAngle += stoppedSweep
        }
        if (frozen > 0) {
            drawArc(color = blueColor, startAngle = startAngle, sweepAngle = frozenSweep, useCenter = false, topLeft = topLeftOffset, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Butt))
            startAngle += frozenSweep
        }
        if (error > 0) {
            drawArc(color = redColor, startAngle = startAngle, sweepAngle = errorSweep, useCenter = false, topLeft = topLeftOffset, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Butt))
        }
        if (running == 0 && stopped == 0 && frozen == 0 && error == 0) {
            drawArc(color = greyColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeftOffset, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Butt))
        }
    }
}
