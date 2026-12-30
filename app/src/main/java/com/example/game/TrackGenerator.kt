package com.example.game

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

object TrackGenerator {

  fun pickNextLayout(current: TrackLayoutType?, rng: Random): TrackLayoutType {
    val all = TrackLayoutType.entries
    val candidates = if (current == null) all else all.filter { it != current }
    return candidates[rng.nextInt(candidates.size)]
  }

  fun generateTrack(
    layoutType: TrackLayoutType,
    seed: Long = System.nanoTime(),
    existingMarbles: List<MarbleState> = emptyList(),
  ): TrackData {
    val rng = Random(seed)
    val pegs = mutableListOf<Peg>()
    val barriers = mutableListOf<TrackBarrier>()
    var nextPegId = 1
    var nextBarrierId = 1

    fun addPegSafe(x: Float, y: Float, r: Float) {
      val clampedX = x.coerceIn(95f, TRACK_WORLD_WIDTH - 95f)
      if (y < START_LINE_Y + 180f || y > FINISH_LINE_Y - 190f) return
      // Avoid overlapping directly on top of a marble during mid-race shift
      val hitsMarble = existingMarbles.any { !it.finished && hypot(it.x - clampedX, it.y - y) < it.radius + r + 34f }
      if (hitsMarble) return
      val overlapsPeg = pegs.any { hypot(it.x - clampedX, it.y - y) < it.radius + r + 42f }
      if (overlapsPeg) return
      pegs += Peg(nextPegId++, clampedX, y, r)
    }

    fun addBarrierSafe(x1: Float, y1: Float, x2: Float, y2: Float, thickness: Float = 16f) {
      val midY = (y1 + y2) * 0.5f
      if (midY < START_LINE_Y + 160f || midY > FINISH_LINE_Y - 220f) return
      val touchesMarble = existingMarbles.any { m ->
        !m.finished && pointToSegmentDist(m.x, m.y, x1, y1, x2, y2) < m.radius + thickness + 32f
      }
      if (touchesMarble) return
      barriers += TrackBarrier(nextBarrierId++, x1, y1, x2, y2, thickness)
    }

    when (layoutType) {
      TrackLayoutType.PINBALL_PEGS -> {
        var row = 0
        var y = 470f
        while (y < FINISH_LINE_Y - 260f) {
          val count = if (row % 2 == 0) 6 else 5
          val margin = if (row % 2 == 0) 135f else 205f
          val step = (TRACK_WORLD_WIDTH - margin * 2f) / (count - 1)
          for (i in 0 until count) {
            val jitterX = (rng.nextFloat() - 0.5f) * 28f
            val jitterY = (rng.nextFloat() - 0.5f) * 22f
            addPegSafe(margin + i * step + jitterX, y + jitterY, if ((row + i) % 3 == 0) 20f else 16f)
          }
          if (row % 4 == 2) {
            val sideLeft = (row / 4) % 2 == 0
            if (sideLeft) {
              addBarrierSafe(50f, y - 35f, 250f, y + 75f)
            } else {
              addBarrierSafe(TRACK_WORLD_WIDTH - 50f, y - 35f, TRACK_WORLD_WIDTH - 250f, y + 75f)
            }
          }
          y += 175f
          row++
        }
      }

      TrackLayoutType.VORTEX_SPLIT -> {
        var y = 520f
        var section = 0
        while (y < FINISH_LINE_Y - 360f) {
          if (section % 2 == 0) {
            // Center diamond splitter opening dual outer chutes
            addBarrierSafe(500f, y, 270f, y + 210f)
            addBarrierSafe(500f, y, 730f, y + 210f)
            addPegSafe(175f, y + 180f, 18f)
            addPegSafe(825f, y + 180f, 18f)
            addPegSafe(150f, y + 340f, 15f)
            addPegSafe(500f, y + 310f, 22f)
            addPegSafe(850f, y + 340f, 15f)
          } else {
            // Reverse funnel into center gauntlet
            addBarrierSafe(50f, y, 315f, y + 175f)
            addBarrierSafe(950f, y, 685f, y + 175f)
            addPegSafe(420f, y + 250f, 17f)
            addPegSafe(580f, y + 250f, 17f)
            addPegSafe(500f, y + 365f, 20f)
          }
          y += 590f
          section++
        }
      }

      TrackLayoutType.ZIGZAG_CHICANES -> {
        var y = 490f
        var flip = false
        while (y < FINISH_LINE_Y - 320f) {
          if (!flip) {
            addBarrierSafe(55f, y, 600f, y + 185f)
            addPegSafe(760f, y + 145f, 19f)
            addPegSafe(860f, y + 245f, 17f)
          } else {
            addBarrierSafe(945f, y, 400f, y + 185f)
            addPegSafe(240f, y + 145f, 19f)
            addPegSafe(140f, y + 245f, 17f)
          }
          // Mid-gap pinball pegs for unpredictable bounces
          addPegSafe(340f + rng.nextFloat() * 320f, y + 290f, 16f)
          y += 420f
          flip = !flip
        }
      }

      TrackLayoutType.TURBO_HIGHWAY -> {
        // Sleek wide vertical speed lanes with occasional bumper islands
        var y = 520f
        var row = 0
        while (y < FINISH_LINE_Y - 320f) {
          val offset = (row % 3) * 140f
          addPegSafe(220f + offset * 0.6f, y, 18f)
          addPegSafe(500f + (if (row % 2 == 0) -65f else 65f), y + 55f, 20f)
          addPegSafe(780f - offset * 0.6f, y, 18f)
          if (row % 3 == 1) {
            addBarrierSafe(360f, y + 150f, 490f, y + 245f)
            addBarrierSafe(640f, y + 150f, 510f, y + 245f)
          }
          y += 370f
          row++
        }
      }

      TrackLayoutType.FUNNEL_CHAOS -> {
        var y = 470f
        var idx = 0
        while (y < FINISH_LINE_Y - 260f) {
          if (idx % 3 == 0) {
            addBarrierSafe(50f, y, 300f, y + 140f)
            addBarrierSafe(950f, y, 700f, y + 140f)
          } else {
            val pegsInRow = 4 + (idx % 2)
            val span = 680f
            val startX = (TRACK_WORLD_WIDTH - span) / 2f
            val gap = span / (pegsInRow - 1)
            for (i in 0 until pegsInRow) {
              addPegSafe(startX + i * gap + (rng.nextFloat() - 0.5f) * 52f, y + (rng.nextFloat() - 0.5f) * 35f, 18f + rng.nextFloat() * 5f)
            }
          }
          y += 235f
          idx++
        }
      }

      TrackLayoutType.BUMPER_GAUNTLET -> {
        // Alternating V-wing angled deflectors and diamond peg clusters
        var y = 480f
        var section = 0
        while (y < FINISH_LINE_Y - 300f) {
          if (section % 2 == 0) {
            // Dual outer angled V-wings funneling toward center diamond pegs
            addBarrierSafe(75f, y, 285f, y + 135f)
            addBarrierSafe(925f, y, 715f, y + 135f)
            addPegSafe(500f, y + 70f, 22f)
            addPegSafe(390f, y + 185f, 18f)
            addPegSafe(610f, y + 185f, 18f)
          } else {
            // Center inverted V splitting pack into wide bumper lanes
            addBarrierSafe(500f, y, 325f, y + 135f)
            addBarrierSafe(500f, y, 675f, y + 135f)
            addPegSafe(190f, y + 135f, 20f)
            addPegSafe(810f, y + 135f, 20f)
            addPegSafe(275f, y + 255f, 17f)
            addPegSafe(725f, y + 255f, 17f)
          }
          y += 375f
          section++
        }
      }

      TrackLayoutType.NEON_SLALOM -> {
        // Sweeping staggered diagonal slalom gates with rhythmic apex guide pegs
        var y = 480f
        var gateIdx = 0
        while (y < FINISH_LINE_Y - 290f) {
          val fromLeft = gateIdx % 2 == 0
          if (fromLeft) {
            addBarrierSafe(52f, y, 520f, y + 165f)
            addPegSafe(685f, y + 105f, 18f)
            addPegSafe(840f, y + 190f, 19f)
            addPegSafe(360f, y + 245f, 16f)
          } else {
            addBarrierSafe(948f, y, 480f, y + 165f)
            addPegSafe(315f, y + 105f, 18f)
            addPegSafe(160f, y + 190f, 19f)
            addPegSafe(640f, y + 245f, 16f)
          }
          y += 340f
          gateIdx++
        }
      }

      TrackLayoutType.TWISTER_CANYON -> {
        // Alternating canyon narrows and wide open rebound chambers
        var y = 500f
        var stage = 0
        while (y < FINISH_LINE_Y - 320f) {
          when (stage % 3) {
            0 -> {
              // Steep canyon walls guiding into wide 320px central throat
              addBarrierSafe(52f, y, 340f, y + 185f)
              addBarrierSafe(948f, y, 660f, y + 185f)
              addPegSafe(500f, y + 230f, 20f)
            }
            1 -> {
              // Open chamber with staggered rebound pillars
              addPegSafe(230f, y + 35f, 21f)
              addPegSafe(770f, y + 35f, 21f)
              addPegSafe(385f, y + 150f, 17f)
              addPegSafe(615f, y + 150f, 17f)
            }
            else -> {
              // Off-center canyon kicker bars
              val shiftLeft = (stage / 3) % 2 == 0
              if (shiftLeft) {
                addBarrierSafe(250f, y, 470f, y + 145f)
                addPegSafe(740f, y + 95f, 21f)
              } else {
                addBarrierSafe(750f, y, 530f, y + 145f)
                addPegSafe(260f, y + 95f, 21f)
              }
              addPegSafe(500f, y + 215f, 16f)
            }
          }
          y += 330f
          stage++
        }
      }

      TrackLayoutType.METEOR_SHOWER -> {
        // Diagonal falling meteor peg streaks paired with short shield deflector bars
        var y = 470f
        var wave = 0
        while (y < FINISH_LINE_Y - 280f) {
          val dir = if (wave % 2 == 0) 1f else -1f
          val startX = if (wave % 2 == 0) 170f else 830f
          for (stepIdx in 0 until 4) {
            val px = startX + dir * stepIdx * 175f + (rng.nextFloat() - 0.5f) * 32f
            val py = y + stepIdx * 62f + (rng.nextFloat() - 0.5f) * 16f
            addPegSafe(px, py, 17f + (stepIdx % 2) * 4f)
          }
          if (wave % 3 == 1) {
            val shieldX = 280f + rng.nextFloat() * 440f
            addBarrierSafe(shieldX - 95f, y + 170f, shieldX + 95f, y + 225f)
          }
          y += 305f
          wave++
        }
      }
    }

    // Place random Speed Boost Pads
    val boosts = mutableListOf<BoostPad>()
    var boostAttempts = 0
    while (boosts.size < layoutType.boostCount && boostAttempts < layoutType.boostCount * 22) {
      boostAttempts++
      val x = 130f + rng.nextFloat() * (TRACK_WORLD_WIDTH - 260f)
      val y = 480f + rng.nextFloat() * (FINISH_LINE_Y - 820f)
      val clearOfPeg = pegs.none { hypot(it.x - x, it.y - y) < it.radius + 54f }
      val clearOfBar = barriers.none { pointToSegmentDist(x, y, it.x1, it.y1, it.x2, it.y2) < 58f }
      val clearOfBoost = boosts.none { hypot(it.x - x, it.y - y) < 170f }
      if (clearOfPeg && clearOfBar && clearOfBoost) {
        boosts += BoostPad(
          id = boosts.size + 1,
          x = x,
          y = y,
          angleDeg = (rng.nextFloat() - 0.5f) * 18f,
        )
      }
    }

    // Place random Hazard Bombs (never overlapping boosts, pegs, or marbles!)
    val bombs = mutableListOf<HazardBomb>()
    var bombAttempts = 0
    while (bombs.size < layoutType.bombCount && bombAttempts < layoutType.bombCount * 24) {
      bombAttempts++
      val x = 120f + rng.nextFloat() * (TRACK_WORLD_WIDTH - 240f)
      val y = 560f + rng.nextFloat() * (FINISH_LINE_Y - 940f)
      val clearOfPeg = pegs.none { hypot(it.x - x, it.y - y) < it.radius + 52f }
      val clearOfBar = barriers.none { pointToSegmentDist(x, y, it.x1, it.y1, it.x2, it.y2) < 54f }
      val clearOfBoost = boosts.none { hypot(it.x - x, it.y - y) < 118f }
      val clearOfBomb = bombs.none { hypot(it.x - x, it.y - y) < 175f }
      val clearOfMarble = existingMarbles.none { !it.finished && hypot(it.x - x, it.y - y) < 120f }
      if (clearOfPeg && clearOfBar && clearOfBoost && clearOfBomb && clearOfMarble) {
        bombs += HazardBomb(
          id = bombs.size + 1,
          x = x,
          y = y,
          radius = 25f + rng.nextFloat() * 4f,
          armed = true,
          pulseOffset = rng.nextFloat() * 6.28f,
        )
      }
    }

    // Place random Spinning Paddle Wheels (7 per track)
    val spinningWheels = mutableListOf<SpinningWheel>()
    val wheelTarget = 7
    var wheelAttempts = 0
    while (spinningWheels.size < wheelTarget && wheelAttempts < 140) {
      wheelAttempts++
      val r = 82f + rng.nextFloat() * 20f
      val x = 190f + rng.nextFloat() * (TRACK_WORLD_WIDTH - 380f)
      val y = 980f + rng.nextFloat() * (FINISH_LINE_Y - 1550f)
      val clearOfWheel = spinningWheels.none { hypot(it.x - x, it.y - y) < it.radius + r + 260f }
      val clearOfMarble = existingMarbles.none { !it.finished && hypot(it.x - x, it.y - y) < r + 140f }
      if (clearOfWheel && clearOfMarble) {
        // Clear pegs/barriers overlapping wheel footprint so blades spin cleanly
        pegs.removeAll { hypot(it.x - x, it.y - y) < r + it.radius + 38f }
        barriers.removeAll { pointToSegmentDist(x, y, it.x1, it.y1, it.x2, it.y2) < r + 48f }
        boosts.removeAll { hypot(it.x - x, it.y - y) < r + 76f }
        bombs.removeAll { hypot(it.x - x, it.y - y) < r + 76f }
        val dir = if (rng.nextBoolean()) 1f else -1f
        val speed = (1.5f + rng.nextFloat() * 1.15f) * dir
        spinningWheels += SpinningWheel(
          id = spinningWheels.size + 1,
          x = x,
          y = y,
          radius = r,
          bladeCount = if (rng.nextFloat() < 0.35f) 3 else 4,
          angleRad = rng.nextFloat() * 6.28f,
          angularSpeedRad = speed,
        )
      }
    }

    // Place random Trap Zones (Slow Vortex, Snap Bounce, and Change Track traps, 11 per track)
    val traps = mutableListOf<TrapZone>()
    val trapTarget = 11
    var trapAttempts = 0
    while (traps.size < trapTarget && trapAttempts < 220) {
      trapAttempts++
      val trapType = when (traps.size % 3) {
        0 -> TrapType.SLOW_FIELD
        1 -> TrapType.SNAP_BOUNCE
        else -> TrapType.TRACK_SHIFT
      }
      val r = when (trapType) {
        TrapType.SLOW_FIELD -> 68f + rng.nextFloat() * 14f
        TrapType.SNAP_BOUNCE -> 48f + rng.nextFloat() * 10f
        TrapType.TRACK_SHIFT -> 52f + rng.nextFloat() * 8f
        TrapType.OIL_SLICK -> 72f + rng.nextFloat() * 10f
        TrapType.COIN_BONUS -> 48f
      }
      val x = 160f + rng.nextFloat() * (TRACK_WORLD_WIDTH - 320f)
      val y = 760f + rng.nextFloat() * (FINISH_LINE_Y - 1250f)
      val clearOfWheel = spinningWheels.none { hypot(it.x - x, it.y - y) < it.radius + r + 80f }
      val clearOfTrap = traps.none { hypot(it.x - x, it.y - y) < it.radius + r + 200f }
      val clearOfBoost = boosts.none { hypot(it.x - x, it.y - y) < r + 85f }
      val clearOfBomb = bombs.none { hypot(it.x - x, it.y - y) < r + 80f }
      val clearOfMarble = existingMarbles.none { !it.finished && !it.eliminated && hypot(it.x - x, it.y - y) < r + 120f }
      if (clearOfWheel && clearOfTrap && clearOfBoost && clearOfBomb && clearOfMarble) {
        if (trapType == TrapType.SNAP_BOUNCE) {
          pegs.removeAll { hypot(it.x - x, it.y - y) < r + it.radius + 32f }
        }
        traps += TrapZone(
          id = traps.size + 1,
          x = x,
          y = y,
          radius = r,
          type = trapType,
          pulseOffset = rng.nextFloat() * 6.28f,
        )
      }
    }

    // Mix in up to 15 random "+50 Coins" bonus pickups among the traps
    val coinBonusTarget = rng.nextInt(10, 16) // 10..15 random pickups (never exceeding 15)
    var coinPlaced = 0
    var coinAttempts = 0
    while (coinPlaced < coinBonusTarget && coinAttempts < 420) {
      coinAttempts++
      val r = 48f
      val x = 140f + rng.nextFloat() * (TRACK_WORLD_WIDTH - 280f)
      val y = 650f + rng.nextFloat() * (FINISH_LINE_Y - 1080f)
      val clearOfWheel = spinningWheels.none { hypot(it.x - x, it.y - y) < it.radius + r + 70f }
      val clearOfTrap = traps.none { hypot(it.x - x, it.y - y) < it.radius + r + 90f }
      val clearOfBoost = boosts.none { hypot(it.x - x, it.y - y) < r + 80f }
      val clearOfBomb = bombs.none { hypot(it.x - x, it.y - y) < r + 80f }
      val clearOfPeg = pegs.none { hypot(it.x - x, it.y - y) < it.radius + r + 24f }
      val clearOfMarble = existingMarbles.none { !it.finished && !it.eliminated && hypot(it.x - x, it.y - y) < r + 110f }
      if (clearOfWheel && clearOfTrap && clearOfBoost && clearOfBomb && clearOfPeg && clearOfMarble) {
        traps += TrapZone(
          id = traps.size + 1,
          x = x,
          y = y,
          radius = r,
          type = TrapType.COIN_BONUS,
          pulseOffset = rng.nextFloat() * 6.28f,
        )
        coinPlaced++
      }
    }

    return TrackData(
      layoutType = layoutType,
      pegs = pegs,
      barriers = barriers,
      boostPads = boosts,
      bombs = bombs,
      spinningWheels = spinningWheels,
      traps = traps,
      seed = seed,
    )
  }

  /**
   * Generates starting gate formation for all 10 marbles (slightly staggered two-row grid or clean single line).
   */
  fun createStartingMarbles(track: TrackData, rng: Random): List<MarbleState> {
    val laneOrder = MARBLE_ROSTER.shuffled(rng)
    val margin = 100f
    val span = TRACK_WORLD_WIDTH - margin * 2f
    val step = span / 9f
    val initial = laneOrder.mapIndexed { idx, profile ->
      MarbleState(
        profile = profile,
        x = margin + idx * step,
        y = START_LINE_Y - 38f,
        vx = 0f,
        vy = 0f,
      )
    }.sortedBy { it.profile.id }
    return recalculateOdds(initial, track, isPreRace = true, rng = rng)
  }

  /**
   * Recalculates realistic dynamic win probabilities & multiplier odds for all 10 marbles.
   * Responds directly to track layout affinity, lane boost/bomb density ahead, live progress, and match variance!
   */
  fun recalculateOdds(
    marbles: List<MarbleState>,
    track: TrackData,
    isPreRace: Boolean,
    rng: Random,
  ): List<MarbleState> {
    if (marbles.isEmpty()) return marbles

    // If someone already finished, reflect absolute outcome
    val winner = marbles.firstOrNull { it.finished }
    if (winner != null) {
      return marbles.map { m ->
        val p = if (m.profile.id == winner.profile.id) 1f else 0f
        m.copy(
          previousOddsMultiplier = m.oddsMultiplier,
          winProbability = p,
        )
      }
    }

    val scores = marbles.map { m ->
      if (m.eliminated) return@map -99f
      val p = m.profile
      val trackAffinity = if (p.preferredTrack == track.layoutType) 0.42f else -0.05f
      // Evaluate hazards vs boosts in marble's lane corridor ahead
      val aheadBoosts = track.boostPads.count { b -> b.y > m.y && b.y < m.y + 2600f && abs(b.x - m.x) < 165f }
      val aheadBombs = track.bombs.count { b -> b.armed && b.y > m.y && b.y < m.y + 2600f && abs(b.x - m.x) < 150f }
      val aheadTraps = track.traps.count { t ->
        t.type != TrapType.COIN_BONUS && !t.consumed && t.y > m.y && t.y < m.y + 2600f && abs(t.x - m.x) < 155f
      }
      val aheadWheels = track.spinningWheels.count { w -> w.y > m.y && w.y < m.y + 2600f && abs(w.x - m.x) < 180f }
      val corridorScore = aheadBoosts * (0.14f * p.boostDurationFactor) -
        aheadBombs * (0.16f / p.bombResistFactor) -
        aheadTraps * (0.08f / p.trapResistFactor) -
        aheadWheels * 0.05f
      val perkBonus = (p.boostDurationFactor - 1f) * 0.35f +
        (p.trapResistFactor - 1f) * 0.28f +
        (p.pegBounceFactor - 1f) * 0.25f
      val healthRatio = (m.health / m.maxHealth.coerceAtLeast(1f)).coerceIn(0f, 1f)
      val progressScore = if (isPreRace) {
        0f
      } else {
        val normalizedY = ((m.y - START_LINE_Y) / (FINISH_LINE_Y - START_LINE_Y)).coerceIn(0f, 1f)
        normalizedY * 4.8f + (m.vy / 650f) * 0.55f + (if (m.boostTimer > 0f) 0.6f else 0f) -
          (if (m.stunTimer > 0f) 0.9f else 0f) - (1f - healthRatio) * 0.55f
      }
      val variance = (rng.nextFloat() - 0.5f) * (if (isPreRace) 0.95f else 0.18f)
      val baseScore = (p.baseSpeedFactor - 1f) * 14f + trackAffinity + corridorScore + perkBonus + progressScore + variance
      baseScore
    }

    val activeIndices = marbles.indices.filter { !marbles[it].eliminated }
    val maxScore = activeIndices.maxOfOrNull { scores[it] } ?: 0f
    val exps = marbles.indices.map { idx ->
      if (marbles[idx].eliminated) 0f else exp((scores[idx] - maxScore).toDouble()).toFloat()
    }
    val sumExp = exps.sum().coerceAtLeast(0.0001f)

    return marbles.mapIndexed { idx, m ->
      if (m.eliminated) {
        return@mapIndexed m.copy(
          previousOddsMultiplier = m.oddsMultiplier,
          oddsMultiplier = 0f,
          winProbability = 0f,
          oddsTrend = 0,
        )
      }
      val prob = (exps[idx] / sumExp).coerceIn(0.03f, 0.72f)
      // Arcade fair multiplier (slight house trim ~6% for crisp round numbers, 1.5x..18.0x)
      val rawOdds = (0.94f / prob).coerceIn(1.5f, 18.0f)
      val roundedOdds = (rawOdds * 10f).roundToInt() / 10f
      val prev = m.oddsMultiplier
      val trend = when {
        abs(roundedOdds - prev) < 0.15f -> 0
        roundedOdds > prev -> 1   // Higher payout = longer underdog odds
        else -> -1                 // Lower payout = hotter favorite!
      }
      m.copy(
        previousOddsMultiplier = prev,
        oddsMultiplier = roundedOdds,
        winProbability = prob,
        oddsTrend = trend,
      )
    }
  }

  fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq < 0.0001f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    val projX = x1 + t * dx
    val projY = y1 + t * dy
    return hypot(px - projX, py - projY)
  }
}
