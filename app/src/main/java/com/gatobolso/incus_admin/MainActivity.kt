package com.gatobolso.incus_admin

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gatobolso.incus_admin.feature.console.ConsoleMode
import com.gatobolso.incus_admin.feature.console.ConsoleScreen
import com.gatobolso.incus_admin.feature.console.ConsoleViewModel
import com.gatobolso.incus_admin.feature.instances.InstanceDetailScreen
import com.gatobolso.incus_admin.feature.instances.InstanceDetailViewModel
import com.gatobolso.incus_admin.feature.servers.AddServerScreen
import com.gatobolso.incus_admin.feature.servers.ServerListScreen
import com.gatobolso.incus_admin.feature.servers.ServerViewModel
import com.gatobolso.incus_admin.feature.workspace.ServerWorkspaceScreen
import com.gatobolso.incus_admin.feature.workspace.ServerWorkspaceViewModel
import com.gatobolso.incus_admin.ui.theme.IncusMobileTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


private object Routes {
    const val SERVERS = "servers"
    const val ADD_SERVER = "add_server"
    const val WORKSPACE = "workspace/{serverId}"
    const val INSTANCE_DETAIL = "instance/{serverId}/{project}/{instanceName}"
    const val CONSOLE = "console/{serverId}/{project}/{instanceName}/{isVm}/{mode}"

    fun workspace(serverId: String): String = "workspace/${Uri.encode(serverId)}"

    fun instanceDetail(serverId: String, project: String, instanceName: String): String =
        "instance/${Uri.encode(serverId)}/${Uri.encode(project)}/${Uri.encode(instanceName)}"

    fun console(
        serverId: String,
        project: String,
        instanceName: String,
        isVm: Boolean,
        mode: ConsoleMode
    ): String =
        "console/${Uri.encode(serverId)}/${Uri.encode(project)}/${Uri.encode(instanceName)}/$isVm/${mode.routeArg}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val serverViewModel: ServerViewModel = viewModel()
            val listState by serverViewModel.serverListState.collectAsStateWithLifecycle()

            IncusMobileTheme(themeMode = listState.themeMode) {
                if (!listState.isLoaded) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    val context = LocalContext.current
                    var pendingExportJson by remember { mutableStateOf<String?>(null) }

                    val exportLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.CreateDocument("application/json")
                    ) { uri: Uri? ->
                        if (uri != null && pendingExportJson != null) {
                            runCatching {
                                context.contentResolver.openOutputStream(uri)?.use { os ->
                                    os.write(pendingExportJson!!.toByteArray())
                                }
                                Toast.makeText(context, "Copia de seguridad guardada correctamente", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, "Error al guardar: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    val importLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.GetContent()
                    ) { uri: Uri? ->
                        if (uri != null) {
                            runCatching {
                                val jsonText = context.contentResolver.openInputStream(uri)?.use { isStream ->
                                    isStream.bufferedReader().readText()
                                }.orEmpty()
                                serverViewModel.importBackupJson(jsonText) { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            }.onFailure {
                                Toast.makeText(context, "Error al leer archivo: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    val initialRoute = remember {
                        if (listState.servers.isEmpty()) {
                            Routes.ADD_SERVER
                        } else {
                            val activeId = listState.activeServerId
                                ?.takeIf { id -> listState.servers.any { it.id == id } }
                                ?: listState.servers.first().id
                            Routes.workspace(activeId)
                        }
                    }

                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = initialRoute
                    ) {
                        composable(Routes.SERVERS) {
                            val currentListState by serverViewModel.serverListState.collectAsStateWithLifecycle()

                            LaunchedEffect(currentListState.isLoaded, currentListState.servers.isEmpty()) {
                                if (currentListState.isLoaded && currentListState.servers.isEmpty()) {
                                    serverViewModel.resetAddForm()
                                    navController.navigate(Routes.ADD_SERVER) {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                }
                            }

                            ServerListScreen(
                                uiState = currentListState,
                                canNavigateBack = navController.previousBackStackEntry != null,
                                onBackClick = { navController.popBackStack() },
                                onAddServerClick = {
                                    serverViewModel.resetAddForm()
                                    navController.navigate(Routes.ADD_SERVER)
                                },
                                onOpenServerClick = { server ->
                                    serverViewModel.setActiveServer(server.id)
                                    navController.navigate(Routes.workspace(server.id)) {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                },
                                onTestServerClick = serverViewModel::testServerConnection,
                                onDeleteServerClick = serverViewModel::deleteServer,
                                onExportBackupClick = {
                                    serverViewModel.exportBackupJson { jsonStr ->
                                        pendingExportJson = jsonStr
                                        val dateStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                        exportLauncher.launch("incus_servers_backup_$dateStr.json")
                                    }
                                },
                                onImportBackupClick = {
                                    importLauncher.launch("application/json")
                                }
                            )
                        }

                        composable(Routes.ADD_SERVER) {
                            val addState by serverViewModel.addServerState.collectAsStateWithLifecycle()
                            val currentListState by serverViewModel.serverListState.collectAsStateWithLifecycle()
                            val canGoBack = navController.previousBackStackEntry != null

                            LaunchedEffect(canGoBack, currentListState.servers) {
                                if (!canGoBack && currentListState.servers.isNotEmpty() && !addState.savedSuccessfully) {
                                    val targetId = currentListState.activeServerId
                                        ?.takeIf { id -> currentListState.servers.any { it.id == id } }
                                        ?: currentListState.servers.first().id
                                    navController.navigate(Routes.workspace(targetId)) {
                                        popUpTo(navController.graph.id) { inclusive = true }
                                    }
                                }
                            }

                            AddServerScreen(
                                uiState = addState,
                                canNavigateBack = canGoBack,
                                onImportBackupClick = if (!canGoBack) {
                                    { importLauncher.launch("application/json") }
                                } else {
                                    null
                                },
                                onBack = {
                                    serverViewModel.resetAddForm()
                                    navController.popBackStack()
                                },
                                onSaved = {
                                    val targetId = addState.savedServerId
                                        ?: currentListState.activeServerId
                                        ?: currentListState.servers.firstOrNull()?.id
                                    serverViewModel.resetAddForm()
                                    if (targetId != null) {
                                        navController.navigate(Routes.workspace(targetId)) {
                                            popUpTo(navController.graph.id) { inclusive = true }
                                        }
                                    } else {
                                        navController.popBackStack()
                                    }
                                },
                                onUpdateServerName = serverViewModel::updateServerName,
                                onUpdateServerUrl = serverViewModel::updateServerUrl,
                                onUpdateAgentPort = serverViewModel::updateAgentPort,
                                onUpdateAuthMode = serverViewModel::updateAuthMode,
                                onUpdateClientDeviceName = serverViewModel::updateClientDeviceName,
                                onUpdateTrustToken = serverViewModel::updateTrustToken,
                                onSelectTokenAddress = serverViewModel::applyAddressFromToken,
                                onUpdateImportFormat = serverViewModel::updateImportFormat,
                                onPickP12 = serverViewModel::loadP12File,
                                onUpdateP12Password = serverViewModel::updateP12Password,
                                onPickPemCert = serverViewModel::loadPemCertFile,
                                onPickPemKey = serverViewModel::loadPemKeyFile,
                                onUpdatePemKeyPassword = serverViewModel::updatePemKeyPassword,
                                onConnectClick = serverViewModel::startConnectionFlow,
                                onApproveTofu = serverViewModel::approveTofuAndComplete,
                                onDismissTofu = serverViewModel::dismissTofuDialog
                            )
                        }

                        composable(
                            route = Routes.WORKSPACE,
                            arguments = listOf(navArgument("serverId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val serverId = Uri.decode(backStackEntry.arguments?.getString("serverId").orEmpty())
                            val workspaceViewModel: ServerWorkspaceViewModel = viewModel(
                                key = "workspace_$serverId"
                            )
                            LaunchedEffect(serverId) {
                                workspaceViewModel.bindServer(serverId)
                            }
                            val uiState by workspaceViewModel.uiState.collectAsStateWithLifecycle()

                            ServerWorkspaceScreen(
                                uiState = uiState,
                                onBackToServers = {
                                    navController.navigate(Routes.SERVERS) {
                                        launchSingleTop = true
                                    }
                                },
                            onSelectTab = workspaceViewModel::selectTab,
                            onSelectProject = workspaceViewModel::selectProject,
                            onRefresh = { workspaceViewModel.refresh(silent = false) },
                            onReconnectEvents = workspaceViewModel::reconnectEvents,
                            onSearchQueryChange = workspaceViewModel::updateSearchQuery,
                            onFilterSelected = workspaceViewModel::selectFilter,
                            onInstanceClick = { instance ->
                                navController.navigate(
                                    Routes.instanceDetail(
                                        serverId = serverId,
                                        project = uiState.selectedProject,
                                        instanceName = instance.name
                                    )
                                )
                            },
                            onOpenConsole = { instance, mode ->
                                navController.navigate(
                                    Routes.console(
                                        serverId = serverId,
                                        project = uiState.selectedProject,
                                        instanceName = instance.name,
                                        isVm = instance.isVm,
                                        mode = mode
                                    )
                                )
                            },
                            onInstanceAction = workspaceViewModel::performInstanceAction,
                            onCreateInstance = workspaceViewModel::createInstance,
                            onDeleteInstance = workspaceViewModel::deleteInstance,
                            onCreateProfile = workspaceViewModel::createProfile,
                            onUpdateProfile = workspaceViewModel::updateProfile,
                            onRenameProfile = workspaceViewModel::renameProfile,
                            onDeleteProfile = workspaceViewModel::deleteProfile,
                            onPullRemoteImage = workspaceViewModel::pullRemoteImage,
                            onUpdateImage = workspaceViewModel::updateImage,
                            onDeleteImage = workspaceViewModel::deleteImage,
                            onCreateImageAlias = workspaceViewModel::createImageAlias,
                            onDeleteImageAlias = workspaceViewModel::deleteImageAlias,
                            onCreatePool = workspaceViewModel::createStoragePool,
                            onUpdatePool = workspaceViewModel::updateStoragePool,
                            onDeletePool = workspaceViewModel::deleteStoragePool,
                            onCreateVolume = workspaceViewModel::createStorageVolume,
                            onEditVolume = workspaceViewModel::updateStorageVolume,
                            onRenameVolume = workspaceViewModel::renameStorageVolume,
                            onDeleteVolume = workspaceViewModel::deleteStorageVolume,
                            onUploadIso = workspaceViewModel::uploadIsoVolume,
                            onCreateBucket = workspaceViewModel::createStorageBucket,
                            onUpdateBucket = workspaceViewModel::updateStorageBucket,
                            onDeleteBucket = workspaceViewModel::deleteStorageBucket,
                            onCreateBucketKey = workspaceViewModel::createStorageBucketKey,
                            onDeleteBucketKey = workspaceViewModel::deleteStorageBucketKey,
                            onCreateNetwork = workspaceViewModel::createNetwork,
                            onEditNetwork = workspaceViewModel::updateNetwork,
                            onDeleteNetwork = workspaceViewModel::deleteNetwork,
                            onCreateNetworkAcl = workspaceViewModel::createNetworkAcl,
                            onUpdateNetworkAcl = workspaceViewModel::updateNetworkAcl,
                            onDeleteNetworkAcl = workspaceViewModel::deleteNetworkAcl,
                            onCreateProject = workspaceViewModel::createProject,
                            onUpdateProject = workspaceViewModel::updateProject,
                            onDeleteProject = workspaceViewModel::deleteProject,
                            onUpdateClusterMember = workspaceViewModel::updateClusterMember,
                            onClusterMemberStateAction = workspaceViewModel::postClusterMemberState,
                            onCreateClusterGroup = workspaceViewModel::createClusterGroup,
                            onUpdateClusterGroup = workspaceViewModel::updateClusterGroup,
                            onDeleteClusterGroup = workspaceViewModel::deleteClusterGroup,
                            onCancelOperation = workspaceViewModel::cancelOperation,
                            onUpdateWarningStatus = workspaceViewModel::updateWarningStatus,
                            onDeleteWarning = workspaceViewModel::deleteWarning,
                            onUpdateCertificate = workspaceViewModel::updateCertificate,
                            onDeleteCertificate = workspaceViewModel::deleteCertificate,
                            onDeleteAuthIdentity = workspaceViewModel::deleteAuthIdentity,
                            onCreateAuthGroup = workspaceViewModel::createAuthGroup,
                            onUpdateAuthGroup = workspaceViewModel::updateAuthGroup,
                            onDeleteAuthGroup = workspaceViewModel::deleteAuthGroup,
                            onCreateIdpGroup = workspaceViewModel::createIdpGroup,
                            onUpdateIdpGroup = workspaceViewModel::updateIdpGroup,
                            onDeleteIdpGroup = workspaceViewModel::deleteIdpGroup,
                            onSaveServerConfig = workspaceViewModel::updateServerConfig,
                            themeMode = listState.themeMode,
                            onSelectTheme = serverViewModel::setThemeMode,
                            onDismissSnackbar = workspaceViewModel::clearSnackbar
                        )
                    }

                    composable(
                        route = Routes.INSTANCE_DETAIL,
                        arguments = listOf(
                            navArgument("serverId") { type = NavType.StringType },
                            navArgument("project") { type = NavType.StringType },
                            navArgument("instanceName") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val serverId = Uri.decode(backStackEntry.arguments?.getString("serverId").orEmpty())
                        val project = Uri.decode(backStackEntry.arguments?.getString("project").orEmpty())
                        val instanceName = Uri.decode(backStackEntry.arguments?.getString("instanceName").orEmpty())
                        val detailViewModel: InstanceDetailViewModel = viewModel(
                            key = "instance_${serverId}_${project}_${instanceName}"
                        )
                        LaunchedEffect(serverId, project, instanceName) {
                            detailViewModel.bind(serverId, project, instanceName)
                        }
                        val uiState by detailViewModel.uiState.collectAsStateWithLifecycle()

                        InstanceDetailScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onRefresh = detailViewModel::refresh,
                            onAction = detailViewModel::performAction,
                            onOpenConsole = { mode ->
                                navController.navigate(
                                    Routes.console(
                                        serverId = serverId,
                                        project = project,
                                        instanceName = uiState.instanceName,
                                        isVm = uiState.instance?.isVm == true,
                                        mode = mode
                                    )
                                )
                            },
                            onUpdateInstance = detailViewModel::updateInstance,
                            onRenameInstance = detailViewModel::renameInstance,
                            onDeleteInstance = { force ->
                                detailViewModel.deleteInstance(force) {
                                    navController.popBackStack()
                                }
                            },
                            onCreateSnapshot = detailViewModel::createSnapshot,
                            onRestoreSnapshot = detailViewModel::restoreSnapshot,
                            onDeleteSnapshot = detailViewModel::deleteSnapshot,
                            onSelectLogFile = detailViewModel::selectLogFile,
                            onRefreshLog = detailViewModel::refreshSelectedLog,
                            onDismissSnackbar = detailViewModel::clearSnackbar
                        )
                    }

                    composable(
                        route = Routes.CONSOLE,
                        arguments = listOf(
                            navArgument("serverId") { type = NavType.StringType },
                            navArgument("project") { type = NavType.StringType },
                            navArgument("instanceName") { type = NavType.StringType },
                            navArgument("isVm") { type = NavType.BoolType },
                            navArgument("mode") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val serverId = Uri.decode(backStackEntry.arguments?.getString("serverId").orEmpty())
                        val project = Uri.decode(backStackEntry.arguments?.getString("project").orEmpty())
                        val instanceName = Uri.decode(backStackEntry.arguments?.getString("instanceName").orEmpty())
                        val isVm = backStackEntry.arguments?.getBoolean("isVm") ?: false
                        val initialMode = ConsoleMode.fromRouteArg(backStackEntry.arguments?.getString("mode"))

                        val consoleViewModel: ConsoleViewModel = viewModel(
                            key = "console_${serverId}_${project}_${instanceName}_${initialMode.routeArg}"
                        )
                        LaunchedEffect(serverId, project, instanceName, isVm, initialMode) {
                            consoleViewModel.bind(
                                serverId = serverId,
                                project = project,
                                instanceName = instanceName,
                                isVm = isVm,
                                initialMode = initialMode
                            )
                        }
                        val consoleState by consoleViewModel.uiState.collectAsStateWithLifecycle()

                        ConsoleScreen(
                            uiState = consoleState,
                            onBack = { navController.popBackStack() },
                            onSwitchMode = consoleViewModel::switchMode,
                            onReconnect = consoleViewModel::reconnect,
                            onUpdateShellCommand = consoleViewModel::updateShellCommand,
                            onResize = consoleViewModel::sendResize,
                            onWebViewStatus = consoleViewModel::onWebViewStatus,
                            onCaptureVgaScreenshot = consoleViewModel::captureVgaScreenshot,
                            onDismissVgaScreenshot = consoleViewModel::dismissVgaScreenshot
                        )
                    }
                }
            }
            }
        }
    }
}
