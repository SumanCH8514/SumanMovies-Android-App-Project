package com.sumanonline.sumanmovies.ui.screens.profile

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import com.sumanonline.sumanmovies.ui.theme.appText

private val secondary: Color
    @Composable get() = if (LocalThemeIsDark.current) Color(0xFFD3D4DA) else Color(0xFF474950)

@Composable
private fun ProfileDialog(
    title: String,
    icon: ImageVector,
    dismiss: () -> Unit,
    locked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = LocalThemeIsDark.current
    Dialog(
        onDismissRequest = { if (!locked) dismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            Modifier.widthIn(max = 500.dp).fillMaxWidth(.84f)
                .clip(shape).background(if (dark) Color(0xFF131315) else Color.White)
                .border(.8.dp, if (dark) Color(0xFF939396) else Color(0xFFB7B8BE), shape)
                .verticalScroll(rememberScrollState())
                .padding(start = 19.dp, end = 19.dp, top = 10.dp, bottom = 20.dp)
        ) {
            CompositionLocalProvider(LocalContentColor provides if (dark) Color.White else Color(0xFF101013)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, Modifier.padding(start = 5.dp).size(26.dp))
                    Text(title, Modifier.weight(1f).padding(start = 12.dp).semantics { heading() },
                        fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp)
                    IconButton(onClick = dismiss, enabled = !locked, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, appText(R.string.ap_close), Modifier.size(22.dp))
                    }
                }
                content()
            }
        }
    }
}

@Composable
private fun DialogAction(
    label: String,
    modifier: Modifier,
    enabled: Boolean = true,
    primary: Boolean = true,
    busy: Boolean = false,
    icon: ImageVector? = null,
    click: () -> Unit
) {
    val dark = LocalThemeIsDark.current
    val ink = if (dark) Color.White else Color(0xFF151517)
    val shape = RoundedCornerShape(11.dp)
    val fill = if (primary) MaterialTheme.colorScheme.primary else if (dark) Color(0xFF242426) else Color(0xFFF2F2F4)
    val text = if (primary) fill.contrastInk else ink
    Button(
        onClick = click, enabled = enabled && !busy,
        modifier = modifier.heightIn(min = 42.dp)
            .then(if (primary) Modifier else Modifier.border(.7.dp, Color(0xFF79797D), shape)),
        shape = shape, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = fill, contentColor = text,
            disabledContainerColor = fill.copy(alpha = .72f), disabledContentColor = text
        )
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = text, strokeWidth = 2.dp)
        else {
            if (icon != null) {
                Icon(icon, null, Modifier.size(23.dp))
                Spacer(Modifier.width(11.dp))
            }
            Text(label, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun DialogActions(
    label: String, enabled: Boolean, dismiss: () -> Unit, busy: Boolean = false,
    locked: Boolean = false, confirm: () -> Unit
) {
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DialogAction(appText(R.string.action_cancel), Modifier.weight(1f), enabled = !locked,
            primary = false, click = dismiss)
        DialogAction(label, Modifier.weight(1f), enabled = enabled, busy = busy, click = confirm)
    }
}

@Composable
internal fun EditProfileNameDialog(name: String, dismiss: () -> Unit, save: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(name) }
    val submit = { if (draft.isNotBlank()) save(draft.trim()) }
    ProfileDialog("Edit profile name", Icons.Default.Edit, dismiss) {
        Spacer(Modifier.height(10.dp))
        val ink = LocalContentColor.current
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.replace(Regex("[\\r\\n]+"), " ") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(7.dp),
            label = { Text("Display name") },
            textStyle = TextStyle(fontSize = 15.sp, color = ink),
            trailingIcon = {
                if (draft.isNotEmpty()) IconButton(onClick = { draft = "" }) {
                    Icon(Icons.Default.Cancel, "Clear display name", Modifier.size(19.dp), tint = secondary)
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ink, unfocusedBorderColor = secondary.copy(alpha = .8f),
                focusedLabelColor = secondary, unfocusedLabelColor = secondary, cursorColor = ink
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() })
        )
        Spacer(Modifier.height(6.dp))
        Text("This name appears on your profile.", Modifier.padding(start = 3.dp),
            color = secondary, fontSize = 13.sp, lineHeight = 17.sp)
        DialogActions("Save changes", draft.isNotBlank(), dismiss, confirm = submit)
    }
}

@Composable
internal fun LinkTvDialog(viewModel: ProfileViewModel, state: ProfileUiState) {
    val context = LocalContext.current
    val busy = state.isTvPairingLoading
    val verified = !state.tvPairingSessionId.isNullOrBlank()
    val locked = busy && verified
    val dismiss = viewModel::dismissLinkTvDialog
    var scanning by remember { mutableStateOf(false) }
    val scannerError = {
        scanning = false
        Toast.makeText(context, "Scanner unavailable. Enter the code from your TV.", Toast.LENGTH_SHORT).show()
    }
    ProfileDialog("Link Android TV", Icons.Default.Tv, dismiss, locked) {
        val focus = LocalFocusManager.current
        val submit = {
            focus.clearFocus()
            if (verified) viewModel.approveTvPairing() else viewModel.lookupTvPairingByCode()
        }
        Spacer(Modifier.height(6.dp))
        Text("Scan the QR code on your TV or enter the 6-character pairing code.",
            Modifier.padding(horizontal = 4.dp), color = secondary, fontSize = 14.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(16.dp))
        DialogAction("Scan TV QR code", Modifier.fillMaxWidth(), enabled = !busy && !scanning,
            icon = Icons.Default.QrCodeScanner) {
            focus.clearFocus()
            scanning = true
            try {
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
                GmsBarcodeScanning.getClient(context, options).startScan()
                    .addOnSuccessListener { barcode ->
                        if (viewModel.uiState.value.showLinkTvDialog) {
                            viewModel.onTvQrScanned(barcode.rawValue.orEmpty())
                        }
                    }
                    .addOnFailureListener { scannerError() }
                    .addOnCompleteListener { scanning = false }
            } catch (_: RuntimeException) {
                scannerError()
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f), thickness = .6.dp, color = secondary.copy(alpha = .7f))
            Text("or enter code", Modifier.padding(horizontal = 14.dp), color = secondary,
                fontSize = 13.sp, lineHeight = 17.sp)
            HorizontalDivider(Modifier.weight(1f), thickness = .6.dp, color = secondary.copy(alpha = .7f))
        }
        PairingField(state.tvPairingCode, !busy && !scanning, viewModel::onTvPairingCodeChange) {
            if (!verified && state.tvPairingCode.length == 6) submit()
        }
        if (verified) {
            Text("Ready to sign in on " + (state.tvPairingDeviceName ?: "Android TV"),
                Modifier.padding(top = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        state.tvPairingError?.let {
            Text(it, Modifier.padding(top = 10.dp), color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
        DialogActions(if (verified) "Approve sign-in" else "Verify code",
            !scanning && state.tvPairingCode.length == 6, dismiss, busy, locked, submit)
    }
}

@Composable
private fun PairingField(code: String, enabled: Boolean, change: (String) -> Unit, verify: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val ink = LocalContentColor.current
    val shape = RoundedCornerShape(8.dp)
    // A single editable value preserves paste, hardware keyboard and accessibility behavior.
    BasicTextField(
        value = code, onValueChange = change, enabled = enabled, singleLine = true,
        modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = "6-character TV pairing code" },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { verify() }),
        textStyle = TextStyle(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        decorationBox = { field ->
            Box(contentAlignment = Alignment.CenterStart) {
                field()
                Row(Modifier.fillMaxWidth().clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { index ->
                        val active = focused && index == code.length.coerceAtMost(5)
                        Box(Modifier.weight(1f).heightIn(min = 44.dp)
                            .background(ink.copy(alpha = .025f), shape)
                            .border(if (active) 1.5.dp else .8.dp,
                                if (active) ink else secondary.copy(alpha = .75f), shape),
                            contentAlignment = Alignment.Center) {
                            Text(code.getOrNull(index)?.toString().orEmpty(),
                                fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    )
}
