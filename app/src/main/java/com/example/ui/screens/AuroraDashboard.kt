package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LicenseKey
import com.example.data.ProtectedScript
import com.example.data.WebhookConfig
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuroraViewModel
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuroraDashboardScreen(viewModel: AuroraViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(68.dp),
                containerColor = CarbonGray,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    NavigationItem("Dashboard", Icons.Default.Dashboard, Icons.Outlined.Dashboard),
                    NavigationItem("Obfuscator", Icons.Default.Security, Icons.Outlined.Security),
                    NavigationItem("Safe-Paste", Icons.Default.CloudUpload, Icons.Outlined.CloudUpload),
                    NavigationItem("Keys", Icons.Default.VpnKey, Icons.Outlined.VpnKey),
                    NavigationItem("Webhooks", Icons.Default.Shield, Icons.Outlined.Shield),
                    NavigationItem("Ad-Monetize", Icons.Default.MonetizationOn, Icons.Outlined.MonetizationOn)
                )

                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { viewModel.selectTab(index) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == index) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selectedTab == index) CyberMint else TextGray
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 9.sp,
                                fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedTab == index) CyberMint else TextGray,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = CarbonGrayLight
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CoalDark, CarbonGray)
                    )
                )
                .padding(innerPadding)
        ) {
            // Screen switching animator
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "ScreenTransition"
            ) { targetIndex ->
                when (targetIndex) {
                    0 -> DashboardTab(viewModel)
                    1 -> ProtectionTab(viewModel)
                    2 -> SafePasteTab(viewModel)
                    3 -> LicenseKeyTab(viewModel)
                    4 -> WebhookTab(viewModel)
                    5 -> MonetizationTab(viewModel)
                }
            }
        }
    }
}

data class NavigationItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

// ==========================================
// TAB 0: SYSTEM DASHBOARD (OVERVIEW)
// ==========================================
@Composable
fun DashboardTab(viewModel: AuroraViewModel) {
    val scripts by viewModel.allScripts.collectAsStateWithLifecycle()
    val keys by viewModel.allKeys.collectAsStateWithLifecycle()
    val webhooks by viewModel.allWebhooks.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val discKey by viewModel.discVerifKey.collectAsStateWithLifecycle()
    val discHwid by viewModel.discVerifHwid.collectAsStateWithLifecycle()
    val consoleLogs by viewModel.discVerifConsole.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CarbonGrayLight)
                    .border(1.dp, CyberMint, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Logo",
                    tint = CyberMint,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "AURORA GUARDIAN",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Lua Encryption & Monetization Gateway",
                    fontSize = 11.sp,
                    color = CyberCyan
                )
            }
        }

        // Live stats cards
        Text(text = "SYSTEM METRICS", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextGray)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                title = "Total Protected",
                value = "${scripts.size}",
                icon = Icons.Default.OfflineBolt,
                color = CyberMint,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Active Whitelists",
                value = "${keys.size}",
                icon = Icons.Default.VpnKey,
                color = CyberCyan,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Shield Tunnels",
                value = "${webhooks.size}",
                icon = Icons.Default.Shield,
                color = CyberPink,
                modifier = Modifier.weight(1f)
            )
        }

        // Executor Whitelist Simulator Header
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = "Term",
                        tint = CyberMint,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Roblox Execution Whitelister (Simulator)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
                Text(
                    text = "Simulates how custom Roblox loaders verify keys & lock to the current Hardware ID (HWID).",
                    fontSize = 11.sp,
                    color = TextGray,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Input key
                OutlinedTextField(
                    value = discKey,
                    onValueChange = { viewModel.discVerifKey.value = it },
                    label = { Text("Input License Key", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberCyan,
                        unfocusedLabelColor = TextGray,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("verify_key_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Mock HWID display
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CoalDark, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Computer,
                        contentDescription = "HWID",
                        tint = TextGray,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Current Device HWID: $discHwid",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            viewModel.discVerifHwid.value = "HWID_ALT_" + UUID.randomUUID().toString().take(8).uppercase()
                            Toast.makeText(context, "Hardware ID altered! Ready to test HWID Lock defenses.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CarbonGrayLight),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Spoof HWID", fontSize = 9.sp, color = CyberCyan)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.runDiscordVerification()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("execute_verification_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp), tint = CoalDark)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simulate Exec", color = CoalDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    // Key suggestion dropdown quick fill helper
                    if (keys.isNotEmpty()) {
                        Button(
                            onClick = {
                                viewModel.discVerifKey.value = keys.first().key
                                Toast.makeText(context, "Quick-filled first key!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CarbonGrayLight),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextWhite)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fill Generated Key", fontSize = 11.sp, color = TextWhite)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Console logging
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(CoalDark, RoundedCornerShape(8.dp))
                        .border(1.dp, CarbonGrayLight, RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        consoleLogs.forEach { logItem ->
                            val color = when {
                                logItem.contains("❌") -> CyberPink
                                logItem.contains("✅") -> CyberMint
                                logItem.contains("Warning") -> AuroraAmber
                                else -> TextWhite
                            }
                            Text(
                                text = logItem,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = color,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Feed / Logs Section
        Text(text = "RECENT SHIELD SECURING ACTIVITY", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextGray)
        if (scripts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .background(CarbonGray, RoundedCornerShape(12.dp))
                    .border(1.dp, CarbonGrayLight, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No securing sessions logged yet. Head to 'Obfuscator' tab!", fontSize = 11.sp, color = TextGray)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                scripts.take(3).forEach { script ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CarbonGray, RoundedCornerShape(10.dp))
                            .border(1.dp, CarbonGrayLight, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Secured",
                            tint = CyberMint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = script.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextWhite)
                            Text(text = "Security Level: ${script.obfuscationLevel}", fontSize = 11.sp, color = TextGray)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "SECURED",
                            color = CyberMint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CarbonGray),
        border = BorderStroke(1.dp, CarbonGrayLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextWhite)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 10.sp,
                color = TextGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// TAB 1: SCRIPT PROTECTION LAB
// ==========================================
@Composable
fun ProtectionTab(viewModel: AuroraViewModel) {
    val inputName by viewModel.inputScriptName.collectAsStateWithLifecycle()
    val inputSource by viewModel.inputScriptCode.collectAsStateWithLifecycle()
    val level by viewModel.obfuscationLevel.collectAsStateWithLifecycle()
    val isObfuscating by viewModel.isObfuscating.collectAsStateWithLifecycle()
    val obfuscatedOutput by viewModel.lastObfuscatedCode.collectAsStateWithLifecycle()
    val aiResult by viewModel.aiAnalysisResult.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.EnhancedEncryption, contentDescription = "Shield", tint = CyberMint, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Aurora Compiler Armory (Lua Obfuscator)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextWhite)
        }

        // Project settings inputs
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = inputName,
                    onValueChange = { viewModel.inputScriptName.value = it },
                    label = { Text("Script/Project Name", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberMint,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberMint,
                        unfocusedTextColor = TextWhite,
                        focusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                // Select protection level
                Text(text = "Obfuscation Level", fontSize = 12.sp, color = TextGray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val levels = listOf("Low", "Medium", "High", "Maximum")
                    levels.forEach { item ->
                        val isSelected = level == item
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) CyberMint else CarbonGrayLight)
                                .border(
                                    1.dp,
                                    if (isSelected) CyberCyan else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    viewModel.obfuscationLevel.value = item
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item,
                                color = if (isSelected) CoalDark else TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Script input pane
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Roblox Lua Source Code", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CyberCyan)
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            viewModel.inputScriptCode.value = ""
                            Toast.makeText(context, "Code cleared!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear", tint = CyberPink, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = inputSource,
                    onValueChange = { viewModel.inputScriptCode.value = it },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        color = TextWhite,
                        fontSize = 11.sp
                    ),
                    placeholder = { Text("Paste raw Lua scripts here...", color = TextGray, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CarbonGrayLight,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedContainerColor = CoalDark,
                        unfocusedContainerColor = CoalDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .testTag("script_source_input")
                )
            }
        }

        // Secure Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Local Secure compile
            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.runLocalObfuscation()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                enabled = !isObfuscating,
                modifier = Modifier
                    .weight(1f)
                    .testTag("compile_local_btn")
            ) {
                if (isObfuscating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CoalDark, strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = CoalDark)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Armor Protect", color = CoalDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // AI advisor compilation
            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.runAIObfuscation()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberMint),
                enabled = !isObfuscating,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("compile_ai_btn")
            ) {
                if (isObfuscating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = CoalDark, strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp), tint = CoalDark)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "AI Securing Audit & Protect", color = CoalDark, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }

        // Security Audit Checklist Panel (Visible after AI check)
        aiResult?.let { result ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonGrayLight),
                border = BorderStroke(1.dp, if (result.error != null) CyberPink else CyberMint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (result.error != null) Icons.Default.Error else Icons.Default.CheckCircle,
                            contentDescription = "Audit Status",
                            tint = if (result.error != null) CyberPink else CyberMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (result.error != null) "AI Processing Interrupted" else "Gemini AI Threat Assessment",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                    }

                    result.error?.let { err ->
                        Text(text = err, fontSize = 11.sp, color = CyberPink, modifier = Modifier.padding(top = 6.dp))
                    } ?: run {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Risk Level: ", fontSize = 11.sp, color = TextGray)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (result.riskLevel == "High") CyberPink else AuroraGreen)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(text = result.riskLevel, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CoalDark)
                            }
                        }

                        if (result.vulnerabilities.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = "Suspected Vulnerabilities Caught:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            result.vulnerabilities.forEach { v ->
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AuroraAmber, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = v, fontSize = 11.sp, color = TextWhite)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Advisor Protection Plan:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = CyberCyan)
                        Text(text = result.protectionAdvise, fontSize = 10.sp, color = TextGray)
                    }
                }
            }
        }

        // Compilation Output Terminal
        if (obfuscatedOutput.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonGray),
                border = BorderStroke(1.dp, CyberCyan)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.IntegrationInstructions, contentDescription = "Out", tint = CyberCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Secured Protection Payload Output", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(obfuscatedOutput))
                                Toast.makeText(context, "Telemetry protected code copied!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy", tint = CyberMint, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(CoalDark, RoundedCornerShape(8.dp))
                            .border(1.dp, CarbonGrayLight, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = obfuscatedOutput,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = AuroraGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🚀 Instructions: Paste this wrapped script output directly into your exploit/executor (e.g. Synapse, Wave, Solara). This code contains custom security checking connected to your Whitelisting panel.",
                        fontSize = 10.sp,
                        color = TextGray
                    )
                }
            }
        }
    }
}

// ==========================================
// TAB 2: LICENSE BINDING / WHITELIST KEYS
// ==========================================
@Composable
fun LicenseKeyTab(viewModel: AuroraViewModel) {
    val keysList by viewModel.allKeys.collectAsStateWithLifecycle()
    val clientName by viewModel.keyCustomer.collectAsStateWithLifecycle()
    val durationType by viewModel.keyType.collectAsStateWithLifecycle()
    val genResultLog by viewModel.keyGenerationLog.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.VpnKey, contentDescription = "Keys", tint = CyberCyan, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Custom Whitelist Licensing", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextWhite)
        }

        // Section: Key Generator Builder
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "GENERATE DEV ACCESS KEYS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CyberCyan)

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { viewModel.keyCustomer.value = it },
                    label = { Text("Customer ID / Name", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberCyan,
                        unfocusedTextColor = TextWhite,
                        focusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                // Select Day-Lock / Lifetime
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Day-Lock", "Lifetime").forEach { label ->
                        val isSelected = durationType == label
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) CyberCyan else CarbonGrayLight)
                                .clickable {
                                    viewModel.keyType.value = label
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) CoalDark else TextWhite
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.generateLicenseKey()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_generate_key")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = CoalDark)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mint Whitelist Key", color = CoalDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        if (genResultLog.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonGray),
                border = BorderStroke(1.dp, CyberMint)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Last Process Log", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberMint)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = genResultLog, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = TextWhite)
                }
            }
        }

        // Active database keys list
        Text(text = "CURRENT ACTIVE DATABASE LICENSES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray)
        if (keysList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .background(CarbonGray, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No keys generated yet.", fontSize = 11.sp, color = TextGray)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keysList.forEach { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CarbonGray),
                        border = BorderStroke(1.dp, CarbonGrayLight)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Key, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.key,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (item.status == "Suspended") CyberPink else AuroraGreen)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(text = item.status, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CoalDark)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Divider(color = CarbonGrayLight, thickness = 1.dp)
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(text = "Holder: ${item.customerName}", fontSize = 11.sp, color = TextWhite)
                                    Text(text = "Type: ${item.type}", fontSize = 11.sp, color = TextGray)
                                    val discordStr = if (item.discordUser.isEmpty()) "Not bound" else "@${item.discordUser}"
                                    Text(text = "Discord: $discordStr", fontSize = 11.sp, color = TextGray)
                                }
                                Column(modifier = Modifier.weight(1.5f)) {
                                    val hwidStr = if (item.hwid.isEmpty()) "Unbound (Awaiting injection)" else item.hwid
                                    Text(text = "HWID: $hwidStr", fontSize = 11.sp, color = TextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "Created: " + java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(item.createdAt),
                                        fontSize = 11.sp,
                                        color = TextGray
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (item.hwid.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            viewModel.resetHWID(item)
                                            Toast.makeText(context, "Hardware Reset Completed!", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CarbonGrayLight),
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(12.dp), tint = CyberCyan)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reset HWID Lock", fontSize = 10.sp, color = CyberCyan)
                                        // Restricting touch target standard helper
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(item.key))
                                        Toast.makeText(context, "Key copied to clipboard!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TextWhite, modifier = Modifier.size(16.dp))
                                }

                                IconButton(
                                    onClick = {
                                        viewModel.deleteKey(item.id)
                                        Toast.makeText(context, "License deleted", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = CyberPink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 3: WEBHOOK PROTECTION / ANTISPAM SHIELD
// ==========================================
@Composable
fun WebhookTab(viewModel: AuroraViewModel) {
    val webhookList by viewModel.allWebhooks.collectAsStateWithLifecycle()
    val isSpamming by viewModel.isSimulatingSpam.collectAsStateWithLifecycle()
    val mockLogs by viewModel.webhookSimulatorLogs.collectAsStateWithLifecycle()

    var inputUrl by remember { mutableStateOf("https://discord.com/api/webhooks/992839482/test-token") }
    var inputAlias by remember { mutableStateOf("Roblox Logins Filter") }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Shield, contentDescription = "Shield", tint = CyberPink, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Webhook Firewalls & Shielding", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextWhite)
        }

        // Section: Setup a Webhook Armor protection pipeline
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "ADD PROTECTED DISCORD WEBHOOK", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CyberPink)

                OutlinedTextField(
                    value = inputAlias,
                    onValueChange = { inputAlias = it },
                    label = { Text("Webhook Channel Alias", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberPink,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberPink,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it },
                    label = { Text("Real Webhook URL", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberPink,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberPink,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.addProtectedWebhook(inputUrl, inputAlias)
                        Toast.makeText(context, "Webhook tunnel armored", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_webhook_btn")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextWhite)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Armor & Intercept Webhook", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // List of protected pipelines
        Text(text = "ARMORED HOOK TUNNELS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray)
        if (webhookList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .background(CarbonGray, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No tunnels created. Create a proxy above!", fontSize = 11.sp, color = TextGray)
            }
        } else {
            webhookList.forEach { config ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarbonGray),
                    border = BorderStroke(
                        1.dp,
                        if (config.status == "Under Attack") CyberPink else CarbonGrayLight
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Webhook, contentDescription = null, tint = CyberPink, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = config.alias, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                            Spacer(modifier = Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (config.status == "Under Attack") CyberPink else AuroraGreen)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (config.antiSpamEnabled) "Filter Active" else "Bypassed",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CoalDark
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Url: ${config.webhookUrl.take(45)}...",
                            fontSize = 11.sp,
                            color = TextGray,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.runWebhookAttackSimulation(config)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CarbonGrayLight),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                enabled = !isSpamming,
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(12.dp), tint = CyberCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test Spam Block", fontSize = 10.sp, color = CyberCyan)
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            IconButton(
                                onClick = { viewModel.deleteWebhook(config.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = CyberPink, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Spam simulator console logs
        if (isSpamming || mockLogs.size > 1) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonGray),
                border = BorderStroke(1.dp, CarbonGrayLight)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "INTERCEPT FIREWALL TELEMETRY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberPink)
                        Spacer(modifier = Modifier.weight(1f))
                        if (isSpamming) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), color = CyberPink, strokeWidth = 1.5.dp)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(CoalDark, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Column {
                            mockLogs.forEach { logItem ->
                                val color = when {
                                    logItem.contains("[BLOCKED]") -> CyberPink
                                    logItem.contains("[PASSED]") -> AuroraGreen
                                    else -> TextWhite
                                }
                                Text(
                                    text = logItem,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = color,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 4: MONETIZATION checkpoint SETTINGS
// ==========================================
@Composable
fun MonetizationTab(viewModel: AuroraViewModel) {
    val selectedProvider by viewModel.monAdProvider.collectAsStateWithLifecycle()
    val checkpointsCount by viewModel.monCheckpointsCount.collectAsStateWithLifecycle()
    val customizedUrl by viewModel.monCustomUrl.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.MonetizationOn, contentDescription = "Cash", tint = CyberMint, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Ad-Link Protection Monetization", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextWhite)
        }

        // Explanatory card
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Built-in Paywall Checkpoints",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberMint
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Requires Roblox players to navigate through shortened ad loops in order to generate their active 24-Hour Whitelist Execution key. This earns you passive high-CPM revenue on every single executor launch.",
                    fontSize = 11.sp,
                    color = TextGray
                )
            }
        }

        // Setting choices
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = "Revenue Provider Partner", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberCyan)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val providers = listOf("LootLabs", "Linkvertise", "Workink")
                    providers.forEach { provider ->
                        val isSelected = selectedProvider == provider
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) CyberMint else CarbonGrayLight)
                                .clickable {
                                    viewModel.monAdProvider.value = provider
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = provider,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) CoalDark else TextWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(text = "Required Ad Loop Checkpoints", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberCyan)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3).forEach { count ->
                        val isSelected = checkpointsCount == count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) CyberMint else CarbonGrayLight)
                                .clickable {
                                    viewModel.monCheckpointsCount.value = count
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count Checkpoint${if (count > 1) "s" else ""}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) CoalDark else TextWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = customizedUrl,
                    onValueChange = { viewModel.monCustomUrl.value = it },
                    label = { Text("Developer Partner Linkvertise/Lootlabs Target Url", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberMint,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberMint,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Calculator stats CPM panel
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGrayLight),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "💰 Est. Revenue Estimator (CPM: $32.00 avg)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(6.dp))

                val dailyLaunches = 250
                val dailyIncome = dailyLaunches * 0.032 * checkpointsCount
                val monthlyIncome = dailyIncome * 30

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Daily Script Launches:", fontSize = 11.sp, color = TextGray)
                    Text(text = "$dailyLaunches active users", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Daily Revenue:", fontSize = 11.sp, color = TextGray)
                    Text(text = "\$${String.format("%.2f", dailyIncome)} USD", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberMint)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Est. Monthly Revenue:", fontSize = 11.sp, color = TextGray)
                    Text(text = "\$${String.format("%.2f", monthlyIncome)} USD", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CyberCyan)
                }
            }
        }

        // Live player walkthrough sequence simulation
        Text(text = "PLAYER KEY GENERACY BYPASS SEQUENCE VIEW", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray)
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoMode, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Client Checkpoint Redirect Sequence", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                }
                Spacer(modifier = Modifier.height(6.dp))
                for (step in 1..checkpointsCount) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(CarbonGrayLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "$step", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CyberCyan)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Checkpoint $step: Redirect through $selectedProvider partner link", fontSize = 11.sp, color = TextWhite)
                        }
                    }
                }
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(CyberMint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = CoalDark, modifier = Modifier.size(10.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Key Verified: 24h whitelist key granted with HWID lock binding", fontSize = 11.sp, color = CyberMint, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SafePasteTab(viewModel: AuroraViewModel) {
    val pastesList by viewModel.allPastes.collectAsStateWithLifecycle()
    val rawTitle by viewModel.pasteInputTitle.collectAsStateWithLifecycle()
    val rawContent by viewModel.pasteInputContent.collectAsStateWithLifecycle()
    val browserProtect by viewModel.pasteBrowserProtect.collectAsStateWithLifecycle()
    val logs by viewModel.pasteLogs.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current

    val localIp = remember { com.example.server.SecurePasteServer.getLocalIpAddress() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Tab Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Cloud,
                contentDescription = "Safe Paste",
                tint = CyberCyan,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Secure Pastebin CDN & Loadstring Hosting",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
        }

        // Operational server status card
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CyberCyan)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CyberMint)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AURORA LOCAL SERVER: PORT 8484",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CarbonGrayLight)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "SERVER ONLINE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CyberMint)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "If your phone & PC/Device are on the same Wi-Fi, you can access your secure uploads live using the addresses below. Browser users are locked from seeing source code when Browser Shield is active.",
                    fontSize = 11.sp,
                    color = TextGray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CoalDark, RoundedCornerShape(6.dp))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = TextGray, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Local IP Address: http://$localIp:8484",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = CyberCyan
                    )
                }
            }
        }

        // Upload new paste pane
        Card(
            colors = CardDefaults.cardColors(containerColor = CarbonGray),
            border = BorderStroke(1.dp, CarbonGrayLight)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "UPLOAD NEW SOURCE PASTE",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberCyan
                )

                OutlinedTextField(
                    value = rawTitle,
                    onValueChange = { viewModel.pasteInputTitle.value = it },
                    label = { Text("Paste/Script Name", color = TextGray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberCyan,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite
                    ),
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_title_input")
                )

                OutlinedTextField(
                    value = rawContent,
                    onValueChange = { viewModel.pasteInputContent.value = it },
                    label = { Text("Lua Source Code", color = TextGray) },
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CarbonGrayLight,
                        focusedLabelColor = CyberCyan,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedContainerColor = CoalDark,
                        unfocusedContainerColor = CoalDark
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .testTag("paste_code_input")
                )

                // Toggle dynamic browser blocking
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.pasteBrowserProtect.value = !browserProtect }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = browserProtect,
                        onCheckedChange = { viewModel.pasteBrowserProtect.value = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = CyberCyan,
                            uncheckedColor = TextGray,
                            checkmarkColor = CoalDark
                        ),
                        modifier = Modifier.testTag("paste_protect_checkbox")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Enable Dynamic Browser Guard",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextWhite
                        )
                        Text(
                            text = "Blocks browser inspection while allowing raw code execution inside loaders.",
                            fontSize = 10.sp,
                            color = TextGray
                        )
                    }
                }

                Button(
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.publishPaste()
                        Toast.makeText(context, "Secure Paste created successfully!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_submit_btn")
                ) {
                    Icon(Icons.Default.Done, contentDescription = null, tint = CoalDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mint Pastebin URL", color = CoalDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // Live Pastebin list
        Text(text = "YOUR ACTIVE SECURED PASTE CDN ARCHIVE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray)
        if (pastesList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .background(CarbonGray, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "No secure pastes uploaded yet. Upload your first source code above!", fontSize = 11.sp, color = TextGray)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pastesList.forEach { paste ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CarbonGray),
                        border = BorderStroke(1.dp, CarbonGrayLight)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Assignment, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = paste.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (paste.isBrowserHijackActive) CyberCyan.copy(alpha = 0.2f) else CarbonGrayLight)
                                        .border(1.dp, if (paste.isBrowserHijackActive) CyberCyan else Color.Transparent, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (paste.isBrowserHijackActive) "Browser Block ON" else "Public Raw",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (paste.isBrowserHijackActive) CyberCyan else TextWhite
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Generated Loadstring Executor commands
                            Text(text = "COPY EXECUTOR loadstring():", fontSize = 10.sp, color = TextGray, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))

                            val loadstringCmd = "loadstring(game:HttpGet(\"http://$localIp:8484/raw/${paste.slug}?token=aurora\"))()"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CoalDark, RoundedCornerShape(6.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = loadstringCmd,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = CyberMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(loadstringCmd))
                                        Toast.makeText(context, "Local loadstring script copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Local", tint = CyberCyan, modifier = Modifier.size(14.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Stats of dynamic blocking
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(CarbonGrayLight, RoundedCornerShape(6.dp))
                                        .padding(8.dp)
                                ) {
                                    Column {
                                        Text(text = "Executor Hits", fontSize = 9.sp, color = TextGray)
                                        Text(text = "${paste.hitCountExecutors} verified", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CyberMint)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(CarbonGrayLight, RoundedCornerShape(6.dp))
                                        .padding(8.dp)
                                ) {
                                    Column {
                                        Text(text = "Browser Access Blocked", fontSize = 9.sp, color = TextGray)
                                        Text(text = "${paste.hitCountBrowsers} evaluation", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CyberPink)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Slug ID: ${paste.slug}",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextGray
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { viewModel.deletePaste(paste.id, paste.title) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CyberPink, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Realtime firewall telemetry logs
        Text(text = "GATEWAY FIREWALL PASS/BLOCK TELEMETRY LOGS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextGray)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(CoalDark, RoundedCornerShape(8.dp))
                .border(1.dp, CarbonGrayLight, RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                if (logs.isEmpty()) {
                    Text(text = "Awaiting paste loading evaluation hits...", fontSize = 11.sp, color = TextGray)
                } else {
                    logs.forEach { logItem ->
                        val color = when {
                            logItem.contains("[INTERCEPTED]") -> CyberPink
                            logItem.contains("fetched") -> CyberMint
                            else -> TextWhite
                        }
                        Text(
                            text = logItem,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = color,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
