package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.game.BoostPad
import com.example.game.ConfettiPiece
import com.example.game.FINISH_LINE_Y
import com.example.game.GameUiState
import com.example.game.HazardBomb
import com.example.game.MarbleState
import com.example.game.Peg
import com.example.game.RacePhase
import com.example.game.START_LINE_Y
import com.example.game.SpinningWheel
import com.example.game.TRACK_WORLD_LENGTH
import com.example.game.TRACK_WORLD_WIDTH
import com.example.game.TrackBarrier
import com.example.game.TrapType
import com.example.game.TrapZone
import com.example.ui.theme.BombAmber
import com.example.ui.theme.BombCrimson
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ShiftViolet
import com.example.ui.theme.TrackBedDark
import com.example.ui.theme.TrackBedMid
import com.example.ui.theme.TrackRailSilver
import com.example.ui.theme.TurboLime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun TrackCanvas(
  state: GameUiState,
  onMarbleTapped: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  val numberStyle = remember {
    TextStyle(
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 11.sp,
      color = Color.White,
    )
  }
  val calloutStyle = remember {
    TextStyle(
      fontFamily = ChakraPetchFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 16.sp,
      color = Color.White,
    )
  }
  val labelStyle = remember {
    TextStyle(
      fontFamily = ChakraPetchFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      color = GoldBright,
      letterSpacing = 2.sp,
    )
  }
  val cachedNumberLayouts = remember(textMeasurer) {
    (1..10).associateWith { id ->
      val textColor = if (id == 10 || id == 3 || id == 9) Color(0xFF0A101D) else Color.White
      textMeasurer.measure(
        text = id.toString(),
        style = numberStyle.copy(fontSize = 18.sp, color = textColor),
      )
    }
  }
  val startGateLayout = remember(textMeasurer) {
    textMeasurer.measure("START GATE", labelStyle)
  }
  val plus50Layout = remember(textMeasurer) {
    textMeasurer.measure(
      "+50",
      TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        color = Color(0xFF0A101D),
      ),
    )
  }

  val tapModifier = if (state.phase == RacePhase.BETTING) {
    Modifier.pointerInput(state.marbles, state.cameraY) {
      detectTapGestures { offset ->
        val railReserve = 34f
        val availWidth = (size.width - railReserve).coerceAtLeast(100f)
        val scale = availWidth / TRACK_WORLD_WIDTH
        val worldX = offset.x / scale
        val worldY = offset.y / scale + state.cameraY
        val hit = state.marbles.minByOrNull { hypot(it.x - worldX, it.y - worldY) }
        if (hit != null && hypot(hit.x - worldX, hit.y - worldY) < hit.radius * 2.5f) {
          onMarbleTapped(hit.profile.id)
        }
      }
    }
  } else {
    Modifier
  }

  Canvas(modifier = modifier.fillMaxSize().clipToBounds().then(tapModifier)) {
    val track = state.track ?: return@Canvas
    val railReservePx = 32f
    val trackViewWidth = (size.width - railReservePx).coerceAtLeast(120f)
    val scale = trackViewWidth / TRACK_WORLD_WIDTH
    val camY = state.cameraY
    val visibleWorldHeight = size.height / scale
    val minVisY = camY - 120f
    val maxVisY = camY + visibleWorldHeight + 120f

    // Track world layer with camera shake
    withTransform({
      translate(left = state.shakeOffsetX, top = state.shakeOffsetY)
      scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
      translate(left = 0f, top = -camY)
    }) {
      // 1. Sleek track bed with subtle translucent depth so stadium backdrop peeks through edges
      drawRect(
        brush = Brush.horizontalGradient(
          colors = listOf(
            track.layoutType.railGlowColor.copy(alpha = 0.25f),
            TrackBedDark.copy(alpha = 0.88f),
            TrackBedMid.copy(alpha = 0.90f),
            TrackBedDark.copy(alpha = 0.88f),
            track.layoutType.railGlowColor.copy(alpha = 0.25f),
          ),
          startX = 0f,
          endX = TRACK_WORLD_WIDTH,
        ),
        topLeft = Offset(0f, camY - 80f),
        size = Size(TRACK_WORLD_WIDTH, visibleWorldHeight + 160f),
      )

      // 2. Subtle lane guidelines & animated speed chevrons
      val laneCount = 10
      val laneStart = 48f
      val laneSpan = TRACK_WORLD_WIDTH - 96f
      val laneW = laneSpan / laneCount
      for (i in 1 until laneCount) {
        val lx = laneStart + i * laneW
        drawLine(
          color = Color.White.copy(alpha = 0.055f),
          start = Offset(lx, camY - 60f),
          end = Offset(lx, camY + visibleWorldHeight + 60f),
          strokeWidth = 2f,
        )
      }

      // Distance tick stripes every 260 world units
      val stripeSpacing = 260f
      val firstStripe = ((minVisY / stripeSpacing).toInt() * stripeSpacing).coerceAtLeast(START_LINE_Y)
      var sy = firstStripe
      while (sy <= maxVisY && sy <= FINISH_LINE_Y) {
        drawLine(
          color = track.layoutType.accentColor.copy(alpha = 0.09f),
          start = Offset(48f, sy),
          end = Offset(TRACK_WORLD_WIDTH - 48f, sy),
          strokeWidth = 3f,
        )
        // Center subtle downward chevron marker
        val chevron = Path().apply {
          moveTo(TRACK_WORLD_WIDTH * 0.5f - 45f, sy - 24f)
          lineTo(TRACK_WORLD_WIDTH * 0.5f, sy + 6f)
          lineTo(TRACK_WORLD_WIDTH * 0.5f + 45f, sy - 24f)
        }
        drawPath(
          path = chevron,
          color = track.layoutType.accentColor.copy(alpha = 0.14f),
          style = Stroke(width = 6f, cap = StrokeCap.Round),
        )
        sy += stripeSpacing
      }

      // 3. Glowing brushed-silver outer side rails (double bloom in High/Ultra)
      if (state.graphicsQuality.extraBloom) {
        drawLine(
          color = track.layoutType.railGlowColor.copy(alpha = 0.28f),
          start = Offset(28f, camY - 60f),
          end = Offset(28f, camY + visibleWorldHeight + 60f),
          strokeWidth = 64f,
        )
        drawLine(
          color = track.layoutType.railGlowColor.copy(alpha = 0.28f),
          start = Offset(TRACK_WORLD_WIDTH - 28f, camY - 60f),
          end = Offset(TRACK_WORLD_WIDTH - 28f, camY + visibleWorldHeight + 60f),
          strokeWidth = 64f,
        )
      }
      drawLine(
        color = track.layoutType.railGlowColor.copy(alpha = 0.55f),
        start = Offset(34f, camY - 60f),
        end = Offset(34f, camY + visibleWorldHeight + 60f),
        strokeWidth = 34f,
      )
      drawLine(
        color = TrackRailSilver.copy(alpha = 0.85f),
        start = Offset(44f, camY - 60f),
        end = Offset(44f, camY + visibleWorldHeight + 60f),
        strokeWidth = 10f,
      )
      drawLine(
        color = track.layoutType.railGlowColor.copy(alpha = 0.55f),
        start = Offset(TRACK_WORLD_WIDTH - 34f, camY - 60f),
        end = Offset(TRACK_WORLD_WIDTH - 34f, camY + visibleWorldHeight + 60f),
        strokeWidth = 34f,
      )
      drawLine(
        color = TrackRailSilver.copy(alpha = 0.85f),
        start = Offset(TRACK_WORLD_WIDTH - 44f, camY - 60f),
        end = Offset(TRACK_WORLD_WIDTH - 44f, camY + visibleWorldHeight + 60f),
        strokeWidth = 10f,
      )

      // 4. Starting gate laser bar (opens dramatically on GO!)
      if (START_LINE_Y in minVisY..maxVisY) {
        val gateGap = state.gateOpenProgress * (TRACK_WORLD_WIDTH * 0.5f - 60f)
        val midX = TRACK_WORLD_WIDTH * 0.5f
        // Start zone strip
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(GoldAccent.copy(alpha = 0.18f), Color.Transparent),
            startY = START_LINE_Y - 120f,
            endY = START_LINE_Y,
          ),
          topLeft = Offset(48f, START_LINE_Y - 120f),
          size = Size(TRACK_WORLD_WIDTH - 96f, 120f),
        )
        // Left & right sliding gate bars
        drawLine(
          color = GoldAccent.copy(alpha = 0.45f),
          start = Offset(48f, START_LINE_Y),
          end = Offset((midX - gateGap).coerceAtLeast(48f), START_LINE_Y),
          strokeWidth = 24f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = GoldBright,
          start = Offset(48f, START_LINE_Y),
          end = Offset((midX - gateGap).coerceAtLeast(48f), START_LINE_Y),
          strokeWidth = 8f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = GoldAccent.copy(alpha = 0.45f),
          start = Offset((midX + gateGap).coerceAtMost(TRACK_WORLD_WIDTH - 48f), START_LINE_Y),
          end = Offset(TRACK_WORLD_WIDTH - 48f, START_LINE_Y),
          strokeWidth = 24f,
          cap = StrokeCap.Round,
        )
        drawLine(
          color = GoldBright,
          start = Offset((midX + gateGap).coerceAtMost(TRACK_WORLD_WIDTH - 48f), START_LINE_Y),
          end = Offset(TRACK_WORLD_WIDTH - 48f, START_LINE_Y),
          strokeWidth = 8f,
          cap = StrokeCap.Round,
        )
      }

      // 5. Checkered Finish Laser Line!
      if (FINISH_LINE_Y in minVisY..maxVisY) {
        val sqW = 42f
        val cols = ((TRACK_WORLD_WIDTH - 96f) / sqW).toInt()
        for (r in 0..1) {
          for (c in 0 until cols) {
            val isWhite = (r + c) % 2 == 0
            drawRect(
              color = if (isWhite) Color.White.copy(alpha = 0.92f) else Color(0xFF0A101D),
              topLeft = Offset(48f + c * sqW, FINISH_LINE_Y + r * 24f),
              size = Size(sqW, 24f),
            )
          }
        }
        drawLine(
          color = GoldBright,
          start = Offset(48f, FINISH_LINE_Y),
          end = Offset(TRACK_WORLD_WIDTH - 48f, FINISH_LINE_Y),
          strokeWidth = 6f,
        )
        // Glow halo below finish
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(GoldAccent.copy(alpha = 0.32f), Color.Transparent),
            startY = FINISH_LINE_Y + 48f,
            endY = FINISH_LINE_Y + 210f,
          ),
          topLeft = Offset(48f, FINISH_LINE_Y + 48f),
          size = Size(TRACK_WORLD_WIDTH - 96f, 162f),
        )
      }

      // 6. Speed Boost Pads (animated glowing chevrons)
      for (pad in track.boostPads) {
        if (pad.y in minVisY..maxVisY) {
          drawBoostPad(pad, state.timeSeconds, extraBloom = state.graphicsQuality.extraBloom)
        }
      }

      // 6b. Trap Zones (slow vortex fields, kinetic snap traps, shift portals, oil slicks, and +50 coin pickups)
      for (trap in track.traps) {
        if (!trap.consumed && trap.y + trap.radius >= minVisY && trap.y - trap.radius <= maxVisY) {
          drawTrap(
            trap = trap,
            time = state.timeSeconds,
            extraBloom = state.graphicsQuality.extraBloom,
            plus50Layout = plus50Layout,
          )
        }
      }

      // 7. Track Barriers / Chicanes
      for (bar in track.barriers) {
        val maxB = maxOf(bar.y1, bar.y2)
        val minB = minOf(bar.y1, bar.y2)
        if (maxB >= minVisY && minB <= maxVisY) {
          drawBarrier(bar, track.layoutType.accentColor)
        }
      }

      // 7b. Rotating Spinning Wheels
      for (wheel in track.spinningWheels) {
        if (wheel.y + wheel.radius >= minVisY && wheel.y - wheel.radius <= maxVisY) {
          drawSpinningWheel(wheel, track.layoutType.accentColor, extraBloom = state.graphicsQuality.extraBloom)
        }
      }

      // 8. Metallic Bumper Pegs
      for (peg in track.pegs) {
        if (peg.y in minVisY..maxVisY) {
          drawPeg(peg, track.layoutType.accentColor)
        }
      }

      // 9. Hazard Bombs (pulsing warning mines)
      for (bomb in track.bombs) {
        if (bomb.y in minVisY..maxVisY) {
          drawBomb(bomb, state.timeSeconds)
        }
      }

      // 10. Shockwaves
      for (sw in state.shockwaves) {
        if (sw.y in minVisY..maxVisY) {
          val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
          drawCircle(
            color = sw.color.copy(alpha = alpha * 0.85f),
            radius = sw.radius,
            center = Offset(sw.x, sw.y),
            style = Stroke(width = 10f * alpha + 2f),
          )
        }
      }

      // 11. Marble Comet Trails
      for (m in state.marbles) {
        if (m.trail.size >= 2) {
          for (i in 0 until m.trail.lastIndex) {
            val a = m.trail[i]
            val b = m.trail[i + 1]
            val frac = 1f - (i.toFloat() / m.trail.size)
            val trailColor = if (a.isBoosted) TurboLime else m.profile.primaryColor
            drawLine(
              color = trailColor.copy(alpha = frac * (if (a.isBoosted) 0.72f else 0.36f)),
              start = Offset(a.x, a.y),
              end = Offset(b.x, b.y),
              strokeWidth = m.radius * (if (a.isBoosted) 1.35f else 0.9f) * frac,
              cap = StrokeCap.Round,
            )
          }
        }
      }

      // 12. The 10 Glossy 3D Marbles!
      val targetId = state.activeBet?.marbleId ?: state.selectedMarbleId
      val winnerId = state.lastResult?.winnerMarbleId
      // Draw eliminated marbles underneath, selected/winner marbles on top
      val drawOrder = state.marbles.sortedBy {
        when {
          it.profile.id == targetId || it.profile.id == winnerId -> 2
          it.eliminated -> 0
          else -> 1
        }
      }
      for (m in drawOrder) {
        if (m.y in minVisY..maxVisY) {
          val isTarget = m.profile.id == targetId
          val isWinner = m.profile.id == winnerId
          drawMarble(
            marble = m,
            isSelectedTarget = isTarget,
            isWinner = isWinner,
            timeSeconds = state.timeSeconds,
            numLayout = cachedNumberLayouts[m.profile.id],
          )
        }
      }

      // 13. Spark / Explosion Particles
      for (p in state.particles) {
        if (p.y in minVisY..maxVisY) {
          val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
          drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = p.size * (0.4f + 0.6f * alpha),
            center = Offset(p.x, p.y),
          )
        }
      }

      // 14. Floating Callouts (BOOST!, BOOM!)
      for (c in state.callouts) {
        if (c.y in minVisY..maxVisY) {
          val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
          val measured = textMeasurer.measure(
            text = c.text,
            style = calloutStyle.copy(fontSize = 24.sp, color = c.color.copy(alpha = alpha)),
          )
          drawText(
            textLayoutResult = measured,
            topLeft = Offset(c.x - measured.size.width / 2f, c.y - measured.size.height / 2f),
          )
        }
      }
    }

    // Track Shift flash glow overlay
    if (state.shiftFlashAlpha > 0.01f) {
      drawRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            ShiftViolet.copy(alpha = state.shiftFlashAlpha * 0.42f),
            ElectricCyan.copy(alpha = state.shiftFlashAlpha * 0.16f),
            ShiftViolet.copy(alpha = state.shiftFlashAlpha * 0.36f),
          )
        ),
        topLeft = Offset.Zero,
        size = size,
      )
    }

    // Right-Edge Sleek Vertical Mini-Map Progress Rail
    drawMiniProgressRail(
      marbles = state.marbles,
      targetId = state.activeBet?.marbleId ?: state.selectedMarbleId,
      accent = track.layoutType.accentColor,
      canvasSize = size,
    )

    // Subtle start label during Betting phase
    if (state.phase == RacePhase.BETTING && START_LINE_Y in minVisY..maxVisY) {
      val gateScreenY = (START_LINE_Y - camY) * scale + 18f
      drawText(
        textLayoutResult = startGateLayout,
        topLeft = Offset((trackViewWidth - startGateLayout.size.width) * 0.5f, gateScreenY),
      )
    }

    // Full-screen celebratory Confetti!
    if (state.confetti.isNotEmpty()) {
      drawConfetti(state.confetti, size)
    }
  }
}

private fun DrawScope.drawBoostPad(pad: BoostPad, time: Float, extraBloom: Boolean = true) {
  withTransform({
    translate(left = pad.x, top = pad.y)
    rotate(degrees = pad.angleDeg, pivot = Offset.Zero)
  }) {
    val hw = pad.width * 0.5f
    val hh = pad.height * 0.5f
    val pulse = 0.72f + 0.28f * sin(time * 7f + pad.id)
    val glowAlpha = (0.28f * pulse + pad.flashTimer * 0.5f).coerceAtMost(0.9f)

    // Soft outer glow
    if (extraBloom) {
      drawRoundRect(
        color = ElectricCyan.copy(alpha = glowAlpha * 0.42f),
        topLeft = Offset(-hw - 16f, -hh - 16f),
        size = Size(pad.width + 32f, pad.height + 32f),
        cornerRadius = CornerRadius(24f, 24f),
      )
    }
    drawRoundRect(
      color = ElectricCyan.copy(alpha = glowAlpha),
      topLeft = Offset(-hw - 8f, -hh - 8f),
      size = Size(pad.width + 16f, pad.height + 16f),
      cornerRadius = CornerRadius(18f, 18f),
    )
    // Dark translucent pad plate
    drawRoundRect(
      color = Color(0xFF0A2433),
      topLeft = Offset(-hw, -hh),
      size = Size(pad.width, pad.height),
      cornerRadius = CornerRadius(14f, 14f),
    )
    drawRoundRect(
      color = if (pad.flashTimer > 0.1f) TurboLime else ElectricCyan,
      topLeft = Offset(-hw, -hh),
      size = Size(pad.width, pad.height),
      cornerRadius = CornerRadius(14f, 14f),
      style = Stroke(width = 4f),
    )
    // Animated scrolling downward chevrons
    val anim = (time * 3.2f) % 1f
    for (i in 0..2) {
      val cy = -hh + 10f + ((i + anim) / 3f) * (pad.height - 16f)
      val path = Path().apply {
        moveTo(-hw + 22f, cy - 9f)
        lineTo(0f, cy + 7f)
        lineTo(hw - 22f, cy - 9f)
      }
      drawPath(
        path = path,
        color = if (i == 1) TurboLime else ElectricCyan,
        style = Stroke(width = 7f, cap = StrokeCap.Round),
      )
    }
  }
}

private fun DrawScope.drawBarrier(bar: TrackBarrier, accent: Color) {
  // Subtle drop shadow
  drawLine(
    color = Color.Black.copy(alpha = 0.45f),
    start = Offset(bar.x1, bar.y1 + 6f),
    end = Offset(bar.x2, bar.y2 + 6f),
    strokeWidth = bar.thickness + 4f,
    cap = StrokeCap.Round,
  )
  // Neon rim
  val rimColor = if (bar.hitGlow > 0.1f) Color.White else accent
  drawLine(
    color = rimColor.copy(alpha = 0.42f + bar.hitGlow * 0.4f),
    start = Offset(bar.x1, bar.y1),
    end = Offset(bar.x2, bar.y2),
    strokeWidth = bar.thickness + 10f,
    cap = StrokeCap.Round,
  )
  // Brushed metallic body
  drawLine(
    color = Color(0xFF334A72),
    start = Offset(bar.x1, bar.y1),
    end = Offset(bar.x2, bar.y2),
    strokeWidth = bar.thickness,
    cap = StrokeCap.Round,
  )
  // Crisp highlight strip
  drawLine(
    color = rimColor.copy(alpha = 0.9f),
    start = Offset(bar.x1, bar.y1 - 2f),
    end = Offset(bar.x2, bar.y2 - 2f),
    strokeWidth = 4f,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawPeg(peg: Peg, accent: Color) {
  // Shadow
  drawCircle(
    color = Color.Black.copy(alpha = 0.45f),
    radius = peg.radius + 2f,
    center = Offset(peg.x, peg.y + 5f),
  )
  // Hit aura
  if (peg.hitGlow > 0.05f) {
    drawCircle(
      color = accent.copy(alpha = peg.hitGlow * 0.7f),
      radius = peg.radius + 16f * peg.hitGlow,
      center = Offset(peg.x, peg.y),
    )
  }
  // Brushed steel body
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFDAE7FF), Color(0xFF47608E), Color(0xFF1E2B45)),
      center = Offset(peg.x - peg.radius * 0.3f, peg.y - peg.radius * 0.3f),
      radius = peg.radius * 1.4f,
    ),
    radius = peg.radius,
    center = Offset(peg.x, peg.y),
  )
  // Outer ring
  drawCircle(
    color = if (peg.hitGlow > 0.1f) Color.White else accent.copy(alpha = 0.75f),
    radius = peg.radius,
    center = Offset(peg.x, peg.y),
    style = Stroke(width = 3f),
  )
}

private fun DrawScope.drawBomb(bomb: HazardBomb, time: Float) {
  if (!bomb.armed) {
    // Respawning translucent dashed ring
    val pulse = 0.2f + 0.12f * sin(time * 8f)
    drawCircle(
      color = BombAmber.copy(alpha = pulse),
      radius = bomb.radius * 0.8f,
      center = Offset(bomb.x, bomb.y),
      style = Stroke(width = 3f),
    )
    return
  }

  val pulse = 0.5f + 0.5f * sin(time * 6.5f + bomb.pulseOffset)
  // Danger radius halo
  drawCircle(
    color = BombCrimson.copy(alpha = 0.12f + pulse * 0.16f),
    radius = bomb.radius + 18f + pulse * 10f,
    center = Offset(bomb.x, bomb.y),
  )
  // Spikes around mine
  val spikes = 8
  for (i in 0 until spikes) {
    val ang = time * 1.2f + bomb.pulseOffset + i * (2f * PI.toFloat() / spikes)
    val sx = bomb.x + cos(ang) * (bomb.radius + 9f)
    val sy = bomb.y + sin(ang) * (bomb.radius + 9f)
    drawLine(
      color = if (i % 2 == 0) BombCrimson else BombAmber,
      start = Offset(bomb.x + cos(ang) * (bomb.radius - 4f), bomb.y + sin(ang) * (bomb.radius - 4f)),
      end = Offset(sx, sy),
      strokeWidth = 6f,
      cap = StrokeCap.Round,
    )
  }
  // Glossy dark bomb sphere
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF4B202A), Color(0xFF1A0A0F)),
      center = Offset(bomb.x - bomb.radius * 0.3f, bomb.y - bomb.radius * 0.3f),
      radius = bomb.radius * 1.3f,
    ),
    radius = bomb.radius,
    center = Offset(bomb.x, bomb.y),
  )
  // Glowing core dot
  drawCircle(
    color = if (pulse > 0.5f) BombAmber else BombCrimson,
    radius = 8f + pulse * 3f,
    center = Offset(bomb.x, bomb.y),
  )
  // Rim
  drawCircle(
    color = BombCrimson,
    radius = bomb.radius,
    center = Offset(bomb.x, bomb.y),
    style = Stroke(width = 3.5f),
  )
}

private fun DrawScope.drawTrap(
  trap: TrapZone,
  time: Float,
  extraBloom: Boolean = true,
  plus50Layout: TextLayoutResult? = null,
) {
  val cx = trap.x
  val cy = trap.y
  val r = trap.radius
  val pulse = 0.5f + 0.5f * sin(time * 4.8f + trap.pulseOffset)
  val flash = trap.triggerFlash

  when (trap.type) {
    TrapType.SLOW_FIELD -> {
      val baseColor = if (flash > 0.2f) Color(0xFFD8B4FE) else ShiftViolet
      if (extraBloom) {
        drawCircle(
          color = baseColor.copy(alpha = 0.14f + flash * 0.18f),
          radius = r + 14f,
          center = Offset(cx, cy),
        )
      }
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            baseColor.copy(alpha = 0.38f + flash * 0.28f),
            Color(0xFF2E1065).copy(alpha = 0.55f),
            Color.Transparent,
          ),
          center = Offset(cx, cy),
          radius = r,
        ),
        radius = r,
        center = Offset(cx, cy),
      )
      // Swirling vortex arcs
      withTransform({
        translate(cx, cy)
        rotate(degrees = (time * 85f + trap.pulseOffset * 40f), pivot = Offset.Zero)
      }) {
        for (k in 0..2) {
          val start = k * 120f
          drawArc(
            color = baseColor.copy(alpha = 0.72f),
            startAngle = start,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(-r * 0.72f, -r * 0.72f),
            size = Size(r * 1.44f, r * 1.44f),
            style = Stroke(width = 5f, cap = StrokeCap.Round),
          )
          drawArc(
            color = Color(0xFFF0ABFC).copy(alpha = 0.6f),
            startAngle = start + 35f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(-r * 0.42f, -r * 0.42f),
            size = Size(r * 0.84f, r * 0.84f),
            style = Stroke(width = 4f, cap = StrokeCap.Round),
          )
        }
      }
      // Subtle rim
      drawCircle(
        color = baseColor.copy(alpha = 0.55f + pulse * 0.25f),
        radius = r,
        center = Offset(cx, cy),
        style = Stroke(width = 3f),
      )
      // Inner crosshair marker
      drawLine(
        color = Color(0xFFF0ABFC).copy(alpha = 0.55f),
        start = Offset(cx - 12f, cy),
        end = Offset(cx + 12f, cy),
        strokeWidth = 3f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFFF0ABFC).copy(alpha = 0.55f),
        start = Offset(cx, cy - 12f),
        end = Offset(cx, cy + 12f),
        strokeWidth = 3f,
        cap = StrokeCap.Round,
      )
    }

    TrapType.SNAP_BOUNCE -> {
      val armed = trap.cooldownTimer <= 0f
      val alphaScale = if (armed) 1f else 0.42f
      val trimColor = if (flash > 0.2f) Color.White else if (armed) BombAmber else Color(0xFF94A3B8)
      val bodyColor = if (armed) BombCrimson else Color(0xFF475569)

      if (extraBloom && armed) {
        drawCircle(
          color = bodyColor.copy(alpha = 0.14f + pulse * 0.12f + flash * 0.25f),
          radius = r + 12f,
          center = Offset(cx, cy),
        )
      }

      // Octagonal snare ring
      val sides = 8
      val octPath = Path().apply {
        for (i in 0 until sides) {
          val ang = (i * 2.0 * PI / sides + PI / 8.0).toFloat()
          val px = cx + cos(ang) * r
          val py = cy + sin(ang) * r
          if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
      }
      drawPath(
        path = octPath,
        color = Color(0xFF280D16).copy(alpha = 0.72f * alphaScale),
      )
      drawPath(
        path = octPath,
        color = bodyColor.copy(alpha = 0.85f * alphaScale),
        style = Stroke(width = 5f),
      )
      // Saw teeth around perimeter
      for (i in 0 until sides) {
        val ang = (i * 2.0 * PI / sides).toFloat()
        val x1 = cx + cos(ang) * (r - 12f)
        val y1 = cy + sin(ang) * (r - 12f)
        val x2 = cx + cos(ang) * (r + 4f)
        val y2 = cy + sin(ang) * (r + 4f)
        drawLine(
          color = trimColor.copy(alpha = 0.85f * alphaScale),
          start = Offset(x1, y1),
          end = Offset(x2, y2),
          strokeWidth = 5f,
          cap = StrokeCap.Round,
        )
      }
      // Pulsing center coil
      drawCircle(
        color = trimColor.copy(alpha = (0.65f + pulse * 0.35f) * alphaScale),
        radius = 16f + pulse * 5f,
        center = Offset(cx, cy),
        style = Stroke(width = 4.5f),
      )
      drawCircle(
        color = bodyColor.copy(alpha = 0.9f * alphaScale),
        radius = 9f,
        center = Offset(cx, cy),
      )
    }

    TrapType.TRACK_SHIFT -> {
      val armed = trap.cooldownTimer <= 0f
      val alphaScale = if (armed) 1f else 0.35f
      val primary = if (flash > 0.2f) Color.White else ShiftViolet
      val secondary = if (flash > 0.2f) Color.White else ElectricCyan

      if (extraBloom && armed) {
        drawCircle(
          color = primary.copy(alpha = 0.16f + pulse * 0.14f + flash * 0.25f),
          radius = r + 16f,
          center = Offset(cx, cy),
        )
      }
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            secondary.copy(alpha = 0.36f * alphaScale),
            primary.copy(alpha = 0.28f * alphaScale),
            Color.Transparent,
          ),
          center = Offset(cx, cy),
          radius = r,
        ),
        radius = r,
        center = Offset(cx, cy),
      )
      // Outer counter-rotating portal arcs
      withTransform({
        translate(cx, cy)
        rotate(degrees = (time * 110f + trap.pulseOffset * 50f), pivot = Offset.Zero)
      }) {
        for (k in 0..2) {
          drawArc(
            color = secondary.copy(alpha = 0.88f * alphaScale),
            startAngle = k * 120f,
            sweepAngle = 76f,
            useCenter = false,
            topLeft = Offset(-r * 0.86f, -r * 0.86f),
            size = Size(r * 1.72f, r * 1.72f),
            style = Stroke(width = 5.5f, cap = StrokeCap.Round),
          )
        }
      }
      withTransform({
        translate(cx, cy)
        rotate(degrees = -(time * 140f + trap.pulseOffset * 35f), pivot = Offset.Zero)
      }) {
        for (k in 0..1) {
          drawArc(
            color = primary.copy(alpha = 0.92f * alphaScale),
            startAngle = k * 180f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(-r * 0.54f, -r * 0.54f),
            size = Size(r * 1.08f, r * 1.08f),
            style = Stroke(width = 5f, cap = StrokeCap.Round),
          )
        }
      }
      // Center pulsing diamond glyph (signals "change track!")
      val d = 13f + pulse * 4f
      val diamond = Path().apply {
        moveTo(cx, cy - d)
        lineTo(cx + d, cy)
        lineTo(cx, cy + d)
        lineTo(cx - d, cy)
        close()
      }
      drawPath(
        path = diamond,
        color = GoldBright.copy(alpha = 0.92f * alphaScale),
      )
      drawPath(
        path = diamond,
        color = Color.White.copy(alpha = 0.85f * alphaScale),
        style = Stroke(width = 2.5f),
      )
    }

    TrapType.OIL_SLICK -> {
      val sheen = Color(0xFF2DD4BF)
      val violetSheen = Color(0xFFA78BFA)
      if (extraBloom) {
        drawCircle(
          color = sheen.copy(alpha = 0.14f + flash * 0.2f),
          radius = r + 12f,
          center = Offset(cx, cy),
        )
      }
      // Irregular glossy dark oil puddle lobes
      drawCircle(
        color = Color(0xFF0A0F1A).copy(alpha = 0.92f),
        radius = r * 0.95f,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = Color(0xFF0A0F1A).copy(alpha = 0.88f),
        radius = r * 0.62f,
        center = Offset(cx - r * 0.42f, cy + r * 0.18f),
      )
      drawCircle(
        color = Color(0xFF0A0F1A).copy(alpha = 0.88f),
        radius = r * 0.56f,
        center = Offset(cx + r * 0.45f, cy - r * 0.16f),
      )
      // Iridescent swirling oil rainbow rings
      withTransform({
        translate(cx, cy)
        rotate(degrees = (time * 32f + trap.pulseOffset * 35f), pivot = Offset.Zero)
      }) {
        drawArc(
          color = sheen.copy(alpha = 0.58f + flash * 0.35f),
          startAngle = 20f,
          sweepAngle = 115f,
          useCenter = false,
          topLeft = Offset(-r * 0.72f, -r * 0.72f),
          size = Size(r * 1.44f, r * 1.44f),
          style = Stroke(width = 6f, cap = StrokeCap.Round),
        )
        drawArc(
          color = violetSheen.copy(alpha = 0.48f + pulse * 0.22f),
          startAngle = 185f,
          sweepAngle = 105f,
          useCenter = false,
          topLeft = Offset(-r * 0.56f, -r * 0.56f),
          size = Size(r * 1.12f, r * 1.12f),
          style = Stroke(width = 5f, cap = StrokeCap.Round),
        )
        drawArc(
          color = GoldBright.copy(alpha = 0.38f + flash * 0.35f),
          startAngle = 95f,
          sweepAngle = 60f,
          useCenter = false,
          topLeft = Offset(-r * 0.34f, -r * 0.34f),
          size = Size(r * 0.68f, r * 0.68f),
          style = Stroke(width = 4f, cap = StrokeCap.Round),
        )
      }
      drawCircle(
        color = sheen.copy(alpha = 0.42f + pulse * 0.2f),
        radius = r * 0.95f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5f),
      )
    }

    TrapType.COIN_BONUS -> {
      if (trap.consumed) return
      val coinR = r * 0.72f + pulse * 3f
      if (extraBloom) {
        drawCircle(
          color = GoldAccent.copy(alpha = 0.18f + pulse * 0.16f),
          radius = r + 14f,
          center = Offset(cx, cy),
        )
      }
      // Dashed rotating sparkle halo
      withTransform({
        translate(cx, cy)
        rotate(degrees = (time * 65f + trap.pulseOffset * 40f), pivot = Offset.Zero)
      }) {
        for (k in 0..3) {
          drawArc(
            color = GoldBright.copy(alpha = 0.72f),
            startAngle = k * 90f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = Offset(-r * 0.92f, -r * 0.92f),
            size = Size(r * 1.84f, r * 1.84f),
            style = Stroke(width = 4f, cap = StrokeCap.Round),
          )
        }
      }
      // Golden coin disc
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFF7CC), GoldBright, GoldAccent, Color(0xFFB45309)),
          center = Offset(cx - coinR * 0.28f, cy - coinR * 0.28f),
          radius = coinR * 1.4f,
        ),
        radius = coinR,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = Color(0xFFFFFBEB).copy(alpha = 0.85f),
        radius = coinR - 3f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.5f),
      )
      if (plus50Layout != null) {
        drawText(
          textLayoutResult = plus50Layout,
          topLeft = Offset(cx - plus50Layout.size.width / 2f, cy - plus50Layout.size.height / 2f),
        )
      }
    }
  }
}

private fun DrawScope.drawSpinningWheel(wheel: SpinningWheel, accent: Color, extraBloom: Boolean = true) {
  val cx = wheel.x
  val cy = wheel.y
  val r = wheel.radius
  val glowColor = if (wheel.hitGlow > 0.1f) Color.White else if (wheel.angularSpeedRad >= 0f) ElectricCyan else ShiftViolet

  // Swept motion outer halo ring
  if (extraBloom) {
    drawCircle(
      color = glowColor.copy(alpha = 0.12f + wheel.hitGlow * 0.22f),
      radius = r + 10f,
      center = Offset(cx, cy),
    )
  }
  drawCircle(
    color = accent.copy(alpha = 0.25f),
    radius = r + 3f,
    center = Offset(cx, cy),
    style = Stroke(width = 3f),
  )

  // Rotating turbine blades
  val twoPi = (2.0 * PI).toFloat()
  for (k in 0 until wheel.bladeCount) {
    val ang = wheel.angleRad + k * (twoPi / wheel.bladeCount)
    val ex = cx + cos(ang) * r
    val ey = cy + sin(ang) * r
    // Drop shadow
    drawLine(
      color = Color.Black.copy(alpha = 0.42f),
      start = Offset(cx, cy + 6f),
      end = Offset(ex, ey + 6f),
      strokeWidth = wheel.bladeThickness + 4f,
      cap = StrokeCap.Round,
    )
    // Neon outer rim glow
    drawLine(
      color = glowColor.copy(alpha = 0.42f + wheel.hitGlow * 0.45f),
      start = Offset(cx, cy),
      end = Offset(ex, ey),
      strokeWidth = wheel.bladeThickness + 8f,
      cap = StrokeCap.Round,
    )
    // Brushed metal blade body
    drawLine(
      color = Color(0xFF334A72),
      start = Offset(cx, cy),
      end = Offset(ex, ey),
      strokeWidth = wheel.bladeThickness,
      cap = StrokeCap.Round,
    )
    // Crisp highlight edge
    drawLine(
      color = glowColor.copy(alpha = 0.92f),
      start = Offset(cx, cy),
      end = Offset(ex, ey),
      strokeWidth = 4f,
      cap = StrokeCap.Round,
    )
    // Glowing paddle tip cap
    drawCircle(
      color = if (wheel.hitGlow > 0.1f) Color.White else GoldBright,
      radius = wheel.bladeThickness * 0.46f,
      center = Offset(ex, ey),
    )
  }

  // Central steel hub
  drawCircle(
    color = Color.Black.copy(alpha = 0.5f),
    radius = 22f,
    center = Offset(cx, cy + 5f),
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFE2EEFF), Color(0xFF47608E), Color(0xFF1A253B)),
      center = Offset(cx - 6f, cy - 6f),
      radius = 28f,
    ),
    radius = 20f,
    center = Offset(cx, cy),
  )
  drawCircle(
    color = glowColor,
    radius = 20f,
    center = Offset(cx, cy),
    style = Stroke(width = 3.5f),
  )
  drawCircle(
    color = if (wheel.hitGlow > 0.1f) Color.White else accent,
    radius = 7f,
    center = Offset(cx, cy),
  )
}

private fun DrawScope.drawMarble(
  marble: MarbleState,
  isSelectedTarget: Boolean,
  isWinner: Boolean,
  timeSeconds: Float,
  numLayout: TextLayoutResult?,
) {
  val cx = marble.x
  val cy = marble.y
  val r = marble.radius
  val p = marble.profile

  // Golden target beacon around the player's bet marble!
  if (!marble.eliminated && (isSelectedTarget || isWinner)) {
    val pulse = 0.5f + 0.5f * sin(timeSeconds * 8f)
    drawCircle(
      color = (if (isWinner) GoldBright else GoldAccent).copy(alpha = 0.32f + pulse * 0.25f),
      radius = r + 14f + pulse * 8f,
      center = Offset(cx, cy),
    )
    drawCircle(
      color = if (isWinner) GoldBright else GoldAccent,
      radius = r + 7f,
      center = Offset(cx, cy),
      style = Stroke(width = 5f),
    )
    // Little pointer chevron floating cleanly above the health bar
    val ptrY = cy - r - 31f - pulse * 4f
    val tri = Path().apply {
      moveTo(cx - 10f, ptrY - 12f)
      lineTo(cx + 10f, ptrY - 12f)
      lineTo(cx, ptrY)
      close()
    }
    drawPath(path = tri, color = GoldBright)
  }

  // Boost halo
  if (!marble.eliminated && marble.boostTimer > 0f) {
    drawCircle(
      color = TurboLime.copy(alpha = 0.45f),
      radius = r + 10f,
      center = Offset(cx, cy),
    )
  }

  val bodyAlpha = if (marble.eliminated) 0.35f else 1f

  // Drop shadow
  drawCircle(
    color = Color.Black.copy(alpha = 0.48f * bodyAlpha),
    radius = r,
    center = Offset(cx, cy + 6f),
  )

  // Glossy 3D glass marble sphere body
  val flashColor = if (marble.hitFlashTimer > 0.1f) BombAmber else p.primaryColor
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(
        Color.White.copy(alpha = 0.85f * bodyAlpha),
        flashColor.copy(alpha = bodyAlpha),
        p.secondaryColor.copy(alpha = bodyAlpha),
      ),
      center = Offset(cx - r * 0.32f, cy - r * 0.32f),
      radius = r * 1.45f,
    ),
    radius = r,
    center = Offset(cx, cy),
  )

  // Rotating swirling inner ribbon
  withTransform({
    translate(cx, cy)
    rotate(degrees = (marble.rollAngle * 57.29f), pivot = Offset.Zero)
  }) {
    drawArc(
      color = p.swirlColor.copy(alpha = 0.7f * bodyAlpha),
      startAngle = -35f,
      sweepAngle = 110f,
      useCenter = false,
      topLeft = Offset(-r * 0.68f, -r * 0.68f),
      size = Size(r * 1.36f, r * 1.36f),
      style = Stroke(width = 7f, cap = StrokeCap.Round),
    )
    drawArc(
      color = p.swirlColor.copy(alpha = 0.45f * bodyAlpha),
      startAngle = 145f,
      sweepAngle = 90f,
      useCenter = false,
      topLeft = Offset(-r * 0.62f, -r * 0.62f),
      size = Size(r * 1.24f, r * 1.24f),
      style = Stroke(width = 5f, cap = StrokeCap.Round),
    )
  }

  // Crisp glass rim
  drawCircle(
    color = if (marble.eliminated) BombCrimson.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.45f),
    radius = r - 1f,
    center = Offset(cx, cy),
    style = Stroke(width = 2.5f),
  )

  if (!marble.eliminated) {
    // Bright top-left specular gleam
    drawCircle(
      color = Color.White.copy(alpha = 0.82f),
      radius = r * 0.22f,
      center = Offset(cx - r * 0.36f, cy - r * 0.36f),
    )
  }

  // Pre-measured number stamp for zero-allocation crisp rendering at up to 120Hz
  if (numLayout != null) {
    drawText(
      textLayoutResult = numLayout,
      topLeft = Offset(cx - numLayout.size.width / 2f, cy - numLayout.size.height / 2f),
    )
  }

  if (marble.eliminated) {
    // Eliminated crimson X overlay
    val xr = r * 0.62f
    drawLine(
      color = BombCrimson.copy(alpha = 0.92f),
      start = Offset(cx - xr, cy - xr),
      end = Offset(cx + xr, cy + xr),
      strokeWidth = 6f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = BombCrimson.copy(alpha = 0.92f),
      start = Offset(cx + xr, cy - xr),
      end = Offset(cx - xr, cy + xr),
      strokeWidth = 6f,
      cap = StrokeCap.Round,
    )
  } else {
    // Floating Health Bar above each active marble
    val hpFrac = (marble.health / marble.maxHealth.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val barW = 48f
    val barH = 8f
    val barLeft = cx - barW * 0.5f
    val barTop = cy - r - 18f
    val hpColor = when {
      hpFrac > 0.60f -> Color(0xFF10E09A)
      hpFrac > 0.30f -> BombAmber
      else -> BombCrimson
    }
    drawRoundRect(
      color = Color(0xFF0A101D).copy(alpha = 0.88f),
      topLeft = Offset(barLeft - 1.5f, barTop - 1.5f),
      size = Size(barW + 3f, barH + 3f),
      cornerRadius = CornerRadius(5f, 5f),
    )
    if (hpFrac > 0f) {
      drawRoundRect(
        color = hpColor,
        topLeft = Offset(barLeft, barTop),
        size = Size((barW * hpFrac).coerceAtLeast(3f), barH),
        cornerRadius = CornerRadius(4f, 4f),
      )
    }
    drawRoundRect(
      color = Color.White.copy(alpha = 0.35f),
      topLeft = Offset(barLeft - 1f, barTop - 1f),
      size = Size(barW + 2f, barH + 2f),
      cornerRadius = CornerRadius(5f, 5f),
      style = Stroke(width = 1.2f),
    )
  }
}

private fun DrawScope.drawMiniProgressRail(
  marbles: List<MarbleState>,
  targetId: Int,
  accent: Color,
  canvasSize: Size,
) {
  val railX = canvasSize.width - 16f
  val topY = 24f
  val bottomY = canvasSize.height - 24f
  val h = (bottomY - topY).coerceAtLeast(80f)

  // Rail backdrop capsule
  drawRoundRect(
    color = Color(0xFF0A101D).copy(alpha = 0.78f),
    topLeft = Offset(railX - 10f, topY - 10f),
    size = Size(20f, h + 20f),
    cornerRadius = CornerRadius(12f, 12f),
  )
  drawLine(
    color = accent.copy(alpha = 0.45f),
    start = Offset(railX, topY),
    end = Offset(railX, bottomY),
    strokeWidth = 2.5f,
    cap = StrokeCap.Round,
  )
  // Finish pip at bottom
  drawCircle(
    color = GoldBright,
    radius = 4f,
    center = Offset(railX, bottomY),
  )

  for (m in marbles) {
    val prog = ((m.y - START_LINE_Y) / (FINISH_LINE_Y - START_LINE_Y)).coerceIn(0f, 1f)
    val py = topY + prog * h
    val isTarget = m.profile.id == targetId
    if (isTarget && !m.eliminated) {
      drawCircle(color = GoldBright, radius = 8.5f, center = Offset(railX, py))
    }
    drawCircle(
      color = if (m.eliminated) Color(0xFF64748B).copy(alpha = 0.45f) else m.profile.primaryColor,
      radius = if (isTarget) 6f else 4.5f,
      center = Offset(railX, py),
    )
  }
}

private fun DrawScope.drawConfetti(confetti: List<ConfettiPiece>, size: Size) {
  for (c in confetti) {
    val alpha = (c.life / 1.4f).coerceIn(0f, 1f)
    val px = c.x * size.width
    val py = c.y * size.height
    rotate(degrees = c.rotation, pivot = Offset(px, py)) {
      drawRect(
        color = c.color.copy(alpha = alpha),
        topLeft = Offset(px - c.width * 0.5f, py - c.height * 0.5f),
        size = Size(c.width, c.height),
      )
    }
  }
}
