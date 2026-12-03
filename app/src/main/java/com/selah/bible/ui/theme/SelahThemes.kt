package com.selah.bible.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import com.selah.bible.R
import com.selah.bible.data.CustomFontManager
import com.selah.bible.data.FontChoice
import com.selah.bible.data.UserSettings
import com.selah.bible.ui.components.ColorMath

data class SelahPalette(
    val id: String,
    val name: String,
    val subtitle: String,
    val isDark: Boolean,
    val isOledOptimized: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color
)

data class AccentSwatch(
    val id: String,
    val name: String,
    val darkColor: Color?,
    val lightColor: Color?
)

object SelahThemeCatalog {

    const val THEME_ID_DEVICE_DYNAMIC = "device_dynamic"
    const val THEME_ID_CUSTOM = "custom_theme"
    const val ACCENT_ID_CUSTOM = "custom"

    val themes: List<SelahPalette> = listOf(
        // #1 First Pick: Follows Android 12+ Material You / Home Launcher Color Scheme
        SelahPalette(
            id = THEME_ID_DEVICE_DYNAMIC,
            name = "Device Theme",
            subtitle = "Follows Android wallpaper & launcher",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF141218),
            surface = Color(0xFF1D1B20),
            surfaceAlt = Color(0xFF2B2930),
            border = Color(0xFF3E3B46),
            textPrimary = Color(0xFFE6E0E9),
            textSecondary = Color(0xFFCAC4D0),
            accent = Color(0xFFD0BCFF),
            onAccent = Color(0xFF381E72)
        ),
        // Catppuccin Full Themes
        SelahPalette(
            id = "catppuccin_mocha",
            name = "Catppuccin Mocha",
            subtitle = "Soothing pastel dark • Mauve",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF1E1E2E),
            surface = Color(0xFF181825),
            surfaceAlt = Color(0xFF313244),
            border = Color(0xFF45475A),
            textPrimary = Color(0xFFCDD6F4),
            textSecondary = Color(0xFFA6ADC8),
            accent = Color(0xFFCBA6F7),
            onAccent = Color(0xFF11111B)
        ),
        SelahPalette(
            id = "catppuccin_macchiato",
            name = "Catppuccin Macchiato",
            subtitle = "Rich mid-dark pastel • Lavender",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF24273A),
            surface = Color(0xFF1E2030),
            surfaceAlt = Color(0xFF363A4F),
            border = Color(0xFF494D64),
            textPrimary = Color(0xFFCAD3F5),
            textSecondary = Color(0xFFA5ADCB),
            accent = Color(0xFFC6A0F6),
            onAccent = Color(0xFF181926)
        ),
        SelahPalette(
            id = "catppuccin_frappe",
            name = "Catppuccin Frappé",
            subtitle = "Muted cozy dark • Sapphire",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF303446),
            surface = Color(0xFF292C3C),
            surfaceAlt = Color(0xFF414559),
            border = Color(0xFF51576D),
            textPrimary = Color(0xFFC6D0F5),
            textSecondary = Color(0xFFA5ADCE),
            accent = Color(0xFF8CAAEE),
            onAccent = Color(0xFF232634)
        ),
        SelahPalette(
            id = "catppuccin_latte",
            name = "Catppuccin Latte",
            subtitle = "Warm pastel light • Mauve",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFEFF1F5),
            surface = Color(0xFFE6E9EF),
            surfaceAlt = Color(0xFFDCE0E8),
            border = Color(0xFFCCD0DA),
            textPrimary = Color(0xFF4C4F69),
            textSecondary = Color(0xFF6C6F85),
            accent = Color(0xFF8839EF),
            onAccent = Color(0xFFFFFFFF)
        ),
        // Classic Linux Desktop & Terminal Themes
        SelahPalette(
            id = "linux_nord",
            name = "Nord",
            subtitle = "Arctic Linux palette • Frost cyan",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF2E3440),
            surface = Color(0xFF3B4252),
            surfaceAlt = Color(0xFF434C5E),
            border = Color(0xFF4C566A),
            textPrimary = Color(0xFFECEFF4),
            textSecondary = Color(0xFFD8DEE9),
            accent = Color(0xFF88C0D0),
            onAccent = Color(0xFF2E3440)
        ),
        SelahPalette(
            id = "linux_gruvbox_dark",
            name = "Gruvbox Dark",
            subtitle = "Retro warm Linux • Golden amber",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF282828),
            surface = Color(0xFF32302F),
            surfaceAlt = Color(0xFF3C3836),
            border = Color(0xFF504945),
            textPrimary = Color(0xFFEBDBB2),
            textSecondary = Color(0xFFBDAE93),
            accent = Color(0xFFFABD2F),
            onAccent = Color(0xFF1D2021)
        ),
        SelahPalette(
            id = "linux_gruvbox_light",
            name = "Gruvbox Light",
            subtitle = "Warm retro parchment • Burnt orange",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFFBF1C7),
            surface = Color(0xFFF2E5BC),
            surfaceAlt = Color(0xFFEBDBB2),
            border = Color(0xFFD5C4A1),
            textPrimary = Color(0xFF3C3836),
            textSecondary = Color(0xFF665C54),
            accent = Color(0xFFD65D0E),
            onAccent = Color(0xFFFBF1C7)
        ),
        SelahPalette(
            id = "linux_dracula",
            name = "Dracula",
            subtitle = "Classic dark Linux • Vivid purple",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF282A36),
            surface = Color(0xFF21222C),
            surfaceAlt = Color(0xFF343746),
            border = Color(0xFF44475A),
            textPrimary = Color(0xFFF8F8F2),
            textSecondary = Color(0xFFBFBFD2),
            accent = Color(0xFFBD93F9),
            onAccent = Color(0xFF1E1F29)
        ),
        SelahPalette(
            id = "linux_tokyo_night",
            name = "Tokyo Night",
            subtitle = "Clean Linux dark • Neon blue",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF1A1B26),
            surface = Color(0xFF16161E),
            surfaceAlt = Color(0xFF24283B),
            border = Color(0xFF3B4261),
            textPrimary = Color(0xFFC0CAF5),
            textSecondary = Color(0xFF9AA5CE),
            accent = Color(0xFF7AA2F7),
            onAccent = Color(0xFF15161E)
        ),
        SelahPalette(
            id = "linux_everforest",
            name = "Everforest Dark",
            subtitle = "Soft organic Linux • Moss green",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF2D353B),
            surface = Color(0xFF272E33),
            surfaceAlt = Color(0xFF343F44),
            border = Color(0xFF475258),
            textPrimary = Color(0xFFD3C6AA),
            textSecondary = Color(0xFF9DA9A0),
            accent = Color(0xFFA7C080),
            onAccent = Color(0xFF232A2E)
        ),
        SelahPalette(
            id = "linux_solarized_dark",
            name = "Solarized Dark",
            subtitle = "Classic terminal • Teal cyan",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF002B36),
            surface = Color(0xFF073642),
            surfaceAlt = Color(0xFF0E4351),
            border = Color(0xFF245764),
            textPrimary = Color(0xFFEEE8D5),
            textSecondary = Color(0xFF93A1A1),
            accent = Color(0xFF2AA198),
            onAccent = Color(0xFF002B36)
        ),
        SelahPalette(
            id = "linux_arch",
            name = "Arch Blue",
            subtitle = "Minimal Linux dark • Arch cyan",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF0F1419),
            surface = Color(0xFF161C24),
            surfaceAlt = Color(0xFF1F2833),
            border = Color(0xFF2D3947),
            textPrimary = Color(0xFFE6EDF3),
            textSecondary = Color(0xFF94A3B8),
            accent = Color(0xFF1793D1),
            onAccent = Color(0xFFFFFFFF)
        ),
        SelahPalette(
            id = "linux_ubuntu",
            name = "Ubuntu Yaru",
            subtitle = "Linux desktop dark • Yaru orange",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF1D1D1D),
            surface = Color(0xFF262626),
            surfaceAlt = Color(0xFF333333),
            border = Color(0xFF444444),
            textPrimary = Color(0xFFF7F7F7),
            textSecondary = Color(0xFFB5B5B5),
            accent = Color(0xFFE95420),
            onAccent = Color(0xFFFFFFFF)
        ),
        // Core Selah OLED & Neutral Themes
        SelahPalette(
            id = "amoled_black",
            name = "AMOLED True Black",
            subtitle = "Zero-lit OLED pixels • Max battery",
            isDark = true,
            isOledOptimized = true,
            background = Color(0xFF000000),
            surface = Color(0xFF0A0A0A),
            surfaceAlt = Color(0xFF141311),
            border = Color(0xFF23201C),
            textPrimary = Color(0xFFEBE6DC),
            textSecondary = Color(0xFF9B9386),
            accent = Color(0xFFD4A853),
            onAccent = Color(0xFF1A1408)
        ),
        SelahPalette(
            id = "warm_paper",
            name = "Warm Paper",
            subtitle = "Gentle book paper • Soft daylight",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFFAF6EE),
            surface = Color(0xFFF3ECE0),
            surfaceAlt = Color(0xFFEAE0CE),
            border = Color(0xFFDED2BE),
            textPrimary = Color(0xFF221E18),
            textSecondary = Color(0xFF6B6051),
            accent = Color(0xFF8C5A2B),
            onAccent = Color(0xFFFFFBF4)
        ),
        SelahPalette(
            id = "clean_white",
            name = "Clean White",
            subtitle = "Crisp minimal light • Neutral ink",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFF6F6F7),
            surfaceAlt = Color(0xFFECECEF),
            border = Color(0xFFE4E4E7),
            textPrimary = Color(0xFF18181B),
            textSecondary = Color(0xFF71717A),
            accent = Color(0xFF27272A),
            onAccent = Color(0xFFFFFFFF)
        ),
        SelahPalette(
            id = "soft_gray",
            name = "Soft Gray",
            subtitle = "Calm neutral stone • Low glare",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFF4F4F5),
            surface = Color(0xFFFFFFFF),
            surfaceAlt = Color(0xFFEAEAEF),
            border = Color(0xFFE0E0E5),
            textPrimary = Color(0xFF1F1F23),
            textSecondary = Color(0xFF6E6E77),
            accent = Color(0xFF3F3F46),
            onAccent = Color(0xFFFFFFFF)
        ),
        SelahPalette(
            id = "neutral_dark",
            name = "Neutral Dark",
            subtitle = "Clean charcoal • Minimal dark",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF121212),
            surface = Color(0xFF1C1C1E),
            surfaceAlt = Color(0xFF262629),
            border = Color(0xFF2E2E32),
            textPrimary = Color(0xFFF2F2F7),
            textSecondary = Color(0xFF9898A0),
            accent = Color(0xFFE4E4E7),
            onAccent = Color(0xFF121212)
        ),
        SelahPalette(
            id = "amoled_neutral",
            name = "Pure Black Neutral",
            subtitle = "True OLED black • Minimal silver",
            isDark = true,
            isOledOptimized = true,
            background = Color(0xFF000000),
            surface = Color(0xFF0D0D0F),
            surfaceAlt = Color(0xFF18181B),
            border = Color(0xFF27272A),
            textPrimary = Color(0xFFF4F4F5),
            textSecondary = Color(0xFF9CA3AF),
            accent = Color(0xFFD4D4D8),
            onAccent = Color(0xFF09090B)
        ),
        SelahPalette(
            id = "sepia_parchment",
            name = "Sepia Parchment",
            subtitle = "Warm archival parchment",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFF3E9D2),
            surface = Color(0xFFEADDC0),
            surfaceAlt = Color(0xFFE0CFAF),
            border = Color(0xFFD1BF9A),
            textPrimary = Color(0xFF33281C),
            textSecondary = Color(0xFF73624C),
            accent = Color(0xFF8A4F1E),
            onAccent = Color(0xFFFFF9EF)
        ),
        SelahPalette(
            id = "midnight_oled",
            name = "Midnight OLED",
            subtitle = "True black + cool starlight blue",
            isDark = true,
            isOledOptimized = true,
            background = Color(0xFF000000),
            surface = Color(0xFF080B10),
            surfaceAlt = Color(0xFF111824),
            border = Color(0xFF1E293B),
            textPrimary = Color(0xFFE6EDF6),
            textSecondary = Color(0xFF8B9BB2),
            accent = Color(0xFF6CB4FF),
            onAccent = Color(0xFF051324)
        ),
        SelahPalette(
            id = "forest_night",
            name = "Forest Moss",
            subtitle = "Deep quiet pine & sage",
            isDark = true,
            isOledOptimized = true,
            background = Color(0xFF050B07),
            surface = Color(0xFF0C150F),
            surfaceAlt = Color(0xFF152219),
            border = Color(0xFF213527),
            textPrimary = Color(0xFFE3ECE5),
            textSecondary = Color(0xFF8CA693),
            accent = Color(0xFF78C58E),
            onAccent = Color(0xFF071B0D)
        ),
        SelahPalette(
            id = "slate_graphite",
            name = "Slate Graphite",
            subtitle = "Low-glare matte charcoal",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF141619),
            surface = Color(0xFF1C1F24),
            surfaceAlt = Color(0xFF252930),
            border = Color(0xFF323842),
            textPrimary = Color(0xFFEAEDF2),
            textSecondary = Color(0xFF99A2B0),
            accent = Color(0xFFE0A96D),
            onAccent = Color(0xFF1E1409)
        ),
        SelahPalette(
            id = "royal_navy",
            name = "Royal Navy",
            subtitle = "Deep indigo & cathedral gold",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF0A1120),
            surface = Color(0xFF111B30),
            surfaceAlt = Color(0xFF1A2742),
            border = Color(0xFF26385C),
            textPrimary = Color(0xFFEDF1F8),
            textSecondary = Color(0xFF95A5C6),
            accent = Color(0xFFEAB308),
            onAccent = Color(0xFF1F1700)
        ),
        SelahPalette(
            id = "rose_dawn",
            name = "Rose Dawn",
            subtitle = "Soft morning blush & wine",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFFDF5F5),
            surface = Color(0xFFF6E9EA),
            surfaceAlt = Color(0xFFEDDADC),
            border = Color(0xFFDFC4C7),
            textPrimary = Color(0xFF2D1B1E),
            textSecondary = Color(0xFF77565C),
            accent = Color(0xFF9E3A4D),
            onAccent = Color(0xFFFFF7F8)
        ),
        SelahPalette(
            id = "nordic_frost",
            name = "Nordic Frost",
            subtitle = "Crisp daylight & cobalt ink",
            isDark = false,
            isOledOptimized = false,
            background = Color(0xFFF4F7FB),
            surface = Color(0xFFEAF0F7),
            surfaceAlt = Color(0xFFDFE8F2),
            border = Color(0xFFCAD7E6),
            textPrimary = Color(0xFF172130),
            textSecondary = Color(0xFF566880),
            accent = Color(0xFF2B5EA7),
            onAccent = Color(0xFFF7FAFF)
        ),
        SelahPalette(
            id = "high_contrast",
            name = "High Contrast",
            subtitle = "Pure black & crisp white • Accessible",
            isDark = true,
            isOledOptimized = true,
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceAlt = Color(0xFF121212),
            border = Color(0xFFFFFFFF),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFD6D6D6),
            accent = Color(0xFFFFE600),
            onAccent = Color(0xFF000000)
        ),
        // Separate Custom Full-Theme Option (Color Wheel & Sliders)
        SelahPalette(
            id = THEME_ID_CUSTOM,
            name = "Custom Colors",
            subtitle = "Color wheel & sliders • Infinite",
            isDark = true,
            isOledOptimized = false,
            background = Color(0xFF1E1E2E),
            surface = Color(0xFF28283B),
            surfaceAlt = Color(0xFF33334C),
            border = Color(0xFF474766),
            textPrimary = Color(0xFFCDD6F4),
            textSecondary = Color(0xFFA0A8C8),
            accent = Color(0xFFCBA6F7),
            onAccent = Color(0xFF11111B)
        )
    )

    val accents: List<AccentSwatch> = listOf(
        AccentSwatch("default", "Theme Default", null, null),
        AccentSwatch("monochrome", "Pure Neutral", Color(0xFFE4E4E7), Color(0xFF27272A)),
        AccentSwatch("catppuccin_mauve", "Catppuccin Mauve", Color(0xFFCBA6F7), Color(0xFF8839EF)),
        AccentSwatch("catppuccin_peach", "Catppuccin Peach", Color(0xFFFAB387), Color(0xFFFE640B)),
        AccentSwatch("nord_frost", "Nord Frost", Color(0xFF88C0D0), Color(0xFF5E81AC)),
        AccentSwatch("gruvbox_gold", "Gruvbox Gold", Color(0xFFFABD2F), Color(0xFFB57614)),
        AccentSwatch("arch_blue", "Arch Blue", Color(0xFF1793D1), Color(0xFF0F7BB8)),
        AccentSwatch("ubuntu_orange", "Ubuntu Orange", Color(0xFFE95420), Color(0xFFC74214)),
        AccentSwatch("dracula_pink", "Dracula Pink", Color(0xFFFF79C6), Color(0xFFC2185B)),
        AccentSwatch("everforest_sage", "Everforest Sage", Color(0xFFA7C080), Color(0xFF5A8245)),
        AccentSwatch("cool_slate", "Cool Slate", Color(0xFF94A3B8), Color(0xFF475569)),
        AccentSwatch("calm_teal", "Calm Teal", Color(0xFF2DD4BF), Color(0xFF0F766E)),
        AccentSwatch("warm_gold", "Warm Gold", Color(0xFFD4A853), Color(0xFF9A6B1A)),
        AccentSwatch("ocean", "Sapphire", Color(0xFF6BB5FF), Color(0xFF1E63B5)),
        AccentSwatch("crimson", "Burgundy", Color(0xFFE87A8A), Color(0xFFA12B3F)),
        // Always kept at the VERY END of Accent Color Override options
        AccentSwatch(ACCENT_ID_CUSTOM, "Custom", null, null)
    )

    val highlightKeys = listOf("gold", "sage", "sky", "rose", "lavender")

    fun highlightColor(key: String?, isDark: Boolean): Color {
        if (key == null) return Color.Transparent
        return if (isDark) {
            when (key) {
                "gold" -> Color(0x3DD4A853)
                "sage" -> Color(0x385CB874)
                "sky" -> Color(0x385AA9F5)
                "rose" -> Color(0x38E56B7F)
                "lavender" -> Color(0x38A78BFA)
                else -> Color.Transparent
            }
        } else {
            when (key) {
                "gold" -> Color(0x55F2C94C)
                "sage" -> Color(0x4D7AC78E)
                "sky" -> Color(0x4D7CC0FF)
                "rose" -> Color(0x4DF299A7)
                "lavender" -> Color(0x4DC4B0FF)
                else -> Color.Transparent
            }
        }
    }

    fun highlightSwatchColor(key: String): Color = when (key) {
        "gold" -> Color(0xFFD4A853)
        "sage" -> Color(0xFF65B97C)
        "sky" -> Color(0xFF5FA8F0)
        "rose" -> Color(0xFFE07587)
        "lavender" -> Color(0xFFA98DF5)
        else -> Color.Gray
    }

    fun buildDynamicPalette(context: Context?, systemDark: Boolean): SelahPalette {
        if (context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cs = if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            return SelahPalette(
                id = THEME_ID_DEVICE_DYNAMIC,
                name = "Device Theme",
                subtitle = "Follows Android wallpaper & launcher",
                isDark = systemDark,
                isOledOptimized = false,
                background = cs.background,
                surface = cs.surfaceContainerLow,
                surfaceAlt = cs.surfaceContainerHigh,
                border = cs.outlineVariant,
                textPrimary = cs.onBackground,
                textSecondary = cs.onSurfaceVariant,
                accent = cs.primary,
                onAccent = cs.onPrimary
            )
        }
        val fallback = themes.find { it.id == if (systemDark) "neutral_dark" else "clean_white" } ?: themes.first()
        return fallback.copy(
            id = THEME_ID_DEVICE_DYNAMIC,
            name = "Device Theme",
            subtitle = "Follows Android dark/light theme"
        )
    }

    fun buildCustomPalette(settings: UserSettings): SelahPalette {
        val bg = Color(settings.customBgArgb)
        val surface = Color(settings.customSurfaceArgb)
        val text = Color(settings.customTextArgb)
        val accent = Color(settings.customThemeAccentArgb)
        val isDark = ColorMath.relativeLuminance(settings.customBgArgb) < 0.5f
        val surfaceAlt = lerp(surface, if (isDark) Color.White else Color.Black, 0.08f)
        val border = lerp(surface, text, 0.22f)
        val textSecondary = lerp(text, bg, 0.34f)
        val onAccent = ColorMath.contrastingOnColor(settings.customThemeAccentArgb)
        return SelahPalette(
            id = THEME_ID_CUSTOM,
            name = "Custom Colors",
            subtitle = "Color wheel & sliders • Infinite",
            isDark = isDark,
            isOledOptimized = (settings.customBgArgb and 0xFFFFFF) == 0,
            background = bg,
            surface = surface,
            surfaceAlt = surfaceAlt,
            border = border,
            textPrimary = text,
            textSecondary = textSecondary,
            accent = accent,
            onAccent = onAccent
        )
    }

    fun previewPaletteFor(
        theme: SelahPalette,
        settings: UserSettings,
        context: Context?,
        systemDark: Boolean
    ): SelahPalette = when (theme.id) {
        THEME_ID_DEVICE_DYNAMIC -> buildDynamicPalette(context, systemDark)
        THEME_ID_CUSTOM -> buildCustomPalette(settings)
        else -> theme
    }

    fun resolvePalette(
        settings: UserSettings,
        systemDark: Boolean,
        context: Context? = null
    ): SelahPalette {
        val targetId = if (settings.followSystemTheme && settings.themeId != THEME_ID_DEVICE_DYNAMIC) {
            if (systemDark) settings.preferredDarkThemeId else settings.preferredLightThemeId
        } else {
            settings.themeId
        }
        val base = when (targetId) {
            THEME_ID_DEVICE_DYNAMIC -> buildDynamicPalette(context, systemDark)
            THEME_ID_CUSTOM -> buildCustomPalette(settings)
            else -> themes.find { it.id == targetId } ?: themes.find { it.id == "amoled_black" } ?: themes.first()
        }

        if (settings.accentOverrideId == ACCENT_ID_CUSTOM) {
            val customCol = Color(settings.customAccentArgb)
            return base.copy(
                accent = customCol,
                onAccent = ColorMath.contrastingOnColor(settings.customAccentArgb)
            )
        }

        val override = accents.find { it.id == settings.accentOverrideId }
        val overrideColor = if (base.isDark) override?.darkColor else override?.lightColor
        return if (overrideColor != null) {
            base.copy(
                accent = overrideColor,
                onAccent = ColorMath.contrastingOnColor(overrideColor.toArgb())
            )
        } else {
            base
        }
    }

    val openDyslexicFamily: FontFamily by lazy {
        FontFamily(
            Font(R.font.opendyslexic_regular, FontWeight.Normal),
            Font(R.font.opendyslexic_bold, FontWeight.Bold)
        )
    }

    fun fontFamilyFor(choice: FontChoice): FontFamily = when (choice) {
        FontChoice.SERIF -> FontFamily.Serif
        FontChoice.SANS -> FontFamily.SansSerif
        FontChoice.OPEN_DYSLEXIC -> openDyslexicFamily
        FontChoice.MONO -> FontFamily.Monospace
        FontChoice.CURSIVE -> FontFamily.Cursive
    }

    @Composable
    fun rememberActiveFontFamily(settings: UserSettings): FontFamily {
        val context = LocalContext.current
        return remember(settings.fontChoice, settings.customFontFileName) {
            if (!settings.customFontFileName.isNullOrBlank()) {
                CustomFontManager.loadComposeFontFamily(context, settings.customFontFileName)
                    ?: fontFamilyFor(settings.fontChoice)
            } else {
                fontFamilyFor(settings.fontChoice)
            }
        }
    }
}

val LocalSelahPalette = staticCompositionLocalOf {
    SelahThemeCatalog.themes.find { it.id == "amoled_black" } ?: SelahThemeCatalog.themes.first()
}
val LocalCardStyle = staticCompositionLocalOf { com.selah.bible.data.CardStyleChoice.OUTLINED }

@Composable
fun SelahTheme(
    settings: UserSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val palette = SelahThemeCatalog.resolvePalette(settings, systemDark, context)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = palette.background.toArgb()
                window.navigationBarColor = palette.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border
        )
    }

    CompositionLocalProvider(
        LocalSelahPalette provides palette,
        LocalCardStyle provides settings.cardStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
