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
)

val MARBLE_ROSTER: List<MarbleProfile> = listOf(
  MarbleProfile(1, "Crimson Comet", "CRIMSON", Color(0xFFFF3B5C), Color(0xFF9E0F2C), Color(0xFFFFC2CD), 1.03f, 0.96f, TrackLayoutType.TURBO_HIGHWAY),
  MarbleProfile(2, "Cobalt Viper", "COBALT", Color(0xFF2D8BFF), Color(0xFF0E3E8C), Color(0xFFB3DCFF), 1.01f, 1.04f, TrackLayoutType.PINBALL_PEGS),
  MarbleProfile(3, "Solar Flare", "SOLAR", Color(0xFFFFB703), Color(0xFFB06800), Color(0xFFFFF1B0), 1.02f, 0.98f, TrackLayoutType.ZIGZAG_CHICANES),
  MarbleProfile(4, "Jade Pulse", "JADE", Color(0xFF10E09A), Color(0xFF086B49), Color(0xFFAEFFE1), 1.00f, 1.06f, TrackLayoutType.VORTEX_SPLIT),
  MarbleProfile(5, "Amethyst Bolt", "AMETHYST", Color(0xFFB066FF), Color(0xFF531B9E), Color(0xFFE6CCFF), 1.02f, 0.99f, TrackLayoutType.VORTEX_SPLIT),
  MarbleProfile(6, "Tangerine Drift", "TANGERINE", Color(0xFFFF7A2F), Color(0xFFA63906), Color(0xFFFFD5B8), 0.99f, 1.03f, TrackLayoutType.ZIGZAG_CHICANES),
  MarbleProfile(7, "Frost Nova", "FROST", Color(0xFF36F1FF), Color(0xFF087B8A), Color(0xFFD4FDFF), 1.01f, 1.01f, TrackLayoutType.TURBO_HIGHWAY),
  MarbleProfile(8, "Magenta Spark", "MAGENTA", Color(0xFFFF49B8), Color(0xFF8C145D), Color(0xFFFFC4E9), 0.98f, 1.05f, TrackLayoutType.FUNNEL_CHAOS),
  MarbleProfile(9, "Lime Surge", "LIME", Color(0xFFA6F028), Color(0xFF477806), Color(0xFFE7FFAD), 1.00f, 1.00f, TrackLayoutType.PINBALL_PEGS),
  MarbleProfile(10, "Titanium Ace", "TITAN", Color(0xFFDDE7F5), Color(0xFF5E718F), Color(0xFFFFFFFF), 0.99f, 1.08f, TrackLayoutType.FUNNEL_CHAOS),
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
