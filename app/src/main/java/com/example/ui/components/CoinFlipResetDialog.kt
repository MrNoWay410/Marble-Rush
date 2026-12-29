package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BANKROLL_RESET_COOLDOWN_MS
import com.example.game.RESET_COIN_HIGH
import com.example.game.RESET_COIN_LOW
import com.example.ui.theme.ArenaElevated
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WinEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

fun formatResetCooldown(remainingMs: Long): String {
  val totalSec = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
  val mins = totalSec / 60L
  val secs = totalSec % 60L
  return "%02d:%02d".format(mins, secs)
}

@Composable
fun CoinFlipResetDialog(
  lastResetMs: Long,
  onFlipRequested: () -> Int?,
  onDismiss: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current.density
  val rotationY = remember { Animatable(0f) }

  var isFlipping by remember { mutableStateOf(false) }
  var awardedCoins by remember { mutableStateOf<Int?>(null) }
  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

  // Live 1-second tick for cooldown display
  LaunchedEffect(lastResetMs, awardedCoins) {
    while (true) {
      nowMs = System.currentTimeMillis()
      val remaining = (lastResetMs + BANKROLL_RESET_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
      if (remaining <= 0L) break
      delay(1000L)
    }
  }

  val remainingMs = (lastResetMs + BANKROLL_RESET_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
  val onCooldown = remainingMs > 0L && awardedCoins == null && !isFlipping
  val cooldownProgress = (1f - remainingMs.toFloat() / BANKROLL_RESET_COOLDOWN_MS.toFloat()).coerceIn(0f, 1f)

  // Determine which face of the spinning 3D coin is currently facing the camera
  val normalizedAngle = abs(rotationY.value % 360f)
  val showingBackFace = normalizedAngle in 90f..270f
  val faceValue = when {
    awardedCoins == RESET_COIN_LOW && !isFlipping -> RESET_COIN_LOW
    awardedCoins == RESET_COIN_HIGH && !isFlipping -> RESET_COIN_HIGH
    showingBackFace -> RESET_COIN_LOW
    else -> RESET_COIN_HIGH
  }
  val faceColor = if (faceValue == RESET_COIN_HIGH) GoldBright else ElectricCyan
  val faceSubColor = if (faceValue == RESET_COIN_HIGH) Color(0xFF9E5A00) else Color(0xFF0E4D78)
  val faceLabel = if (faceValue == RESET_COIN_HIGH) "HEADS" else "TAILS"

  AlertDialog(
    onDismissRequest = { if (!isFlipping) onDismiss() },
    containerColor = ArenaSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    shape = RoundedCornerShape(26.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = if (onCooldown) Icons.Rounded.Timer else Icons.Rounded.Casino,
          contentDescription = null,
          tint = if (onCooldown) ElectricCyan else GoldBright,
        )
        Text(
          text = stringResource(
            if (onCooldown) R.string.coin_flip_cooldown_title else R.string.coin_flip_title
          ),
          style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("coin_flip_reset_dialog"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 3D Animated Coin
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(116.dp)
            .graphicsLayer {
              this.rotationY = rotationY.value
              cameraDistance = 12f * density
            }
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.9f), faceColor, faceSubColor)
              )
            )
            .border(4.dp, Color.White.copy(alpha = 0.72f), CircleShape),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
              // Counter-mirror text when the back face is visible so numbers always read forward
              if (showingBackFace) {
                scaleX = -1f
              }
            },
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = null,
              tint = ArenaVoid,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "$faceValue",
              style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                color = ArenaVoid,
                fontSize = 26.sp,
              ),
            )
            Text(
              text = faceLabel,
              style = MaterialTheme.typography.labelSmall.copy(
                color = ArenaVoid.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
              ),
            )
          }
        }

        when {
          awardedCoins != null && !isFlipping -> {
            val wonHigh = awardedCoins == RESET_COIN_HIGH
            Surface(
              color = (if (wonHigh) WinEmerald else ElectricCyan).copy(alpha = 0.16f),
              border = BorderStroke(1.2.dp, (if (wonHigh) WinEmerald else ElectricCyan).copy(alpha = 0.6f)),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("coin_flip_result_banner"),
            ) {
              Text(
                text = stringResource(
                  if (wonHigh) R.string.coin_flip_result_high else R.string.coin_flip_result_low
                ),
                style = MaterialTheme.typography.titleMedium.copy(
                  color = if (wonHigh) WinEmerald else ElectricCyan,
                  fontWeight = FontWeight.Bold,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          }

          onCooldown -> {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.coin_flip_cooldown_desc),
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                textAlign = TextAlign.Center,
              )
              Text(
                text = formatResetCooldown(remainingMs),
                style = MaterialTheme.typography.headlineMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = GoldBright,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.testTag("coin_flip_cooldown_timer"),
              )
              LinearProgressIndicator(
                progress = { cooldownProgress },
                color = GoldAccent,
                trackColor = ArenaElevated,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(4.dp)),
              )
              Text(
                text = "Next flip available in ${formatResetCooldown(remainingMs)}",
                style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
              )
            }
          }

          isFlipping -> {
            Text(
              text = stringResource(R.string.coin_flip_flipping),
              style = MaterialTheme.typography.titleMedium.copy(
                color = GoldBright,
                fontWeight = FontWeight.Bold,
              ),
              textAlign = TextAlign.Center,
            )
          }

          else -> {
            Text(
              text = stringResource(R.string.coin_flip_desc),
              style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    },
    dismissButton = {
      if (awardedCoins == null && !isFlipping) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("coin_flip_cancel_button"),
        ) {
          Text(
            text = stringResource(R.string.cancel),
            style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary),
          )
        }
      }
    },
    confirmButton = {
      when {
        awardedCoins != null && !isFlipping -> {
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("coin_flip_done_button"),
          ) {
            Text(
              text = stringResource(R.string.coin_flip_done),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
        onCooldown -> {
          Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = ArenaElevated, contentColor = TextPrimary),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            modifier = Modifier.testTag("coin_flip_ok_button"),
          ) {
            Text(
              text = stringResource(R.string.coin_flip_done),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
        else -> {
          Button(
            onClick = {
              if (isFlipping) return@Button
              val result = onFlipRequested()
              if (result != null) {
                isFlipping = true
                scope.launch {
                  // Land on 0deg (HEADS / 500) or 180deg (TAILS / 100) after 5 dramatic spins
                  val targetAngle = if (result == RESET_COIN_HIGH) 1800f else 1980f
                  rotationY.snapTo(0f)
                  rotationY.animateTo(
                    targetValue = targetAngle,
                    animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                  )
                  awardedCoins = result
                  isFlipping = false
                }
              }
            },
            enabled = !isFlipping,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("coin_flip_submit_button"),
          ) {
            Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(if (isFlipping) R.string.coin_flip_flipping else R.string.coin_flip_action),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    },
  )
}
