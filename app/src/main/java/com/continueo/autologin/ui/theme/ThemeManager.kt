package com.continueo.autologin.ui.theme

import android.content.Context
import android.os.Build
import com.continueo.autologin.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val title: String) {
    SYSTEM("Follow System"),
    LIGHT("Light Theme"),
    DARK("Dark Theme")
}

enum class ColorAccent(val title: String, val primaryColor: Long, val darkPrimaryColor: Long) {
    BLUE("Classic Blue", 0xFF1A3A6BL, 0xFF82A6D9L),
    EMERALD("Emerald Green", 0xFF059669L, 0xFF34D399L),
    PURPLE("Royal Purple", 0xFF6D28D9L, 0xFFA78BFAL),
    CRIMSON("Crimson Red", 0xFFB91C1CL, 0xFFF87171L),
    AMBER("Sunset Amber", 0xFFD97706L, 0xFFFBBF24L)
}

enum class RefreshRateMode(
    val shortLabel: String,
    val title: String,
    val targetHz: Int?
) {
    MAX_AUTO("Auto", "Auto (Max Native)", null),
    HZ_60("60 Hz", "60 Hz", 60),
    HZ_90("90 Hz", "90 Hz", 90),
    HZ_120("120 Hz", "120 Hz", 120),
    HZ_144("144 Hz", "144 Hz", 144)
}

data class ThemeSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    val colorAccent: ColorAccent = ColorAccent.BLUE,
    val amoledDark: Boolean = false,
    val refreshRateMode: RefreshRateMode = RefreshRateMode.MAX_AUTO
)

class ThemeManager(context: Context) {
    private val prefs = context.getSharedPreferences("continueo_theme_prefs", Context.MODE_PRIVATE)

    private val _themeSettings = MutableStateFlow(loadSettings())
    val themeSettings: StateFlow<ThemeSettings> = _themeSettings.asStateFlow()

    private fun loadSettings(): ThemeSettings {
        val modeName = prefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        val mode = try { AppThemeMode.valueOf(modeName) } catch (_: Exception) { AppThemeMode.SYSTEM }

        val dynamicDefault = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val dynamic = prefs.getBoolean("dynamic_color", dynamicDefault)

        val accentName = prefs.getString("color_accent", ColorAccent.BLUE.name) ?: ColorAccent.BLUE.name
        val accent = try { ColorAccent.valueOf(accentName) } catch (_: Exception) { ColorAccent.BLUE }

        val amoled = prefs.getBoolean("amoled_dark", false)

        val refreshName = prefs.getString("refresh_rate_mode", RefreshRateMode.MAX_AUTO.name)
            ?: RefreshRateMode.MAX_AUTO.name
        val refreshMode = when (refreshName) {
            "BATTERY_60", "HZ_60" -> RefreshRateMode.HZ_60
            else -> try { RefreshRateMode.valueOf(refreshName) } catch (_: Exception) { RefreshRateMode.MAX_AUTO }
        }

        return ThemeSettings(
            themeMode = mode,
            dynamicColor = dynamic,
            colorAccent = accent,
            amoledDark = amoled,
            refreshRateMode = refreshMode
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _themeSettings.value = _themeSettings.value.copy(themeMode = mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic_color", enabled).apply()
        _themeSettings.value = _themeSettings.value.copy(dynamicColor = enabled)
    }

    fun setColorAccent(accent: ColorAccent) {
        prefs.edit()
            .putString("color_accent", accent.name)
            .putBoolean("dynamic_color", false)
            .apply()
        _themeSettings.value = _themeSettings.value.copy(colorAccent = accent, dynamicColor = false)
    }

    fun setAmoledDark(enabled: Boolean) {
        prefs.edit().putBoolean("amoled_dark", enabled).apply()
        _themeSettings.value = _themeSettings.value.copy(amoledDark = enabled)
    }

    fun setRefreshRateMode(mode: RefreshRateMode) {
        prefs.edit().putString("refresh_rate_mode", mode.name).apply()
        _themeSettings.value = _themeSettings.value.copy(refreshRateMode = mode)
    }

    data class ActiveVisualAccent(
        val accent: ColorAccent,
        val auroraBgRes: Int,
        val primaryButtonBgRes: Int,
        val tintArgb: Int
    )

    companion object {
        fun resolveVisualAccent(context: Context): ActiveVisualAccent {
            val settings = ThemeManager(context.applicationContext).themeSettings.value
            val effective = if (settings.dynamicColor) ColorAccent.PURPLE else settings.colorAccent
            return styleForAccent(effective)
        }

        internal fun styleForAccent(accent: ColorAccent): ActiveVisualAccent = when (accent) {
            ColorAccent.PURPLE -> ActiveVisualAccent(
                accent = accent,
                auroraBgRes = R.drawable.bg_notif_aurora_purple,
                primaryButtonBgRes = R.drawable.bg_accent_btn_purple,
                tintArgb = 0xFF7C3AED.toInt()
            )
            ColorAccent.BLUE -> ActiveVisualAccent(
                accent = accent,
                auroraBgRes = R.drawable.bg_notif_aurora_blue,
                primaryButtonBgRes = R.drawable.bg_accent_btn_blue,
                tintArgb = 0xFF3B82F6.toInt()
            )
            ColorAccent.EMERALD -> ActiveVisualAccent(
                accent = accent,
                auroraBgRes = R.drawable.bg_notif_aurora_emerald,
                primaryButtonBgRes = R.drawable.bg_accent_btn_emerald,
                tintArgb = 0xFF10B981.toInt()
            )
            ColorAccent.CRIMSON -> ActiveVisualAccent(
                accent = accent,
                auroraBgRes = R.drawable.bg_notif_aurora_crimson,
                primaryButtonBgRes = R.drawable.bg_accent_btn_crimson,
                tintArgb = 0xFFEF4444.toInt()
            )
            ColorAccent.AMBER -> ActiveVisualAccent(
                accent = accent,
                auroraBgRes = R.drawable.bg_notif_aurora_amber,
                primaryButtonBgRes = R.drawable.bg_accent_btn_amber,
                tintArgb = 0xFFF59E0B.toInt()
            )
        }
    }
}
