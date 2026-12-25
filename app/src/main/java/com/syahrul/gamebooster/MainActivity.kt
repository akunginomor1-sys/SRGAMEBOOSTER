package com.syahrul.gamebooster

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.syahrul.gamebooster.ui.MainScreen
import com.syahrul.gamebooster.ui.theme.GameBoosterTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefs: BoosterPrefs
    private lateinit var shizuku: ShizukuManager

    private var uiState by mutableStateOf(MainUiState())
    private var pendingForceRestoreFromNotification = false

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notification banner still works inside app even if denied. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        prefs = BoosterPrefs(this)
        prefs.migrateLegacyIfNeeded()
        RestoreNotification.ensureChannel(this)

        shizuku = ShizukuManager(
            context = this,
            onStateChanged = { newState ->
                runOnUiThread {
                    uiState = uiState.copy(shizukuState = newState)
                }
            },
            onServiceReady = {
                scope.launch {
                    refreshDisplayInfo()
                    if (pendingForceRestoreFromNotification) {
                        pendingForceRestoreFromNotification = false
                        restoreResolution(force = true)
                    } else {
                        restoreResolution(force = false)
                    }
                }
            },
            onToast = { msg -> runOnUiThread { toast(msg) } }
        )

        if (intent?.getBooleanExtra(RestoreNotification.EXTRA_FORCE_RESTORE, false) == true) {
            pendingForceRestoreFromNotification = true
            intent.removeExtra(RestoreNotification.EXTRA_FORCE_RESTORE)
        }

        uiState = uiState.copy(
            autoResEnabled = prefs.autoResEnabled,
            autoDndOnBoost = prefs.autoDndOnBoost,
            showAllApps = prefs.showAllApps,
            selectedProfileId = prefs.selectedProfileId,
            customProfiles = prefs.customProfiles,
            allowlist = prefs.allowlist,
            resLowered = prefs.resLowered,
            boostPhase = prefs.boostPhase,
            activeProfileLabel = prefs.activeProfileLabel,
            activeGameName = prefs.activeGameName
        )

        shizuku.register()
        shizuku.tryAutoConnect()
        loadAppsAsync()
        refreshDeviceTelemetry()
        maybeRequestNotificationPermission()

        setContent {
            GameBoosterTheme {
                MainScreen(
                    state = uiState,
                    onConnectShizuku = { shizuku.connectInteractive() },
                    onOpenShizukuApp = { openShizukuApp() },
                    onOpenDeveloperSettings = { openDeveloperSettings() },
                    onRefreshAll = {
                        shizuku.tryAutoConnect()
                        refreshDeviceTelemetry()
                        loadAppsAsync()
                        scope.launch { refreshDisplayInfo() }
                    },
                    onToggleAutoRes = { enabled ->
                        prefs.autoResEnabled = enabled
                        uiState = uiState.copy(
                            autoResEnabled = enabled,
                            lastMessage = if (enabled) {
                                "Preset otomatis aktif: BOOST turun ke ${uiState.selectedProfile.sizeText}."
                            } else {
                                "Preset otomatis resolusi dimatikan."
                            }
                        )
                    },
                    onToggleAutoDnd = { enabled ->
                        if (enabled && !hasDndAccess()) {
                            openDndSettings()
                            toast("Izinkan akses Jangan Ganggu dulu, lalu aktifkan lagi.")
                        } else {
                            prefs.autoDndOnBoost = enabled
                            uiState = uiState.copy(autoDndOnBoost = enabled)
                        }
                    },
                    onToggleDndNow = { toggleDndNow() },
                    onCleanRamNow = { cleanRamOnly() },
                    onRestoreResolutionNow = { restoreResolution(force = true) },
                    onSelectProfile = { profile ->
                        prefs.selectedProfileId = profile.id
                        uiState = uiState.copy(
                            selectedProfileId = profile.id,
                            lastMessage = "Profil BOOST dipilih: ${profile.name} (${profile.detailText})."
                        )
                    },
                    onApplyProfileNow = { profile -> applyResolutionManually(profile) },
                    onAddCustomProfile = { name, w, h, d -> addCustomProfile(name, w, h, d) },
                    onDeleteCustomProfile = { id -> deleteCustomProfile(id) },
                    onSaveAllowlist = { newSet ->
                        prefs.allowlist = newSet
                        uiState = uiState.copy(
                            allowlist = newSet,
                            lastMessage = "Daftar Aman disimpan: ${newSet.size} aplikasi."
                        )
                        toast("Daftar Aman disimpan (${newSet.size} aplikasi).")
                    },
                    onSearchChange = { q -> uiState = uiState.copy(searchQuery = q) },
                    onToggleShowAllApps = { showAll ->
                        prefs.showAllApps = showAll
                        uiState = uiState.copy(showAllApps = showAll)
                    },
                    onBoostApp = { app -> boostAndLaunch(app) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(RestoreNotification.EXTRA_FORCE_RESTORE, false)) {
            intent.removeExtra(RestoreNotification.EXTRA_FORCE_RESTORE)
            if (shizuku.isConnected()) {
                restoreResolution(force = true)
            } else {
                pendingForceRestoreFromNotification = true
                shizuku.tryAutoConnect()
                toast("Menghubungkan Shizuku untuk memulihkan resolusi…")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDeviceTelemetry()
        if (shizuku.isConnected()) {
            scope.launch {
                refreshDisplayInfo()
                if (pendingForceRestoreFromNotification) {
                    pendingForceRestoreFromNotification = false
                    restoreResolution(force = true)
                } else {
                    restoreResolution(force = false)
                }
            }
        } else {
            shizuku.tryAutoConnect()
        }
    }

    override fun onStop() {
        super.onStop()
        // Crucial: ignore configuration-change stops triggered by `wm size` / `wm density`.
        // Only transition to IN_GAME when the user actually leaves GameBooster for the game!
        if (!isChangingConfigurations && prefs.resLowered && prefs.boostPhase == BoostPhase.LAUNCHING) {
            prefs.boostPhase = BoostPhase.IN_GAME
            prefs.leftAt = System.currentTimeMillis()
            uiState = uiState.copy(boostPhase = BoostPhase.IN_GAME)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        shizuku.unregister()
        scope.cancel()
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun loadAppsAsync() {
        uiState = uiState.copy(isLoadingApps = true)
        scope.launch {
            val (allLaunchable, gamesOnly, allowCandidates) = withContext(Dispatchers.IO) {
                val pm = packageManager
                val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                val entries = installed
                    .filter { info ->
                        info.packageName != packageName &&
                            (info.category == ApplicationInfo.CATEGORY_GAME ||
                                ((info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                                    pm.getLaunchIntentForPackage(info.packageName) != null))
                    }
                    .map { info ->
                        val isGame = info.category == ApplicationInfo.CATEGORY_GAME ||
                            looksLikeGame(info.packageName)
                        AppEntry(
                            packageName = info.packageName,
                            label = pm.getApplicationLabel(info).toString(),
                            isGame = isGame,
                            icon = try {
                                pm.getApplicationIcon(info)
                            } catch (_: Exception) {
                                null
                            }
                        )
                    }
                    .sortedWith(compareByDescending<AppEntry> { it.isGame }.thenBy { it.label.lowercase() })

                val games = entries.filter { it.isGame }
                val candidates = entries
                    .filter { !it.packageName.equals(ShizukuManager.SHIZUKU_PACKAGE) }
                    .sortedBy { it.label.lowercase() }
                Triple(entries, games, candidates)
            }
            uiState = uiState.copy(
                allApps = allLaunchable,
                gameApps = gamesOnly,
                allowlistCandidates = allowCandidates,
                isLoadingApps = false
            )
        }
    }

    private fun looksLikeGame(pkg: String): Boolean {
        val lower = pkg.lowercase()
        val keywords = listOf(
            "mobile.legends", "pubg", "freefire", "dts.freefire", "genshin",
            "honkai", "callofduty", "activision", "roblox", "minecraft",
            "supercell", "clash", "brawl", "ea.game", "konami", "efootball",
            "fifa", "asphalt", "gameloft", "arena", "valorant", "garena"
        )
        return keywords.any { lower.contains(it) }
    }

    private fun refreshDeviceTelemetry() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val freeGb = mi.availMem / 1073741824.0
        val totalGb = mi.totalMem / 1073741824.0

        val temp = try {
            val raw = File("/sys/class/thermal/thermal_zone0/temp").readText().trim().toFloat()
            if (raw > 1000f) raw / 1000f else raw
        } catch (_: Exception) {
            null
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dndActive = nm.isNotificationPolicyAccessGranted &&
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        uiState = uiState.copy(
            freeRamGb = freeGb,
            totalRamGb = totalGb,
            temperatureC = temp,
            isDndActive = dndActive
        )
    }

    private suspend fun refreshDisplayInfo() {
        val info = shizuku.queryDisplayInfo()
        uiState = uiState.copy(displayInfo = info)
    }

    private fun boostAndLaunch(app: AppEntry) {
        val profile = uiState.selectedProfile
        val useShizuku = shizuku.isConnected()
        val lowerRes = useShizuku && prefs.autoResEnabled

        scope.launch {
            uiState = uiState.copy(
                isBusy = true,
                busyMessage = if (useShizuku) "Force-stop aplikasi latar…" else "Membersihkan RAM…"
            )

            if (prefs.autoDndOnBoost && hasDndAccess()) {
                setDndEnabled(true)
            }

            val stoppedCount = if (useShizuku) {
                shizuku.forceStopAll(app.packageName, prefs.allowlist)
            } else {
                withContext(Dispatchers.IO) {
                    shizuku.cleanRamFallback(app.packageName, prefs.allowlist)
                }
            }

            if (lowerRes) {
                uiState = uiState.copy(busyMessage = "Menurunkan resolusi ke ${profile.sizeText}…")
                // Persist phase BEFORE invoking `wm size` so any immediate config change won't auto-reset.
                prefs.markResolutionLowered(
                    phase = BoostPhase.LAUNCHING,
                    profileLabel = profile.detailText,
                    gameName = app.label
                )
                uiState = uiState.copy(
                    resLowered = true,
                    boostPhase = BoostPhase.LAUNCHING,
                    activeProfileLabel = profile.detailText,
                    activeGameName = app.label
                )
                val resResult = shizuku.applyResolution(profile)
                if (resResult.isSuccess) {
                    RestoreNotification.show(this@MainActivity, profile.detailText, app.label)
                    delay(350L)
                } else {
                    prefs.markResolutionRestored()
                    RestoreNotification.cancel(this@MainActivity)
                    uiState = uiState.copy(resLowered = false, boostPhase = BoostPhase.IDLE)
                    toast("Gagal mengubah resolusi: ${resResult.exceptionOrNull()?.message}")
                }
            }

            uiState = uiState.copy(
                isBusy = false,
                busyMessage = "",
                lastMessage = if (lowerRes) {
                    "$stoppedCount aplikasi di-force-stop • Resolusi ${profile.sizeText} aktif untuk ${app.label}."
                } else {
                    "$stoppedCount aplikasi dibersihkan • Membuka ${app.label}."
                }
            )

            toast(
                if (useShizuku) "$stoppedCount aplikasi di-force-stop. Selamat main ${app.label}!"
                else "$stoppedCount proses latar dibersihkan. Selamat main ${app.label}!"
            )

            launchGamePackage(app.packageName)
        }
    }

    private fun launchGamePackage(pkg: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            toast("Tidak bisa membuka aplikasi $pkg.")
        }
    }

    private fun cleanRamOnly() {
        scope.launch {
            val useShizuku = shizuku.isConnected()
            uiState = uiState.copy(
                isBusy = true,
                busyMessage = if (useShizuku) "Force-stop aplikasi latar…" else "Membersihkan RAM…"
            )
            val count = if (useShizuku) {
                shizuku.forceStopAll(null, prefs.allowlist)
            } else {
                withContext(Dispatchers.IO) {
                    shizuku.cleanRamFallback(null, prefs.allowlist)
                }
            }
            refreshDeviceTelemetry()
            uiState = uiState.copy(
                isBusy = false,
                busyMessage = "",
                lastMessage = if (useShizuku) {
                    "Selesai: $count aplikasi di-force-stop (Daftar Aman tetap aktif)."
                } else {
                    "Selesai: $count aplikasi latar dibersihkan dari RAM."
                }
            )
            toast(
                if (useShizuku) "$count aplikasi di-force-stop!"
                else "$count aplikasi latar dibersihkan."
            )
        }
    }

    private fun applyResolutionManually(profile: ResolutionProfile) {
        if (!shizuku.isConnected()) {
            toast("Hubungkan Shizuku dulu untuk menerapkan resolusi.")
            return
        }
        scope.launch {
            uiState = uiState.copy(isBusy = true, busyMessage = "Menerapkan ${profile.sizeText}…")
            prefs.markResolutionLowered(
                phase = BoostPhase.MANUAL,
                profileLabel = profile.detailText,
                gameName = null
            )
            val result = shizuku.applyResolution(profile)
            uiState = uiState.copy(isBusy = false, busyMessage = "")
            if (result.isSuccess) {
                RestoreNotification.show(this@MainActivity, profile.detailText, null)
                uiState = uiState.copy(
                    resLowered = true,
                    boostPhase = BoostPhase.MANUAL,
                    activeProfileLabel = profile.detailText,
                    activeGameName = null,
                    lastMessage = "Resolusi diterapkan: ${profile.name} (${profile.detailText})."
                )
                refreshDisplayInfo()
                toast("Resolusi diubah ke ${profile.sizeText} (${profile.density} dpi).")
            } else {
                prefs.markResolutionRestored()
                RestoreNotification.cancel(this@MainActivity)
                toast("Gagal mengubah resolusi: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    private fun restoreResolution(force: Boolean) {
        if (!shizuku.isConnected()) {
            if (force) toast("Hubungkan Shizuku dulu untuk memulihkan resolusi.")
            return
        }
        if (!force) {
            if (!prefs.resLowered) return
            val phase = prefs.boostPhase
            val elapsedSinceLeft = if (prefs.leftAt > 0L) System.currentTimeMillis() - prefs.leftAt else 0L
            // Auto-restore only when the user actually left to play a game and came back.
            val shouldRestore = phase == BoostPhase.IN_GAME && elapsedSinceLeft >= 1_500L
            if (!shouldRestore) return
        }

        scope.launch {
            uiState = uiState.copy(isBusy = true, busyMessage = "Memulihkan resolusi normal…")
            val result = shizuku.resetResolution()
            uiState = uiState.copy(isBusy = false, busyMessage = "")
            if (result.isSuccess) {
                prefs.markResolutionRestored()
                RestoreNotification.cancel(this@MainActivity)
                uiState = uiState.copy(
                    resLowered = false,
                    boostPhase = BoostPhase.IDLE,
                    activeProfileLabel = null,
                    activeGameName = null,
                    lastMessage = "Resolusi dikembalikan ke normal (1080×2436 • 420 dpi)."
                )
                refreshDisplayInfo()
                toast("Resolusi dikembalikan ke normal.")
            } else {
                toast("Gagal memulihkan resolusi: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    private fun addCustomProfile(name: String, width: Int, height: Int, density: Int) {
        val pct = ((width.toDouble() / ResolutionProfile.NATIVE_WIDTH) * 100).toInt()
        val newProfile = ResolutionProfile(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name,
            subtitle = "Profil kustom ($pct% lebar)",
            width = width,
            height = height,
            density = density,
            isCustom = true
        )
        val updated = prefs.customProfiles + newProfile
        prefs.customProfiles = updated
        prefs.selectedProfileId = newProfile.id
        uiState = uiState.copy(
            customProfiles = updated,
            selectedProfileId = newProfile.id,
            lastMessage = "Profil kustom '${newProfile.name}' (${newProfile.detailText}) disimpan & dipilih."
        )
        toast("Profil kustom disimpan!")
    }

    private fun deleteCustomProfile(id: String) {
        val updated = prefs.customProfiles.filterNot { it.id == id }
        prefs.customProfiles = updated
        val nextSelected = if (prefs.selectedProfileId == id) {
            ResolutionProfile.DEFAULT_BOOST_PROFILE_ID
        } else {
            prefs.selectedProfileId
        }
        prefs.selectedProfileId = nextSelected
        uiState = uiState.copy(
            customProfiles = updated,
            selectedProfileId = nextSelected,
            lastMessage = "Profil kustom dihapus."
        )
    }

    private fun hasDndAccess(): Boolean {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    private fun openDndSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        } catch (_: Exception) {
        }
    }

    private fun setDndEnabled(enabled: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return
        nm.setInterruptionFilter(
            if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY
            else NotificationManager.INTERRUPTION_FILTER_ALL
        )
        uiState = uiState.copy(isDndActive = enabled)
    }

    private fun toggleDndNow() {
        if (!hasDndAccess()) {
            openDndSettings()
            toast("Izinkan akses Jangan Ganggu, lalu kembali ke sini.")
            return
        }
        val next = !uiState.isDndActive
        setDndEnabled(next)
        toast(
            if (next) "Mode Jangan Ganggu aktif."
            else "Mode Jangan Ganggu dimatikan."
        )
    }

    private fun openShizukuApp() {
        val launch = packageManager.getLaunchIntentForPackage(ShizukuManager.SHIZUKU_PACKAGE)
        if (launch != null) {
            startActivity(launch)
        } else {
            try {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=${ShizukuManager.SHIZUKU_PACKAGE}")
                    )
                )
            } catch (_: Exception) {
                toast("Install aplikasi Shizuku dari Google Play Store.")
            }
        }
    }

    private fun openDeveloperSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                toast("Buka Pengaturan → Sistem → Opsi Developer.")
            }
        }
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
