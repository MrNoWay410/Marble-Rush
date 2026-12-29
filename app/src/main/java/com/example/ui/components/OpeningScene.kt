package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TurboLime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Opening studio splash scene: "A NoWayGaming410 Production."
 * Features an animated marble streak across a dark stadium void and tap-to-skip support.
 */
@Composable
fun OpeningScene(
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val streakProgress = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }
  val titleScale = remember { Animatable(0.86f) }
  val lineWidthProgress = remember { Animatable(0f) }
  val screenAlpha = remember { Animatable(1f) }
  val finishedRef = remember { booleanArrayOf(false) }
  val finishOnce: () -> Unit = {
    if (!finishedRef[0]) {
      finishedRef[0] = true
      onFinished()
    }
  }

  LaunchedEffect(Unit) {
    launch {
      streakProgress.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
    }
    delay(220L)
    launch {
      titleAlpha.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }
    launch {
      titleScale.animateTo(1f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
    }
    delay(320L)
    launch {
      lineWidthProgress.animateTo(1f, tween(durationMillis = 650, easing = LinearEasing))
    }
    delay(1550L)
    screenAlpha.animateTo(0f, tween(durationMillis = 420))
    finishOnce()
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .graphicsLayer { alpha = screenAlpha.value }
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF060A13), ArenaVoid, Color(0xFF0C1528))
        )
      )
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = finishOnce,
      )
      .testTag("opening_scene"),
    contentAlignment = Alignment.Center,
  ) {
    // Animated gleaming marble streak zooming across behind the title
    Canvas(modifier = Modifier.fillMaxSize()) {
      val p = streakProgress.value
      val startX = -size.width * 0.15f
      val endX = size.width * 1.15f
      val cx = startX + (endX - startX) * p
      val cy = size.height * 0.5f - (p - 0.5f) * size.height * 0.18f

      // Subtle track rails
      drawLine(
        color = ElectricCyan.copy(alpha = 0.08f),
        start = Offset(0f, size.height * 0.58f),
        end = Offset(size.width, size.height * 0.40f),
        strokeWidth = 3f,
      )
      drawLine(
        color = GoldAccent.copy(alpha = 0.07f),
        start = Offset(0f, size.height * 0.62f),
        end = Offset(size.width, size.height * 0.44f),
        strokeWidth = 2f,
      )

      if (p in 0.02f..0.98f) {
        val tailX = (cx - size.width * 0.36f).coerceAtLeast(-80f)
        val tailY = cy + size.height * 0.065f
        drawLine(
          brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.55f), GoldBright),
            start = Offset(tailX, tailY),
            end = Offset(cx, cy),
          ),
          start = Offset(tailX, tailY),
          end = Offset(cx, cy),
          strokeWidth = 20f,
          cap = StrokeCap.Round,
        )
        drawCircle(
          color = TurboLime.copy(alpha = 0.32f),
          radius = 52f,
          center = Offset(cx, cy),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color.White, ElectricCyan, Color(0xFF0E3E8C)),
            center = Offset(cx - 6f, cy - 6f),
            radius = 28f,
          ),
          radius = 22f,
          center = Offset(cx, cy),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .padding(horizontal = 28.dp)
        .graphicsLayer {
          scaleX = titleScale.value
          scaleY = titleScale.value
          alpha = titleAlpha.value
        },
    ) {
      Text(
        text = stringResource(R.string.opening_presents),
        style = MaterialTheme.typography.headlineMedium.copy(
          color = TextPrimary,
          fontSize = 26.sp,
          lineHeight = 32.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.2.sp,
        ),
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(14.dp))
      Box(
        modifier = Modifier
          .width(180.dp)
          .height(3.dp)
          .graphicsLayer { scaleX = lineWidthProgress.value }
          .clip(RoundedCornerShape(2.dp))
          .background(
            Brush.horizontalGradient(
              colors = listOf(ElectricCyan, GoldBright, TurboLime)
            )
          ),
      )
      Spacer(Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.app_name).uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(
          color = GoldAccent,
          letterSpacing = 3.5.sp,
          fontSize = 13.sp,
        ),
      )
    }

    Text(
      text = stringResource(R.string.tap_to_skip),
      style = MaterialTheme.typography.labelSmall.copy(
        color = TextMuted.copy(alpha = 0.72f),
        letterSpacing = 1.5.sp,
      ),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 44.dp),
    )
  }
}
