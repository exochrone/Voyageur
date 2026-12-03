package com.jb.voyageur.core.ui.composable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jb.voyageur.core.ui.theme.NotoSerif
import com.jb.voyageur.core.ui.theme.VoyageurColors
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun CompetenceRow(
    nom: String,
    niveauActuel: Int,
    niveauBase: Int,
    coutCumule: Int,
    borneInf: Int,
    borneSup: Int,
    onNiveauChange: (Int) -> Unit,
    onAideRequise: () -> Unit,
    onDragEnd: () -> Unit = {},
    onAtBorneChange: (Boolean) -> Unit = {},
    isForceRed: Boolean = false,
    isVerrouille: Boolean = false,
    isCustom: Boolean = false,
    onVerrouilleClick: () -> Unit = {},
    onCustomNameClick: () -> Unit = {},
    niveauArchetypeAtteint: Boolean = false,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var isDragging by remember { mutableStateOf(false) }
    var atBorne by remember { mutableStateOf(false) }

    LaunchedEffect(atBorne) {
        if (isDragging) onAtBorneChange(atBorne)
    }

    var showSaisieDialog by remember { mutableStateOf(false) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val dragThresholdPx = with(LocalDensity.current) { 20.dp.toPx() }

    val currentValeur by rememberUpdatedState(niveauActuel)
    val currentBorneInf by rememberUpdatedState(borneInf)
    val currentBorneSup by rememberUpdatedState(borneSup)
    val currentOnNiveauChange by rememberUpdatedState(onNiveauChange)
    val currentOnAideRequise by rememberUpdatedState(onAideRequise)
    val currentOnAtBorneChange by rememberUpdatedState(onAtBorneChange)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.4f else 1f,
        label = "valeurScale"
    )

    val signe = when { niveauActuel > 0 -> "+"; niveauActuel < 0 -> "-"; else -> "" }
    val nombre = kotlin.math.abs(niveauActuel).toString() + if (niveauArchetypeAtteint) "*" else ""
    val couleurNiveau = when {
        isVerrouille -> Color.DarkGray
        atBorne || isForceRed -> Color.Red
        niveauActuel == niveauBase -> Color.Black
        else -> VoyageurColors.ValeurCaracteristique
    }

    Row(
        modifier = modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Marge gauche 10%
        Spacer(Modifier.weight(0.10f))

        // Libellé 50% — drag + tap aide
        Text(
            text = nom,
            fontFamily = NotoSerif,
            fontSize = 16.sp,
            fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Normal,
            color = VoyageurColors.NomCaracteristique,
            modifier = Modifier
                .weight(0.50f)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTime = System.currentTimeMillis()
                            dragAccumulator = 0f
                            var longPressTriggered = false
                            var pointer = down

                            while (true) {
                                val elapsed = System.currentTimeMillis() - downTime
                                val event = withTimeoutOrNull((200 - elapsed).coerceAtLeast(0)) {
                                    awaitPointerEvent()
                                }

                                if (event == null) {
                                    if (pointer.pressed) {
                                        if (isVerrouille) {
                                            onVerrouilleClick()
                                            break
                                        }
                                        longPressTriggered = true
                                        isDragging = true
                                        view.performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
                                        if (currentValeur == currentBorneSup || currentValeur == currentBorneInf) {
                                            atBorne = true
                                        }
                                    }
                                    break
                                }

                                pointer = event.changes.firstOrNull() ?: break

                                if (!pointer.pressed) {
                                    if (System.currentTimeMillis() - downTime < 200) {
                                        if (isVerrouille) onVerrouilleClick()
                                        else if (isCustom) onCustomNameClick()
                                        else currentOnAideRequise()
                                    }
                                    break
                                }

                                val drag = pointer.position - pointer.previousPosition
                                if (drag.getDistance() > 8.dp.toPx()) break
                            }

                            if (longPressTriggered) {
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) break
                                        change.consume()

                                        val dragAmount = change.previousPosition.y - change.position.y
                                        dragAccumulator += dragAmount
                                        val increments = (dragAccumulator / dragThresholdPx).toInt()

                                        if (increments != 0) {
                                            val nouveau = (currentValeur + increments)
                                                .coerceIn(currentBorneInf, currentBorneSup)
                                            if (nouveau != currentValeur) {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                currentOnNiveauChange(nouveau)
                                                atBorne = false
                                            } else {
                                                view.performHapticFeedback(HapticFeedbackConstants.REJECT)
                                                atBorne = true
                                            }
                                            dragAccumulator -= increments * dragThresholdPx
                                        }
                                    }
                                } finally {
                                    isDragging = false
                                    atBorne = false
                                    currentOnAtBorneChange(false)
                                    currentOnDragEnd()
                                }
                            }
                        }
                    }
                }
        )

        // Score 15% — tap pour saisie manuelle
        Box(modifier = Modifier.weight(0.15f), contentAlignment = Alignment.CenterStart) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .wrapContentWidth()
                    .graphicsLayer(scaleX = scale, scaleY = scale)
                    .clickable { if (isVerrouille) onVerrouilleClick() else showSaisieDialog = true }
            ) {
                Text(
                    text = signe,
                    modifier = Modifier.width(12.dp),
                    textAlign = TextAlign.Center,
                    fontFamily = NotoSerif,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = couleurNiveau
                )
                Text(
                    text = nombre,
                    textAlign = TextAlign.Start,
                    fontFamily = NotoSerif,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = couleurNiveau
                )
            }
        }

        // Points dépensés 15%
        Text(
            text = if (coutCumule > 0) "$coutCumule" else "",
            fontFamily = NotoSerif,
            fontSize = 10.sp,
            color = Color(0xFF808080),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.15f)
        )

        // Marge droite 10%
        Spacer(Modifier.weight(0.10f))
    }

    if (showSaisieDialog) {
        SaisieNumerique(
            titre = nom,
            valeurInitiale = niveauActuel,
            min = borneInf,
            max = borneSup,
            autoriserSigne = true,
            onValider = { onNiveauChange(it); showSaisieDialog = false },
            onDismiss = { showSaisieDialog = false }
        )
    }
}
