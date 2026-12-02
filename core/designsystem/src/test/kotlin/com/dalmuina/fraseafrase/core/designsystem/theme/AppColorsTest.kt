package com.dalmuina.fraseafrase.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.kotest.matchers.doubles.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

/**
 * Tests unitarios de los tokens de color propios ([AppColors]), que no corresponden a ningún rol estándar de
 * `ColorScheme` de Material 3 (adopt-reference-mock-ui, design - decisión 2). La paleta clara sale del mock de
 * referencia; la oscura se deriva con contraste AA sobre las superficies de [DarkColors] (fix-dark-theme-colors).
 */
class AppColorsTest {

    // Scenario: cada token de la paleta clara existe con el valor hexadecimal exacto de design-tokens.md,
    // incluido textSecondary unificado a #5A5670 (no #5A6070) y success oscurecido a #0B7A42 por contraste
    @Test
    fun `given light app colors when reading tokens then they match the mock hex values`() {
        LightAppColors.accentStrong shouldBe Color(0xFF3A1FC2)
        LightAppColors.accentSoft shouldBe Color(0xFFECE7FF)
        LightAppColors.textSecondary shouldBe Color(0xFF5A5670)
        LightAppColors.textOnLevel shouldBe Color(0xFF3A404D)
        LightAppColors.track shouldBe Color(0xFFE4DFF5)
        LightAppColors.trackSoft shouldBe Color(0xFFEFECF8)
        LightAppColors.dashedBorder shouldBe Color(0xFFD3CCF0)
        LightAppColors.disabled shouldBe Color(0xFF8A909C)
        LightAppColors.hintBg shouldBe Color(0xFFFFF1EA)
        LightAppColors.hintText shouldBe Color(0xFF5C2A12)
        LightAppColors.rankUpText shouldBe Color(0xFF9A3412)
        LightAppColors.fabContent shouldBe Color(0xFF2B0E02)
        LightAppColors.success shouldBe Color(0xFF0B7A42)
        LightAppColors.successBg shouldBe Color(0xFFE3F6EC)
        LightAppColors.successText shouldBe Color(0xFF08693A)
        LightAppColors.error shouldBe Color(0xFFD92D3F)
        LightAppColors.errorBg shouldBe Color(0xFFFFECEE)
        LightAppColors.errorText shouldBe Color(0xFFB4232F)
        LightAppColors.successStatus shouldBe Color(0xFF1B6B44)
    }

    // Scenario: el texto blanco del botón "Acierto" cumple 4.5:1 también en tema claro
    // (hallazgo 9 de B6b: el #0B8A4A del mock daba 4.42:1)
    @Test
    fun `given light app colors when pairing white text and success then contrast is at least AA`() {
        contrast(Color.White, LightAppColors.success) shouldBeGreaterThanOrEqual TEXT_CONTRAST
    }

    // Scenario: en tema oscuro los fondos claros del mock no se reutilizan (la traducción era ilegible)
    @Test
    fun `given dark app colors when reading backgrounds then they are not the light mock values`() {
        DarkAppColors.accentSoft shouldNotBe LightAppColors.accentSoft
        DarkAppColors.trackSoft shouldNotBe LightAppColors.trackSoft
        DarkAppColors.errorBg shouldNotBe LightAppColors.errorBg
        DarkAppColors.successBg shouldNotBe LightAppColors.successBg
        DarkAppColors.hintBg shouldNotBe LightAppColors.hintBg
    }

    // Scenario: cada texto de la paleta oscura cumple 4.5:1 sobre su fondo
    @Test
    fun `given dark app colors when pairing text and background then contrast is at least AA`() {
        val surface = DarkColors.surface
        val background = DarkColors.background
        listOf(
            DarkAppColors.accentStrong to DarkAppColors.accentSoft,
            DarkColors.onSurface to DarkAppColors.accentSoft,
            DarkAppColors.textSecondary to surface,
            DarkAppColors.textSecondary to background,
            DarkAppColors.textOnLevel to surface,
            DarkAppColors.hintText to DarkAppColors.hintBg,
            DarkAppColors.rankUpText to surface,
            DarkAppColors.successText to DarkAppColors.successBg,
            DarkAppColors.errorText to DarkAppColors.errorBg,
            DarkAppColors.successStatus to surface,
            Color.White to DarkAppColors.success,
        ).forEach { (text, back) -> contrast(text, back) shouldBeGreaterThanOrEqual TEXT_CONTRAST }
    }

    // Scenario: los elementos no textuales de la paleta oscura (bordes, pistas, icono activo) cumplen 3:1
    @Test
    fun `given dark app colors when pairing graphics and background then contrast is at least 3 to 1`() {
        listOf(
            DarkAppColors.track to DarkColors.surface,
            DarkAppColors.dashedBorder to DarkColors.background,
            DarkAppColors.error to DarkAppColors.errorBg,
            DarkColors.primary to DarkAppColors.accentSoft,
            DarkAppColors.disabled to DarkColors.surface,
        ).forEach { (graphic, back) -> contrast(graphic, back) shouldBeGreaterThanOrEqual GRAPHIC_CONTRAST }
    }

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return ((light + LUMINANCE_OFFSET) / (dark + LUMINANCE_OFFSET)).toDouble()
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val GRAPHIC_CONTRAST = 3.0
        const val LUMINANCE_OFFSET = 0.05f
    }
}
