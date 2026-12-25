package com.syahrul.gamebooster.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.syahrul.gamebooster.AppEntry
import com.syahrul.gamebooster.ResolutionProfile
import com.syahrul.gamebooster.ShizukuState
import com.syahrul.gamebooster.ui.theme.GbColors

@Composable
fun BoostConfirmDialog(
    app: AppEntry,
    shizukuState: ShizukuState,
    autoResEnabled: Boolean,
    autoDndOnBoost: Boolean,
    selectedProfile: ResolutionProfile,
    allowlistCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isShizukuReady = shizukuState == ShizukuState.CONNECTED

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GbColors.Surface,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(GbColors.Amber.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = GbColors.Amber,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Boost & main ${app.label}?",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isShizukuReady) {
                        "Urutan boost lewat Shizuku:"
                    } else {
                        "Shizuku belum terhubung. GameBooster akan menjalankan mode pembersihan RAM biasa:"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                ConfirmStepRow(
                    icon = Icons.Rounded.CleaningServices,
                    text = if (isShizukuReady) {
                        "Force-stop aplikasi lain ($allowlistCount aplikasi Daftar Aman dilewati)"
                    } else {
                        "Bersihkan proses latar RAM (tanpa force-stop)"
                    }
                )
                if (isShizukuReady && autoResEnabled) {
                    ConfirmStepRow(
                        icon = Icons.Rounded.AspectRatio,
                        text = "Turunkan resolusi ke ${selectedProfile.detailText} (${selectedProfile.name})"
                    )
                    ConfirmStepRow(
                        icon = Icons.Rounded.Restore,
                        text = "Otomatis pulih ke normal saat kamu kembali ke GameBooster"
                    )
                }
                if (autoDndOnBoost) {
                    ConfirmStepRow(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        text = "Aktifkan mode Jangan Ganggu (DND)"
                    )
                }
                ConfirmStepRow(
                    icon = Icons.Rounded.SportsEsports,
                    text = "Buka ${app.label}"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GbColors.Amber,
                    contentColor = GbColors.AmberDark
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("BOOST & MAIN", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = GbColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun ConfirmStepRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = GbColors.Cyan,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = GbColors.TextPrimary
        )
    }
}

@Composable
fun ResolutionProfilesDialog(
    profiles: List<ResolutionProfile>,
    selectedProfileId: String,
    isShizukuConnected: Boolean,
    onSelectForBoost: (ResolutionProfile) -> Unit,
    onApplyNow: (ResolutionProfile) -> Unit,
    onResetNow: () -> Unit,
    onAddCustom: (name: String, width: Int, height: Int, density: Int) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreateForm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(22.dp),
            color = GbColors.Surface,
            border = BorderStroke(1.dp, GbColors.Border)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Profil Resolusi Layar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Layar bawaan: 1080×2436 • 420 dpi (Infinix Note 40)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = GbColors.TextSecondary)
                    }
                }

                if (!isShizukuConnected) {
                    Surface(
                        color = GbColors.Orange.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GbColors.Orange.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, null, tint = GbColors.Orange, modifier = Modifier.size(18.dp))
                            Text(
                                "Kamu tetap bisa pilih & simpan profil untuk BOOST. Hubungkan Shizuku untuk langsung menerapkannya sekarang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GbColors.TextPrimary
                            )
                        }
                    }
                }

                if (showCreateForm) {
                    CustomProfileForm(
                        onCancel = { showCreateForm = false },
                        onSave = { name, w, h, d ->
                            onAddCustom(name, w, h, d)
                            showCreateForm = false
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(profiles, key = { it.id }) { profile ->
                            val isSelected = profile.id == selectedProfileId
                            Surface(
                                color = if (isSelected) GbColors.Amber.copy(alpha = 0.10f) else GbColors.SurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 1.dp,
                                    color = if (isSelected) GbColors.Amber else GbColors.Border
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!profile.isReset) onSelectForBoost(profile) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    profile.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (profile.isCustom) {
                                                    TagPill("KUSTOM", GbColors.Cyan)
                                                }
                                                if (isSelected && !profile.isReset) {
                                                    TagPill("DEFAULT BOOST", GbColors.Amber)
                                                }
                                            }
                                            Text(
                                                profile.detailText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = GbColors.Cyan
                                            )
                                            Text(
                                                profile.subtitle,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (profile.isCustom) {
                                            IconButton(
                                                onClick = { onDeleteCustom(profile.id) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Hapus profil",
                                                    tint = GbColors.Red,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (!profile.isReset) {
                                            OutlinedButton(
                                                onClick = { onSelectForBoost(profile) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(vertical = 8.dp),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) GbColors.Amber else GbColors.Border
                                                )
                                            ) {
                                                Icon(
                                                    if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    null,
                                                    tint = if (isSelected) GbColors.Amber else GbColors.TextSecondary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    if (isSelected) "Dipilih" else "Pilih BOOST",
                                                    fontSize = 12.sp,
                                                    color = if (isSelected) GbColors.Amber else GbColors.TextPrimary
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                if (profile.isReset) onResetNow() else onApplyNow(profile)
                                            },
                                            enabled = isShizukuConnected,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(vertical = 8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (profile.isReset) GbColors.Border else GbColors.Cyan,
                                                contentColor = if (profile.isReset) GbColors.TextPrimary else Color(0xFF002029)
                                            )
                                        ) {
                                            Text(
                                                if (profile.isReset) "Reset Normal" else "Terapkan",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreateForm = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GbColors.Amber,
                                contentColor = GbColors.AmberDark
                            )
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Profil Kustom", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onResetNow,
                            enabled = isShizukuConnected,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GbColors.Border)
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", color = GbColors.TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomProfileForm(
    onCancel: () -> Unit,
    onSave: (name: String, width: Int, height: Int, density: Int) -> Unit
) {
    var name by remember { mutableStateOf("Profil Kustom") }
    var lockRatio by remember { mutableStateOf(true) }
    var widthText by remember { mutableStateOf("640") }
    var heightText by remember { mutableStateOf("1444") }
    var densityText by remember { mutableStateOf("248") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Buat Profil Resolusi Kustom",
            style = MaterialTheme.typography.titleSmall,
            color = GbColors.Amber
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nama profil") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Kunci rasio Infinix Note 40", style = MaterialTheme.typography.bodyMedium, color = GbColors.TextPrimary)
                Text("Tinggi & DPI otomatis ikut lebar", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = lockRatio, onCheckedChange = { checked ->
                lockRatio = checked
                if (checked) {
                    widthText.toIntOrNull()?.let { w ->
                        if (w in 480..1440) {
                            val (h, d) = ResolutionProfile.forLockedWidth(w)
                            heightText = h.toString()
                            densityText = d.toString()
                        }
                    }
                }
            })
        }

        // Quick width chips for convenience
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(540, 640, 720, 810, 900).forEach { w ->
                FilterChip(
                    selected = widthText == w.toString(),
                    onClick = {
                        widthText = w.toString()
                        if (lockRatio) {
                            val (h, d) = ResolutionProfile.forLockedWidth(w)
                            heightText = h.toString()
                            densityText = d.toString()
                        }
                    },
                    label = { Text("${w}p", fontSize = 11.sp) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = widthText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }.take(4)
                    widthText = filtered
                    errorMsg = null
                    if (lockRatio) {
                        filtered.toIntOrNull()?.let { w ->
                            if (w in 480..1440) {
                                val (h, d) = ResolutionProfile.forLockedWidth(w)
                                heightText = h.toString()
                                densityText = d.toString()
                            }
                        }
                    }
                },
                label = { Text("Lebar (px)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = {
                    heightText = it.filter { c -> c.isDigit() }.take(4)
                    errorMsg = null
                },
                enabled = !lockRatio,
                label = { Text("Tinggi (px)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = densityText,
                onValueChange = {
                    densityText = it.filter { c -> c.isDigit() }.take(3)
                    errorMsg = null
                },
                label = { Text("DPI") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.85f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Text(
            "Batas aman: lebar 480–1440 px, tinggi 960–3200 px, DPI 160–600.",
            style = MaterialTheme.typography.bodySmall
        )
        errorMsg?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = GbColors.Red)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Batal", color = GbColors.TextSecondary)
            }
            Button(
                onClick = {
                    val w = widthText.toIntOrNull()
                    val h = heightText.toIntOrNull()
                    val d = densityText.toIntOrNull()
                    val cleanName = name.trim().ifBlank { "Kustom ${w ?: ""}p" }
                    when {
                        w == null || w !in 480..1440 -> errorMsg = "Lebar harus antara 480 dan 1440 px."
                        h == null || h !in 960..3200 -> errorMsg = "Tinggi harus antara 960 dan 3200 px."
                        d == null || d !in 160..600 -> errorMsg = "Density (DPI) harus antara 160 dan 600."
                        else -> onSave(cleanName, w, h, d)
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GbColors.Amber,
                    contentColor = GbColors.AmberDark
                )
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AllowlistDialog(
    candidates: List<AppEntry>,
    initialSelected: Set<String>,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(initialSelected) }
    var query by remember { mutableStateOf("") }
    val filtered = remember(candidates, query) {
        if (query.isBlank()) candidates
        else candidates.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp),
            shape = RoundedCornerShape(22.dp),
            color = GbColors.Surface,
            border = BorderStroke(1.dp, GbColors.Border)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Daftar Aman (${selected.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Aplikasi yang dicentang tidak akan di-force-stop.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = GbColors.TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari aplikasi…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selected = if (checked) selected - app.packageName
                                    else selected + app.packageName
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { now ->
                                    selected = if (now) selected + app.packageName
                                    else selected - app.packageName
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, color = GbColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Batal", color = GbColors.TextSecondary)
                    }
                    Button(
                        onClick = { onSave(selected) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GbColors.Amber,
                            contentColor = GbColors.AmberDark
                        )
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ShizukuGuideDialog(
    shizukuState: ShizukuState,
    onOpenShizuku: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onConnect: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GbColors.Surface,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Icon(Icons.Rounded.Terminal, null, tint = GbColors.Cyan, modifier = Modifier.size(30.dp))
        },
        title = {
            Text(
                "Panduan Aktivasi Shizuku",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Shizuku dibutuhkan agar GameBooster bisa force-stop aplikasi lain dan mengubah resolusi layar tanpa root.",
                    style = MaterialTheme.typography.bodySmall
                )
                GuideStep(
                    num = "1",
                    title = "Install aplikasi Shizuku",
                    body = "Download Shizuku dari Google Play Store (gratis)."
                )
                GuideStep(
                    num = "2",
                    title = "Aktifkan Wireless Debugging",
                    body = "Buka Pengaturan → Sistem → Opsi Developer → aktifkan USB/Wireless Debugging (HP Infinix Note 40 mendukung ini di Android 14)."
                )
                GuideStep(
                    num = "3",
                    title = "Jalankan Shizuku",
                    body = "Buka Shizuku → Pairing dengan kode dari Wireless Debugging → tekan Start. Perlu diulang setiap HP restart."
                )
                GuideStep(
                    num = "4",
                    title = "Izinkan GameBooster",
                    body = "Kembali ke sini lalu tekan Hubungkan / Izinkan. Setelah sekali diizinkan, GameBooster otomatis tersambung sendiri."
                )
                Surface(
                    color = GbColors.SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GbColors.Border)
                ) {
                    Text(
                        text = "Tip darurat: kalau resolusi terasa aneh, tekan tombol Pulihkan di notifikasi, di layar utama, atau restart HP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = GbColors.Amber,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            when (shizukuState) {
                ShizukuState.STOPPED -> Button(
                    onClick = { onOpenShizuku(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = GbColors.Cyan, contentColor = Color(0xFF002029)),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Buka Shizuku", fontWeight = FontWeight.Bold) }
                ShizukuState.NO_PERMISSION, ShizukuState.READY -> Button(
                    onClick = { onConnect(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = GbColors.Amber, contentColor = GbColors.AmberDark),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Hubungkan", fontWeight = FontWeight.Bold) }
                else -> Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = GbColors.Amber, contentColor = GbColors.AmberDark),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Mengerti", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(onClick = { onOpenDeveloperSettings() }) {
                Text("Opsi Developer", color = GbColors.Cyan)
            }
        }
    )
}

@Composable
private fun GuideStep(num: String, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(GbColors.Cyan.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(num, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GbColors.Cyan)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontSize = 13.sp)
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun TagPill(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
