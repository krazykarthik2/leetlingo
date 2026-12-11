package com.leetlingo.app.ui.theme

import android.content.Context
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// =========================================================================
// STRICT USER-DEFINED COLOR ROLES:
// Normal Theme (Dark-Only OLED Signature):
//   Reel -> Blue
//   Reflect -> Red
//   Ascend -> Green & White
//   Vault -> Amber Yellow / Gold
//   Account -> OLED Pitch Black
// Zen Theme:
//   Pure Monochrome Black (#000000) & White (#FFFFFF) only.
//   Disabled buttons ONLY represented by gray.
// =========================================================================

// 1. REEL MODE -> Blue (Duolingo 3D Macaw Blue)
val ReelBlue = Color(0xFF1CB0F6)
val ReelBlueDark = Color(0xFF1899D6)
val ReelBlueLight = Color(0xFFDDF4FE)

// 2. REFLECT MODE -> Red (Duolingo 3D Cardinal Red)
val ReflectRed = Color(0xFFFF4B4B)
val ReflectRedDark = Color(0xFFD32F2F)
val ReflectRedLight = Color(0xFFFFEBEB)

// 3. ASCEND MODE -> Green & White (Duolingo 3D Feather Green)
val AscendGreen = Color(0xFF58CC02)
val AscendGreenDark = Color(0xFF46A302)
val AscendGreenLight = Color(0xFFE8FAD8)
val AscendWhite = Color(0xFFFFFFFF)

// 4. VAULT -> Yellow / Gold (Duolingo 3D Bee Yellow)
val VaultYellow = Color(0xFFFFC800)
val VaultYellowDark = Color(0xFFE5B200)
val VaultYellowLight = Color(0xFFFFF7D6)

// 5. ACCOUNT -> Pitch Black
val AccountBlack = Color(0xFF000000)
val AccountCardBlack = Color(0xFF111111)
val AccountBorderGray = Color(0xFF2D2D2D)
val AccountTextWhite = Color(0xFFFFFFFF)
val AccountTextMuted = Color(0xFFA6A6B0)
val AccountColor = Color(0xFF94A3B8)

// Color aliases for compatibility
val DuoFeatherGreen = AscendGreen
val DuoFeatherGreenDark = AscendGreenDark
val DuoMacawBlue = ReelBlue
val DuoMacawBlueDark = ReelBlueDark
val DuoCardinalRed = ReflectRed
val DuoCardinalRedDark = ReflectRedDark
val DuoBeeYellow = VaultYellow
val DuoBeeYellowDark = VaultYellowDark

val DuoNinjaSuit = Color(0xFF1F2937)
val DuoNinjaMask = Color(0xFF1CB0F6)
val DuoNinjaHeadband = Color(0xFFFF4B4B)
val Shadow3D = Color(0x33000000)

enum class AppThemeMode {
    NORMAL,
    ZEN
}

object ThemePreferences {
    private const val PREFS_NAME = "leetlingo_prefs"
    private const val KEY_THEME_MODE = "app_theme_mode"
    private var loaded = false

    var currentMode by mutableStateOf(AppThemeMode.NORMAL)
        private set

    fun ensureLoaded(context: Context) {
        if (!loaded) {
            loaded = true
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.NORMAL.name)
            currentMode = if (raw == AppThemeMode.ZEN.name) AppThemeMode.ZEN else AppThemeMode.NORMAL
        }
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        loaded = true
        currentMode = mode
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }
}

/**
 * Dynamic Theme Palette supporting:
 * - Normal (Dark OLED signature theme — no light mode)
 * - Zen (Pure monochrome black #000000 & white #FFFFFF; gray strictly for disabled buttons)
 */
data class DuoThemeColors(
    val isZen: Boolean,
    val background: Color,
    val cardBackground: Color,
    val surfaceHighlight: Color,
    val border: Color,
    val borderHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val topBarBackground: Color,
    val bottomBarBackground: Color,
    val reelAccent: Color,
    val reelAccentDark: Color,
    val reflectAccent: Color,
    val reflectAccentDark: Color,
    val ascendAccent: Color,
    val ascendAccentDark: Color,
    val vaultAccent: Color,
    val vaultAccentDark: Color,
    val accountAccent: Color,
    val onAccentText: Color,
    val onVaultAccentText: Color,
    val disabledBg: Color,
    val disabledShadow: Color,
    val disabledText: Color
)

@Composable
fun getAppThemeColors(): DuoThemeColors {
    val zen = ThemePreferences.currentMode == AppThemeMode.ZEN
    return if (zen) {
        // Pure monochrome Black & White; gray ONLY for disabled buttons
        DuoThemeColors(
            isZen = true,
            background = Color(0xFF000000),
            cardBackground = Color(0xFF000000),
            surfaceHighlight = Color(0xFF000000),
            border = Color(0xFFFFFFFF),
            borderHighlight = Color(0xFFD9D9D9),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFFFFFFF),
            textMuted = Color(0xFFFFFFFF),
            topBarBackground = Color(0xFF000000),
            bottomBarBackground = Color(0xFF000000),
            reelAccent = Color(0xFFFFFFFF),
            reelAccentDark = Color(0xFFD0D0D0),
            reflectAccent = Color(0xFFFFFFFF),
            reflectAccentDark = Color(0xFFD0D0D0),
            ascendAccent = Color(0xFFFFFFFF),
            ascendAccentDark = Color(0xFFD0D0D0),
            vaultAccent = Color(0xFFFFFFFF),
            vaultAccentDark = Color(0xFFD0D0D0),
            accountAccent = Color(0xFFFFFFFF),
            onAccentText = Color(0xFF000000),
            onVaultAccentText = Color(0xFF000000),
            disabledBg = Color(0xFF4D4D4D),
            disabledShadow = Color(0xFF2E2E2E),
            disabledText = Color(0xFFC2C2C2)
        )
    } else {
        DuoThemeColors(
            isZen = false,
            background = Color(0xFF090D16),
            cardBackground = Color(0xFF121928),
            surfaceHighlight = Color(0xFF1A2338),
            border = Color(0xFF2B3752),
            borderHighlight = Color(0xFF3B4B6E),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFFCBD5E1),
            textMuted = Color(0xFF94A3B8),
            topBarBackground = Color(0xFF090D16),
            bottomBarBackground = Color(0xFF060910),
            reelAccent = ReelBlue,
            reelAccentDark = ReelBlueDark,
            reflectAccent = ReflectRed,
            reflectAccentDark = ReflectRedDark,
            ascendAccent = AscendGreen,
            ascendAccentDark = AscendGreenDark,
            vaultAccent = VaultYellow,
            vaultAccentDark = VaultYellowDark,
            accountAccent = Color(0xFFE2E8F0),
            onAccentText = Color(0xFFFFFFFF),
            onVaultAccentText = Color(0xFF090D16),
            disabledBg = Color(0xFF222A3D),
            disabledShadow = Color(0xFF141926),
            disabledText = Color(0xFF8A98B3)
        )
    }
}

/**
 * High-contrast accessible colors for every OutlinedTextField on dark / Zen surfaces.
 */
@Composable
fun duoOutlinedTextFieldColors(
    accentColor: Color,
    isOledSurface: Boolean = false
): TextFieldColors {
    val theme = getAppThemeColors()
    val container = if (theme.isZen) Color(0xFF000000) else if (isOledSurface) AccountCardBlack else theme.surfaceHighlight
    val placeholderCol = if (theme.isZen) Color(0xFFFFFFFF).copy(alpha = 0.72f) else Color(0xFFB6C2D6)
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        disabledTextColor = theme.disabledText,
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        focusedBorderColor = accentColor,
        unfocusedBorderColor = if (theme.isZen) Color(0xFFFFFFFF) else Color(0xFF475569),
        focusedLabelColor = accentColor,
        unfocusedLabelColor = placeholderCol,
        focusedPlaceholderColor = placeholderCol,
        unfocusedPlaceholderColor = placeholderCol,
        focusedLeadingIconColor = accentColor,
        unfocusedLeadingIconColor = placeholderCol,
        cursorColor = accentColor
    )
}

/**
 * High-contrast accessible colors for pseudo-code TextField editors.
 */
@Composable
fun duoCodeTextFieldColors(accentColor: Color): TextFieldColors {
    val theme = getAppThemeColors()
    val placeholderCol = if (theme.isZen) Color(0xFFFFFFFF).copy(alpha = 0.72f) else Color(0xFFB6C2D6)
    return TextFieldDefaults.colors(
        focusedContainerColor = theme.cardBackground,
        unfocusedContainerColor = theme.cardBackground,
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        focusedPlaceholderColor = placeholderCol,
        unfocusedPlaceholderColor = placeholderCol,
        cursorColor = accentColor,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent
    )
}
