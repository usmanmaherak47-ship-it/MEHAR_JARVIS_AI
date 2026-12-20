package com.mehar.jarvis.integrations

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mehar.jarvis.ai.gemini.GeminiApiClient
import com.mehar.jarvis.core.security.SecureKeyStoreProvider
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val IntegrationBg = Color(0xFF050816)
private val IntegrationCard = Color(0xFF0F1738)
private val IntegrationBorder = Color(0xFF334155)
private val IntegrationCyan = Color(0xFF00E5FF)
private val IntegrationPurple = Color(0xFF7C3AED)
private val IntegrationText = Color(0xFFF8FAFC)
private val IntegrationMuted = Color(0xFF94A3B8)
private val IntegrationGreen = Color(0xFF22C55E)
private val IntegrationRed = Color(0xFFEF4444)
private val IntegrationAmber = Color(0xFFF59E0B)

private data class IntegrationFeedback(
    val message: String,
    val isError: Boolean = false
)

/**
 * Integrations hub: encrypted Gemini/YouTube API key storage, real Gemini connection test,
 * Android Permissions Manager, and persistent redacted activity history.
 */
@Composable
fun IntegrationsScreen(
    modifier: Modifier = Modifier,
    onIntegrationStateChanged: (isConfigured: Boolean, isVerified: Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val keyStore = remember(context) {
        IntegrationKeyStore(SecureKeyStoreProvider.get(context.applicationContext))
    }
    val logStore = remember(context) {
        ActivityLogStore(SecureKeyStoreProvider.get(context.applicationContext))
    }
    val geminiClient = remember { GeminiApiClient() }

    var geminiKeyInput by remember { mutableStateOf("") }
    var youtubeKeyInput by remember { mutableStateOf("") }
    var geminiConfigured by remember { mutableStateOf(keyStore.hasGeminiApiKey()) }
    var youtubeConfigured by remember { mutableStateOf(keyStore.hasYouTubeApiKey()) }
    var busy by remember { mutableStateOf(false) }
    var geminiFeedback by remember { mutableStateOf<IntegrationFeedback?>(null) }
    var feedback by remember { mutableStateOf<IntegrationFeedback?>(null) }
    var logEntries by remember { mutableStateOf(logStore.entries()) }
    var permissionItems by remember { mutableStateOf(PermissionsManager.snapshot(context)) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val scrollState = rememberScrollState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionItems = PermissionsManager.snapshot(context)
        if (logStore.append("Runtime permission request completed.")) {
            logEntries = logStore.entries()
        }
    }

    fun report(message: String, isError: Boolean = false) {
        feedback = IntegrationFeedback(message, isError)
    }

    fun reportGemini(message: String, isError: Boolean = false) {
        geminiFeedback = IntegrationFeedback(message, isError)
    }

    fun appendLog(message: String) {
        if (logStore.append(message)) {
            logEntries = logStore.entries()
        }
    }

    fun refreshPermissions() {
        permissionItems = PermissionsManager.snapshot(context)
    }

    fun runGeminiConnectionTest(rawInput: String) {
        if (busy) return
        val candidate = rawInput.trim().ifEmpty { keyStore.getGeminiApiKey().orEmpty() }
        if (candidate.isEmpty()) {
            reportGemini("Enter a Gemini API key or save one first.", true)
            return
        }
        val validated = ApiKeyFormat.normalizeAndValidate(
            candidate,
            "Gemini API key",
            allowAiStudioAuthKey = true
        ).getOrElse { error ->
            reportGemini(error.message ?: "Gemini API key format is invalid.", true)
            return
        }
        // Dismiss the keyboard so the connection result banner is never hidden behind the IME.
        focusManager.clearFocus()
        busy = true
        reportGemini("Testing Gemini connection…")
        scope.launch {
            val result = geminiClient.testConnection(validated)
            busy = false
            val savedKey = keyStore.getGeminiApiKey()?.trim()
            // A key that is stored and matches the tested value is both saved and verified.
            val verifiedSavedKey = savedKey != null && savedKey == validated
            result.onSuccess { elapsedMillis ->
                appendLog("Gemini connection test succeeded in ${elapsedMillis}ms.")
                reportGemini(
                    if (verifiedSavedKey) {
                        "Gemini connection succeeded in $elapsedMillis ms. Saved key is verified."
                    } else {
                        "Gemini connection succeeded in $elapsedMillis ms. Tap Save & Verify to use this key for chat."
                    }
                )
                onIntegrationStateChanged(geminiConfigured, verifiedSavedKey)
            }.onFailure { error ->
                val message = error.message
                    ?: "Gemini connection test failed. Check your internet connection, API key and Gemini API access."
                appendLog("Gemini connection test failed: ${message.take(240)}")
                reportGemini(message, true)
                onIntegrationStateChanged(geminiConfigured, false)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IntegrationBg)
            .imePadding()
            .verticalScroll(scrollState)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Integrations",
            color = IntegrationText,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp
        )
        Text(
            text = "API credentials are stored in Android Keystore-encrypted preferences and are never logged or hardcoded.",
            color = IntegrationMuted,
            fontSize = 12.sp
        )

        feedback?.let { item ->
            FeedbackBanner(feedback = item, onDismiss = { feedback = null })
        }

        IntegrationSection(title = "Google AI Studio (Gemini) API Key") {
            Text(
                text = if (geminiConfigured) {
                    "Google AI Studio key: Saved securely — tap Test Connection to verify it"
                } else {
                    "Google AI Studio key: Not configured"
                },
                color = if (geminiConfigured) IntegrationGreen else IntegrationAmber,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Text(
                text = "Open aistudio.google.com/apikey → Create API key → Copy key → paste it below. " +
                    "Both old AIza… keys and new AQ… keys (the default for keys created since 28 May 2026) are accepted.",
                color = IntegrationMuted,
                fontSize = 11.sp
            )
            OutlinedTextField(
                value = geminiKeyInput,
                onValueChange = { geminiKeyInput = it.take(512) },
                label = { Text("Google AI Studio API key (AIza… or AQ.…)") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (busy) return@Button
                        keyStore.saveGeminiApiKey(geminiKeyInput)
                            .onSuccess {
                                geminiKeyInput = ""
                                geminiConfigured = true
                                focusManager.clearFocus()
                                appendLog("Google AI Studio API key saved to encrypted storage.")
                                onIntegrationStateChanged(true, false)
                                val savedKey = keyStore.getGeminiApiKey().orEmpty()
                                // Confirm the newly saved key in one tap instead of asking the user to test separately.
                                runGeminiConnectionTest(savedKey)
                            }
                            .onFailure { error ->
                                reportGemini(
                                    error.message
                                        ?: "Could not save Gemini API key. Copy the full key from Google AI Studio and try again.",
                                    true
                                )
                            }
                    },
                    enabled = !busy && geminiKeyInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = IntegrationPurple),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save & Verify")
                }
                Button(
                    onClick = { runGeminiConnectionTest(geminiKeyInput) },
                    enabled = !busy && (geminiKeyInput.isNotBlank() || geminiConfigured),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0891B2)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (busy) "Testing…" else "Test Connection")
                }
            }
            OutlinedButton(
                onClick = {
                    if (busy) return@OutlinedButton
                    if (keyStore.clearGeminiApiKey()) {
                        geminiKeyInput = ""
                        geminiConfigured = false
                        focusManager.clearFocus()
                        appendLog("Gemini API key cleared.")
                        onIntegrationStateChanged(false, false)
                        reportGemini("Gemini API key cleared.")
                    } else {
                        reportGemini(
                            "Could not clear Gemini API key from secure storage. Check encrypted storage availability.",
                            true
                        )
                    }
                },
                enabled = !busy && geminiConfigured,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear Gemini Key", color = IntegrationCyan)
            }
            geminiFeedback?.let { item ->
                FeedbackBanner(feedback = item, onDismiss = { geminiFeedback = null })
            }
            Text(
                text = "Test Connection sends a real HTTPS request to the official Gemini endpoint " +
                    "(GET /v1beta/models/gemini-3.8-flash) with the key in the x-goog-api-key header. " +
                    "New keys can take up to 1 minute to activate. HTTP, timeout and network errors are shown " +
                    "clearly without exposing the key.",
                color = IntegrationMuted,
                fontSize = 11.sp
            )
        }

        IntegrationSection(title = "YouTube API") {
            Text(
                text = if (youtubeConfigured) {
                    "YouTube API key: Saved securely (no YouTube API verification implemented)"
                } else {
                    "YouTube API key: Not configured"
                },
                color = if (youtubeConfigured) IntegrationGreen else IntegrationAmber,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            OutlinedTextField(
                value = youtubeKeyInput,
                onValueChange = { youtubeKeyInput = it.take(200) },
                label = { Text("YouTube API key (AIza…)") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        keyStore.saveYouTubeApiKey(youtubeKeyInput)
                            .onSuccess {
                                youtubeKeyInput = ""
                                youtubeConfigured = true
                                focusManager.clearFocus()
                                appendLog("YouTube API key saved to encrypted storage.")
                                report("YouTube API key saved.")
                            }
                            .onFailure { error ->
                                report(error.message ?: "Could not save YouTube API key.", true)
                            }
                    },
                    enabled = !busy && youtubeKeyInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = IntegrationPurple),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Key")
                }
                OutlinedButton(
                    onClick = {
                        if (keyStore.clearYouTubeApiKey()) {
                            youtubeKeyInput = ""
                            youtubeConfigured = false
                            focusManager.clearFocus()
                            appendLog("YouTube API key cleared.")
                            report("YouTube API key cleared.")
                        } else {
                            report("Could not clear YouTube API key from secure storage.", true)
                        }
                    },
                    enabled = !busy && youtubeConfigured,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Key", color = IntegrationCyan)
                }
            }
            Text(
                text = "The YouTube key is stored encrypted only. No YouTube API request or official YouTube workflow is connected yet.",
                color = IntegrationMuted,
                fontSize = 11.sp
            )
        }

        IntegrationSection(title = "Android Permissions Manager") {
            Text(
                text = "Status is read live from Android. Special access permissions open the relevant system settings screen.",
                color = IntegrationMuted,
                fontSize = 11.sp
            )
            permissionItems.forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.title,
                            color = IntegrationText,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                        Text(
                            text = when (item.state) {
                                AppPermissionState.GRANTED -> "Granted"
                                AppPermissionState.DENIED -> "Not Granted"
                                AppPermissionState.NOT_APPLICABLE -> "N/A"
                            },
                            color = when (item.state) {
                                AppPermissionState.GRANTED -> IntegrationGreen
                                AppPermissionState.DENIED -> IntegrationAmber
                                AppPermissionState.NOT_APPLICABLE -> IntegrationMuted
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = item.description,
                        color = IntegrationMuted,
                        fontSize = 11.sp
                    )
                }
            }
            Button(
                onClick = {
                    permissionLauncher.launch(PermissionsManager.runtimePermissionsToRequest())
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = IntegrationPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Request Runtime Permissions")
            }
            OutlinedButton(
                onClick = {
                    val opened = PermissionsManager.openAppSettings(context)
                    refreshPermissions()
                    if (opened) {
                        appendLog("Opened Android app settings.")
                        report("App settings opened. Return and refresh to view changes.")
                    } else {
                        report("Could not open Android app settings on this device.", true)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Open App Settings", color = IntegrationCyan)
            }
            OutlinedButton(
                onClick = {
                    val opened = PermissionsManager.openOverlaySettings(context)
                    refreshPermissions()
                    if (opened) {
                        appendLog("Opened overlay permission settings.")
                        report("Overlay permission settings opened.")
                    } else {
                        report("Could not open overlay permission settings.", true)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Overlay Permission Settings", color = IntegrationCyan)
            }
            OutlinedButton(
                onClick = {
                    val opened = PermissionsManager.openBatteryOptimizationSettings(context)
                    refreshPermissions()
                    if (opened) {
                        appendLog("Opened battery optimization settings.")
                        report("Battery optimization settings opened.")
                    } else {
                        report("Could not open battery optimization settings.", true)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Battery Optimization Settings", color = IntegrationCyan)
            }
            OutlinedButton(
                onClick = {
                    refreshPermissions()
                    report("Permission status refreshed from Android.")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Refresh Permission Status", color = IntegrationCyan)
            }
        }

        IntegrationSection(title = "Activity History") {
            if (logEntries.isEmpty()) {
                Text(
                    text = "No activity recorded yet.",
                    color = IntegrationMuted,
                    fontSize = 12.sp
                )
            } else {
                logEntries.asReversed().take(20).forEach { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Text(
                            text = timeFormatter.format(Date(entry.timestampMillis)),
                            color = IntegrationCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = entry.message,
                            color = IntegrationText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        logEntries = logStore.entries()
                        report("Activity history refreshed.")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Refresh", color = IntegrationCyan)
                }
                OutlinedButton(
                    onClick = {
                        if (logStore.clear()) {
                            logEntries = emptyList()
                            report("Activity history cleared.")
                        } else {
                            report("Could not clear activity history.", true)
                        }
                    },
                    enabled = logEntries.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Logs", color = IntegrationCyan)
                }
            }
            Text(
                text = "Privacy: logs are capped at ${ActivityLogStore.MAX_ENTRIES} entries, redacted before storage, and never contain API keys.",
                color = IntegrationMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun FeedbackBanner(
    feedback: IntegrationFeedback,
    onDismiss: () -> Unit
) {
    val accent = if (feedback.isError) IntegrationRed else IntegrationCyan
    val background = if (feedback.isError) Color(0xFF2A0B12) else Color(0xFF06283D)
    val textColor = if (feedback.isError) Color(0xFFFECACA) else Color(0xFFBAE6FD)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = feedback.message,
            color = textColor,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        )
        TextButton(onClick = onDismiss) {
            Text("Dismiss", color = accent, fontSize = 11.sp)
        }
    }
}

@Composable
private fun IntegrationSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(IntegrationCard)
            .border(1.dp, IntegrationBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = IntegrationCyan,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        content()
    }
}
