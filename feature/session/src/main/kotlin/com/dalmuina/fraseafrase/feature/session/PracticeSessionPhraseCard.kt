package com.dalmuina.fraseafrase.feature.session

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dalmuina.fraseafrase.core.designsystem.component.DsInfoBanner
import com.dalmuina.fraseafrase.core.designsystem.component.DsLevelBadge
import com.dalmuina.fraseafrase.core.designsystem.component.DsLevelBadgeChange
import com.dalmuina.fraseafrase.core.designsystem.component.DsNewPhraseBadge
import com.dalmuina.fraseafrase.core.designsystem.component.DsPackBadge
import com.dalmuina.fraseafrase.core.designsystem.component.levelBadgeLabelRes
import com.dalmuina.fraseafrase.core.designsystem.motion.Motion
import com.dalmuina.fraseafrase.core.designsystem.theme.AppColors
import com.dalmuina.fraseafrase.core.designsystem.theme.AppCornerShapes
import com.dalmuina.fraseafrase.core.designsystem.theme.AppTheme
import com.dalmuina.fraseafrase.core.domain.catalog.CefrLevel
import com.dalmuina.fraseafrase.core.domain.catalog.PhraseSource
import com.dalmuina.fraseafrase.core.domain.practice.PracticeItem
import com.dalmuina.fraseafrase.core.domain.spacedrepetition.Level
import kotlinx.coroutines.delay
import com.dalmuina.fraseafrase.core.designsystem.R as DesignSystemR

/**
 * Tarjeta con la frase en español, la traducción y el control de escuchar solo si está revelada, y el contador de
 * aciertos que faltan para la insignia del siguiente nivel (spec: practice-session).
 */
@Composable
internal fun PhraseCard(
    item: PracticeItem,
    revealed: Boolean,
    enabled: Boolean,
    remainingHitsForNextLevel: Int,
    nextLevel: Int,
    badgeChange: BadgeChange?,
    onAction: (PracticeSessionAction) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.m),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier.padding(AppTheme.spacing.l),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
            ) {
                PhraseCardHeader(
                    cefrLevel = item.cefrLevel,
                    level = item.level.value,
                    isNew = item.isNew,
                    fromPack = item.catalogSource is PhraseSource.Pack,
                    badgeChange = badgeChange,
                    revealed = revealed,
                    enabled = enabled,
                    onAction = onAction,
                )
                Text(text = item.source, style = MaterialTheme.typography.headlineSmall)
                RemainingHitsBanner(
                    level = item.level,
                    remainingHitsForNextLevel = remainingHitsForNextLevel,
                    nextLevel = nextLevel,
                )
            }
        }
        if (revealed) {
            TranslationCard(target = item.displayedTarget, onAction = onAction)
        }
    }
}

/**
 * Aviso de aciertos que faltan para la insignia del nivel [nextLevel], cuyo nombre se resuelve en el idioma de la
 * interfaz (design D3 de `localize-interface`). No se pinta si ese nivel no tiene insignia.
 */
@Composable
private fun RemainingHitsBanner(level: Level, remainingHitsForNextLevel: Int, nextLevel: Int) {
    val nextLevelBadgeLabel = stringResource(levelBadgeLabelRes(nextLevel) ?: return)
    val message = pluralStringResource(
        R.plurals.practice_remaining_hits,
        remainingHitsForNextLevel,
        remainingHitsForNextLevel,
        nextLevelBadgeLabel,
    )
    DsInfoBanner(
        icon = nextLevelBadgeIcon(level),
        iconContentDescription = stringResource(
            R.string.practice_remaining_hits_icon_description,
            nextLevelBadgeLabel,
        ),
        segments = highlightedSegments(message, listOf(remainingHitsForNextLevel.toString(), nextLevelBadgeLabel)),
        modifier = Modifier.fillMaxWidth(),
        iconTint = Color.Unspecified,
    )
}

/**
 * Cabecera de [PhraseCard]: la pastilla del nivel CEFR ([CefrLevelPill]), la insignia de rango (o su
 * transición animada, [BadgeChangeIndicator]) y, si la frase viene de un paquete, su marca. A la derecha,
 * el control de escuchar ([ListenButton]), solo con la traducción revelada (spec: phrase-audio). Su hueco
 * se reserva siempre, para que revelar u ocultar no mueva el resto de la tarjeta (hallazgo 7 de la
 * revisión B6b).
 */
@Composable
private fun PhraseCardHeader(
    cefrLevel: CefrLevel,
    level: Int,
    isNew: Boolean,
    fromPack: Boolean,
    badgeChange: BadgeChange?,
    revealed: Boolean,
    enabled: Boolean,
    onAction: (PracticeSessionAction) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            CefrLevelPill(cefrLevel = cefrLevel)
            when {
                badgeChange != null -> BadgeChangeIndicator(badgeChange = badgeChange, onAction = onAction)
                isNew -> DsNewPhraseBadge(Modifier.testTag("practice_new_phrase_badge"))
                else -> DsLevelBadge(level = level)
            }
            if (fromPack) {
                DsPackBadge(Modifier.testTag("practice_pack_badge"))
            }
        }
        Box(modifier = Modifier.size(AppTheme.dimensions.listenButtonSize)) {
            if (revealed) {
                ListenButton(enabled = enabled, onAction = onAction)
            }
        }
    }
}

/**
 * Chip del nivel CEFR de la frase: fondo `primary`, texto blanco, radio 8dp (chip rectangular, no
 * círculo/píldora completa, `design/mock/design-tokens.md`, "Radios": "Chips de nivel y rango: 8";
 * adopt-reference-mock-ui, tarea 12.1).
 */
@Composable
private fun CefrLevelPill(cefrLevel: CefrLevel) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("practice_cefr_level_pill"),
    ) {
        Text(
            text = cefrLevel.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.s, vertical = AppTheme.spacing.xs),
        )
    }
}

private const val DISABLED_CONTENT_ALPHA = 0.38f

/**
 * Control de escuchar como imagen, sin texto visible junto a él en ningún estado en el que es visible,
 * incluido deshabilitado, con una descripción accesible equivalente al texto que ya no se muestra (spec:
 * phrase-audio, "Botón de escuchar tras revelar"; design D5, fix-redesign-ui-mismatches).
 *
 * Cuadrado redondeado de 44dp con fondo `secondary` (amarillo del icono) que muestra un recorte de
 * `ic_loro_audio`: el pico abierto del loro con las ondas de sonido (new-logo, vía rápida). La imagen se
 * dibuja mayor que el botón y desplazada para encuadrar el pico; [Surface] la recorta con su forma.
 * Deshabilitado, la imagen se atenúa al 38 %, la opacidad de contenido deshabilitado de Material 3.
 */
@Composable
private fun ListenButton(enabled: Boolean, onAction: (PracticeSessionAction) -> Unit) {
    val cornerRadius = 14.dp
    val parrotSize = 75.dp
    val parrotShiftLeft = 15.dp
    val parrotShiftUp = 6.5.dp
    Surface(
        onClick = { onAction(PracticeSessionAction.PlayAudio) },
        enabled = enabled,
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .size(AppTheme.dimensions.listenButtonSize)
            .testTag("practice_listen_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(DesignSystemR.drawable.ic_loro_audio),
                contentDescription = stringResource(R.string.practice_listen),
                modifier = Modifier
                    .requiredSize(parrotSize)
                    .offset(x = -parrotShiftLeft, y = -parrotShiftUp)
                    .alpha(if (enabled) 1f else DISABLED_CONTENT_ALPHA)
                    .testTag("listen_icon"),
            )
        }
    }
}

/**
 * Tracking de la etiqueta "TRADUCCIÓN" (`design/mock/design-tokens.md`, "Tipografía": +0.8), aplicado
 * con `.copy()` sobre `labelMedium` en vez de en el token compartido, igual que documenta `Type.kt` para
 * este mismo caso (dos usos del mismo slot con valores de tracking distintos).
 */
private val TranslationLabelLetterSpacing = 0.8.sp

/**
 * Panel de la traducción revelada (spec: practice-session). Fondo `accentSoft`, radio
 * `AppCornerShapes.Panel` (20dp) y etiqueta "TRADUCCIÓN" en mayúsculas sobre ella (adopt-reference-mock-ui,
 * design - decisión 2, tarea 5.1), con el enlace "Ocultar" junto a esa etiqueta, en su esquina superior
 * derecha, que vuelve a ocultar la traducción (adopt-reference-mock-ui, tarea 12.3: inverso de "Mostrar
 * traducción", mismo efecto que no haber revelado todavía). El control de escuchar ([ListenButton]) no va
 * aquí, para no recargar el panel: aparece y desaparece a la vez que él en [PhraseCardHeader].
 */
@Composable
private fun TranslationCard(target: String, onAction: (PracticeSessionAction) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_translation_card"),
        shape = AppCornerShapes.Panel,
        color = AppColors.AccentSoft,
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.l),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.s),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.practice_translation_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = TranslationLabelLetterSpacing),
                    color = AppColors.AccentStrong,
                )
                Text(
                    text = stringResource(R.string.practice_hide_translation),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.AccentStrong,
                    modifier = Modifier
                        .clickable { onAction(PracticeSessionAction.HideTranslation) }
                        .testTag("practice_hide_translation_link"),
                )
            }
            Text(
                text = target,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Indicador animado de cambio de insignia (spec: add-level-change-animation), en el sitio de
 * [DsLevelBadge] dentro de la cabecera de [PhraseCard]: la insignia de la propia frase respondida
 * transiciona ahí, sin ocultar el resto de la tarjeta (spec: new-badge-animation, design, Decisión 2).
 * Se oculta sola, pasada la duración correspondiente a su [BadgeChange.direction], sin bloquear los
 * controles de esa misma frase, que siguen presentes (solo deshabilitados por `busy`).
 */
@Composable
private fun BadgeChangeIndicator(
    badgeChange: BadgeChange,
    onAction: (PracticeSessionAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = AppTheme.motion
    LaunchedEffect(badgeChange) {
        delay(badgeChange.direction.visibleDurationMillis(motion))
        onAction(PracticeSessionAction.ConsumeBadgeChange)
    }
    DsLevelBadgeChange(
        fromLevel = badgeChange.fromLevel,
        toLevel = badgeChange.toLevel,
        emphasized = badgeChange.direction == BadgeChange.Direction.UP,
        modifier = modifier.testTag("practice_badge_change_indicator"),
    )
}

/**
 * Duración total que el indicador permanece visible antes de consumirse, acorde a los mismos tokens de
 * [Motion] con los que [DsLevelBadgeChange] resuelve su propia animación (design.md D4): más larga para
 * una subida que para una bajada.
 */
private fun BadgeChange.Direction.visibleDurationMillis(motion: Motion): Long = when (this) {
    BadgeChange.Direction.UP ->
        (motion.durationShortMillis + motion.durationLongMillis + motion.durationMediumMillis).toLong()
    BadgeChange.Direction.DOWN ->
        (motion.durationMediumMillis + motion.durationShortMillis + motion.durationMediumMillis).toLong()
}

/**
 * Insignia del icono del mensaje "Te faltan N aciertos para X" (spec: practice-session, "Aciertos para
 * el próximo nivel visibles"; design.md decisión 8, adopt-reference-mock-ui): la del nivel SIGUIENTE a
 * [level], nunca un icono genérico ni la del nivel actual (`design/mock/design-tokens.md`, "El icono...
 * es la insignia del rango X, el siguiente, no una estrella ni el rango actual").
 */
@Composable
private fun nextLevelBadgeIcon(level: Level): ImageVector {
    val nextLevel = (level.value + 1).coerceAtMost(Level.MAX_LEVEL)
    return ImageVector.vectorResource(id = nextLevelBadgeIconRes(nextLevel))
}

private const val LEVEL_BRONCE = 1
private const val LEVEL_PLATA = 2
private const val LEVEL_ORO = 3
private const val LEVEL_PLATINO = 4

/** Icono multicolor de la insignia de rango de 1 (Bronce) a 5 (Diamante), sin tinte (ADR-0010). */
private fun nextLevelBadgeIconRes(nextLevel: Int): Int = when (nextLevel) {
    LEVEL_BRONCE -> DesignSystemR.drawable.ic_rank_bronce
    LEVEL_PLATA -> DesignSystemR.drawable.ic_rank_plata
    LEVEL_ORO -> DesignSystemR.drawable.ic_rank_oro
    LEVEL_PLATINO -> DesignSystemR.drawable.ic_rank_platino
    else -> DesignSystemR.drawable.ic_rank_diamante
}
