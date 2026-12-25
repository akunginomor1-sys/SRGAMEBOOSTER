package com.syahrul.gamebooster

import android.graphics.drawable.Drawable

data class ResolutionProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
    val density: Int,
    val isCustom: Boolean = false,
    val isReset: Boolean = false
) {
    val sizeText: String get() = "${width}×${height}"
    val detailText: String get() = "${width}×${height} • ${density} dpi"
    val wmCommand: String
        get() = if (isReset) "wm size reset; wm density reset"
        else "wm size ${width}x${height}; wm density $density"

    companion object {
        const val NATIVE_WIDTH = 1080
        const val NATIVE_HEIGHT = 2436
        const val NATIVE_DENSITY = 420
        const val DEFAULT_BOOST_PROFILE_ID = "p720"

        val builtInPresets: List<ResolutionProfile> = listOf(
            ResolutionProfile(
                id = "p1080",
                name = "Normal (100%)",
                subtitle = "Resolusi bawaan Infinix Note 40 4G",
                width = 1080,
                height = 2436,
                density = 420,
                isReset = true
            ),
            ResolutionProfile(
                id = "p864",
                name = "Seimbang (80%)",
                subtitle = "Lebih ringan, tampilan masih tajam",
                width = 864,
                height = 1949,
                density = 336
            ),
            ResolutionProfile(
                id = "p720",
                name = "Lancar (67%)",
                subtitle = "Rekomendasi untuk game berat",
                width = 720,
                height = 1624,
                density = 280
            ),
            ResolutionProfile(
                id = "p540",
                name = "Super Lancar (50%)",
                subtitle = "Paling ringan untuk GPU, agak buram",
                width = 540,
                height = 1218,
                density = 210
            )
        )

        /** Compute Infinix Note 40 4G aspect-locked height & proportional density for a width. */
        fun forLockedWidth(width: Int): Pair<Int, Int> {
            val clamped = width.coerceIn(480, 1440)
            val height = (clamped.toDouble() * NATIVE_HEIGHT / NATIVE_WIDTH).toInt()
                .let { if (it % 2 != 0) it + 1 else it }
            val density = (clamped.toDouble() * NATIVE_DENSITY / NATIVE_WIDTH).toInt()
                .coerceIn(160, 600)
            return height to density
        }
    }
}

data class DisplayInfo(
    val currentWidth: Int = ResolutionProfile.NATIVE_WIDTH,
    val currentHeight: Int = ResolutionProfile.NATIVE_HEIGHT,
    val currentDensity: Int = ResolutionProfile.NATIVE_DENSITY,
    val isOverridden: Boolean = false,
    val source: String = "sistem"
) {
    val label: String get() = "${currentWidth}×${currentHeight} • ${currentDensity} dpi"
}

data class AppEntry(
    val packageName: String,
    val label: String,
    val isGame: Boolean,
    val icon: Drawable?
)

enum class ShizukuState {
    NOT_INSTALLED,
    STOPPED,
    NO_PERMISSION,
    READY,
    CONNECTING,
    CONNECTED
}

enum class BoostPhase(val raw: String) {
    IDLE("idle"),
    LAUNCHING("launching"),
    IN_GAME("in_game"),
    MANUAL("manual");

    companion object {
        fun fromRaw(value: String?): BoostPhase =
            entries.firstOrNull { it.raw == value } ?: IDLE
    }
}

data class MainUiState(
    val shizukuState: ShizukuState = ShizukuState.STOPPED,
    val freeRamGb: Double = 0.0,
    val totalRamGb: Double = 0.0,
    val temperatureC: Float? = null,
    val displayInfo: DisplayInfo = DisplayInfo(),
    val autoResEnabled: Boolean = true,
    val autoDndOnBoost: Boolean = false,
    val isDndActive: Boolean = false,
    val selectedProfileId: String = ResolutionProfile.DEFAULT_BOOST_PROFILE_ID,
    val customProfiles: List<ResolutionProfile> = emptyList(),
    val resLowered: Boolean = false,
    val boostPhase: BoostPhase = BoostPhase.IDLE,
    val activeProfileLabel: String? = null,
    val activeGameName: String? = null,
    val allowlist: Set<String> = emptySet(),
    val allApps: List<AppEntry> = emptyList(),
    val gameApps: List<AppEntry> = emptyList(),
    val allowlistCandidates: List<AppEntry> = emptyList(),
    val showAllApps: Boolean = false,
    val searchQuery: String = "",
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val lastMessage: String? = null,
    val isLoadingApps: Boolean = true
) {
    val allProfiles: List<ResolutionProfile>
        get() = ResolutionProfile.builtInPresets + customProfiles

    val selectedProfile: ResolutionProfile
        get() = allProfiles.firstOrNull { it.id == selectedProfileId }
            ?: ResolutionProfile.builtInPresets.first { it.id == ResolutionProfile.DEFAULT_BOOST_PROFILE_ID }

    val ramUsedFraction: Float
        get() = if (totalRamGb > 0.0) ((totalRamGb - freeRamGb) / totalRamGb).toFloat().coerceIn(0f, 1f) else 0f
}
