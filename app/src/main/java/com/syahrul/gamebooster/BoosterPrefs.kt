package com.syahrul.gamebooster

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class BoosterPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("gb", Context.MODE_PRIVATE)

    var allowlist: Set<String>
        get() = prefs.getStringSet(KEY_ALLOWLIST, DEFAULT_ALLOWLIST)?.toSet() ?: DEFAULT_ALLOWLIST
        set(value) = prefs.edit().putStringSet(KEY_ALLOWLIST, value.toSet()).apply()

    var autoResEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_RES, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_RES, value).apply()

    var autoDndOnBoost: Boolean
        get() = prefs.getBoolean(KEY_AUTO_DND, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_DND, value).apply()

    var showAllApps: Boolean
        get() = prefs.getBoolean(KEY_SHOW_ALL_APPS, false)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_ALL_APPS, value).apply()

    var selectedProfileId: String
        get() = prefs.getString(KEY_SELECTED_PROFILE, ResolutionProfile.DEFAULT_BOOST_PROFILE_ID)
            ?: ResolutionProfile.DEFAULT_BOOST_PROFILE_ID
        set(value) = prefs.edit().putString(KEY_SELECTED_PROFILE, value).apply()

    var resLowered: Boolean
        get() = prefs.getBoolean(KEY_RES_LOWERED, false)
        set(value) = prefs.edit().putBoolean(KEY_RES_LOWERED, value).apply()

    var boostPhase: BoostPhase
        get() = BoostPhase.fromRaw(prefs.getString(KEY_BOOST_PHASE, BoostPhase.IDLE.raw))
        set(value) = prefs.edit().putString(KEY_BOOST_PHASE, value.raw).apply()

    var loweredAt: Long
        get() = prefs.getLong(KEY_RES_LOWERED_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_RES_LOWERED_AT, value).apply()

    var leftAt: Long
        get() = prefs.getLong(KEY_LEFT_AT, 0L)
        set(value) = prefs.edit().putLong(KEY_LEFT_AT, value).apply()

    var activeProfileLabel: String?
        get() = prefs.getString(KEY_ACTIVE_PROFILE_LABEL, null)
        set(value) = prefs.edit().putString(KEY_ACTIVE_PROFILE_LABEL, value).apply()

    var activeGameName: String?
        get() = prefs.getString(KEY_ACTIVE_GAME_NAME, null)
        set(value) = prefs.edit().putString(KEY_ACTIVE_GAME_NAME, value).apply()

    var customProfiles: List<ResolutionProfile>
        get() {
            val raw = prefs.getString(KEY_CUSTOM_PROFILES, null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("name").takeIf { it.isNotBlank() } ?: "Kustom"
                        val w = obj.optInt("width", 0)
                        val h = obj.optInt("height", 0)
                        val d = obj.optInt("density", 0)
                        if (w in 480..1440 && h in 960..3200 && d in 160..600) {
                            val pct = ((w.toDouble() / ResolutionProfile.NATIVE_WIDTH) * 100).toInt()
                            add(
                                ResolutionProfile(
                                    id = id,
                                    name = name,
                                    subtitle = "Profil kustom ($pct% lebar)",
                                    width = w,
                                    height = h,
                                    density = d,
                                    isCustom = true
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("width", p.width)
                        put("height", p.height)
                        put("density", p.density)
                    }
                )
            }
            prefs.edit().putString(KEY_CUSTOM_PROFILES, arr.toString()).apply()
        }

    fun markResolutionLowered(
        phase: BoostPhase,
        profileLabel: String,
        gameName: String? = null
    ) {
        prefs.edit()
            .putBoolean(KEY_RES_LOWERED, true)
            .putString(KEY_BOOST_PHASE, phase.raw)
            .putLong(KEY_RES_LOWERED_AT, System.currentTimeMillis())
            .putLong(KEY_LEFT_AT, 0L)
            .putString(KEY_ACTIVE_PROFILE_LABEL, profileLabel)
            .putString(KEY_ACTIVE_GAME_NAME, gameName)
            .apply()
    }

    fun markResolutionRestored() {
        prefs.edit()
            .putBoolean(KEY_RES_LOWERED, false)
            .putString(KEY_BOOST_PHASE, BoostPhase.IDLE.raw)
            .putBoolean(KEY_GAME_LAUNCHED_LEGACY, false)
            .putLong(KEY_LEFT_AT, 0L)
            .remove(KEY_ACTIVE_PROFILE_LABEL)
            .remove(KEY_ACTIVE_GAME_NAME)
            .apply()
    }

    /** Backwards-compatibility check if upgrading from v1.2 (versionCode 8). */
    fun migrateLegacyIfNeeded() {
        if (prefs.getBoolean(KEY_GAME_LAUNCHED_LEGACY, false) && prefs.getBoolean(KEY_RES_LOWERED, false)) {
            if (boostPhase == BoostPhase.IDLE) {
                boostPhase = BoostPhase.IN_GAME
                leftAt = prefs.getLong(KEY_RES_LOWERED_AT, 0L)
            }
        }
    }

    companion object {
        private val DEFAULT_ALLOWLIST = setOf("com.whatsapp", "org.telegram.messenger")
        private const val KEY_ALLOWLIST = "allowlist"
        private const val KEY_AUTO_RES = "auto_res"
        private const val KEY_AUTO_DND = "auto_dnd"
        private const val KEY_SHOW_ALL_APPS = "show_all_apps"
        private const val KEY_SELECTED_PROFILE = "selected_profile_id"
        private const val KEY_CUSTOM_PROFILES = "custom_profiles_json"
        private const val KEY_RES_LOWERED = "res_lowered"
        private const val KEY_BOOST_PHASE = "boost_phase"
        private const val KEY_RES_LOWERED_AT = "res_lowered_at"
        private const val KEY_LEFT_AT = "left_at"
        private const val KEY_ACTIVE_PROFILE_LABEL = "active_profile_label"
        private const val KEY_ACTIVE_GAME_NAME = "active_game_name"
        private const val KEY_GAME_LAUNCHED_LEGACY = "game_launched"
    }
}
