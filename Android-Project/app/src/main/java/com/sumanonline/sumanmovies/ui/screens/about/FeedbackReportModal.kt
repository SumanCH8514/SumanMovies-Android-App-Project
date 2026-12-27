package com.sumanonline.sumanmovies.ui.screens.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

enum class FeedbackMode(
    val modalTitle: String,
    val modalSubtitle: String,
    val submitLabel: String,
    val firestoreType: String,
    val categories: List<String>
) {
    ISSUE(
        modalTitle = "Report an Issue",
        modalSubtitle = "Tell us what broke so we can fix it fast",
        submitLabel = "Submit Report",
        firestoreType = "bug_report",
        categories = listOf("Playback", "Broken Link", "Subtitles", "Downloads", "App Crash / UI", "Other")
    ),
    FEATURE(
        modalTitle = "Request a Feature",
        modalSubtitle = "Suggest new providers, tools, or improvements",
        submitLabel = "Send Request",
        firestoreType = "feature_request",
        categories = listOf("New Provider", "Player", "Downloader", "Music / Tracker", "UI / Theme", "Other")
    )
}

@Composable
fun FeedbackReportModal(
    mode: FeedbackMode,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk

    var selectedCategory by remember(mode) { mutableStateOf(mode.categories.first()) }
    var title by remember(mode) { mutableStateOf("") }
    var affectedTarget by remember(mode) { mutableStateOf("") }
    var description by remember(mode) { mutableStateOf("") }
    var includeDiagnostics by remember(mode) { mutableStateOf(mode == FeedbackMode.ISSUE) }
    var validationError by remember(mode) { mutableStateOf<String?>(null) }
    var isSubmitting by remember(mode) { mutableStateOf(false) }

    val diagnosticsLine = remember {
        "SumanMovies v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MANUFACTURER} ${Build.MODEL}"
    }

    fun buildFormattedText(): String = buildString {
        appendLine(if (mode == FeedbackMode.ISSUE) "[SumanMovies Issue Report]" else "[SumanMovies Feature Request]")
        appendLine("Category: $selectedCategory")
        appendLine("Title: ${title.trim()}")
        if (mode == FeedbackMode.ISSUE && affectedTarget.isNotBlank()) {
            appendLine("Provider / Title: ${affectedTarget.trim()}")
        }
        appendLine("Details:")
        appendLine(description.trim())
        if (includeDiagnostics) {
            appendLine()
            appendLine("Diagnostics: $diagnosticsLine")
        }
    }

    fun copyToClipboard() {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(mode.modalTitle, buildFormattedText()))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun submitFeedback() {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        if (cleanTitle.length < 3) {
            validationError = "Please enter a short summary (at least 3 characters)."
            return
        }
        if (cleanDesc.length < 10) {
            validationError = if (mode == FeedbackMode.ISSUE) {
                "Please describe what happened (at least 10 characters)."
            } else {
                "Please describe your idea and why it helps (at least 10 characters)."
            }
            return
        }
        validationError = null
        isSubmitting = true

        val payload = hashMapOf<String, Any>(
            "type" to mode.firestoreType,
            "category" to selectedCategory,
            "title" to cleanTitle,
            "description" to cleanDesc,
            "providerOrTitle" to affectedTarget.trim(),
            "includeDiagnostics" to includeDiagnostics,
            "appVersion" to BuildConfig.VERSION_NAME,
            "versionCode" to BuildConfig.VERSION_CODE,
            "createdAt" to System.currentTimeMillis()
        )
        if (includeDiagnostics) {
            payload["androidVersion"] = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            payload["deviceModel"] = "${Build.MANUFACTURER} ${Build.MODEL}"
        }
        runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()?.let { uid ->
            payload["userId"] = uid
        }

        val emailFallback: () -> Unit = {
            val formatted = buildFormattedText()
            runCatching {
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:support_sumanmovies@sumanonline.com")
                    putExtra(Intent.EXTRA_SUBJECT, "${mode.modalTitle}: $cleanTitle")
                    putExtra(Intent.EXTRA_TEXT, formatted)
                }
                context.startActivity(Intent.createChooser(emailIntent, mode.modalTitle))
            }.onFailure {
                copyToClipboard()
            }
            onDismiss()
        }

        scope.launch {
            val smtpOk = withContext(Dispatchers.IO) {
                try {
                    val jsonBody = JSONObject().apply {
                        payload.forEach { (k, v) -> put(k, v) }
                    }.toString()
                    val client = OkHttpClient.Builder()
                        .connectTimeout(12, TimeUnit.SECONDS)
                        .readTimeout(20, TimeUnit.SECONDS)
                        .build()
                    val req = Request.Builder()
                        .url("https://api.sumanmovies.sumanonline.com/api/v1/feedback")
                        .post(jsonBody.toRequestBody("application/json".toMediaType()))
                        .build()
                    client.newCall(req).execute().use { it.isSuccessful }
                } catch (_: Exception) {
                    false
                }
            }

            try {
                FirebaseFirestore.getInstance()
                    .collection("app_feedback")
                    .add(payload)
                    .addOnSuccessListener {
                        if (!smtpOk) {
                            isSubmitting = false
                            Toast.makeText(
                                context,
                                if (mode == FeedbackMode.ISSUE) "Issue report saved. Thank you!" else "Feature request saved. Thank you!",
                                Toast.LENGTH_LONG
                            ).show()
                            onDismiss()
                        }
                    }
                    .addOnFailureListener {
                        if (!smtpOk) {
                            isSubmitting = false
                            Toast.makeText(context, "Opening email to support_sumanmovies@sumanonline.com", Toast.LENGTH_SHORT).show()
                            emailFallback()
                        }
                    }
            } catch (_: Exception) {
                if (!smtpOk) {
                    isSubmitting = false
                    emailFallback()
                    return@launch
                }
            }

            if (smtpOk) {
                isSubmitting = false
                Toast.makeText(
                    context,
                    if (mode == FeedbackMode.ISSUE) "Issue report emailed to support. Thank you!" else "Feature request emailed to support. Thank you!",
                    Toast.LENGTH_LONG
                ).show()
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(CardElevated)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mode == FeedbackMode.ISSUE) Icons.Default.BugReport else Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.modalTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = mode.modalSubtitle,
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
                IconButton(enabled = !isSubmitting, onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderDark)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Category",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mode.categories, key = { it }) { cat ->
                            val selected = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) accent else CardDark)
                                    .border(
                                        1.dp,
                                        if (selected) accent else BorderDark,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    color = if (selected) onAccent else TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (validationError != null) validationError = null
                        },
                        label = {
                            Text(
                                text = if (mode == FeedbackMode.ISSUE) "Issue Summary" else "Feature Title",
                                fontSize = 12.sp
                            )
                        },
                        placeholder = {
                            Text(
                                text = if (mode == FeedbackMode.ISSUE) "e.g. Subtitle missing on MovieBox" else "e.g. Add sleep timer to player",
                                color = TextMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = BorderDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = CardDark,
                            unfocusedContainerColor = CardDark,
                            focusedLabelColor = accent,
                            unfocusedLabelColor = TextMuted,
                            cursorColor = accent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (mode == FeedbackMode.ISSUE) {
                    item {
                        OutlinedTextField(
                            value = affectedTarget,
                            onValueChange = { affectedTarget = it },
                            label = { Text("Provider / Movie Name (Optional)", fontSize = 12.sp) },
                            placeholder = {
                                Text("e.g. GoojaM • Vikings S1E2", color = TextMuted, fontSize = 12.5.sp)
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accent,
                                unfocusedBorderColor = BorderDark,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = CardDark,
                                unfocusedContainerColor = CardDark,
                                focusedLabelColor = accent,
                                unfocusedLabelColor = TextMuted,
                                cursorColor = accent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = {
                            description = it
                            if (validationError != null) validationError = null
                        },
                        label = {
                            Text(
                                text = if (mode == FeedbackMode.ISSUE) "Steps to Reproduce / Details" else "Describe Your Idea",
                                fontSize = 12.sp
                            )
                        },
                        placeholder = {
                            Text(
                                text = if (mode == FeedbackMode.ISSUE) "What did you tap, and what went wrong?" else "Explain how this feature would help you...",
                                color = TextMuted,
                                fontSize = 12.5.sp
                            )
                        },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = BorderDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = CardDark,
                            unfocusedContainerColor = CardDark,
                            focusedLabelColor = accent,
                            unfocusedLabelColor = TextMuted,
                            cursorColor = accent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardDark)
                            .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Include Device Diagnostics",
                                color = TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = diagnosticsLine,
                                color = TextMuted,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = includeDiagnostics,
                            onCheckedChange = { includeDiagnostics = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = onAccent,
                                checkedTrackColor = accent
                            )
                        )
                    }
                }

                validationError?.let { err ->
                    item {
                        Text(
                            text = err,
                            color = Color(0xFFEF5350),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BorderDark)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = !isSubmitting && (title.isNotBlank() || description.isNotBlank()),
                    onClick = { copyToClipboard() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy",
                        modifier = Modifier.size(16.dp)
                    )
                }
                Button(
                    enabled = !isSubmitting,
                    onClick = { submitFeedback() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = onAccent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSubmitting) "Sending..." else mode.submitLabel,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
