package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ai.AiRecapState
import com.example.ai.AiScoutState
import com.example.game.multiplayer.GameMode
import com.example.game.multiplayer.MultiplayerRoomDoc
import com.example.game.multiplayer.RoomPlayerDoc

const val TRACK_WORLD_WIDTH = 1000f
const val TRACK_WORLD_LENGTH = 15050f
const val START_LINE_Y = 250f
const val FINISH_LINE_Y = 14650f
const val MARBLE_RADIUS = 24f
const val STARTING_COINS = 1000
const val REFILL_COINS = 500
const val RESET_COIN_HIGH = 500
const val RESET_COIN_LOW = 100
val RESET_COIN_OPTIONS = listOf(100, 250, 500, 750)
const val BANKROLL_RESET_COOLDOWN_MS = 3L * 60L * 1000L
const val COIN_PICKUP_BONUS = 50

enum class GraphicsQuality(
  val label: String,
  val targetHz: Int,
  val maxTrailLength: Int,
  val boostTrailLength: Int,
  val particleMultiplier: Float,
  val confettiCount: Int,
  val extraBloom: Boolean,
) {
  BALANCED(
    label = "60Hz",
    targetHz = 60,
    maxTrailLength = 5,
    boostTrailLength = 10,
    particleMultiplier = 0.65f,
    confettiCount = 45,
    extraBloom = false,
  ),
  HIGH(
    label = "90Hz",
    targetHz = 90,
    maxTrailLength = 9,
    boostTrailLength = 16,
    particleMultiplier = 1.0f,
    confettiCount = 80,
    extraBloom = true,
  ),
  ULTRA(
    label = "120Hz",
    targetHz = 120,
    maxTrailLength = 14,
    boostTrailLength = 24,
    particleMultiplier = 1.6f,
    confettiCount = 135,
    extraBloom = true,
  ),
}

enum class TrackLayoutType(
  val displayName: String,
  val shortTag: String,
  val accentColor: Color,
  val railGlowColor: Color,
  val bombCount: Int,
  val boostCount: Int,
) {
  PINBALL_PEGS(
    displayName = "Pinball Arena",
    shortTag = "PEGS",
    accentColor = Color(0xFF22D3EE),
    railGlowColor = Color(0xFF0EA5E9),
    bombCount = 22,
    boostCount = 26,
  ),
  VORTEX_SPLIT(
    displayName = "Vortex Split",
    shortTag = "SPLIT",
    accentColor = Color(0xFFA78BFA),
    railGlowColor = Color(0xFF7C3AED),
    bombCount = 24,
    boostCount = 25,
  ),
  ZIGZAG_CHICANES(
    displayName = "Chicane Run",
    shortTag = "ZIGZAG",
    accentColor = Color(0xFFFFC857),
    railGlowColor = Color(0xFFF59E0B),
    bombCount = 23,
    boostCount = 28,
  ),
  TURBO_HIGHWAY(
    displayName = "Turbo Rush",
    shortTag = "TURBO",
    accentColor = Color(0xFFA3E635),
    railGlowColor = Color(0xFF65A30D),
    bombCount = 26,
    boostCount = 34,
  ),
  FUNNEL_CHAOS(
    displayName = "Funnel Chaos",
    shortTag = "CHAOS",
    accentColor = Color(0xFFFF5E73),
    railGlowColor = Color(0xFFE11D48),
    bombCount = 29,
    boostCount = 26,
  ),
  BUMPER_GAUNTLET(
    displayName = "Bumper Gauntlet",
    shortTag = "GAUNTLET",
    accentColor = Color(0xFF38BDF8),
    railGlowColor = Color(0xFF0284C7),
    bombCount = 25,
    boostCount = 28,
  ),
  NEON_SLALOM(
    displayName = "Neon Slalom",
    shortTag = "SLALOM",
    accentColor = Color(0xFF34D399),
    railGlowColor = Color(0xFF059669),
    bombCount = 23,
    boostCount = 30,
  ),
  TWISTER_CANYON(
    displayName = "Twister Canyon",
    shortTag = "TWISTER",
    accentColor = Color(0xFFFB923C),
    railGlowColor = Color(0xFFEA580C),
    bombCount = 26,
    boostCount = 29,
  ),
  METEOR_SHOWER(
    displayName = "Meteor Shower",
    shortTag = "METEOR",
    accentColor = Color(0xFFF472B6),
    railGlowColor = Color(0xFFDB2777),
    bombCount = 30,
    boostCount = 27,
  ),
}

data class MarbleProfile(
  val id: Int,
  val name: String,
  val shortName: String,
  val primaryColor: Color,
  val secondaryColor: Color,
  val swirlColor: Color,
  val baseSpeedFactor: Float,
  val bombResistFactor: Float,
  val preferredTrack: TrackLayoutType,
  val boostDurationFactor: Float = 1.0f,
  val trapResistFactor: Float = 1.0f,
  val pegBounceFactor: Float = 1.0f,
  val specialtyTitle: String = "",
  val abilityDescription: String = "",
  val advantageSummary: String = "",
)

val MARBLE_ROSTER: List<MarbleProfile> = listOf(
  MarbleProfile(
    id = 1,
    name = "Crimson Comet",
    shortName = "CRIMSON",
    primaryColor = Color(0xFFFF3B5C),
    secondaryColor = Color(0xFF9E0F2C),
    swirlColor = Color(0xFFFFC2CD),
    baseSpeedFactor = 1.03f,
    bombResistFactor = 0.96f,
    preferredTrack = TrackLayoutType.TURBO_HIGHWAY,
    boostDurationFactor = 1.14f,
    trapResistFactor = 0.94f,
    pegBounceFactor = 1.00f,
    specialtyTitle = "Top Speed Sprinter",
    abilityDescription = "Highest base downhill pace in the roster paired with extended turbo pad burn for explosive straightaway breakaways.",
    advantageSummary = "Unmatched raw speed on open lanes like Turbo Rush, though lighter armor feels bomb blasts harder.",
  ),
  MarbleProfile(
    id = 2,
    name = "Cobalt Viper",
    shortName = "COBALT",
    primaryColor = Color(0xFF2D8BFF),
    secondaryColor = Color(0xFF0E3E8C),
    swirlColor = Color(0xFFB3DCFF),
    baseSpeedFactor = 1.01f,
    bombResistFactor = 1.04f,
    preferredTrack = TrackLayoutType.PINBALL_PEGS,
    boostDurationFactor = 1.02f,
    trapResistFactor = 1.06f,
    pegBounceFactor = 1.14f,
    specialtyTitle = "Pinball Ricochet",
    abilityDescription = "Crisp elastic rebounds keep velocity alive through dense peg clusters instead of stalling on head-on hits.",
    advantageSummary = "Thrives in Pinball Arena and recovers fast after bumper deflections.",
  ),
  MarbleProfile(
    id = 3,
    name = "Solar Flare",
    shortName = "SOLAR",
    primaryColor = Color(0xFFFFB703),
    secondaryColor = Color(0xFFB06800),
    swirlColor = Color(0xFFFFF1B0),
    baseSpeedFactor = 1.02f,
    bombResistFactor = 0.98f,
    preferredTrack = TrackLayoutType.TWISTER_CANYON,
    boostDurationFactor = 1.26f,
    trapResistFactor = 0.98f,
    pegBounceFactor = 1.02f,
    specialtyTitle = "Turbo Overdrive",
    abilityDescription = "Holds boost pad charge 26% longer than standard marbles, chaining speed pads into huge late-race overtakes.",
    advantageSummary = "Dominates Twister Canyon and boost-heavy runs when hitting consecutive pads.",
  ),
  MarbleProfile(
    id = 4,
    name = "Jade Pulse",
    shortName = "JADE",
    primaryColor = Color(0xFF10E09A),
    secondaryColor = Color(0xFF086B49),
    swirlColor = Color(0xFFAEFFE1),
    baseSpeedFactor = 1.00f,
    bombResistFactor = 1.06f,
    preferredTrack = TrackLayoutType.VORTEX_SPLIT,
    boostDurationFactor = 1.04f,
    trapResistFactor = 1.20f,
    pegBounceFactor = 1.02f,
    specialtyTitle = "Vortex & Trap Shield",
    abilityDescription = "Reinforced core resists slow-vortex drag and snare knockbacks while maintaining steady explosive protection.",
    advantageSummary = "Steady dark-horse contender in Vortex Split and trap-crowded tracks.",
  ),
  MarbleProfile(
    id = 5,
    name = "Amethyst Bolt",
    shortName = "AMETHYST",
    primaryColor = Color(0xFFB066FF),
    secondaryColor = Color(0xFF531B9E),
    swirlColor = Color(0xFFE6CCFF),
    baseSpeedFactor = 1.02f,
    bombResistFactor = 0.99f,
    preferredTrack = TrackLayoutType.NEON_SLALOM,
    boostDurationFactor = 1.10f,
    trapResistFactor = 1.08f,
    pegBounceFactor = 1.08f,
    specialtyTitle = "Slalom Agility",
    abilityDescription = "Blends brisk pace with balanced corner rebounds and quick boost pickup through angled slalom gates.",
    advantageSummary = "Built for Neon Slalom S-curves and adapts cleanly to mid-race track shifts.",
  ),
  MarbleProfile(
    id = 6,
    name = "Tangerine Drift",
    shortName = "TANGERINE",
    primaryColor = Color(0xFFFF7A2F),
    secondaryColor = Color(0xFFA63906),
    swirlColor = Color(0xFFFFD5B8),
    baseSpeedFactor = 0.99f,
    bombResistFactor = 1.03f,
    preferredTrack = TrackLayoutType.ZIGZAG_CHICANES,
    boostDurationFactor = 1.05f,
    trapResistFactor = 1.22f,
    pegBounceFactor = 1.04f,
    specialtyTitle = "Oil & Chicane Grip",
    abilityDescription = "High-traction shell shrugs off Oil Slick spinouts and slow fields while carving cleanly across wall chicanes.",
    advantageSummary = "Shines on Chicane Run and resists player-dropped Oil Slick sabotages.",
  ),
  MarbleProfile(
    id = 7,
    name = "Frost Nova",
    shortName = "FROST",
    primaryColor = Color(0xFF36F1FF),
    secondaryColor = Color(0xFF087B8A),
    swirlColor = Color(0xFFD4FDFF),
    baseSpeedFactor = 1.01f,
    bombResistFactor = 1.01f,
    preferredTrack = TrackLayoutType.BUMPER_GAUNTLET,
    boostDurationFactor = 1.18f,
    trapResistFactor = 1.04f,
    pegBounceFactor = 1.10f,
    specialtyTitle = "Cryo Glide & Sustain",
    abilityDescription = "Low-friction cryo coat extends boost bursts and glides cleanly off V-bumpers without losing forward speed.",
    advantageSummary = "Balanced powerhouse in Bumper Gauntlet with reliable mid-pack surges.",
  ),
  MarbleProfile(
    id = 8,
    name = "Magenta Spark",
    shortName = "MAGENTA",
    primaryColor = Color(0xFFFF49B8),
    secondaryColor = Color(0xFF8C145D),
    swirlColor = Color(0xFFFFC4E9),
    baseSpeedFactor = 0.98f,
    bombResistFactor = 1.05f,
    preferredTrack = TrackLayoutType.FUNNEL_CHAOS,
    boostDurationFactor = 1.08f,
    trapResistFactor = 1.18f,
    pegBounceFactor = 1.12f,
    specialtyTitle = "Chaos Defiance",
    abilityDescription = "High trap resilience and bouncy deflection turn messy multi-marble collisions into sudden lane escapes.",
    advantageSummary = "High-upside underdog in Funnel Chaos when bombs and traps scatter the leaders.",
  ),
  MarbleProfile(
    id = 9,
    name = "Lime Surge",
    shortName = "LIME",
    primaryColor = Color(0xFFA6F028),
    secondaryColor = Color(0xFF477806),
    swirlColor = Color(0xFFE7FFAD),
    baseSpeedFactor = 1.00f,
    bombResistFactor = 1.00f,
    preferredTrack = TrackLayoutType.METEOR_SHOWER,
    boostDurationFactor = 1.15f,
    trapResistFactor = 1.05f,
    pegBounceFactor = 1.16f,
    specialtyTitle = "Meteor Ricochet",
    abilityDescription = "Maximum peg elasticity converts diagonal meteor strikes into sharp downhill deflections instead of dead stops.",
    advantageSummary = "Thrives in Meteor Shower where constant peg pinballing decides the podium.",
  ),
  MarbleProfile(
    id = 10,
    name = "Titanium Ace",
    shortName = "TITAN",
    primaryColor = Color(0xFFDDE7F5),
    secondaryColor = Color(0xFF5E718F),
    swirlColor = Color(0xFFFFFFFF),
    baseSpeedFactor = 0.99f,
    bombResistFactor = 1.12f,
    preferredTrack = TrackLayoutType.FUNNEL_CHAOS,
    boostDurationFactor = 1.00f,
    trapResistFactor = 1.15f,
    pegBounceFactor = 0.98f,
    specialtyTitle = "Heavy Bomb Armor",
    abilityDescription = "Densest alloy core absorbs explosive bomb blasts and kinetic snare impacts with minimal knockback or stun.",
    advantageSummary = "Best defensive pick on bomb-heavy tracks and sabotage-filled races.",
  ),
)

data class TrailPoint(val x: Float, val y: Float, val isBoosted: Boolean)

data class MarbleState(
  val profile: MarbleProfile,
  val x: Float,
  val y: Float,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val radius: Float = MARBLE_RADIUS,
  val rollAngle: Float = 0f,
  val boostTimer: Float = 0f,
  val stunTimer: Float = 0f,
  val hitFlashTimer: Float = 0f,
  val finished: Boolean = false,
  val finishTime: Float = Float.MAX_VALUE,
  val health: Float = 100f,
  val maxHealth: Float = 100f,
  val eliminated: Boolean = false,
  val trapStuckTimer: Float = 0f,
  val rank: Int = profile.id,
  val oddsMultiplier: Float = 9.0f,
  val previousOddsMultiplier: Float = 9.0f,
  val winProbability: Float = 0.10f,
  val oddsTrend: Int = 0, // -1 odds dropped (stronger), +1 odds lengthened (underdog), 0 unchanged
  val trail: List<TrailPoint> = emptyList(),
  val boostCooldowns: Map<Int, Float> = emptyMap(),
)

data class Peg(
  val id: Int,
  val x: Float,
  val y: Float,
  val radius: Float,
  val hitGlow: Float = 0f,
)

data class TrackBarrier(
  val id: Int,
  val x1: Float,
  val y1: Float,
  val x2: Float,
  val y2: Float,
  val thickness: Float = 16f,
  val hitGlow: Float = 0f,
)

data class BoostPad(
  val id: Int,
  val x: Float,
  val y: Float,
  val width: Float = 96f,
  val height: Float = 56f,
  val angleDeg: Float = 0f,
  val flashTimer: Float = 0f,
)

data class HazardBomb(
  val id: Int,
  val x: Float,
  val y: Float,
  val radius: Float = 26f,
  val armed: Boolean = true,
  val respawnTimer: Float = 0f,
  val pulseOffset: Float = 0f,
)

data class SpinningWheel(
  val id: Int,
  val x: Float,
  val y: Float,
  val radius: Float = 94f,
  val bladeCount: Int = 4,
  val bladeThickness: Float = 14f,
  val angleRad: Float = 0f,
  val angularSpeedRad: Float = 1.9f,
  val hitGlow: Float = 0f,
)

enum class TrapType {
  SLOW_FIELD,
  SNAP_BOUNCE,
  TRACK_SHIFT,
  OIL_SLICK,
  COIN_BONUS,
}

enum class SabotageType(
  val displayName: String,
  val shortLabel: String,
  val cost: Int,
  val accentColor: Color,
) {
  OIL_SLICK(
    displayName = "Oil Slick",
    shortLabel = "OIL SLICK",
    cost = 120,
    accentColor = Color(0xFF2DD4BF),
  ),
  ADD_BOMB(
    displayName = "Add Bomb",
    shortLabel = "ADD BOMB",
    cost = 160,
    accentColor = Color(0xFFFF5E73),
  ),
  BOOST(
    displayName = "Boost",
    shortLabel = "BOOST",
    cost = 220,
    accentColor = Color(0xFFA3E635),
  ),
  TRACK_SWITCH(
    displayName = "Track Switch",
    shortLabel = "TRACK SHIFT",
    cost = 300,
    accentColor = Color(0xFFA78BFA),
  ),
  RANDOM_BALL_SWITCH(
    displayName = "Ball Switch",
    shortLabel = "BALL SWAP",
    cost = 450,
    accentColor = Color(0xFFFFC857),
  ),
}

data class TrapZone(
  val id: Int,
  val x: Float,
  val y: Float,
  val radius: Float = 66f,
  val type: TrapType,
  val pulseOffset: Float = 0f,
  val triggerFlash: Float = 0f,
  val cooldownTimer: Float = 0f,
  val consumed: Boolean = false,
)

data class Particle(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val size: Float,
  val life: Float,
  val maxLife: Float,
  val color: Color,
)

data class Shockwave(
  val x: Float,
  val y: Float,
  val radius: Float,
  val maxRadius: Float,
  val life: Float,
  val maxLife: Float,
  val color: Color,
)

data class FloatingCallout(
  val id: Int,
  val text: String,
  val x: Float,
  val y: Float,
  val life: Float,
  val maxLife: Float,
  val color: Color,
)

data class ConfettiPiece(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val rotation: Float,
  val rotSpeed: Float,
  val width: Float,
  val height: Float,
  val color: Color,
  val life: Float,
)

data class TrackData(
  val layoutType: TrackLayoutType,
  val pegs: List<Peg>,
  val barriers: List<TrackBarrier>,
  val boostPads: List<BoostPad>,
  val bombs: List<HazardBomb>,
  val spinningWheels: List<SpinningWheel> = emptyList(),
  val traps: List<TrapZone> = emptyList(),
  val seed: Long,
)

enum class RacePhase {
  BETTING,
  COUNTDOWN,
  RACING,
  FINISHED,
}

data class BetSlip(
  val marbleId: Int,
  val stake: Int,
  val lockedOdds: Float,
  val isLocked: Boolean,
) {
  val projectedPayout: Int
    get() = (stake * lockedOdds).toInt()
}

data class PlayerRecord(
  val nickname: String,
  val highScoreCoins: Int = STARTING_COINS,
  val bestWinPayout: Int = 0,
  val fastestRaceTimeSec: Float? = null,
  val totalRaces: Int = 0,
  val totalWins: Int = 0,
  val lastPlayedMs: Long = 0L,
)

data class MultiplayerPotInfo(
  val roomId: String,
  val totalPot: Int,
  val playerCount: Int,
  val winnerNicknames: List<String>,
  val winnerMarbleRank: Int,
  val myPayout: Int,
  val iAmWinner: Boolean,
  val isSplitPot: Boolean,
)

data class RaceResult(
  val raceNumber: Int,
  val playerNickname: String = "Player",
  val raceTimeSec: Float = 0f,
  val isNewBestTime: Boolean = false,
  val isNewHighScore: Boolean = false,
  val winnerMarbleId: Int,
  val winnerName: String,
  val winnerColorArgb: Long,
  val trackName: String,
  val shiftCount: Int,
  val betMarbleId: Int?,
  val betMarbleName: String?,
  val betStake: Int,
  val lockedOdds: Float,
  val winnerOdds: Float,
  val payout: Int,
  val netDelta: Int,
  val balanceAfter: Int,
  val timestampMs: Long,
  val potInfo: MultiplayerPotInfo? = null,
)

data class CoinDeltaBanner(
  val id: Long,
  val delta: Int,
  val label: String,
)

data class GameUiState(
  val raceNumber: Int = 1,
  val playerNickname: String = "Player",
  val playerRecords: List<PlayerRecord> = emptyList(),
  val phase: RacePhase = RacePhase.BETTING,
  val coins: Int = STARTING_COINS,
  val winStreak: Int = 0,
  val bestWin: Int = 0,
  val totalRaces: Int = 0,
  val totalWins: Int = 0,
  val soundEnabled: Boolean = true,
  val selectedMarbleId: Int = 1,
  val stakeAmount: Int = 100,
  val activeBet: BetSlip? = null,
  val marbles: List<MarbleState> = emptyList(),
  val track: TrackData? = null,
  val shiftCountdownSeconds: Int = 7,
  val shiftWarningActive: Boolean = false,
  val shiftFlashAlpha: Float = 0f,
  val midRaceShiftsDone: Int = 0,
  val countdownNumber: Int = 3, // 3, 2, 1, 0 = GO!
  val gateOpenProgress: Float = 0f,
  val raceElapsedSeconds: Float = 0f,
  val cameraY: Float = 0f,
  val shakeOffsetX: Float = 0f,
  val shakeOffsetY: Float = 0f,
  val shakeIntensity: Float = 0f,
  val particles: List<Particle> = emptyList(),
  val shockwaves: List<Shockwave> = emptyList(),
  val callouts: List<FloatingCallout> = emptyList(),
  val confetti: List<ConfettiPiece> = emptyList(),
  val lastResult: RaceResult? = null,
  val history: List<RaceResult> = emptyList(),
  val coinDeltaBanner: CoinDeltaBanner? = null,
  val oddsVersion: Int = 0,
  val showHistorySheet: Boolean = false,
  val showNicknameDialog: Boolean = false,
  val showSettingsDialog: Boolean = false,
  val showCoinFlipResetDialog: Boolean = false,
  val lastBankrollResetMs: Long = 0L,
  val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
  val maxDisplayHz: Int = 120,
  val signedInUserId: String? = null,
  val signedInEmail: String? = null,
  val authErrorMessage: String? = null,
  val cloudLeaderboard: List<PlayerRecord> = emptyList(),
  val gameMode: GameMode = GameMode.SOLO,
  val activeRoomId: String? = null,
  val openRooms: List<MultiplayerRoomDoc> = emptyList(),
  val myRooms: List<MultiplayerRoomDoc> = emptyList(),
  val activeRoom: MultiplayerRoomDoc? = null,
  val roomPlayers: List<RoomPlayerDoc> = emptyList(),
  val multiplayerError: String? = null,
  val multiplayerBusy: Boolean = false,
  val multiplayerSelectedLayout: TrackLayoutType = TrackLayoutType.PINBALL_PEGS,
  val multiplayerDraftMarbleId: Int = 1,
  val multiplayerDraftStake: Int = 100,
  val multiplayerStartSignal: Long = 0L,
  val aiScoutState: AiScoutState = AiScoutState.Idle,
  val aiRecapState: AiRecapState = AiRecapState.Idle,
  val timeSeconds: Float = 0f,
)
