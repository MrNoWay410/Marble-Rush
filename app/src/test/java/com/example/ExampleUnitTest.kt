package com.example

import com.example.game.COIN_PICKUP_BONUS
import com.example.game.HazardBomb
import com.example.game.MARBLE_ROSTER
import com.example.game.MarblePhysicsEngine
import com.example.game.MarbleState
import com.example.game.TrackData
import com.example.game.TrackGenerator
import com.example.game.TrackLayoutType
import com.example.game.TrapType
import com.example.game.TrapZone
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/**
 * Local JVM unit tests for Marble Rush physics, track generation, and game mechanics.
 */
class ExampleUnitTest {
  @Test
  fun tracksMixUpToFifteenCoinBonusPickupsWithTraps() {
    val rng = Random(42L)
    TrackLayoutType.entries.forEach { layout ->
      val track = TrackGenerator.generateTrack(layout, seed = rng.nextLong())
      val coinPickups = track.traps.count { it.type == TrapType.COIN_BONUS }
      val standardTraps = track.traps.count { it.type != TrapType.COIN_BONUS }
      assertTrue("Expected 1..15 coin pickups on $layout, got $coinPickups", coinPickups in 1..15)
      assertTrue("Expected standard traps on $layout", standardTraps > 0)
    }
  }

  @Test
  fun bombReducesHealthAndEliminatesMarbleAtZero() {
    val profile = MARBLE_ROSTER.first()
    val marble = MarbleState(profile = profile, x = 500f, y = 1200f, health = 100f)
    val bombTrack = TrackData(
      layoutType = TrackLayoutType.PINBALL_PEGS,
      pegs = emptyList(),
      barriers = emptyList(),
      boostPads = emptyList(),
      bombs = listOf(HazardBomb(id = 1, x = 500f, y = 1200f, radius = 26f, armed = true)),
      seed = 1L,
    )

    val hit1 = MarblePhysicsEngine.step(
      dt = 0.016f,
      raceTime = 1f,
      isRacing = true,
      marblesInput = listOf(marble),
      trackInput = bombTrack,
      particlesInput = emptyList(),
      shockwavesInput = emptyList(),
      calloutsInput = emptyList(),
      confettiInput = emptyList(),
      rng = Random(1L),
    )
    val damaged = hit1.marbles.first()
    assertTrue("Marble should lose health after bomb hit", damaged.health < 100f)
    assertFalse("Single bomb should not eliminate full-HP marble", damaged.eliminated)

    // Repeat with low HP to confirm elimination
    val lowHpMarble = damaged.copy(x = 500f, y = 1200f, health = 20f, eliminated = false)
    val hitFatal = MarblePhysicsEngine.step(
      dt = 0.016f,
      raceTime = 2f,
      isRacing = true,
      marblesInput = listOf(lowHpMarble),
      trackInput = bombTrack,
      particlesInput = emptyList(),
      shockwavesInput = emptyList(),
      calloutsInput = emptyList(),
      confettiInput = emptyList(),
      rng = Random(2L),
    )
    val eliminatedMarble = hitFatal.marbles.first()
    assertTrue("Marble should be eliminated when health reaches 0", eliminatedMarble.eliminated)
    assertEquals(0f, eliminatedMarble.health, 0.01f)
  }

  @Test
  fun playerMarbleCollectsPlusFiftyCoinTrapOnce() {
    val profile = MARBLE_ROSTER.first()
    val marble = MarbleState(profile = profile, x = 400f, y = 900f)
    val track = TrackData(
      layoutType = TrackLayoutType.PINBALL_PEGS,
      pegs = emptyList(),
      barriers = emptyList(),
      boostPads = emptyList(),
      bombs = emptyList(),
      traps = listOf(TrapZone(id = 1, x = 400f, y = 900f, radius = 48f, type = TrapType.COIN_BONUS)),
      seed = 1L,
    )

    val step1 = MarblePhysicsEngine.step(
      dt = 0.016f,
      raceTime = 1f,
      isRacing = true,
      marblesInput = listOf(marble),
      trackInput = track,
      particlesInput = emptyList(),
      shockwavesInput = emptyList(),
      calloutsInput = emptyList(),
      confettiInput = emptyList(),
      rng = Random(3L),
      playerMarbleId = profile.id,
    )
    assertEquals(COIN_PICKUP_BONUS, step1.bonusCoinsCollected)
    assertTrue(step1.track.traps.first().consumed)

    val step2 = MarblePhysicsEngine.step(
      dt = 0.016f,
      raceTime = 1.02f,
      isRacing = true,
      marblesInput = step1.marbles,
      trackInput = step1.track,
      particlesInput = step1.particles,
      shockwavesInput = step1.shockwaves,
      calloutsInput = step1.callouts,
      confettiInput = step1.confetti,
      rng = Random(3L),
      playerMarbleId = profile.id,
    )
    assertEquals(0, step2.bonusCoinsCollected)
  }

  @Test
  fun trapStuckForOverTenSecondsEliminatesMarble() {
    val profile = MARBLE_ROSTER[3]
    val trappedMarble = MarbleState(
      profile = profile,
      x = 500f,
      y = 1500f,
      trapStuckTimer = 9.95f,
    )
    val track = TrackData(
      layoutType = TrackLayoutType.PINBALL_PEGS,
      pegs = emptyList(),
      barriers = emptyList(),
      boostPads = emptyList(),
      bombs = emptyList(),
      traps = listOf(TrapZone(id = 1, x = 500f, y = 1500f, radius = 72f, type = TrapType.SLOW_FIELD)),
      seed = 1L,
    )

    var result = MarblePhysicsEngine.step(
      dt = 0.04f,
      raceTime = 11f,
      isRacing = true,
      marblesInput = listOf(trappedMarble),
      trackInput = track,
      particlesInput = emptyList(),
      shockwavesInput = emptyList(),
      calloutsInput = emptyList(),
      confettiInput = emptyList(),
      rng = Random(5L),
    )
    // After 0.04s -> 9.99s (still alive)
    assertFalse(result.marbles.first().eliminated)

    // Step another 0.04s -> 10.03s (> 10s, eliminated!)
    result = MarblePhysicsEngine.step(
      dt = 0.04f,
      raceTime = 11.04f,
      isRacing = true,
      marblesInput = result.marbles,
      trackInput = result.track,
      particlesInput = result.particles,
      shockwavesInput = result.shockwaves,
      calloutsInput = result.callouts,
      confettiInput = result.confetti,
      rng = Random(5L),
    )
    val outMarble = result.marbles.first()
    assertTrue("Marble stuck in trap > 10s must be eliminated", outMarble.eliminated)
    assertEquals(0f, outMarble.health, 0.01f)
  }

  @Test
  fun rivalMarbleConsumesPlusFiftyCoinWithoutAwardingPlayer() {
    val playerProfile = MARBLE_ROSTER[0]
    val rivalProfile = MARBLE_ROSTER[1]
    val rivalMarble = MarbleState(profile = rivalProfile, x = 400f, y = 900f)
    val track = TrackData(
      layoutType = TrackLayoutType.PINBALL_PEGS,
      pegs = emptyList(),
      barriers = emptyList(),
      boostPads = emptyList(),
      bombs = emptyList(),
      traps = listOf(TrapZone(id = 1, x = 400f, y = 900f, radius = 48f, type = TrapType.COIN_BONUS)),
      seed = 1L,
    )

    val step1 = MarblePhysicsEngine.step(
      dt = 0.016f,
      raceTime = 1f,
      isRacing = true,
      marblesInput = listOf(rivalMarble),
      trackInput = track,
      particlesInput = emptyList(),
      shockwavesInput = emptyList(),
      calloutsInput = emptyList(),
      confettiInput = emptyList(),
      rng = Random(7L),
      playerMarbleId = playerProfile.id,
    )
    assertTrue("Coin pickup must disappear when grabbed by rival marble", step1.track.traps.first().consumed)
    assertEquals(0, step1.bonusCoinsCollected)
  }

  @Test
  fun soleSurvivingMarbleAutomaticallyWins() {
    val m1 = MarbleState(profile = MARBLE_ROSTER[0], x = 250f, y = 1200f, eliminated = true, health = 0f)
    val m2 = MarbleState(profile = MARBLE_ROSTER[1], x = 500f, y = 1100f, eliminated = false, health = 80f)
    val m3 = MarbleState(profile = MARBLE_ROSTER[2], x = 750f, y = 1300f, eliminated = true, health = 0f)
    val emptyTrack = TrackData(
      layoutType = TrackLayoutType.PINBALL_PEGS,
      pegs = emptyList(),
      barriers = emptyList(),
      boostPads = emptyList(),
      bombs = emptyList(),
      seed = 1L,
    )

    val result = MarblePhysicsEngine.step(
      dt = 0.016f,
      raceTime = 12.5f,
      isRacing = true,
      marblesInput = listOf(m1, m2, m3),
      trackInput = emptyTrack,
      particlesInput = emptyList(),
      shockwavesInput = emptyList(),
      calloutsInput = emptyList(),
      confettiInput = emptyList(),
      rng = Random(9L),
    )

    assertEquals(m2.profile.id, result.winnerMarbleId)
    val winnerState = result.marbles.first { it.profile.id == m2.profile.id }
    assertTrue("Sole surviving marble should be marked finished", winnerState.finished)
    assertEquals(1, winnerState.rank)
  }
}
