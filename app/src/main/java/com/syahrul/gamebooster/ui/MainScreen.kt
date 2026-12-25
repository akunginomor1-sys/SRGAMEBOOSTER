package com.syahrul.gamebooster.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.syahrul.gamebooster.*
import com.syahrul.gamebooster.ui.theme.GbColors
import java.util.Locale

@Composable
fun MainScreen(
    state: MainUiState,
    onConnectShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onRefreshAll: () -> Unit,
    onToggleAutoRes: (Boolean) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit,
    onToggleDndNow: () -> Unit,
    onCleanRamNow: () -> Unit,
    onRestoreResolutionNow: () -> Unit,
    onSelectProfile: (ResolutionProfile) -> Unit,
    onApplyProfileNow: (ResolutionProfile) -> Unit,
    onAddCustomProfile: (String, Int, Int, Int) -> Unit,
    onDeleteCustomProfile: (String) -> Unit,
    onSaveAllowlist: (Set<String>) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleShowAllApps: (Boolean) -> Unit,
    onBoostApp: (AppEntry) -> Unit
) {
    var pendingBoostApp by remember { mutableStateOf<AppEntry?>(null) }
    var showResolutionDialog by remember { mutableStateOf(false) }
    var showAllowlistDialog by remember { mutableStateOf(false) }
    var showShizukuGuide by remember { mutableStateOf(false) }

    val displayedApps = remember(state.allApps, state.gameApps, state.showAllApps, state.searchQuery) {
        val base = if (state.showAllApps) state.allApps else state.gameApps.ifEmpty { state.allApps }
        if (state.searchQuery.isBlank()) base
        else base.filter {
            it.label.contains(state.searchQuery, ignoreCase = true) ||
                it.packageName.contains(state.searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GbColors.Background)
            .systemBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item("header") {
                HeaderBar(
                    onRefresh = onRefreshAll,
                    onOpenGuide = { showShizukuGuide = true }
                )
            }

            // Emergency Restore Banner (always shown prominently when resolution is overridden)
            item("restore_banner") {
                AnimatedVisibility(visible = state.resLowered || state.displayInfo.isOverridden) {
                    EmergencyRestoreBanner(
                        activeLabel = state.activeProfileLabel ?: state.displayInfo.label,
                        gameName = state.activeGameName,
                        isShizukuConnected = state.shizukuState == ShizukuState.CONNECTED,
                        onRestore = onRestoreResolutionNow,
                        onConnect = onConnectShizuku
                    )
                }
            }

            // Shizuku Status Card
            item("shizuku_card") {
                ShizukuStatusCard(
                    state = state.shizukuState,
                    onConnect = onConnectShizuku,
                    onOpenShizuku = onOpenShizukuApp,
                    onShowGuide = { showShizukuGuide = true }
                )
            }

            // Telemetry & Display Strip
            item("telemetry") {
                TelemetryCard(
                    freeRamGb = state.freeRamGb,
                    totalRamGb = state.totalRamGb,
                    usedFraction = state.ramUsedFraction,
                    temperatureC = state.temperatureC,
                    displayInfo = state.displayInfo,
                    onClickResolution = { showResolutionDialog = true }
                )
            }

            // Auto Resolution & Profile Controls
            item("preset_card") {
                BoostPresetCard(
                    autoResEnabled = state.autoResEnabled,
                    autoDndOnBoost = state.autoDndOnBoost,
                    selectedProfile = state.selectedProfile,
                    onToggleAutoRes = onToggleAutoRes,
                    onToggleAutoDnd = onToggleAutoDnd,
                    onOpenProfiles = { showResolutionDialog = true }
                )
            }

            // Quick Actions Row
            item("quick_actions") {
                QuickActionsRow(
                    allowlistCount = state.allowlist.size,
                    isDndActive = state.isDndActive,
                    onCleanRam = onCleanRamNow,
                    onOpenAllowlist = { showAllowlistDialog = true },
                    onToggleDnd = onToggleDndNow
                )
            }

            // Last feedback pill
            if (!state.lastMessage.isNullOrBlank()) {
                item("last_msg") {
                    Surface(
                        color = GbColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GbColors.Border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Info,
                                null,
                                tint = GbColors.Cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                state.lastMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = GbColors.TextPrimary
                            )
                        }
                    }
                }
            }

            // Game Library Header & Search
            item("library_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Pilih Game",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !state.showAllApps,
                                onClick = { onToggleShowAllApps(false) },
                                label = { Text("Game (${state.gameApps.size})", fontSize = 11.sp) }
                            )
                            FilterChip(
                                selected = state.showAllApps,
                                onClick = { onToggleShowAllApps(true) },
                                label = { Text("Semua (${state.allApps.size})", fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Cari game atau aplikasi…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = GbColors.TextMuted) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GbColors.Amber,
                            unfocusedBorderColor = GbColors.Border,
                            focusedContainerColor = GbColors.Surface,
                            unfocusedContainerColor = GbColors.Surface
                        )
                    )
                }
            }

            if (state.isLoadingApps) {
                item("loading_apps") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GbColors.Amber)
                    }
                }
            } else if (displayedApps.isEmpty()) {
                item("empty_apps") {
                    Surface(
                        color = GbColors.Surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GbColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.SportsEsports, null, tint = GbColors.TextMuted, modifier = Modifier.size(32.dp))
                            Text(
                                "Tidak ada aplikasi yang cocok.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!state.showAllApps) {
                                TextButton(onClick = { onToggleShowAllApps(true) }) {
                                    Text("Tampilkan semua aplikasi", color = GbColors.Amber)
                                }
                            }
                        }
                    }
                }
            } else {
                items(displayedApps, key = { it.packageName }) { app ->
                    GameRowCard(
                        app = app,
                        isAllowlisted = app.packageName in state.allowlist,
                        onBoostClick = { pendingBoostApp = app }
                    )
                }
            }

            item("bottom_spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }

        // Busy overlay
        if (state.isBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GbColors.Surface,
                    border = BorderStroke(1.dp, GbColors.Amber.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = GbColors.Amber)
                        Text(
                            state.busyMessage.ifBlank { "Memproses…" },
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }

    pendingBoostApp?.let { app ->
        BoostConfirmDialog(
            app = app,
            shizukuState = state.shizukuState,
            autoResEnabled = state.autoResEnabled,
            autoDndOnBoost = state.autoDndOnBoost,
            selectedProfile = state.selectedProfile,
            allowlistCount = state.allowlist.size,
            onConfirm = {
                pendingBoostApp = null
                onBoostApp(app)
            },
            onDismiss = { pendingBoostApp = null }
        )
    }

    if (showResolutionDialog) {
        ResolutionProfilesDialog(
            profiles = state.allProfiles,
            selectedProfileId = state.selectedProfileId,
            isShizukuConnected = state.shizukuState == ShizukuState.CONNECTED,
            onSelectForBoost = onSelectProfile,
            onApplyNow = { profile ->
                showResolutionDialog = false
                onApplyProfileNow(profile)
            },
            onResetNow = {
                showResolutionDialog = false
                onRestoreResolutionNow()
            },
            onAddCustom = onAddCustomProfile,
            onDeleteCustom = onDeleteCustomProfile,
            onDismiss = { showResolutionDialog = false }
        )
    }

    if (showAllowlistDialog) {
        AllowlistDialog(
            candidates = state.allowlistCandidates,
            initialSelected = state.allowlist,
            onSave = { newSet ->
                showAllowlistDialog = false
                onSaveAllowlist(newSet)
            },
            onDismiss = { showAllowlistDialog = false }
        )
    }

    if (showShizukuGuide) {
        ShizukuGuideDialog(
            shizukuState = state.shizukuState,
            onOpenShizuku = onOpenShizukuApp,
            onOpenDeveloperSettings = onOpenDeveloperSettings,
            onConnect = onConnectShizuku,
            onDismiss = { showShizukuGuide = false }
        )
    }
}

@Composable
private fun HeaderBar(
    onRefresh: () -> Unit,
    onOpenGuide: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(GbColors.Amber, Color(0xFFFF9800))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = GbColors.AmberDark,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "GameBooster Syahrul",
                        style = MaterialTheme.typography.headlineSmall,
                        fontSize = 20.sp
                    )
                    TagPill("v${BuildConfig.VERSION_NAME}", GbColors.Amber)
                }
                Text(
                    "Infinix Note 40 4G • 1080×2436 @ 420 dpi",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Row {
            IconButton(onClick = onOpenGuide) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Panduan", tint = GbColors.TextSecondary)
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan", tint = GbColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun EmergencyRestoreBanner(
    activeLabel: String,
    gameName: String?,
    isShizukuConnected: Boolean,
    onRestore: () -> Unit,
    onConnect: () -> Unit
) {
    Surface(
        color = GbColors.Red.copy(alpha = 0.14f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, GbColors.Red.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GbColors.Red.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Restore, null, tint = GbColors.Red, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Resolusi sedang diturunkan",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFFFB4AB)
                )
                Text(
                    buildString {
                        append(activeLabel)
                        if (!gameName.isNullOrBlank()) append(" • $gameName")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = GbColors.TextPrimary
                )
            }
            Button(
                onClick = if (isShizukuConnected) onRestore else onConnect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GbColors.Red,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    if (isShizukuConnected) "Pulihkan" else "Sambung",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ShizukuStatusCard(
    state: ShizukuState,
    onConnect: () -> Unit,
    onOpenShizuku: () -> Unit,
    onShowGuide: () -> Unit
) {
    val (dotColor, title, subtitle, actionLabel, onAction) = when (state) {
        ShizukuState.CONNECTED -> Quintuple(
            GbColors.Green,
            "Shizuku Terhubung",
            "Force-stop beneran & pengubah resolusi siap dipakai.",
            "Panduan",
            onShowGuide
        )
        ShizukuState.CONNECTING -> Quintuple(
            GbColors.Cyan,
            "Menghubungkan Shizuku…",
            "Mohon tunggu sebentar.",
            "Panduan",
            onShowGuide
        )
        ShizukuState.READY -> Quintuple(
            GbColors.Cyan,
            "Shizuku Siap Dihubungkan",
            "Izin sudah diberikan. Ketuk untuk menyambung.",
            "Hubungkan",
            onConnect
        )
        ShizukuState.NO_PERMISSION -> Quintuple(
            GbColors.Amber,
            "Butuh Izin Shizuku",
            "Izinkan GameBooster agar bisa force-stop & ubah resolusi.",
            "Izinkan",
            onConnect
        )
        ShizukuState.STOPPED -> Quintuple(
            GbColors.Orange,
            "Shizuku Belum Jalan",
            "Buka aplikasi Shizuku dan aktifkan lewat Wireless Debugging.",
            "Buka Shizuku",
            onOpenShizuku
        )
        ShizukuState.NOT_INSTALLED -> Quintuple(
            GbColors.Red,
            "Shizuku Belum Terinstall",
            "Tanpa Shizuku, hanya pembersihan RAM biasa yang tersedia.",
            "Panduan",
            onShowGuide
        )
    }

    Surface(
        color = GbColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (state == ShizukuState.CONNECTED) GbColors.Green.copy(alpha = 0.45f) else GbColors.Border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            if (state == ShizukuState.CONNECTED || state == ShizukuState.CONNECTING) {
                TextButton(onClick = onAction) {
                    Text(actionLabel, color = GbColors.Cyan, fontSize = 12.sp)
                }
            } else {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state == ShizukuState.STOPPED) GbColors.Cyan else GbColors.Amber,
                        contentColor = if (state == ShizukuState.STOPPED) Color(0xFF002029) else GbColors.AmberDark
                    )
                ) {
                    Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

@Composable
private fun TelemetryCard(
    freeRamGb: Double,
    totalRamGb: Double,
    usedFraction: Float,
    temperatureC: Float?,
    displayInfo: DisplayInfo,
    onClickResolution: () -> Unit
) {
    Surface(
        color = GbColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GbColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Memory, null, tint = GbColors.Cyan, modifier = Modifier.size(18.dp))
                    Text(
                        "RAM Bebas ${String.format(Locale.US, "%.1f", freeRamGb)} / ${String.format(Locale.US, "%.1f", totalRamGb)} GB",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                temperatureC?.let { temp ->
                    val tempColor = when {
                        temp >= 45f -> GbColors.Red
                        temp >= 39f -> GbColors.Orange
                        else -> GbColors.Green
                    }
                    Surface(
                        color = tempColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Thermostat, null, tint = tempColor, modifier = Modifier.size(13.dp))
                            Text(
                                "±${temp.toInt()}°C",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = tempColor
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { usedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = if (usedFraction > 0.8f) GbColors.Orange else GbColors.Amber,
                trackColor = GbColors.SurfaceElevated
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GbColors.SurfaceElevated)
                    .clickable(onClick = onClickResolution)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.AspectRatio,
                        null,
                        tint = if (displayInfo.isOverridden) GbColors.Amber else GbColors.Cyan,
                        modifier = Modifier.size(17.dp)
                    )
                    Column {
                        Text(
                            "Resolusi saat ini",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            displayInfo.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (displayInfo.isOverridden) GbColors.Amber else GbColors.TextPrimary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (displayInfo.isOverridden) "RINGAN" else "NORMAL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (displayInfo.isOverridden) GbColors.Amber else GbColors.Green
                    )
                    Icon(Icons.Rounded.ChevronRight, null, tint = GbColors.TextMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun BoostPresetCard(
    autoResEnabled: Boolean,
    autoDndOnBoost: Boolean,
    selectedProfile: ResolutionProfile,
    onToggleAutoRes: (Boolean) -> Unit,
    onToggleAutoDnd: (Boolean) -> Unit,
    onOpenProfiles: () -> Unit
) {
    Surface(
        color = GbColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GbColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Otomatis turunkan resolusi saat BOOST", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Kembali normal otomatis saat balik ke GameBooster",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = autoResEnabled,
                    onCheckedChange = onToggleAutoRes,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = GbColors.AmberDark,
                        checkedTrackColor = GbColors.Amber
                    )
                )
            }

            // Active Profile selector row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GbColors.SurfaceElevated)
                    .clickable(onClick = onOpenProfiles)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Profil Resolusi BOOST", style = MaterialTheme.typography.bodySmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${selectedProfile.name} • ${selectedProfile.detailText}",
                            style = MaterialTheme.typography.labelMedium,
                            color = GbColors.Amber
                        )
                    }
                }
                Text("Ubah", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GbColors.Cyan)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto Jangan Ganggu (DND) saat BOOST", style = MaterialTheme.typography.titleSmall, fontSize = 13.sp)
                    Text("Supaya notifikasi tidak mengganggu saat main", style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = autoDndOnBoost,
                    onCheckedChange = onToggleAutoDnd
                )
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    allowlistCount: Int,
    isDndActive: Boolean,
    onCleanRam: () -> Unit,
    onOpenAllowlist: () -> Unit,
    onToggleDnd: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.CleaningServices,
            title = "Bersihkan",
            subtitle = "RAM saja",
            accent = GbColors.Cyan,
            onClick = onCleanRam
        )
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = Icons.Rounded.Shield,
            title = "Daftar Aman",
            subtitle = "$allowlistCount app",
            accent = GbColors.Green,
            onClick = onOpenAllowlist
        )
        QuickActionTile(
            modifier = Modifier.weight(1f),
            icon = if (isDndActive) Icons.Rounded.DoNotDisturbOn else Icons.Rounded.NotificationsActive,
            title = "DND",
            subtitle = if (isDndActive) "Aktif" else "Mati",
            accent = if (isDndActive) GbColors.Amber else GbColors.TextSecondary,
            onClick = onToggleDnd
        )
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = GbColors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GbColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = GbColors.TextPrimary, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
    }
}

@Composable
private fun GameRowCard(
    app: AppEntry,
    isAllowlisted: Boolean,
    onBoostClick: () -> Unit
) {
    val iconBitmap = remember(app.packageName) {
        drawableToBitmap(app.icon, 96)?.asImageBitmap()
    }

    Surface(
        color = GbColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GbColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onBoostClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(GbColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = GbColors.Amber)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        app.label,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isGame) {
                        TagPill("GAME", GbColors.Amber)
                    } else if (isAllowlisted) {
                        TagPill("AMAN", GbColors.Green)
                    }
                }
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onBoostClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GbColors.Amber,
                    contentColor = GbColors.AmberDark
                )
            ) {
                Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("BOOST", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun drawableToBitmap(drawable: Drawable?, sizePx: Int): Bitmap? {
    drawable ?: return null
    return try {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap
    } catch (_: Exception) {
        null
    }
}
