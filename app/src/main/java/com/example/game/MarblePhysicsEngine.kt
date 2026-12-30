package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BombAmber
import com.example.ui.theme.BombCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.ShiftViolet
import com.example.ui.theme.TurboLime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

data class PhysicsStepResult(
  val marbles: List<MarbleState>,
  val track: TrackData,
  val particles: List<Particle>,
  val shockwaves: List<Shockwave>,
  val callouts: List<FloatingCallout>,
  val confetti: List<ConfettiPiece>,
  val shakeAdded: Float,
  val pegHits: Int,
  val boostHits: Int,
  val bombHits: Int,
  val trackShiftTriggered: Boolean = false,
  val bonusCoinsCollected: Int = 0,
  val eliminatedCount: Int = 0,
  val winnerMarbleId: Int?,
)

object MarblePhysicsEngine {
  private const val LEFT_WALL_X = 48f
  private const val RIGHT_WALL_X = TRACK_WORLD_WIDTH - 48f
  private const val GRAVITY = 440f
  private const val SUB_STEPS = 2
  private var nextCalloutId = 1

  fun step(
    dt: Float,
    raceTime: Float,
    isRacing: Boolean,
    marblesInput: List<MarbleState>,
    trackInput: TrackData,
    particlesInput: List<Particle>,
    shockwavesInput: List<Shockwave>,
    calloutsInput: List<FloatingCallout>,
    confettiInput: List<ConfettiPiece>,
    rng: Random,
    graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    playerMarbleId: Int? = null,
  ): PhysicsStepResult {
    val marbles = marblesInput.toMutableList()
    val pegs = trackInput.pegs.toMutableList()
    val barriers = trackInput.barriers.toMutableList()
    val boosts = trackInput.boostPads.toMutableList()
    val bombs = trackInput.bombs.toMutableList()
    val spinningWheels = trackInput.spinningWheels.toMutableList()
    val traps = trackInput.traps.toMutableList()
    val particles = particlesInput.toMutableList()
    val shockwaves = shockwavesInput.toMutableList()
    val callouts = calloutsInput.toMutableList()
    val confetti = confettiInput.toMutableList()

    var shakeAdded = 0f
    var pegHits = 0
    var boostHits = 0
    var bombHits = 0
    var trackShiftTriggered = false
    var bonusCoinsCollected = 0
    var eliminatedCount = 0
    var firstWinnerId: Int? = null

    val hadWinnerAlready = marbles.any { it.finished }

    // Decay glow/flash timers on track objects
    for (i in pegs.indices) {
      if (pegs[i].hitGlow > 0f) pegs[i] = pegs[i].copy(hitGlow = (pegs[i].hitGlow - dt * 3.5f).coerceAtLeast(0f))
    }
    for (i in barriers.indices) {
      if (barriers[i].hitGlow > 0f) barriers[i] = barriers[i].copy(hitGlow = (barriers[i].hitGlow - dt * 3.5f).coerceAtLeast(0f))
    }
    for (i in boosts.indices) {
      if (boosts[i].flashTimer > 0f) boosts[i] = boosts[i].copy(flashTimer = (boosts[i].flashTimer - dt * 3.0f).coerceAtLeast(0f))
    }
    for (i in bombs.indices) {
      val b = bombs[i]
      if (!b.armed) {
        val nextT = b.respawnTimer - dt
        if (nextT <= 0f) {
          bombs[i] = b.copy(armed = true, respawnTimer = 0f)
        } else {
          bombs[i] = b.copy(respawnTimer = nextT)
        }
      }
    }
    for (i in spinningWheels.indices) {
      val w = spinningWheels[i]
      if (w.hitGlow > 0f) {
        spinningWheels[i] = w.copy(hitGlow = (w.hitGlow - dt * 3.2f).coerceAtLeast(0f))
      }
    }
    for (i in traps.indices) {
      val tr = traps[i]
      val nextFlash = (tr.triggerFlash - dt * 2.4f).coerceAtLeast(0f)
      val nextCooldown = (tr.cooldownTimer - dt).coerceAtLeast(0f)
      if (nextFlash != tr.triggerFlash || nextCooldown != tr.cooldownTimer) {
        traps[i] = tr.copy(triggerFlash = nextFlash, cooldownTimer = nextCooldown)
      }
    }

    if (isRacing) {
      val subDt = dt / SUB_STEPS
      repeat(SUB_STEPS) { stepIdx ->
        val currentTime = raceTime + subDt * (stepIdx + 1)

        // 1. Integrate forces & wall collisions
        for (i in marbles.indices) {
          val m = marbles[i]
          if (m.eliminated) {
            if (m.hitFlashTimer > 0f) {
              marbles[i] = m.copy(hitFlashTimer = (m.hitFlashTimer - subDt).coerceAtLeast(0f))
            }
            continue
          }
          val prevY = m.y

          val newBoost = (m.boostTimer - subDt).coerceAtLeast(0f)
          val newStun = (m.stunTimer - subDt).coerceAtLeast(0f)
          val newFlash = (m.hitFlashTimer - subDt).coerceAtLeast(0f)

          // Decay per-pad cooldowns
          val updatedCooldowns = if (m.boostCooldowns.isEmpty()) {
            m.boostCooldowns
          } else {
            m.boostCooldowns.mapValues { it.value - subDt }.filterValues { it > 0f }
          }

          val homeTrackBonus = if (m.profile.preferredTrack == trackInput.layoutType) 1.02f else 1f
          val gravityScale = if (m.finished) 0.25f else m.profile.baseSpeedFactor * homeTrackBonus * (if (newBoost > 0f) 1.38f else 1f)
          var vx = m.vx * (if (m.finished) 0.94f else 0.996f)
          var vy = m.vy + GRAVITY * gravityScale * subDt

          // Tiny chaotic marble drift so races stay thrillingly close
          if (!m.finished && rng.nextFloat() < 0.08f) {
            vx += (rng.nextFloat() - 0.5f) * 35f
          }

          // Anti-stall safeguard: always keep marbles flowing downwards!
          if (!m.finished && newStun <= 0.05f && vy < 145f) {
            vy += 420f * subDt
            if (abs(vx) < 25f) {
              vx += if (rng.nextBoolean()) 75f else -75f
            }
          }

          val maxVy = if (newBoost > 0f) 680f else 470f
          vy = vy.coerceIn(-420f, maxVy)
          vx = vx.coerceIn(-680f, 680f)

          var nx = m.x + vx * subDt
          var ny = m.y + vy * subDt

          // Outer side walls
          if (nx - m.radius < LEFT_WALL_X) {
            nx = LEFT_WALL_X + m.radius
            vx = abs(vx) * 0.72f + 16f
          } else if (nx + m.radius > RIGHT_WALL_X) {
            nx = RIGHT_WALL_X - m.radius
            vx = -abs(vx) * 0.72f - 16f
          }

          // Soft stop well past finish line so everyone finishes visibly
          if (ny > TRACK_WORLD_LENGTH - 90f) {
            ny = TRACK_WORLD_LENGTH - 90f
            vy = -abs(vy) * 0.25f
            vx *= 0.85f
          }
          if (ny < START_LINE_Y - 120f) {
            ny = START_LINE_Y - 120f
            vy = abs(vy) * 0.4f
          }

          // Check Finish Line crossing (strict 1 winner with linear interpolation!)
          var finished = m.finished
          var finishTime = m.finishTime
          if (!finished && prevY < FINISH_LINE_Y && ny >= FINISH_LINE_Y) {
            val frac = ((FINISH_LINE_Y - prevY) / (ny - prevY).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
            finishTime = raceTime + subDt * stepIdx + subDt * frac
            finished = true
          }

          val speed = hypot(vx, vy)
          val roll = m.rollAngle + (speed * subDt * 0.045f) * (if (vx >= 0f) 1f else -1f)

          marbles[i] = m.copy(
            x = nx,
            y = ny,
            vx = vx,
            vy = vy,
            rollAngle = roll,
            boostTimer = newBoost,
            stunTimer = newStun,
            hitFlashTimer = newFlash,
            finished = finished,
            finishTime = finishTime,
            boostCooldowns = updatedCooldowns,
          )
        }

        // 2. Collisions with pegs
        for (i in marbles.indices) {
          var m = marbles[i]
          if (m.finished || m.eliminated) continue
          for (pIdx in pegs.indices) {
            val p = pegs[pIdx]
            val minDist = m.radius + p.radius
            val dy = m.y - p.y
            if (abs(dy) > minDist) continue
            val dx = m.x - p.x
            if (abs(dx) > minDist) continue
            val dist = hypot(dx, dy)
            if (dist < minDist && dist > 0.0001f) {
              val nx = dx / dist
              val ny = dy / dist
              val overlap = minDist - dist
              val posX = m.x + nx * overlap
              val posY = m.y + ny * overlap
              val dot = m.vx * nx + m.vy * ny
              var rvx = m.vx
              var rvy = m.vy
              if (dot < 0f) {
                val restitution = (0.72f * m.profile.pegBounceFactor).coerceIn(0.62f, 0.86f)
                rvx -= (1f + restitution) * dot * nx
                rvy -= (1f + restitution) * dot * ny
                // Small horizontal kick if dead-center above peg
                if (abs(nx) < 0.14f) {
                  rvx += if (rng.nextBoolean()) 90f else -90f
                }
                if (p.hitGlow < 0.25f) {
                  pegHits++
                  pegs[pIdx] = p.copy(hitGlow = 1f)
                  spawnSparks(
                    particles,
                    p.x + nx * p.radius,
                    p.y + ny * p.radius,
                    (4 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(2),
                    Color(0xFFDCEBFF),
                    rng,
                    maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                  )
                }
              }
              m = m.copy(x = posX, y = posY, vx = rvx, vy = rvy)
            }
          }
          marbles[i] = m
        }

        // 3. Collisions with angled barriers
        for (i in marbles.indices) {
          var m = marbles[i]
          if (m.finished || m.eliminated) continue
          for (bIdx in barriers.indices) {
            val b = barriers[bIdx]
            val minDist = m.radius + b.thickness * 0.5f
            if (m.y < min(b.y1, b.y2) - minDist || m.y > max(b.y1, b.y2) + minDist) continue
            val dx = b.x2 - b.x1
            val dy = b.y2 - b.y1
            val lenSq = dx * dx + dy * dy
            if (lenSq < 0.001f) continue
            val t = (((m.x - b.x1) * dx + (m.y - b.y1) * dy) / lenSq).coerceIn(0f, 1f)
            val cx = b.x1 + t * dx
            val cy = b.y1 + t * dy
            val distX = m.x - cx
            val distY = m.y - cy
            val dist = hypot(distX, distY)
            if (dist < minDist && dist > 0.0001f) {
              val nx = distX / dist
              val ny = distY / dist
              val overlap = minDist - dist
              val dot = m.vx * nx + m.vy * ny
              var rvx = m.vx
              var rvy = m.vy
              if (dot < 0f) {
                val restitution = 0.58f
                rvx -= (1f + restitution) * dot * nx
                rvy -= (1f + restitution) * dot * ny
                // Encourage sliding cleanly down the barrier slope
                if (b.hitGlow < 0.25f) {
                  barriers[bIdx] = b.copy(hitGlow = 0.9f)
                }
              }
              m = m.copy(x = m.x + nx * overlap, y = m.y + ny * overlap, vx = rvx, vy = rvy)
            }
          }
          marbles[i] = m
        }

        // 3b. Rotating Spinning Wheels (hub + moving blades with tangential impulse)
        for (wIdx in spinningWheels.indices) {
          val w = spinningWheels[wIdx]
          spinningWheels[wIdx] = w.copy(angleRad = w.angleRad + w.angularSpeedRad * subDt)
        }
        for (i in marbles.indices) {
          var m = marbles[i]
          if (m.finished || m.eliminated) continue
          for (wIdx in spinningWheels.indices) {
            var w = spinningWheels[wIdx]
            val hubDx = m.x - w.x
            val hubDy = m.y - w.y
            val broadLimit = w.radius + m.radius + w.bladeThickness
            if (abs(hubDx) > broadLimit || abs(hubDy) > broadLimit) continue

            // Central hub collision
            val hubDist = hypot(hubDx, hubDy)
            val hubRadius = 20f
            val hubMinDist = m.radius + hubRadius
            if (hubDist < hubMinDist && hubDist > 0.0001f) {
              val nx = hubDx / hubDist
              val ny = hubDy / hubDist
              val overlap = hubMinDist - hubDist
              val dot = m.vx * nx + m.vy * ny
              var rvx = m.vx
              var rvy = m.vy
              if (dot < 0f) {
                val restitution = 0.72f
                rvx -= (1f + restitution) * dot * nx
                rvy -= (1f + restitution) * dot * ny
                if (w.hitGlow < 0.25f) {
                  pegHits++
                  w = w.copy(hitGlow = 1f)
                  spinningWheels[wIdx] = w
                }
              }
              m = m.copy(x = m.x + nx * overlap, y = m.y + ny * overlap, vx = rvx, vy = rvy)
            }

            // Blade capsule collisions
            val twoPi = (2.0 * PI).toFloat()
            val halfThick = w.bladeThickness * 0.5f
            for (bladeIdx in 0 until w.bladeCount) {
              val ang = w.angleRad + bladeIdx * (twoPi / w.bladeCount)
              val bx = cos(ang) * w.radius
              val by = sin(ang) * w.radius
              val lenSq = bx * bx + by * by
              if (lenSq < 0.001f) continue
              val t = (((m.x - w.x) * bx + (m.y - w.y) * by) / lenSq).coerceIn(0f, 1f)
              val cx = w.x + t * bx
              val cy = w.y + t * by
              val dx = m.x - cx
              val dy = m.y - cy
              val dist = hypot(dx, dy)
              val minDist = m.radius + halfThick
              if (dist < minDist && dist > 0.0001f) {
                val nx = dx / dist
                val ny = dy / dist
                val overlap = minDist - dist
                // Blade surface velocity at contact point (tangential omega x r)
                val rx = cx - w.x
                val ry = cy - w.y
                val vBladeX = -w.angularSpeedRad * ry
                val vBladeY = w.angularSpeedRad * rx
                val relVx = m.vx - vBladeX
                val relVy = m.vy - vBladeY
                val relDot = relVx * nx + relVy * ny
                var rvx = m.vx
                var rvy = m.vy
                if (relDot < 0f) {
                  val restitution = 0.78f
                  rvx -= (1f + restitution) * relDot * nx
                  rvy -= (1f + restitution) * relDot * ny
                  rvx = (rvx + vBladeX * 0.22f).coerceIn(-680f, 680f)
                  rvy = (rvy + vBladeY * 0.22f).coerceIn(-420f, 680f)
                  if (w.hitGlow < 0.25f) {
                    pegHits++
                    w = w.copy(hitGlow = 1f)
                    spinningWheels[wIdx] = w
                    spawnSparks(
                      particles,
                      cx + nx * halfThick,
                      cy + ny * halfThick,
                      (6 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(3),
                      ElectricCyan,
                      rng,
                      maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                    )
                  }
                }
                m = m.copy(x = m.x + nx * overlap, y = m.y + ny * overlap, vx = rvx, vy = rvy)
              }
            }
          }
          marbles[i] = m
        }

        // 4. Marble-to-marble elastic collisions
        for (i in 0 until marbles.size) {
          for (j in i + 1 until marbles.size) {
            val a = marbles[i]
            val b = marbles[j]
            if (a.finished && b.finished) continue
            if (a.eliminated || b.eliminated) continue
            val dx = b.x - a.x
            val dy = b.y - a.y
            val dist = hypot(dx, dy)
            val minDist = a.radius + b.radius
            if (dist < minDist && dist > 0.0001f) {
              val nx = dx / dist
              val ny = dy / dist
              val overlap = (minDist - dist) * 0.5f
              val rvx = b.vx - a.vx
              val rvy = b.vy - a.vy
              val relVel = rvx * nx + rvy * ny
              var avx = a.vx
              var avy = a.vy
              var bvx = b.vx
              var bvy = b.vy
              if (relVel < 0f) {
                val jImp = -(1f + 0.80f) * relVel * 0.5f
                avx -= jImp * nx
                avy -= jImp * ny
                bvx += jImp * nx
                bvy += jImp * ny
              }
              marbles[i] = a.copy(x = a.x - nx * overlap, y = a.y - ny * overlap, vx = avx, vy = avy)
              marbles[j] = b.copy(x = b.x + nx * overlap, y = b.y + ny * overlap, vx = bvx, vy = bvy)
            }
          }
        }

        // 5. Speed Boost Pads!
        for (i in marbles.indices) {
          val m = marbles[i]
          if (m.finished || m.eliminated) continue
          for (padIdx in boosts.indices) {
            val pad = boosts[padIdx]
            if (m.boostCooldowns.containsKey(pad.id)) continue
            val hitX = abs(m.x - pad.x) < pad.width * 0.56f + m.radius * 0.5f
            val hitY = abs(m.y - pad.y) < pad.height * 0.58f + m.radius * 0.5f
            if (hitX && hitY) {
              val angleRad = pad.angleDeg * (PI / 180.0).toFloat()
              val boostX = sin(angleRad) * 240f
              val boostY = max(m.vy + 260f * m.profile.boostDurationFactor.coerceAtMost(1.18f), 620f)
              marbles[i] = m.copy(
                vx = m.vx * 0.65f + boostX,
                vy = boostY,
                boostTimer = 0.85f * m.profile.boostDurationFactor,
                boostCooldowns = m.boostCooldowns + (pad.id to 0.7f),
              )
              boosts[padIdx] = pad.copy(flashTimer = 1f)
              boostHits++
              shockwaves += Shockwave(pad.x, pad.y, 18f, 92f, 0.36f, 0.36f, ElectricCyan)
              spawnSparks(
                particles,
                m.x,
                m.y,
                (12 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(5),
                TurboLime,
                rng,
                upwardBoost = true,
                maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
              )
              if (callouts.size < 8) {
                callouts += FloatingCallout(nextCalloutId++, "BOOST!", m.x, m.y - 36f, 0.75f, 0.75f, TurboLime)
              }
            }
          }
        }

        // 6. Hazard Bombs! (Explosive blast, radial splash & health damage/elimination!)
        for (bIdx in bombs.indices) {
          val bomb = bombs[bIdx]
          if (!bomb.armed) continue
          val triggerMarble = marbles.firstOrNull { m ->
            !m.finished && !m.eliminated && hypot(m.x - bomb.x, m.y - bomb.y) < m.radius + bomb.radius
          }
          if (triggerMarble != null) {
            bombs[bIdx] = bomb.copy(armed = false, respawnTimer = 3.2f)
            bombHits++
            shakeAdded = max(shakeAdded, 18f)
            shockwaves += Shockwave(bomb.x, bomb.y, 14f, 165f, 0.48f, 0.48f, BombCrimson)
            shockwaves += Shockwave(bomb.x, bomb.y, 10f, 108f, 0.32f, 0.32f, BombAmber)
            spawnExplosion(particles, bomb.x, bomb.y, rng, graphicsQuality.particleMultiplier)
            if (callouts.size < 8) {
              callouts += FloatingCallout(nextCalloutId++, "BOOM!", bomb.x, bomb.y - 42f, 0.85f, 0.85f, BombAmber)
            }
            // Knockback & deal health damage to all active marbles within splash radius
            for (i in marbles.indices) {
              val m = marbles[i]
              if (m.finished || m.eliminated) continue
              val dx = m.x - bomb.x
              val dy = m.y - bomb.y
              val d = hypot(dx, dy)
              val blastRadius = 155f
              if (d < blastRadius) {
                val force = (1f - d / blastRadius) / m.profile.bombResistFactor
                val isDirect = d < m.radius + bomb.radius + 14f
                val rawDamage = if (isDirect) 36f else (14f + 22f * (1f - d / blastRadius))
                val damage = (rawDamage / m.profile.bombResistFactor).coerceIn(10f, 45f)
                val nextHealth = (m.health - damage).coerceAtLeast(0f)

                if (nextHealth <= 0f) {
                  eliminatedCount++
                  shockwaves += Shockwave(m.x, m.y, 12f, 130f, 0.55f, 0.55f, BombCrimson)
                  spawnExplosion(particles, m.x, m.y, rng, graphicsQuality.particleMultiplier * 0.8f)
                  if (callouts.size < 10) {
                    callouts += FloatingCallout(nextCalloutId++, "#${m.profile.id} OUT!", m.x, m.y - 52f, 1.15f, 1.15f, BombCrimson)
                  }
                  marbles[i] = m.copy(
                    vx = 0f,
                    vy = 0f,
                    health = 0f,
                    eliminated = true,
                    stunTimer = 0f,
                    hitFlashTimer = 0.7f,
                    boostTimer = 0f,
                    trail = emptyList(),
                  )
                } else {
                  val nx = if (d > 1f) dx / d else (if (rng.nextBoolean()) 1f else -1f)
                  val pushX = nx * (360f + 220f * force)
                  // Always bounce slightly upward/back to create dramatic lead changes!
                  val pushY = -280f - 240f * force
                  marbles[i] = m.copy(
                    vx = m.vx * 0.35f + pushX,
                    vy = min(m.vy * 0.15f, 0f) + pushY,
                    health = nextHealth,
                    stunTimer = 0.42f,
                    hitFlashTimer = 0.55f,
                    boostTimer = 0f,
                  )
                }
              }
            }
          }
        }

        // 7. Track Traps (SLOW_FIELD, SNAP_BOUNCE, TRACK_SHIFT, OIL_SLICK, and +50 COIN_BONUS pickups)
        for (trIdx in traps.indices) {
          var trap = traps[trIdx]
          if (trap.consumed) continue
          for (i in marbles.indices) {
            val m = marbles[i]
            if (m.finished || m.eliminated) continue
            val dx = m.x - trap.x
            val dy = m.y - trap.y
            val dist = hypot(dx, dy)
            when (trap.type) {
              TrapType.SLOW_FIELD -> {
                if (dist < trap.radius) {
                  val resist = m.profile.trapResistFactor.coerceAtLeast(0.8f)
                  val dragX = (0.962f + (resist - 1f) * 0.08f).coerceIn(0.94f, 0.99f)
                  val dragY = (0.92f + (resist - 1f) * 0.16f).coerceIn(0.88f, 0.975f)
                  val draggedVx = m.vx * dragX
                  val draggedVy = (m.vy * dragY).coerceAtLeast(130f * resist)
                  val drainedBoost = (m.boostTimer - subDt * (6f / resist)).coerceAtLeast(0f)
                  marbles[i] = m.copy(
                    vx = draggedVx,
                    vy = draggedVy,
                    boostTimer = drainedBoost,
                  )
                  if (trap.cooldownTimer <= 0f) {
                    trap = trap.copy(triggerFlash = 0.95f, cooldownTimer = 1.6f)
                    traps[trIdx] = trap
                    spawnSparks(
                      particles,
                      m.x,
                      m.y,
                      (6 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(3),
                      ShiftViolet,
                      rng,
                      maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                    )
                    if (callouts.size < 8) {
                      callouts += FloatingCallout(nextCalloutId++, "SLOWED!", m.x, m.y - 34f, 0.7f, 0.7f, ShiftViolet)
                    }
                  } else if (trap.triggerFlash < 0.45f) {
                    trap = trap.copy(triggerFlash = 0.6f)
                    traps[trIdx] = trap
                  }
                }
              }

              TrapType.SNAP_BOUNCE -> {
                if (trap.cooldownTimer <= 0f && dist < trap.radius + m.radius * 0.35f) {
                  val resist = m.profile.trapResistFactor.coerceAtLeast(0.8f)
                  val nx = if (dist > 1f) dx / dist else (if (rng.nextBoolean()) 1f else -1f)
                  val pushX = nx * (420f / resist)
                  val pushY = -240f / resist
                  marbles[i] = m.copy(
                    vx = (m.vx * 0.35f + pushX).coerceIn(-680f, 680f),
                    vy = (min(m.vy * 0.1f, 0f) + pushY).coerceIn(-460f, 690f),
                    stunTimer = 0.28f / resist,
                    hitFlashTimer = 0.35f,
                    boostTimer = if (resist >= 1.15f) m.boostTimer * 0.5f else 0f,
                  )
                  trap = trap.copy(triggerFlash = 1f, cooldownTimer = 1.5f)
                  traps[trIdx] = trap
                  pegHits++
                  shakeAdded = max(shakeAdded, 9f)
                  shockwaves += Shockwave(trap.x, trap.y, 14f, trap.radius * 1.9f, 0.42f, 0.42f, BombCrimson)
                  spawnSparks(
                    particles,
                    trap.x,
                    trap.y,
                    (12 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(5),
                    BombAmber,
                    rng,
                    maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                  )
                  if (callouts.size < 8) {
                    callouts += FloatingCallout(nextCalloutId++, "TRAP!", m.x, m.y - 36f, 0.75f, 0.75f, BombCrimson)
                  }
                }
              }

              TrapType.TRACK_SHIFT -> {
                if (!trackShiftTriggered && trap.cooldownTimer <= 0f && dist < trap.radius + m.radius * 0.35f) {
                  trackShiftTriggered = true
                  trap = trap.copy(triggerFlash = 1f, cooldownTimer = 6.0f)
                  traps[trIdx] = trap
                  shakeAdded = max(shakeAdded, 14f)
                  shockwaves += Shockwave(trap.x, trap.y, 16f, trap.radius * 2.4f, 0.55f, 0.55f, ShiftViolet)
                  shockwaves += Shockwave(trap.x, trap.y, 12f, trap.radius * 1.7f, 0.42f, 0.42f, ElectricCyan)
                  spawnSparks(
                    particles,
                    trap.x,
                    trap.y,
                    (16 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(8),
                    ShiftViolet,
                    rng,
                    maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                  )
                  if (callouts.size < 8) {
                    callouts += FloatingCallout(nextCalloutId++, "SHIFT!", m.x, m.y - 40f, 0.9f, 0.9f, ElectricCyan)
                  }
                }
              }

              TrapType.OIL_SLICK -> {
                if (dist < trap.radius) {
                  val resist = m.profile.trapResistFactor.coerceAtLeast(0.8f)
                  val slipDir = if (rng.nextBoolean()) 1f else -1f
                  val slipVx = (m.vx * 0.92f + slipDir * (145f / resist)).coerceIn(-620f, 620f)
                  val slipVy = (m.vy * (0.89f + (resist - 1f) * 0.18f).coerceIn(0.85f, 0.96f)).coerceAtLeast(115f * resist)
                  marbles[i] = m.copy(
                    vx = slipVx,
                    vy = slipVy,
                    boostTimer = if (resist >= 1.15f) m.boostTimer * 0.55f else 0f,
                    stunTimer = max(m.stunTimer, 0.16f / resist),
                    rollAngle = m.rollAngle + slipDir * (18f / resist),
                  )
                  if (trap.cooldownTimer <= 0f) {
                    trap = trap.copy(triggerFlash = 1f, cooldownTimer = 0.75f)
                    traps[trIdx] = trap
                    spawnSparks(
                      particles,
                      m.x,
                      m.y,
                      (8 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(4),
                      Color(0xFF2DD4BF),
                      rng,
                      maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                    )
                    if (callouts.size < 8) {
                      callouts += FloatingCallout(nextCalloutId++, "SLIP!", m.x, m.y - 34f, 0.72f, 0.72f, Color(0xFF2DD4BF))
                    }
                  } else if (trap.triggerFlash < 0.4f) {
                    trap = trap.copy(triggerFlash = 0.55f)
                    traps[trIdx] = trap
                  }
                }
              }
              TrapType.COIN_BONUS -> {
                if (!trap.consumed && dist < trap.radius + m.radius * 0.45f) {
                  val isPlayerMarble = playerMarbleId == null || m.profile.id == playerMarbleId
                  trap = trap.copy(consumed = true, triggerFlash = 1f)
                  traps[trIdx] = trap
                  shockwaves += Shockwave(trap.x, trap.y, 14f, trap.radius * 2.1f, 0.48f, 0.48f, GoldAccent)
                  spawnSparks(
                    particles,
                    trap.x,
                    trap.y,
                    (14 * graphicsQuality.particleMultiplier).toInt().coerceAtLeast(6),
                    GoldAccent,
                    rng,
                    upwardBoost = true,
                    maxParticles = (180 * graphicsQuality.particleMultiplier).toInt(),
                  )
                  if (isPlayerMarble) {
                    bonusCoinsCollected += COIN_PICKUP_BONUS
                    boostHits++
                    if (callouts.size < 10) {
                      callouts += FloatingCallout(nextCalloutId++, "+50 COINS!", m.x, m.y - 38f, 1.0f, 1.0f, GoldAccent)
                    }
                  } else if (callouts.size < 10) {
                    callouts += FloatingCallout(nextCalloutId++, "#${m.profile.id} GRABBED!", m.x, m.y - 38f, 0.85f, 0.85f, BombAmber)
                  }
                  break
                }
              }
            }
          }
        }

        // 8. Eliminate marbles stuck inside any hazard trap for more than 10 seconds
        for (i in marbles.indices) {
          val m = marbles[i]
          if (m.finished || m.eliminated) continue
          val inHazardTrap = traps.any { t ->
            !t.consumed &&
              t.type != TrapType.COIN_BONUS &&
              hypot(m.x - t.x, m.y - t.y) < t.radius + m.radius * 0.6f
          }
          if (inHazardTrap) {
            val nextStuck = m.trapStuckTimer + subDt
            if (nextStuck > 10f) {
              eliminatedCount++
              bombHits++
              shockwaves += Shockwave(m.x, m.y, 12f, 130f, 0.55f, 0.55f, BombCrimson)
              spawnExplosion(particles, m.x, m.y, rng, graphicsQuality.particleMultiplier * 0.7f)
              if (callouts.size < 10) {
                callouts += FloatingCallout(nextCalloutId++, "#${m.profile.id} TRAPPED!", m.x, m.y - 52f, 1.15f, 1.15f, BombCrimson)
              }
              marbles[i] = m.copy(
                vx = 0f,
                vy = 0f,
                health = 0f,
                eliminated = true,
                trapStuckTimer = nextStuck,
                stunTimer = 0f,
                hitFlashTimer = 0.7f,
                boostTimer = 0f,
                trail = emptyList(),
              )
            } else {
              marbles[i] = m.copy(trapStuckTimer = nextStuck)
            }
          } else if (m.trapStuckTimer > 0f) {
            marbles[i] = m.copy(trapStuckTimer = (m.trapStuckTimer - subDt * 2.5f).coerceAtLeast(0f))
          }
        }
      }

      // Check strictly 1 winner (finish line, sole survivor in multi-marble race, or furthest if all eliminated)
      if (!hadWinnerAlready) {
        val newlyFinished = marbles.filter { it.finished }.minByOrNull { it.finishTime }
        val survivors = marbles.filter { !it.eliminated }
        if (newlyFinished != null) {
          firstWinnerId = newlyFinished.profile.id
          shakeAdded = max(shakeAdded, 10f)
          spawnScreenConfetti(confetti, rng, graphicsQuality.confettiCount)
          shockwaves += Shockwave(newlyFinished.x, FINISH_LINE_Y, 20f, 220f, 0.7f, 0.7f, GoldAccent)
        } else if (marbles.size > 1 && survivors.size == 1 && marbles.any { it.eliminated }) {
          val soleSurvivor = survivors.first()
          firstWinnerId = soleSurvivor.profile.id
          val idx = marbles.indexOfFirst { it.profile.id == soleSurvivor.profile.id }
          if (idx >= 0) {
            marbles[idx] = marbles[idx].copy(finished = true, finishTime = raceTime)
          }
          shakeAdded = max(shakeAdded, 10f)
          spawnScreenConfetti(confetti, rng, graphicsQuality.confettiCount)
          shockwaves += Shockwave(soleSurvivor.x, soleSurvivor.y, 20f, 220f, 0.7f, 0.7f, GoldAccent)
          if (callouts.size < 10) {
            callouts += FloatingCallout(nextCalloutId++, "#${soleSurvivor.profile.id} LAST STAND!", soleSurvivor.x, soleSurvivor.y - 46f, 1.25f, 1.25f, GoldAccent)
          }
        } else if (marbles.isNotEmpty() && marbles.all { it.eliminated }) {
          val lastStanding = marbles.maxByOrNull { it.y }
          if (lastStanding != null) {
            firstWinnerId = lastStanding.profile.id
            val idx = marbles.indexOfFirst { it.profile.id == lastStanding.profile.id }
            if (idx >= 0) {
              marbles[idx] = marbles[idx].copy(finished = true, finishTime = raceTime)
            }
            spawnScreenConfetti(confetti, rng, graphicsQuality.confettiCount)
          }
        }
      }
    }

    // Update trails & ranks (finished > surviving active > eliminated)
    val sortedOrder = marbles.sortedWith(
      compareBy<MarbleState>(
        {
          when {
            it.finished -> 0
            !it.eliminated -> 1
            else -> 2
          }
        },
        { if (it.finished) it.finishTime else -it.y },
      )
    )
    val rankMap = sortedOrder.mapIndexed { idx, m -> m.profile.id to (idx + 1) }.toMap()

    for (i in marbles.indices) {
      val m = marbles[i]
      val trail = if (isRacing && !m.eliminated) {
        val maxTrail = if (m.boostTimer > 0f) graphicsQuality.boostTrailLength else graphicsQuality.maxTrailLength
        (listOf(TrailPoint(m.x, m.y, m.boostTimer > 0f)) + m.trail).take(maxTrail)
      } else {
        emptyList()
      }
      marbles[i] = m.copy(
        rank = rankMap[m.profile.id] ?: m.profile.id,
        trail = trail,
      )
    }

    // Update particles
    val nextParticles = mutableListOf<Particle>()
    for (p in particles) {
      val life = p.life - dt
      if (life > 0f) {
        nextParticles += p.copy(
          x = p.x + p.vx * dt,
          y = p.y + p.vy * dt,
          vx = p.vx * 0.94f,
          vy = p.vy * 0.94f + 220f * dt,
          life = life,
        )
      }
    }

    // Update shockwaves
    val nextShockwaves = mutableListOf<Shockwave>()
    for (s in shockwaves) {
      val life = s.life - dt
      if (life > 0f) {
        val prog = 1f - (life / s.maxLife)
        val eased = 1f - (1f - prog) * (1f - prog)
        nextShockwaves += s.copy(radius = s.maxRadius * eased, life = life)
      }
    }

    // Update floating callouts
    val nextCallouts = mutableListOf<FloatingCallout>()
    for (c in callouts) {
      val life = c.life - dt
      if (life > 0f) {
        nextCallouts += c.copy(y = c.y - 68f * dt, life = life)
      }
    }

    // Update confetti (in screen-normalized coordinates 0..1)
    val nextConfetti = mutableListOf<ConfettiPiece>()
    for (c in confetti) {
      val life = c.life - dt
      if (life > 0f && c.y < 1.25f) {
        nextConfetti += c.copy(
          x = c.x + c.vx * dt,
          y = c.y + c.vy * dt,
          vy = c.vy + 0.35f * dt,
          vx = c.vx * 0.985f + sin(c.rotation * 0.1f) * 0.04f * dt,
          rotation = c.rotation + c.rotSpeed * dt,
          life = life,
        )
      }
    }

    return PhysicsStepResult(
      marbles = marbles,
      track = trackInput.copy(
        pegs = pegs,
        barriers = barriers,
        boostPads = boosts,
        bombs = bombs,
        spinningWheels = spinningWheels,
        traps = traps,
      ),
      particles = nextParticles,
      shockwaves = nextShockwaves,
      callouts = nextCallouts,
      confetti = nextConfetti,
      shakeAdded = shakeAdded,
      pegHits = pegHits,
      boostHits = boostHits,
      bombHits = bombHits,
      trackShiftTriggered = trackShiftTriggered,
      bonusCoinsCollected = bonusCoinsCollected,
      eliminatedCount = eliminatedCount,
      winnerMarbleId = firstWinnerId,
    )
  }

  private fun spawnSparks(
    out: MutableList<Particle>,
    x: Float,
    y: Float,
    count: Int,
    color: Color,
    rng: Random,
    upwardBoost: Boolean = false,
    maxParticles: Int = 180,
  ) {
    if (out.size > maxParticles) return
    repeat(count) {
      val angle = rng.nextFloat() * (2f * PI.toFloat())
      val speed = 80f + rng.nextFloat() * 240f
      val vx = cos(angle) * speed
      val vy = if (upwardBoost) -abs(sin(angle) * speed) - 80f else sin(angle) * speed
      val life = 0.25f + rng.nextFloat() * 0.28f
      out += Particle(
        x = x,
        y = y,
        vx = vx,
        vy = vy,
        size = 4f + rng.nextFloat() * 5f,
        life = life,
        maxLife = life,
        color = color,
      )
    }
  }

  private fun spawnExplosion(
    out: MutableList<Particle>,
    x: Float,
    y: Float,
    rng: Random,
    multiplier: Float = 1f,
  ) {
    val palette = listOf(BombCrimson, BombAmber, GoldAccent, Color(0xFFFFF5D6), Color(0xFF475569))
    val count = (26 * multiplier).toInt().coerceIn(14, 52)
    repeat(count) { idx ->
      val angle = rng.nextFloat() * (2f * PI.toFloat())
      val speed = 110f + rng.nextFloat() * 440f
      val life = 0.35f + rng.nextFloat() * 0.42f
      out += Particle(
        x = x,
        y = y,
        vx = cos(angle) * speed,
        vy = sin(angle) * speed - 60f,
        size = 6f + rng.nextFloat() * 10f,
        life = life,
        maxLife = life,
        color = palette[idx % palette.size],
      )
    }
  }

  fun spawnScreenConfetti(out: MutableList<ConfettiPiece>, rng: Random, count: Int = 75) {
    val colors = listOf(
      GoldAccent,
      ElectricCyan,
      TurboLime,
      Color(0xFFFF49B8),
      Color(0xFFFF3B5C),
      Color(0xFFA78BFA),
      Color(0xFFFFFFFF),
    )
    repeat(count) { idx ->
      out += ConfettiPiece(
        x = 0.1f + rng.nextFloat() * 0.8f,
        y = -0.05f - rng.nextFloat() * 0.25f,
        vx = (rng.nextFloat() - 0.5f) * 0.55f,
        vy = 0.22f + rng.nextFloat() * 0.36f,
        rotation = rng.nextFloat() * 360f,
        rotSpeed = (rng.nextFloat() - 0.5f) * 420f,
        width = 7f + rng.nextFloat() * 9f,
        height = 10f + rng.nextFloat() * 12f,
        color = colors[idx % colors.size],
        life = 2.8f + rng.nextFloat() * 1.6f,
      )
    }
  }
}
