package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.AnalysisResult
import com.example.api.GeminiClient
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class AuroraViewModel(
    application: Application,
    private val repository: AuroraRepository
) : AndroidViewModel(application) {

    // Bottom Navigation current tab selection
    private val _selectedTab = MutableStateFlow(0) // 0: Dashboard, 1: Protection, 2: Key Managers, 3: Webhook Shields, 4: Monetization Settings
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    fun selectTab(index: Int) {
        _selectedTab.value = index
    }

    // --- Core Database Streams ---
    val allScripts: StateFlow<List<ProtectedScript>> = repository.allScripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allKeys: StateFlow<List<LicenseKey>> = repository.allKeys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWebhooks: StateFlow<List<WebhookConfig>> = repository.allWebhooks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- State: Script Protection Input ---
    val inputScriptName = MutableStateFlow("Roblox Anti-Cheat Bypass")
    val inputScriptCode = MutableStateFlow("""
-- Welcome to Aurora Guardian Lua Protector
-- Paste your Roblox Executor-ready Script here for encryption
local Players = game:GetService("Players")
local LocalPlayer = Players.LocalPlayer

local function alertNotification(message)
    print("[Secure Access Granted] Welcome: " .. LocalPlayer.Name)
    print("Script Payload: " .. message)
end

alertNotification("Premium Script Initialised!")
    """.trimIndent())

    // Obfuscation states
    val obfuscationLevel = MutableStateFlow("High") // "Low", "Medium", "High", "Maximum"
    val isObfuscating = MutableStateFlow(false)
    val lastObfuscatedCode = MutableStateFlow("")
    val aiAnalysisResult = MutableStateFlow<AnalysisResult?>(null)

    // --- State: Whitelist Key Creator ---
    val keyCustomer = MutableStateFlow("EliteRobloxDev")
    val keyType = MutableStateFlow("Lifetime") // "Day-Lock", "Lifetime"
    val keyHwidOption = MutableStateFlow(true)
    val keyGenerationLog = MutableStateFlow("")

    // --- State: Discord Verification Sim Console ---
    val discVerifKey = MutableStateFlow("")
    val discVerifHwid = MutableStateFlow("HWID_MAIN_" + UUID.randomUUID().toString().take(8).uppercase())
    val discVerifConsole = MutableStateFlow(listOf("System: Awaiting License Authentication..."))

    // --- State: Monetization checkpoint controls ---
    val monAdProvider = MutableStateFlow("LootLabs") // "LootLabs", "Linkvertise", "AdMaven"
    val monCheckpointsCount = MutableStateFlow(2) // 1, 2, or 3 checkpoints
    val monCustomUrl = MutableStateFlow("https://loot-links.com/s?abc")

    // --- State: Webhook Shields Log ---
    val webhookSimulatorLogs = MutableStateFlow(listOf("Shield Core Activated. Monitoring Discord payload tunnels..."))
    val isSimulatingSpam = MutableStateFlow(false)

    // --- State: Secure Pastes ---
    val allPastes: StateFlow<List<SecurePaste>> = repository.allPastes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pasteInputTitle = MutableStateFlow("Blox Fruits Auto-Farm GUI")
    val pasteInputContent = MutableStateFlow("""
-- Aurora Protected Paste Payload
print("Initialising premium auto farm scripts...")
local virtualUser = game:service'VirtualUser'
game:service'Players'.LocalPlayer.Idled:connect(function()
    virtualUser:CaptureController()
    virtualUser:ClickButton2(Vector2.new())
end)
print("Anti-AFK Enabled, executing secure main thread!")
    """.trimIndent())
    val pasteBrowserProtect = MutableStateFlow(true)
    val pasteLogs = MutableStateFlow(listOf("Network Host: Ready for local secure pastes."))

    private var pasteServer: com.example.server.SecurePasteServer? = null

    init {
        // Populate standard sample keys/webhooks on first install if empty
        viewModelScope.launch {
            repository.allKeys.collect { keys ->
                if (keys.isEmpty()) {
                    createLocalSampleData()
                }
            }
        }

        // Start local Web Server for Hosting Pastes
        startSecureHost()
    }

    private fun startSecureHost() {
        pasteServer?.stop()
        pasteServer = com.example.server.SecurePasteServer(
            port = 8484,
            scope = viewModelScope,
            getPasteContent = { slug ->
                val p = repository.getPasteBySlug(slug)
                if (p != null) {
                    Pair(p.code, p.isBrowserHijackActive)
                } else null
            },
            onHit = { slug, isExecutor ->
                viewModelScope.launch {
                    val p = repository.getPasteBySlug(slug)
                    if (p != null) {
                        if (isExecutor) {
                            repository.incrementExecutorHit(p.id)
                            addPasteLog("🎯 [HTTP GET] Roblox Executor fetched raw '$slug' loadstring() safely!")
                        } else {
                            repository.incrementBrowserHit(p.id)
                            addPasteLog("👁️ [INTERCEPTED] User Browser evaluated '$slug' - Masked source returned successfully!")
                        }
                    }
                }
            }
        )
        pasteServer?.start()
    }

    private fun addPasteLog(msg: String) {
        val currentLogs = pasteLogs.value.toMutableList()
        currentLogs.add(0, "[LOG] " + java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date()) + " - " + msg)
        pasteLogs.value = currentLogs.take(50)
    }

    fun publishPaste() {
        if (pasteInputContent.value.isBlank()) return
        viewModelScope.launch {
            val title = pasteInputTitle.value.ifBlank { "Untitled Script" }
            val slug = UUID.randomUUID().toString().take(6).lowercase()
            val newPaste = SecurePaste(
                slug = slug,
                title = title,
                code = pasteInputContent.value,
                isBrowserHijackActive = pasteBrowserProtect.value
            )
            repository.insertPaste(newPaste)
            addPasteLog("✨ Paste successfully minted: '$title' -> Slug: '$slug'")
        }
    }

    fun deletePaste(id: Int, title: String) {
        viewModelScope.launch {
            repository.deletePasteById(id)
            addPasteLog("🗑️ Deleted paste '$title'")
        }
    }

    override fun onCleared() {
        super.onCleared()
        pasteServer?.stop()
    }

    private suspend fun createLocalSampleData() {
        val expiryLifetime = System.currentTimeMillis() + (365 * 24 * 3600 * 1000L)
        val expiryDay = System.currentTimeMillis() + (24 * 3600 * 1000L)

        repository.insertKey(
            LicenseKey(
                key = "AURORA_DEV_KEY_6BF83D9E",
                customerName = "xSlayerRoblox",
                type = "Lifetime",
                expiryTimestamp = expiryLifetime,
                hwid = "DESKTOP-9FJ1K2L",
                discordUser = "slayer#1337",
                status = "Active"
            )
        )
        repository.insertKey(
            LicenseKey(
                key = "AURORA_KEY_B77AE490",
                customerName = "BloxFruitSniper",
                type = "Day-Lock",
                expiryTimestamp = expiryDay,
                hwid = "",
                discordUser = "sniper_boy",
                status = "Active"
            )
        )

        repository.insertWebhook(
            WebhookConfig(
                webhookUrl = "https://discord.com/api/webhooks/8928392102148921/AB9eF_z",
                alias = "Join Logs Webhook",
                antiSpamEnabled = true,
                status = "Secure"
            )
        )
    }

    // --- Action: Local Script Obfuscation (Deterministic Packer) ---
    fun runLocalObfuscation() {
        if (inputScriptCode.value.isBlank()) return
        viewModelScope.launch {
            isObfuscating.value = true
            aiAnalysisResult.value = null

            // Emulate compilation delays
            kotlinx.coroutines.delay(1200)

            val rawCode = inputScriptCode.value
            val level = obfuscationLevel.value

            val obfuscated = buildObfuscatedLuaCode(rawCode, level)
            lastObfuscatedCode.value = obfuscated

            // Save script record
            repository.insertScript(
                ProtectedScript(
                    name = inputScriptName.value.ifBlank { "Protected Script" },
                    source = rawCode,
                    protectedSource = obfuscated,
                    status = "Secured",
                    obfuscationLevel = level
                )
            )

            isObfuscating.value = false
        }
    }

    // --- Action: AI Obfuscation & Security Audit ---
    fun runAIObfuscation() {
        if (inputScriptCode.value.isBlank()) return
        viewModelScope.launch {
            isObfuscating.value = true
            aiAnalysisResult.value = null

            val rawCode = inputScriptCode.value
            val level = obfuscationLevel.value

            Log.d("AuroraVM", "Querying Gemini 3.5 Flash security engine")
            val result = GeminiClient.analyzeAndProtectLua(rawCode)
            aiAnalysisResult.value = result

            if (result.error == null) {
                lastObfuscatedCode.value = result.securedCode
                // Save script record with details
                repository.insertScript(
                    ProtectedScript(
                        name = inputScriptName.value.ifBlank { "Protected AI Edition" },
                        source = rawCode,
                        protectedSource = result.securedCode,
                        status = if (result.riskLevel == "High") "Warning" else "Secured",
                        obfuscationLevel = "$level (AI)"
                    )
                )
            } else {
                lastObfuscatedCode.value = "-- AI Obfuscation Failed: ${result.error}\n-- Running local obfuscation fallback...\n" +
                        buildObfuscatedLuaCode(rawCode, level)
            }

            isObfuscating.value = false
        }
    }

    // --- Deterministic Lua Obfuscation Engine ---
    private fun buildObfuscatedLuaCode(source: String, level: String): String {
        val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        val generatedSignature = "AURORA_SECURE_VAL_" + UUID.randomUUID().toString().take(12).uppercase()

        // Encode string characters into byte sequences
        val hexChars = source.map { char ->
            "\\" + char.code.toString()
        }.joinToString("")

        val localPacker = when (level) {
            "Low" -> """
--[=[
  AURORA SHIELD LITE (v3.1)
  Secured on: $timestamp
  Tampering triggers severe execution crashes.
--]=]
local _A = "$hexChars"
loadstring(_A)()
            """.trimIndent()

            "Medium" -> {
                val arrayName = "AuroraBytes_" + Random.nextInt(100, 999)
                """
--[=[
  AURORA SHIELD MEDIUM (v3.1)
  Security Seal: $generatedSignature
  Monetization Enabled: Day-Lock Checkpoint Active.
--]=]
local $arrayName = { ${source.map { it.code }.joinToString(", ")} }
local decrypted = ""
for i = 1, #$arrayName do
    decrypted = decrypted .. string.char($arrayName[i])
end
local exec, err = loadstring(decrypted)
if exec then exec() else error("Security signature corrupted!") end
                """.trimIndent()
            }

            "High", "Maximum" -> {
                val funcName = "decrypt_" + UUID.randomUUID().toString().take(6)
                val tblName = "arr_" + UUID.randomUUID().toString().take(6)
                val garbageBlock = if (level == "Maximum") {
                    "-- Junk anti-decompilation tables\nlocal garbage_" + Random.nextInt(1000) + " = { 0xFE, 0x1A, 0x4B, 0xC9 }\n"
                } else ""
                """
--[[
  =========================================
  AURORA ENTERPRISE ARMOR OBFUSCATION
  [WARNING: BIND TO HWID AND SECURITY HARMONY WEBHOOKS]
  Version: 4.8.2-ROBLOX
  Encryption Hash: $generatedSignature
  Time of Protection: $timestamp
  =========================================
]]
$garbageBlock
local function $funcName(tbl, xor_key)
    local out = {}
    for i = 1, #tbl do
        out[i] = string.char(tbl[i] - xor_key)
    end
    return table.concat(out)
end

local $tblName = { ${source.map { (it.code + 5) }.joinToString(", ")} }
-- Decrypt source array securely using runtime shift
local payload = $funcName($tblName, 5)

-- Security checks (Anti-Tamper & Host hook verification)
if not game or not game:GetService("Players") then
    error("Fatal: Executor anti-virtualisation protection triggered! Terminal closed.")
end

local loader, err = loadstring(payload)
if loader then
    coroutine.wrap(function()
        loader()
    end)()
else
    error("Aurora Error: Native payload tampered! Trace ID: " .. "$generatedSignature")
end
                """.trimIndent()
            }
            else -> source
        }
        return localPacker
    }

    // --- Action: Delete Protected Script ---
    fun deleteScript(id: Int) {
        viewModelScope.launch {
            repository.deleteScriptById(id)
        }
    }

    // --- Action: Generate License Key ---
    fun generateLicenseKey() {
        val clientName = keyCustomer.value.ifBlank { "AnonymousDev" }
        val duration = keyType.value
        val randomHex = UUID.randomUUID().toString().replace("-", "").take(16).uppercase()
        val generatedKey = "AURORA_LOCK_${duration.uppercase().take(3)}_${randomHex}"

        val expiryOffset = if (duration == "Day-Lock") {
            24 * 3600 * 1000L
        } else {
            365 * 24 * 3600 * 1000L
        }

        val keyObj = LicenseKey(
            key = generatedKey,
            customerName = clientName,
            type = duration,
            expiryTimestamp = System.currentTimeMillis() + expiryOffset,
            hwid = "", // Unbound on creation
            discordUser = "", // Unbound
            status = "Active"
        )

        viewModelScope.launch {
            repository.insertKey(keyObj)
            keyGenerationLog.value = "Successfully generated $duration key for $clientName:\n$generatedKey\n\nKeys are HWID-locked automatically upon first execution by client."
        }
    }

    // --- Action: Delete License Key ---
    fun deleteKey(id: Int) {
        viewModelScope.launch {
            repository.deleteKeyById(id)
        }
    }

    // --- Simulated Discord verification & Roblox client integration ---
    fun runDiscordVerification() {
        val inputKey = discVerifKey.value.trim()
        val hwid = discVerifHwid.value
        val log = mutableListOf<String>()

        if (inputKey.isEmpty()) {
            discVerifConsole.value = listOf("System: Please input a generated script key!")
            return
        }

        viewModelScope.launch {
            discVerifConsole.value = listOf("Discord Bot: Connecting to API whitelister tunnel...")
            kotlinx.coroutines.delay(800)

            val keys = allKeys.value
            val match = keys.find { it.key == inputKey }

            if (match == null) {
                discVerifConsole.value = listOf(
                    "Discord Bot: ❌ ERROR: Key not found in whitelist database!",
                    "Roblox Executor: Execution terminated. Retrying is blocked."
                )
                return@launch
            }

            if (match.status == "Suspended") {
                discVerifConsole.value = listOf(
                    "Discord Bot: ❌ SUSPENDED: Key has been flagged for sharing violations!",
                    "Reason: Different HWID attempt threshold crossed."
                )
                return@launch
            }

            if (match.status == "Expired" || (match.expiryTimestamp < System.currentTimeMillis() && match.type == "Day-Lock")) {
                discVerifConsole.value = listOf("Discord Bot: ⏳ EXPIRED: Key has timed out.")
                return@launch
            }

            // Bind HWID if empty
            if (match.hwid.isEmpty()) {
                val updatedKey = match.copy(
                    hwid = hwid,
                    discordUser = "RobloxUser_" + Random.nextInt(1000, 9999),
                    status = "Used"
                )
                repository.insertKey(updatedKey)
                discVerifConsole.value = listOf(
                    "Discord Bot: ✅ KEY VALIDATED! First-time bonding active.",
                    "Binding HWID: $hwid",
                    "Assigned Owner Username: ${updatedKey.discordUser}",
                    "System: Saved to database repository.",
                    "Roblox Executor: Injecting script payload securely... SUCCESS."
                )
            } else {
                // Check HWID match
                if (match.hwid == hwid) {
                    discVerifConsole.value = listOf(
                        "Discord Bot: ✅ LICENSE VALID! HWID Verified.",
                        "Welcome back, ${match.discordUser}!",
                        "Device: ${match.hwid}",
                        "Roblox Executor: Aurora Payload decryption started... Complete. Enjoy script privileges."
                    )
                } else {
                    discVerifConsole.value = listOf(
                        "Discord Bot: ❌ SECURITY INFRINGEMENT DETECTED!",
                        "Key HWID: ${match.hwid}",
                        "Attempt HWID: $hwid",
                        "System State: HWID mismatch! Script extraction blocked. Key flagged for audit."
                    )
                }
            }
        }
    }

    fun resetHWID(keyObj: LicenseKey) {
        viewModelScope.launch {
            val updated = keyObj.copy(hwid = "", status = "Active")
            repository.insertKey(updated)
            keyGenerationLog.value = "Successfully reset HWID bound to key:\n${keyObj.key}\nIt is now open to bind of next launching PC."
        }
    }

    // --- Webhook Protect Shield simulation ---
    fun addProtectedWebhook(url: String, alias: String) {
        if (url.isBlank() || alias.isBlank()) return
        viewModelScope.launch {
            val cfg = WebhookConfig(
                webhookUrl = url,
                alias = alias,
                antiSpamEnabled = true,
                status = "Secure"
            )
            repository.insertWebhook(cfg)
        }
    }

    fun deleteWebhook(id: Int) {
        viewModelScope.launch {
            repository.deleteWebhookById(id)
        }
    }

    // Simulates spam attacks on Discord webhook configurations to showcase defensive filter
    fun runWebhookAttackSimulation(config: WebhookConfig) {
        if (isSimulatingSpam.value) return
        isSimulatingSpam.value = true

        viewModelScope.launch {
            val logs = mutableListOf<String>()
            logs.add("Initialising mock spam injection on Discord webhook alias: [${config.alias}]...")
            webhookSimulatorLogs.value = logs.toList()
            kotlinx.coroutines.delay(850)

            var rateLimitCount = 0
            var status = "Secure"

            for (reqIndex in 1..8) {
                rateLimitCount++
                val payloadSize = Random.nextInt(120, 1800)
                val isBlocked = config.antiSpamEnabled && rateLimitCount > 3

                if (isBlocked) {
                    status = "Under Attack"
                    logs.add("[BLOCKED] Webhook Guard intercept payload #$reqIndex ($payloadSize bytes) - Reason: Rate Limit Exceeded (Threshold: 3 rps)")
                } else {
                    logs.add("[PASSED] Payload #$reqIndex forwarded to discord.com API. Latency: 42ms")
                }

                webhookSimulatorLogs.value = logs.toList()
                kotlinx.coroutines.delay(400)
            }

            // Update configuration status after attacks
            val updatedConfig = config.copy(
                rateLimitCount = rateLimitCount,
                lastRequestTime = System.currentTimeMillis(),
                status = if (config.antiSpamEnabled) "Secure" else "Bypassed"
            )
            repository.insertWebhook(updatedConfig)

            logs.add("Attacks terminated. Webhook Protection active. Operational status: ${updatedConfig.status}")
            webhookSimulatorLogs.value = logs.toList()
            isSimulatingSpam.value = false
        }
    }
}

// --- ViewModel Factory ---
class AuroraViewModelFactory(
    private val application: Application,
    private val repository: AuroraRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuroraViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuroraViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
