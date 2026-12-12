package com.dalmuina.fraseafrase.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Paleta definitiva fijada en el cambio de OpenSpec new-style (design D1), actualizada por
// redesign-app-ui al índigo del mock visual y por new-logo al azul (#1F4FE0) y amarillo (#FFC928)
// del guacamayo jacinto del icono, con roles dedicados de éxito
// (tertiary), fallo (error) y aviso (secondary, banda "te faltan N aciertos" / botón de
// revertir). Fondo gris muy claro sin cambios. Contraste 4.5:1 verificado para cada combinación
// texto/fondo tocada (ver AppThemeTest).
internal val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF1F4FE0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4EBFF),
    onPrimaryContainer = Color(0xFF0E2A8A),
    secondary = Color(0xFFFFC928),
    onSecondary = Color(0xFF5A4300),
    secondaryContainer = Color(0xFFFFF6D6),
    onSecondaryContainer = Color(0xFF6B4E00),
    tertiary = Color(0xFF087F45),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3F6EC),
    onTertiaryContainer = Color(0xFF08693A),
    error = Color(0xFFB4232F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFECEE),
    onErrorContainer = Color(0xFFB4232F),
    // background corregido por adopt-reference-mock-ui (design - decisión 2) y por new-logo a #F5F8FF, el fondo
    // de pantalla y de campo numérico de design/mock/design-tokens.md.
    background = Color(0xFFF5F8FF),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14171F)
)

// Misma familia de matices que LightColors, con luminosidad ajustada para contraste AA sobre
// fondo oscuro. Sin mock oscuro de referencia (ninguno de los mocks entregados es oscuro):
// derivada por criterio de implementación, igual que ya hacía design D1 con el primario anterior
// (redesign-app-ui, design - Risks: contraste 4.5:1 revisado para cada combinación tocada).
internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF8FA8FF),
    onPrimary = Color(0xFF0E2470),
    primaryContainer = Color(0xFF23388F),
    onPrimaryContainer = Color(0xFFE4EBFF),
    secondary = Color(0xFFFFD45C),
    onSecondary = Color(0xFF2B2000),
    secondaryContainer = Color(0xFF5A4300),
    onSecondaryContainer = Color(0xFFFFF6D6),
    tertiary = Color(0xFF7FCBA0),
    onTertiary = Color(0xFF0B2E1A),
    tertiaryContainer = Color(0xFF0C4D27),
    onTertiaryContainer = Color(0xFFE3F6EC),
    error = Color(0xFFE26A74),
    onError = Color(0xFF2B0A0E),
    errorContainer = Color(0xFF5C0F17),
    onErrorContainer = Color(0xFFFFECEE),
    background = Color(0xFF14171F),
    surface = Color(0xFF1E2130),
    onSurface = Color(0xFFE6E8F0)
)

/**
 * Paleta de los tokens de color propios, los que no corresponden a ningún rol estándar de `ColorScheme` de
 * Material 3 (adopt-reference-mock-ui, design - decisión 2). Hay una por tema: [LightAppColors] y [DarkAppColors].
 * Las pantallas los leen con [AppColors], que devuelve los del tema activo.
 */
@Immutable
data class AppColorTokens(
    val accentStrong: Color,
    val accentSoft: Color,
    val textSecondary: Color,
    val textOnLevel: Color,
    val track: Color,
    val trackSoft: Color,
    val dashedBorder: Color,
    val disabled: Color,
    val hintBg: Color,
    val hintText: Color,
    val rankUpText: Color,
    val fabContent: Color,
    val success: Color,
    val successBg: Color,
    val successText: Color,
    val error: Color,
    val errorBg: Color,
    val errorText: Color,
    /** Color del mensaje "Ajustes guardados" (adopt-reference-mock-ui, tarea 9.4). */
    val successStatus: Color,
)

/**
 * Valores literales de `design/mock/design-tokens.md`; `textSecondary` unifica la inconsistencia del propio mock
 * entre `#5A5670` y `#5A6070` en el primero. `accent` (`#1F4FE0`) y `fab` (`#FFC928`) ya existen como
 * [LightColors.primary]/[LightColors.secondary]: no se duplican aquí. Pública para que los tests instrumentados de
 * otros módulos, que se ejecutan en tema claro, comparen colores fuera de la composición.
 */
val LightAppColors: AppColorTokens = AppColorTokens(
    accentStrong = Color(0xFF1534A8),
    accentSoft = Color(0xFFE4EBFF),
    textSecondary = Color(0xFF55607A),
    textOnLevel = Color(0xFF3A404D),
    track = Color(0xFFDCE4F7),
    trackSoft = Color(0xFFECF0FA),
    dashedBorder = Color(0xFFC7D3F2),
    disabled = Color(0xFF8A909C),
    hintBg = Color(0xFFFFF6D6),
    hintText = Color(0xFF5A4300),
    rankUpText = Color(0xFF6B4E00),
    fabContent = Color(0xFF3A2A00),
    // #0B8A4A en el mock; oscurecido para que el texto blanco del botón "Acierto" llegue a 4.5:1.
    success = Color(0xFF0B7A42),
    successBg = Color(0xFFE3F6EC),
    successText = Color(0xFF08693A),
    error = Color(0xFFD92D3F),
    errorBg = Color(0xFFFFECEE),
    errorText = Color(0xFFB4232F),
    successStatus = Color(0xFF1B6B44),
)

/**
 * Variante oscura sin mock de referencia (fix-dark-theme-colors): mismos matices que [LightAppColors], con fondos
 * oscuros y textos claros. Contraste verificado en `AppColorsTest`: 4.5:1 para texto y 3:1 para bordes y pistas
 * sobre [DarkColors]. `disabled` y `fabContent` no cambian: ya contrastan con la superficie oscura y con el
 * `secondary` oscuro del botón de revertir.
 */
internal val DarkAppColors: AppColorTokens = AppColorTokens(
    accentStrong = Color(0xFFC9D6FF),
    accentSoft = Color(0xFF1E2A5E),
    textSecondary = Color(0xFFA0A8C0),
    textOnLevel = Color(0xFFD0D3DE),
    track = Color(0xFF6A7AB8),
    trackSoft = Color(0xFF2B3148),
    dashedBorder = Color(0xFF5E70B8),
    disabled = Color(0xFF8A909C),
    hintBg = Color(0xFF5A4300),
    hintText = Color(0xFFFFF6D6),
    rankUpText = Color(0xFFFFD45C),
    fabContent = Color(0xFF3A2A00),
    success = Color(0xFF0B7A42),
    successBg = Color(0xFF0C4D27),
    successText = Color(0xFFE3F6EC),
    error = Color(0xFFF07F88),
    errorBg = Color(0xFF5C0F17),
    errorText = Color(0xFFFFECEE),
    successStatus = Color(0xFF7FCBA0),
)

internal val LocalAppColors = staticCompositionLocalOf { LightAppColors }

/** Tokens de color propios del tema activo, provistos por [AppTheme]: `AppColors.AccentSoft`. */
object AppColors {
    val AccentStrong: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.accentStrong

    val AccentSoft: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.accentSoft

    val TextSecondary: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.textSecondary

    val TextOnLevel: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.textOnLevel

    val Track: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.track

    val TrackSoft: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.trackSoft

    val DashedBorder: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.dashedBorder

    val Disabled: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.disabled

    val HintBg: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.hintBg

    val HintText: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.hintText

    val RankUpText: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.rankUpText

    val FabContent: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.fabContent

    val Success: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.success

    val SuccessBg: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.successBg

    val SuccessText: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.successText

    val Error: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.error

    val ErrorBg: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.errorBg

    val ErrorText: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.errorText

    val SuccessStatus: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current.successStatus
}
