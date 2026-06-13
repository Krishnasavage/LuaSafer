package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- 1. Entities ---

@Entity(tableName = "protected_scripts")
data class ProtectedScript(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val source: String,
    val protectedSource: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String, // "Secured", "Warning", "Raw"
    val obfuscationLevel: String // "Low", "Medium", "High", "Maximum"
)

@Entity(tableName = "license_keys")
data class LicenseKey(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val key: String,
    val customerName: String,
    val type: String, // "Day-Lock", "Lifetime"
    val expiryTimestamp: Long, // e.g., currentTime + 24h
    val hwid: String, // bound device ID
    val discordUser: String,
    val status: String, // "Active", "Used", "Expired", "Suspended"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "webhook_configs")
data class WebhookConfig(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val webhookUrl: String,
    val alias: String,
    val antiSpamEnabled: Boolean = true,
    val rateLimitCount: Int = 0,
    val lastRequestTime: Long = System.currentTimeMillis(),
    val status: String = "Secure" // "Secure", "Under Attack", "Bypassed"
)

@Entity(tableName = "secure_pastes")
data class SecurePaste(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val slug: String,
    val title: String,
    val code: String,
    val authToken: String = "aurora",
    val isBrowserHijackActive: Boolean = true,
    val hitCountExecutors: Int = 0,
    val hitCountBrowsers: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

// --- 2. Database Access Objects (DAOs) ---

@Dao
interface AuroraDao {
    // Protected Scripts
    @Query("SELECT * FROM protected_scripts ORDER BY timestamp DESC")
    fun getAllScriptsFlow(): Flow<List<ProtectedScript>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScript(script: ProtectedScript)

    @Query("DELETE FROM protected_scripts WHERE id = :id")
    suspend fun deleteScriptById(id: Int)

    @Query("DELETE FROM protected_scripts")
    suspend fun deleteAllScripts()

    // License Keys
    @Query("SELECT * FROM license_keys ORDER BY createdAt DESC")
    fun getAllKeysFlow(): Flow<List<LicenseKey>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKey(key: LicenseKey)

    @Query("DELETE FROM license_keys WHERE id = :id")
    suspend fun deleteKeyById(id: Int)

    // Webhook configs
    @Query("SELECT * FROM webhook_configs ORDER BY lastRequestTime DESC")
    fun getAllWebhooksFlow(): Flow<List<WebhookConfig>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWebhook(webhook: WebhookConfig)

    @Query("DELETE FROM webhook_configs WHERE id = :id")
    suspend fun deleteWebhookById(id: Int)

    // Secure Pastes
    @Query("SELECT * FROM secure_pastes ORDER BY createdAt DESC")
    fun getAllPastesFlow(): Flow<List<SecurePaste>>

    @Query("SELECT * FROM secure_pastes WHERE slug = :slug LIMIT 1")
    suspend fun getPasteBySlug(slug: String): SecurePaste?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaste(paste: SecurePaste)

    @Query("DELETE FROM secure_pastes WHERE id = :id")
    suspend fun deletePasteById(id: Int)

    @Query("UPDATE secure_pastes SET hitCountExecutors = hitCountExecutors + 1 WHERE id = :id")
    suspend fun incrementExecutorHit(id: Int)

    @Query("UPDATE secure_pastes SET hitCountBrowsers = hitCountBrowsers + 1 WHERE id = :id")
    suspend fun incrementBrowserHit(id: Int)
}

// --- 3. Database Abstract Class ---

@Database(
    entities = [ProtectedScript::class, LicenseKey::class, WebhookConfig::class, SecurePaste::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun auroraDao(): AuroraDao
}

// --- 4. Repository Abstraction ---

class AuroraRepository(private val dao: AuroraDao) {
    // Scripts
    val allScripts: Flow<List<ProtectedScript>> = dao.getAllScriptsFlow()
    suspend fun insertScript(script: ProtectedScript) = dao.insertScript(script)
    suspend fun deleteScriptById(id: Int) = dao.deleteScriptById(id)
    suspend fun clearScripts() = dao.deleteAllScripts()

    // Keys
    val allKeys: Flow<List<LicenseKey>> = dao.getAllKeysFlow()
    suspend fun insertKey(key: LicenseKey) = dao.insertKey(key)
    suspend fun deleteKeyById(id: Int) = dao.deleteKeyById(id)

    // Webhooks
    val allWebhooks: Flow<List<WebhookConfig>> = dao.getAllWebhooksFlow()
    suspend fun insertWebhook(webhook: WebhookConfig) = dao.insertWebhook(webhook)
    suspend fun deleteWebhookById(id: Int) = dao.deleteWebhookById(id)

    // Secure Pastes
    val allPastes: Flow<List<SecurePaste>> = dao.getAllPastesFlow()
    suspend fun getPasteBySlug(slug: String) = dao.getPasteBySlug(slug)
    suspend fun insertPaste(paste: SecurePaste) = dao.insertPaste(paste)
    suspend fun deletePasteById(id: Int) = dao.deletePasteById(id)
    suspend fun incrementExecutorHit(id: Int) = dao.incrementExecutorHit(id)
    suspend fun incrementBrowserHit(id: Int) = dao.incrementBrowserHit(id)
}
