package frqme.isa.nori.ui.settings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.ui.glass.NoriGlassCard
import frqme.isa.nori.workshop.WorkshopApi
import frqme.isa.nori.workshop.WorkshopAuth
import frqme.isa.nori.workshop.WorkshopAuthStore
import frqme.isa.nori.workshop.WorkshopTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/** Signed-in creator view: published rices plus upload / edit / delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageRicesScreen(
    auth: WorkshopAuth,
    hazeState: HazeState,
    accent: Color,
    onBack: () -> Unit,
    onExportCurrent: () -> ByteArray,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var items by remember { mutableStateOf<List<WorkshopTheme>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WorkshopTheme?>(null) }
    var deleteCandidate by remember { mutableStateOf<WorkshopTheme?>(null) }

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var useCurrent by remember { mutableStateOf(true) }
    var noriUri by remember { mutableStateOf<Uri?>(null) }
    var screenshotBytes by remember { mutableStateOf<ByteArray?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun readUri(uri: Uri): ByteArray? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()

    fun refresh() {
        scope.launch(Dispatchers.IO) {
            loading = true
            error = null
            try {
                items = WorkshopApi.listThemes().filter { theme ->
                    theme.author.equals(auth.username, ignoreCase = true) ||
                        theme.author.contains(auth.username, ignoreCase = true)
                }
            } catch (e: Exception) {
                error = e.message?.takeIf { it.isNotBlank() } ?: "Could not load your rices"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(auth.token) { refresh() }

    val pickScreenshot = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            screenshotBytes = readUri(uri)?.let { fitScreenshot(it) }
        }
    }
    val pickNori = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) noriUri = uri
    }

    fun openSheet(theme: WorkshopTheme? = null) {
        editing = theme
        name = theme?.name.orEmpty()
        description = theme?.description.orEmpty()
        useCurrent = true
        noriUri = null
        screenshotBytes = null
        sheetOpen = true
    }

    fun submit() {
        if (name.isBlank()) {
            onNotify("Give your rice a name first")
            return
        }
        val target = editing
        if (target == null && !useCurrent && noriUri == null) {
            onNotify("Pick a .nori file or use the current setup")
            return
        }
        saving = true
        scope.launch(Dispatchers.IO) {
            try {
                val riceBytes = if (useCurrent) onExportCurrent() else noriUri?.let { readUri(it) }
                if (target == null && riceBytes == null) {
                    throw IllegalStateException("Could not read the .nori file")
                }
                if (target == null) {
                    WorkshopApi.uploadTheme(
                        auth.token, name.trim(), description.trim(), riceBytes!!, screenshotBytes,
                    )
                } else {
                    WorkshopApi.updateTheme(
                        auth.token, target.id, name.trim(), description.trim(),
                        riceBytes, screenshotBytes,
                    )
                }
                val message = if (target == null) {
                        context.getString(R.string.manage_rices_uploaded)
                    } else {
                        context.getString(R.string.manage_rices_updated)
                    }
                withContext(Dispatchers.Main) {
                    saving = false
                    sheetOpen = false
                    onNotify(message)
                }
                refresh()
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    saving = false
                    onNotify(e.message?.takeIf { it.isNotBlank() } ?: context.getString(R.string.manage_rices_upload_failed))
                }
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RectangleShape,
            tint = Color(0xFF070B14),
            opacity = 0.34f,
            blurRadius = 24.dp,
            accent = accent,
            borderWidth = 0.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        )

        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_rail_back),
                        contentDescription = "Back",
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.manage_rices_title),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.manage_rices_user, auth.username),
                        color = accent,
                        fontSize = 12.sp,
                    )
                }
                TextButton(
                    onClick = {
                        WorkshopAuthStore.clear(context)
                        onNotify(context.getString(R.string.manage_rices_signed_out))
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = Color.White.copy(alpha = 0.65f),
                    ),
                ) { Text(stringResource(R.string.manage_rices_sign_out), fontSize = 12.sp) }
            }

            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (loading) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 80.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator(color = accent) }
                    }
                }
                if (error != null) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = error.orEmpty(),
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { refresh() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.copy(alpha = 0.2f),
                                    contentColor = Color.White,
                                ),
                            ) { Text(stringResource(R.string.manage_rices_retry)) }
                        }
                    }
                }
                if (!loading && error == null && items.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 80.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.marketplace_no_rices),
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
                items(items = items, key = { it.id }) { theme ->
                    NoriGlassCard(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(22.dp),
                        tint = Color(0xFF0B101B),
                        opacity = 0.5f,
                        accent = accent,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = theme.name,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Text(
                                text = theme.description.ifBlank { stringResource(R.string.manage_rices_no_description) },
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                maxLines = 2,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openSheet(theme) },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        accent.copy(alpha = 0.5f),
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.manage_rices_update), fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { deleteCandidate = theme },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        Color(0xFFFF8A80).copy(alpha = 0.5f),
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color(0xFFFF8A80),
                                    ),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.manage_rices_delete), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(96.dp)) }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { openSheet() },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.marketplace_upload_new), fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
            containerColor = accent,
            contentColor = onAccent(accent),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 18.dp),
        )

        val candidate = deleteCandidate
        if (candidate != null) {
            AlertDialog(
                onDismissRequest = { deleteCandidate = null },
                title = { Text(stringResource(R.string.marketplace_delete_confirm, candidate.name), color = Color.White) },
                text = {
                    Text(
                        stringResource(R.string.marketplace_delete_confirm_message),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            deleteCandidate = null
                            scope.launch(Dispatchers.IO) {
                                try {
                                    WorkshopApi.deleteTheme(auth.token, candidate.id)
                                    withContext(Dispatchers.Main) { onNotify(context.getString(R.string.manage_rices_deleted)) }
                                    refresh()
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        onNotify(e.message ?: context.getString(R.string.manage_rices_delete_failed))
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF8A80)),
                    ) { Text(stringResource(R.string.dialog_delete)) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { deleteCandidate = null },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = Color.White.copy(alpha = 0.75f),
                        ),
                    ) { Text(stringResource(R.string.dialog_cancel)) }
                },
            )
        }
    }

    if (sheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { if (!saving) sheetOpen = false },
            containerColor = Color(0xFF0B101B),
            contentColor = Color.White,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (editing == null) stringResource(R.string.marketplace_upload_new) else stringResource(R.string.manage_rices_update),
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.marketplace_upload_desc),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.marketplace_upload_label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedLabelColor = accent,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        cursorColor = accent,
                    ),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.marketplace_upload_label_desc)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedLabelColor = accent,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        cursorColor = accent,
                    ),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { pickScreenshot.launch("image/*") },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = 0.18f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(
                        Icons.Rounded.Image,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = screenshotBytes?.let { stringResource(R.string.manage_rices_screenshot_selected, it.size / 1024) }
                            ?: stringResource(R.string.manage_rices_pick_screenshot),
                        fontSize = 12.sp,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useCurrent,
                        onClick = { useCurrent = true },
                        label = { Text(stringResource(R.string.marketplace_use_current), fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.07f),
                            labelColor = Color.White.copy(alpha = 0.7f),
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = Color.White,
                        ),
                    )
                    FilterChip(
                        selected = !useCurrent,
                        onClick = {
                            useCurrent = false
                            pickNori.launch(arrayOf("*/*"))
                        },
                        label = {
                            Text(
                                text = noriUri?.lastPathSegment?.let { stringResource(R.string.manage_rices_file_selected, it) }
                                    ?: stringResource(R.string.manage_rices_select_nori_file),
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.07f),
                            labelColor = Color.White.copy(alpha = 0.7f),
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { submit() },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent(accent),
                    ),
                    shape = RoundedCornerShape(50),
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            color = onAccent(accent),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            text = if (editing == null) "Upload Rice" else "Update Rice",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Keeps uploaded previews at most 500 KB without visibly crushing them. */
private fun fitScreenshot(bytes: ByteArray, maxBytes: Int = 500 * 1024): ByteArray {
    if (bytes.size <= maxBytes) return bytes
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
    var best = bytes
    var scale = 1f
    while (scale > 0.34f) {
        val width = max(1, (source.width * scale).toInt())
        val height = max(1, (source.height * scale).toInt())
        val bitmap = if (scale == 1f) {
            source
        } else {
            Bitmap.createScaledBitmap(source, width, height, true)
        }
        for (quality in intArrayOf(92, 85, 78, 70, 62, 54, 46, 38)) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            best = out.toByteArray()
            if (best.size <= maxBytes) return best
        }
        scale *= 0.8f
    }
    return best
}
