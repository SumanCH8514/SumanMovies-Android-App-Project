package com.sumanonline.sumanmovies.ui.screens.about

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.BuildConfig
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.remote.update.Changelog
import com.sumanonline.sumanmovies.ui.components.ReleaseNoteContent
import com.sumanonline.sumanmovies.ui.components.parseReleaseNotesBlocks
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

@Composable
internal fun ChangelogDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as SumanMoviesApp
    val accent = LocalAppAccent.current.adaptive
    val version = BuildConfig.VERSION_NAME
    var attempt by remember { mutableIntStateOf(0) }
    val result by produceState<Changelog?>(null, attempt) {
        value = null
        value = app.updateManager.changelog(version, app.getSharedPreferences("github_release", Context.MODE_PRIVATE))
    }
    val blocks = remember(result) { parseReleaseNotesBlocks(result?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("What's New in v$version", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (result == null) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = accent, strokeWidth = 2.dp)
                            Text("Loading release notes…")
                        }
                    }
                }
                result?.message?.let { message -> item { Text(message) } }
                if (result?.canRetry == true) {
                    item { TextButton(onClick = { attempt++ }) { Text(appText(R.string.action_retry), color = accent) } }
                }
                items(blocks) { ReleaseNoteContent(it, accent) }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                val uri = Uri.parse(app.updateManager.releasePage(version))
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.onFailure {
                    Toast.makeText(context, "Unable to open GitHub", Toast.LENGTH_SHORT).show()
                }
            }) { Text("View on GitHub", color = TextSecondary) }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(appText(R.string.ap_close), color = accent) } }
    )
}
