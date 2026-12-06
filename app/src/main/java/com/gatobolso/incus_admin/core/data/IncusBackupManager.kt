package com.gatobolso.incus_admin.core.data

import android.content.Context
import android.util.Base64
import android.util.Log
import com.gatobolso.incus_admin.core.model.CertSource
import com.gatobolso.incus_admin.core.model.ServerProfile
import com.gatobolso.incus_admin.core.security.CertificateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class CertBackupItem(
    val alias: String,
    val certSource: CertSource,
    val vaultP12Base64: String? = null
)

@Serializable
data class IncusBackupPayload(
    val version: Int = 1,
    @SerialName("exported_at") val exportedAt: String = "",
    val servers: List<ServerProfile> = emptyList(),
    val certificates: List<CertBackupItem> = emptyList()
)

class IncusBackupManager(
    private val context: Context,
    private val repository: ServerRepository,
    private val certificateManager: CertificateManager
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        val servers = repository.serversFlow.first()
        val certItems = mutableListOf<CertBackupItem>()

        val vaultDir = File(context.filesDir, "cert_vault")
        servers.forEach { server ->
            val alias = server.certAlias
            val vaultFile = File(vaultDir, "$alias.p12.enc")
            val p12B64 = if (vaultFile.exists()) {
                runCatching { Base64.encodeToString(vaultFile.readBytes(), Base64.NO_WRAP) }.getOrNull()
            } else null

            certItems.add(
                CertBackupItem(
                    alias = alias,
                    certSource = server.certSource,
                    vaultP12Base64 = p12B64
                )
            )
        }

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val payload = IncusBackupPayload(
            version = 1,
            exportedAt = timestamp,
            servers = servers,
            certificates = certItems
        )
        json.encodeToString(payload)
    }

    suspend fun restoreBackupJson(jsonContent: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = json.decodeFromString<IncusBackupPayload>(jsonContent)
            val vaultDir = File(context.filesDir, "cert_vault").apply { mkdirs() }

            payload.certificates.forEach { certItem ->
                if (!certItem.vaultP12Base64.isNullOrBlank()) {
                    runCatching {
                        val bytes = Base64.decode(certItem.vaultP12Base64, Base64.DEFAULT)
                        File(vaultDir, "${certItem.alias}.p12.enc").writeBytes(bytes)
                    }
                } else if (certItem.certSource == CertSource.GENERATED_TRUST_TOKEN) {
                    runCatching {
                        certificateManager.generateClientCertificate(certItem.alias, "incus-mobile")
                    }
                }
            }

            var restoredCount = 0
            payload.servers.forEach { profile ->
                if (profile.certSource == CertSource.GENERATED_TRUST_TOKEN) {
                    runCatching {
                        certificateManager.generateClientCertificate(profile.certAlias, "incus-mobile")
                    }
                }
                repository.saveServer(profile)
                restoredCount++
            }

            restoredCount
        }
    }

    suspend fun tryAutoMigrateOldPackages(): Int = withContext(Dispatchers.IO) {
        val possiblePackageNames = listOf(
            "com.example.myapplication",
            "com.example.incus_admin",
            "com.gatobolso.myapplication",
            "com.example.incus"
        )
        var totalMigrated = 0

        for (pkg in possiblePackageNames) {
            if (pkg == context.packageName) continue
            runCatching {
                val oldVaultDir = File("/data/data/$pkg/files/cert_vault")
                if (oldVaultDir.exists() && oldVaultDir.isDirectory) {
                    oldVaultDir.copyRecursively(File(context.filesDir, "cert_vault"), overwrite = true)
                }

                val oldDsFile = File("/data/data/$pkg/files/datastore/incus_servers.preferences_pb")
                if (oldDsFile.exists()) {
                    val rawBytes = oldDsFile.readBytes()
                    val textContent = String(rawBytes, Charsets.ISO_8859_1)
                    val jsonMatch = Regex("\\[\\s*\\{.*\"baseUrl\".*\\}\\s*\\]", RegexOption.DOT_MATCHES_ALL)
                        .find(textContent)?.value
                    if (jsonMatch != null) {
                        val servers = runCatching {
                            json.decodeFromString<List<ServerProfile>>(jsonMatch)
                        }.getOrNull().orEmpty()

                        servers.forEach { profile ->
                            if (profile.certSource == CertSource.GENERATED_TRUST_TOKEN) {
                                runCatching {
                                    certificateManager.generateClientCertificate(profile.certAlias, "incus-mobile")
                                }
                            }
                            repository.saveServer(profile)
                            totalMigrated++
                        }
                    }
                }
            }.onFailure { t ->
                Log.w(TAG, "No se pudo acceder al paquete $pkg para auto-migración: ${t.message}")
            }
        }
        totalMigrated
    }

    companion object {
        private const val TAG = "IncusBackupManager"
    }
}
