package com.venos.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.venos.launcher.R
import com.venos.launcher.domain.model.IndexRailSizeOption
import com.venos.launcher.domain.model.IndexSideOption
import com.venos.launcher.ui.theme.LocalReducedMotion
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

@Composable
fun AlphabetIndexRail(
  letters: List<String>,
  side: IndexSideOption,
  popOutEnabled: Boolean,
  hapticsEnabled: Boolean,
  onSelectLetter: (letter: String, animateScroll: Boolean) -> Unit,
  modifier: Modifier = Modifier,
  railSize: IndexRailSizeOption = IndexRailSizeOption.STANDARD,
) {
  if (letters.isEmpty()) return

  val haptics = LocalHapticFeedback.current
  val reduceMotion = LocalReducedMotion.current
  val density = LocalDensity.current

  var clusterHeightPx by remember { mutableIntStateOf(1) }
  var activeIndex by remember { mutableIntStateOf(-1) }
  var activeFloatIndex by remember { mutableFloatStateOf(-1f) }
  var touchY by remember { mutableFloatStateOf(0f) }
  var lastActiveLetter by remember { mutableStateOf("") }

  val railWidthDp = when (railSize) {
    IndexRailSizeOption.COMPACT -> 30.dp
    IndexRailSizeOption.STANDARD -> 36.dp
    IndexRailSizeOption.COMFORTABLE -> 42.dp
  }
  val itemWidthDp = when (railSize) {
    IndexRailSizeOption.COMPACT -> 26.dp
    IndexRailSizeOption.STANDARD -> 32.dp
    IndexRailSizeOption.COMFORTABLE -> 38.dp
  }
  val targetCoverage = when (railSize) {
    IndexRailSizeOption.COMPACT -> 0.62f
    IndexRailSizeOption.STANDARD -> 0.70f
    IndexRailSizeOption.COMFORTABLE -> 0.78f
  }
  val maxSlotHeightDp = when (railSize) {
    IndexRailSizeOption.COMPACT -> 30.dp
    IndexRailSizeOption.STANDARD -> 36.dp
    IndexRailSizeOption.COMFORTABLE -> 40.dp
  }
  val minSlotHeightDp = 15.dp
  val bubbleDp = when (railSize) {
    IndexRailSizeOption.COMPACT -> 46.dp
    IndexRailSizeOption.STANDARD -> 54.dp
    IndexRailSizeOption.COMFORTABLE -> 62.dp
  }
  val maxCurveDp = when {
    !popOutEnabled -> 0f
    reduceMotion -> 12f
    railSize == IndexRailSizeOption.COMPACT -> 36f
    railSize == IndexRailSizeOption.STANDARD -> 44f
    else -> 50f
  }

  val cd = stringResource(R.string.cd_alphabet_index)
  val isRightSide = side == IndexSideOption.RIGHT
  val bubbleSizePx = with(density) { bubbleDp.roundToPx() }
  val bubbleHorizontalOffsetPx = with(density) {
    val gap = (railWidthDp.value + maxCurveDp + 10f).dp
    if (isRightSide) -gap.roundToPx() else gap.roundToPx()
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxHeight()
      .width(railWidthDp)
      .padding(vertical = 16.dp),
    contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    val containerMaxHeight = maxHeight
    val activeLetter = letters.getOrNull(activeIndex)
    if (activeLetter != null) {
      lastActiveLetter = activeLetter
    }

    Box(
      contentAlignment = if (isRightSide) Alignment.CenterEnd else Alignment.CenterStart,
      modifier = Modifier
        .width(railWidthDp)
        .wrapContentHeight(),
    ) {
      // Floating pop-out bubble positioned right past the apex of the curved wave
      val targetBubbleY = (touchY.roundToInt() - bubbleSizePx / 2)
        .coerceIn(-bubbleSizePx / 3, (clusterHeightPx - bubbleSizePx * 2 / 3).coerceAtLeast(0))
      val animatedBubbleY by animateIntAsState(
        targetValue = targetBubbleY,
        animationSpec = if (reduceMotion) {
          spring(stiffness = Spring.StiffnessHigh)
        } else {
          spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        },
        label = "bubble_y",
      )

      AnimatedVisibility(
        visible = popOutEnabled && activeLetter != null,
        enter = if (reduceMotion) fadeIn() else fadeIn() + scaleIn(initialScale = 0.78f),
        exit = if (reduceMotion) fadeOut() else fadeOut() + scaleOut(targetScale = 0.78f),
        modifier = Modifier
          .align(if (isRightSide) Alignment.TopEnd else Alignment.TopStart)
          .offset { IntOffset(bubbleHorizontalOffsetPx, animatedBubbleY) },
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          tonalElevation = 6.dp,
          shadowElevation = 6.dp,
          modifier = Modifier
            .size(bubbleDp)
            .testTag("alphabet_scrub_indicator"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = activeLetter ?: lastActiveLetter,
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      // Vertical rail with comfortable spacing covering ~70% of the available height
      val targetClusterHeight = containerMaxHeight * targetCoverage
      val itemHeight = (targetClusterHeight / letters.size.coerceAtLeast(1))
        .coerceIn(minSlotHeightDp, maxSlotHeightDp)
        .coerceAtMost(containerMaxHeight / letters.size.coerceAtLeast(1))

      Column(
        modifier = Modifier
          .width(railWidthDp)
          .wrapContentHeight()
          .onSizeChanged { clusterHeightPx = it.height.coerceAtLeast(1) }
          .semantics { contentDescription = cd }
          .testTag("alphabet_index_rail")
          .pointerInput(letters, hapticsEnabled) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull()
                when {
                  event.type == PointerEventType.Exit || event.type == PointerEventType.Release -> {
                    activeIndex = -1
                    activeFloatIndex = -1f
                  }

                  change != null && (change.pressed ||
                    event.type == PointerEventType.Enter ||
                    event.type == PointerEventType.Move) -> {
                    val clampedY = change.position.y.coerceIn(0f, clusterHeightPx.toFloat())
                    val floatIdx = ((clampedY / clusterHeightPx.toFloat()) * letters.size - 0.5f)
                      .coerceIn(0f, (letters.lastIndex).coerceAtLeast(0).toFloat())
                    val nearestIdx = floatIdx.roundToInt().coerceIn(0, letters.lastIndex)

                    touchY = clampedY
                    activeFloatIndex = floatIdx

                    if (change.pressed) {
                      if (nearestIdx != activeIndex) {
                        activeIndex = nearestIdx
                        if (hapticsEnabled) {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelectLetter(letters[nearestIdx], event.type == PointerEventType.Press)
                      }
                      if (event.type != PointerEventType.Press) {
                        change.consume()
                      }
                    } else {
                      // Hovering with mouse/stylus: curve & pop-out bubble follow smoothly without forcing scroll
                      activeIndex = nearestIdx
                    }
                  }
                }
              }
            }
          },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
      ) {
        val inwardDirection = if (isRightSide) -1f else 1f
        val sigma = 2.9f

        letters.forEachIndexed { index, letter ->
          val waveFactor = if (activeFloatIndex >= 0f) {
            val dist = abs(index - activeFloatIndex)
            if (dist <= 8.5f) exp(-(dist * dist) / (2f * sigma * sigma)) else 0f
          } else {
            0f
          }

          val targetScale = when {
            reduceMotion -> 1f
            waveFactor > 0.01f -> 1f + 0.34f * waveFactor
            else -> 1f
          }
          val targetOffsetDp = if (maxCurveDp > 0f) {
            maxCurveDp * waveFactor * inwardDirection
          } else {
            0f
          }

          val scale by animateFloatAsState(
            targetValue = targetScale,
            animationSpec = if (reduceMotion) {
              spring(stiffness = Spring.StiffnessHigh)
            } else {
              spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "letter_scale_$index",
          )
          val offsetX by animateFloatAsState(
            targetValue = with(density) { targetOffsetDp.dp.toPx() },
            animationSpec = if (reduceMotion) {
              spring(stiffness = Spring.StiffnessHigh)
            } else {
              spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "letter_offset_$index",
          )

          val isActive = index == activeIndex

          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(width = itemWidthDp, height = itemHeight)
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX
              }
              .clip(CircleShape)
              .semantics {
                onClick(label = letter) {
                  if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                  onSelectLetter(letter, true)
                  true
                }
              },
          ) {
            Text(
              text = letter,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = when {
                isActive -> FontWeight.Bold
                waveFactor > 0.35f -> FontWeight.SemiBold
                else -> FontWeight.Medium
              },
              color = if (isActive) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                  alpha = (0.82f + 0.18f * waveFactor).coerceIn(0f, 1f),
                )
              },
            )
          }
        }
      }
    }
  }
}
