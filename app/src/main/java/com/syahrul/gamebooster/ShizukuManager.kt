package com.syahrul.gamebooster

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.IBinder
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class ShizukuManager(
    private val context: Context,
    private val onStateChanged: (ShizukuState) -> Unit,
    private val onServiceReady: () -> Unit,
    private val onToast: (String) -> Unit
) {
    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQ_CODE_SHIZUKU = 1001
        private val PKG_REGEX = Regex("^[a-zA-Z0-9._]+$")
    }

    @Volatile
    private var userService: IUserService? = null

    @Volatile
    private var binding = false

    @Volatile
    private var manualConnect = false

    private var listenersRegistered = false

    private val shizukuArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(context.packageName, UserService::class.java.name))
            .daemon(false)
            .processNameSuffix("shizuku")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            binding = false
            userService = IUserService.Stub.asInterface(binder)
            onStateChanged(ShizukuState.CONNECTED)
            if (manualConnect) {
                onToast("Shizuku terhubung. Mode force-stop & resolusi aktif!")
            }
            manualConnect = false
            onServiceReady()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            binding = false
            userService = null
            onStateChanged(computeState())
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        onStateChanged(computeState())
        tryAutoConnect()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        binding = false
        userService = null
        onStateChanged(computeState())
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode != REQ_CODE_SHIZUKU) return@OnRequestPermissionResultListener
            if (grantResult == PERMISSION_GRANTED) {
                bindService()
            } else {
                manualConnect = false
                onStateChanged(computeState())
                onToast("Izin Shizuku ditolak. Mode bersihkan RAM biasa tetap bisa dipakai.")
            }
        }

    fun register() {
        if (listenersRegistered) return
        listenersRegistered = true
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        } catch (_: Exception) {
        }
        onStateChanged(computeState())
    }

    fun unregister() {
        if (!listenersRegistered) return
        listenersRegistered = false
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        } catch (_: Exception) {
        }
    }

    fun isConnected(): Boolean = userService != null

    fun isShizukuInstalled(): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun computeState(): ShizukuState = when {
        userService != null -> ShizukuState.CONNECTED
        binding -> ShizukuState.CONNECTING
        !isShizukuInstalled() -> ShizukuState.NOT_INSTALLED
        !safePingBinder() -> ShizukuState.STOPPED
        !safeHasPermission() -> ShizukuState.NO_PERMISSION
        else -> ShizukuState.READY
    }

    private fun refreshStateWhenReady() {
        onStateChanged(computeState())
    }

    private fun safePingBinder(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Exception) {
        false
    }

    private fun safeHasPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PERMISSION_GRANTED
    } catch (_: Exception) {
        false
    }

    fun tryAutoConnect() {
        if (userService != null || binding) return
        if (safePingBinder() && safeHasPermission()) {
            bindService()
        } else {
            refreshStateWhenReady()
        }
    }

    fun connectInteractive() {
        if (userService != null) {
            onStateChanged(ShizukuState.CONNECTED)
            onToast("Shizuku sudah terhubung.")
            return
        }
        if (!isShizukuInstalled()) {
            onStateChanged(ShizukuState.NOT_INSTALLED)
            onToast("Aplikasi Shizuku belum terinstall. Install dulu dari Play Store.")
            return
        }
        if (!safePingBinder()) {
            onStateChanged(ShizukuState.STOPPED)
            onToast("Shizuku belum jalan. Buka Shizuku dan aktifkan lewat Wireless Debugging.")
            return
        }
        manualConnect = true
        if (safeHasPermission()) {
            bindService()
        } else {
            try {
                Shizuku.requestPermission(REQ_CODE_SHIZUKU)
            } catch (e: Exception) {
                manualConnect = false
                onToast("Gagal meminta izin Shizuku: ${e.message}")
            }
        }
    }

    private fun bindService() {
        if (binding || userService != null) return
        binding = true
        onStateChanged(ShizukuState.CONNECTING)
        try {
            Shizuku.bindUserService(shizukuArgs, serviceConnection)
        } catch (e: Exception) {
            binding = false
            refreshStateWhenReady()
            if (manualConnect) onToast("Gagal menghubungkan service Shizuku: ${e.message}")
            manualConnect = false
        }
    }

    suspend fun exec(cmd: String): Result<String> = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext Result.failure(IllegalStateException("Shizuku belum terhubung"))
        try {
            val out = svc.exec(cmd) ?: ""
            if (out.startsWith("ERROR:")) Result.failure(RuntimeException(out))
            else Result.success(out)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun forceStopAll(keepPackage: String?, userAllowlist: Set<String>): Int =
        withContext(Dispatchers.IO) {
            val svc = userService ?: return@withContext cleanRamFallback(keepPackage, userAllowlist)
            val pm = context.packageManager
            val protected = buildProtectedSet(keepPackage, userAllowlist)
            val targets = pm.getInstalledApplications(0)
                .filter { info ->
                    val pkg = info.packageName
                    pkg !in protected &&
                        PKG_REGEX.matches(pkg) &&
                        (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                        (info.flags and ApplicationInfo.FLAG_PERSISTENT) == 0
                }
                .map { it.packageName }

            if (targets.isNotEmpty()) {
                // Chunk commands to stay well under shell arg limits on any device.
                targets.chunked(25).forEach { batch ->
                    val cmd = batch.joinToString("; ") { "am force-stop '$it'" }
                    try {
                        svc.exec(cmd)
                    } catch (_: Exception) {
                    }
                }
            }
            targets.size
        }

    fun cleanRamFallback(keepPackage: String?, userAllowlist: Set<String>): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val pm = context.packageManager
        val protected = buildProtectedSet(keepPackage, userAllowlist)
        var count = 0
        for (app in pm.getInstalledApplications(0)) {
            val pkg = app.packageName
            if (pkg in protected) continue
            if ((app.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
            if ((app.flags and ApplicationInfo.FLAG_PERSISTENT) != 0) continue
            try {
                am.killBackgroundProcesses(pkg)
                count++
            } catch (_: Exception) {
            }
        }
        System.gc()
        return count
    }

    suspend fun applyResolution(profile: ResolutionProfile): Result<String> {
        return exec(profile.wmCommand)
    }

    suspend fun resetResolution(): Result<String> {
        return exec("wm size reset; wm density reset")
    }

    suspend fun queryDisplayInfo(): DisplayInfo = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext fallbackDisplayInfo()
        try {
            val sizeOut = svc.exec("wm size") ?: ""
            val densityOut = svc.exec("wm density") ?: ""

            val sizeRegex = Regex("(\\d+)x(\\d+)")
            val physicalSize = Regex("Physical size:\\s*(\\d+)x(\\d+)").find(sizeOut)
            val overrideSize = Regex("Override size:\\s*(\\d+)x(\\d+)").find(sizeOut)
            val parsedSize = overrideSize ?: physicalSize ?: sizeRegex.find(sizeOut)

            val physicalDensity = Regex("Physical density:\\s*(\\d+)").find(densityOut)
            val overrideDensity = Regex("Override density:\\s*(\\d+)").find(densityOut)
            val parsedDensity = overrideDensity ?: physicalDensity

            val fallback = fallbackDisplayInfo()
            val w = parsedSize?.groupValues?.getOrNull(1)?.toIntOrNull() ?: fallback.currentWidth
            val h = parsedSize?.groupValues?.getOrNull(2)?.toIntOrNull() ?: fallback.currentHeight
            val d = parsedDensity?.groupValues?.getOrNull(1)?.toIntOrNull() ?: fallback.currentDensity
            val overridden = overrideSize != null || overrideDensity != null
            DisplayInfo(
                currentWidth = w,
                currentHeight = h,
                currentDensity = d,
                isOverridden = overridden,
                source = "shizuku"
            )
        } catch (_: Exception) {
            fallbackDisplayInfo()
        }
    }

    private fun fallbackDisplayInfo(): DisplayInfo {
        val dm = context.resources.displayMetrics
        val w = minOf(dm.widthPixels, dm.heightPixels)
        val h = maxOf(dm.widthPixels, dm.heightPixels)
        val d = dm.densityDpi
        val overridden = w != ResolutionProfile.NATIVE_WIDTH || h != ResolutionProfile.NATIVE_HEIGHT || d != ResolutionProfile.NATIVE_DENSITY
        return DisplayInfo(
            currentWidth = w,
            currentHeight = h,
            currentDensity = d,
            isOverridden = overridden,
            source = "layar"
        )
    }

    private fun buildProtectedSet(keepPackage: String?, userAllowlist: Set<String>): Set<String> {
        val set = mutableSetOf<String>()
        set.addAll(userAllowlist)
        set.add(context.packageName)
        if (!keepPackage.isNullOrBlank()) set.add(keepPackage)
        set.add("com.android.systemui")
        set.add(SHIZUKU_PACKAGE)
        set.add("com.google.android.inputmethod.latin")
        set.add("com.touchtype.swiftkey")
        set.add("com.samsung.android.honeyboard")

        // Protect active default launcher so we never kill the user's home screen.
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName?.let { set.add(it) }
        } catch (_: Exception) {
        }

        // Protect active default keyboard IME.
        try {
            val ime = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            )
            ime?.substringBefore("/")?.takeIf { it.isNotBlank() }?.let { set.add(it) }
        } catch (_: Exception) {
        }

        return set
    }
}
