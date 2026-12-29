package com.example.game

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRecapState
import com.example.ai.AiScoutState
import com.example.ai.GeminiRaceAnalyst
import com.example.audio.SoundEngine
import com.example.data.CloudSyncRepository
import com.example.data.MarbleBankPrefs
import com.example.data.MultiplayerRepository
import com.example.data.SavedBankSnapshot
import com.example.game.multiplayer.GameMode
import com.example.game.multiplayer.RaceSeedSpec
import com.example.game.multiplayer.RoomStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

class MarbleRushViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs = MarbleBankPrefs(application)
  private val cloudRepo by lazy { CloudSyncRepository(application) }
  private val multiplayerRepo by lazy { MultiplayerRepository(application) }
  private val aiAnalyst by lazy { GeminiRaceAnalyst() }
  private val sound = SoundEngine()
  private val rng = Random(System.currentTimeMillis())
  private var raceRng: Random = rng

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var preRaceShiftJob: Job? = null
  private var countdownJob: Job? = null
  private var bannerClearJob: Job? = null
  private var leaderboardJob: Job? = null
  private var openRoomsJob: Job? = null
  private var myRoomsJob: Job? = null
  private var activeRoomJob: Job? = null
  private var roomPlayersJob: Job? = null
  private var aiScoutJob: Job? = null
  private var aiRecapJob: Job? = null
  private var lastLaunchedRoomSeed: Long? = null
  private var lastOddsTickTime = 0f
  private var midShift1Triggered = false
  private var midShift2Triggered = false
  private var midShift1WarningSent = false
  private var midShift2WarningSent = false
  private var shiftTriggerProgress1 = 0.34f
  private var shiftTriggerProgress2 = 0.67f
  private var raceShiftCount = 0
  private var bannerIdCounter = 1L

  init {
    val saved = prefs.load()
    sound.isEnabled = saved.soundEnabled
    val initialLayout = TrackGenerator.pickNextLayout(null, rng)
    val initialTrack = TrackGenerator.generateTrack(initialLayout, rng.nextLong())
    val initialMarbles = TrackGenerator.createStartingMarbles(initialTrack, rng)
    val defaultStake = if (saved.coins >= 100) 100 else saved.coins.coerceAtLeast(0)

    _uiState.value = GameUiState(
      raceNumber = saved.raceNumber,
      playerNickname = saved.playerNickname,
      playerRecords = saved.playerRecords,
      coins = saved.coins,
      winStreak = saved.winStreak,
      bestWin = saved.bestWin,
      totalRaces = saved.totalRaces,
      totalWins = saved.totalWins,
      soundEnabled = saved.soundEnabled,
      graphicsQuality = saved.graphicsQuality,
      selectedMarbleId = 1,
      stakeAmount = defaultStake,
      marbles = initialMarbles,
      track = initialTrack,
      shiftCountdownSeconds = PRE_RACE_SHIFT_INTERVAL_SEC,
      history = saved.history,
      lastBankrollResetMs = saved.lastBankrollResetMs,
    )
    startPreRaceShiftTimer()
  }

  private fun persistCurrentState(state: GameUiState) {
    prefs.save(
      SavedBankSnapshot(
        playerNickname = state.playerNickname,
        playerRecords = state.playerRecords,
        coins = state.coins,
        winStreak = state.winStreak,
        bestWin = state.bestWin,
        totalRaces = state.totalRaces,
        totalWins = state.totalWins,
        soundEnabled = state.soundEnabled,
        graphicsQuality = state.graphicsQuality,
        raceNumber = state.raceNumber,
        history = state.history,
        lastBankrollResetMs = state.lastBankrollResetMs,
      )
    )
  }

  fun setSettingsDialogVisible(visible: Boolean) {
    if (visible) sound.playChipSelect()
    _uiState.update { it.copy(showSettingsDialog = visible) }
  }

  fun setGraphicsQuality(quality: GraphicsQuality) {
    sound.playChipSelect()
    _uiState.update { state ->
      val updated = state.copy(graphicsQuality = quality)
      persistCurrentState(updated)
      updated
    }
  }

  fun setMaxDisplayHz(maxHz: Int) {
    _uiState.update { it.copy(maxDisplayHz = maxHz.coerceAtLeast(60)) }
  }

  fun setNicknameDialogVisible(visible: Boolean) {
    if (visible) sound.playChipSelect()
    _uiState.update { it.copy(showNicknameDialog = visible, authErrorMessage = null) }
  }

  fun setAuthError(message: String?) {
    _uiState.update { it.copy(authErrorMessage = message) }
  }

  fun onAuthStateChanged() {
    val user = try {
      Firebase.auth.currentUser
    } catch (_: Exception) {
      null
    }
    if (user == null) {
      leaderboardJob?.cancel()
      leaderboardJob = null
      stopLobbyObservers()
      stopActiveRoomObservers()
      _uiState.update {
        it.copy(
          signedInUserId = null,
          signedInEmail = null,
          cloudLeaderboard = emptyList(),
          openRooms = emptyList(),
          myRooms = emptyList(),
          activeRoom = null,
          roomPlayers = emptyList(),
          activeRoomId = null,
          gameMode = GameMode.SOLO,
        )
      }
      return
    }

    val uid = user.uid
    val email = user.email
    _uiState.update {
      it.copy(
        signedInUserId = uid,
        signedInEmail = email,
        authErrorMessage = null,
      )
    }

    // Fetch existing cloud profile or seed it from local progress
    viewModelScope.launch {
      cloudRepo.fetchMyProfile().onSuccess { profile ->
        if (profile != null) {
          val cloudTimeSec = profile.fastestRaceTimeMs?.let { it / 1000f }
          _uiState.update { state ->
            val mergedCoins = maxOf(state.coins, profile.coins.toInt())
            val mergedBest = maxOf(state.bestWin, profile.bestWin.toInt())
            val mergedHigh = maxOf(mergedCoins, profile.highScoreCoins.toInt())
            val mergedRaces = maxOf(state.totalRaces, profile.totalRaces.toInt())
            val mergedWins = maxOf(state.totalWins, profile.totalWins.toInt())
            val nick = if (state.playerNickname == "Player" && profile.nickname.isNotBlank()) {
              profile.nickname
            } else {
              state.playerNickname
            }
            val existingLocalRec = state.playerRecords.firstOrNull { it.nickname.equals(nick, ignoreCase = true) }
            val mergedTime = listOfNotNull(existingLocalRec?.fastestRaceTimeSec, cloudTimeSec).minOrNull()
            val updatedRec = PlayerRecord(
              nickname = nick,
              highScoreCoins = maxOf(existingLocalRec?.highScoreCoins ?: 0, mergedHigh),
              bestWinPayout = maxOf(existingLocalRec?.bestWinPayout ?: 0, mergedBest),
              fastestRaceTimeSec = mergedTime,
              totalRaces = maxOf(existingLocalRec?.totalRaces ?: 0, mergedRaces),
              totalWins = maxOf(existingLocalRec?.totalWins ?: 0, mergedWins),
              lastPlayedMs = System.currentTimeMillis(),
            )
            val nextRecords = sortRecords(
              state.playerRecords.filterNot { it.nickname.equals(nick, ignoreCase = true) } + updatedRec
            )
            val updated = state.copy(
              playerNickname = nick,
              coins = mergedCoins,
              winStreak = maxOf(state.winStreak, profile.winStreak.toInt()),
              bestWin = mergedBest,
              totalRaces = mergedRaces,
              totalWins = mergedWins,
              playerRecords = nextRecords,
            )
            persistCurrentState(updated)
            updated
          }
        } else {
          // Prefer Google display name on brand-new account if still default "Player"
          val suggested = user.displayName?.trim()?.take(16)?.ifEmpty { null }
          if (suggested != null && _uiState.value.playerNickname == "Player") {
            _uiState.update { it.copy(playerNickname = suggested) }
          }
        }
        pushCurrentStateToCloud()
      }
    }

    // Observe global non-PII leaderboard with two-tier CancellationException unwrapping
    leaderboardJob?.cancel()
    leaderboardJob = viewModelScope.launch {
      cloudRepo.observeLeaderboard()
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          // Keep local leaderboard visible on transient offline errors
        }
        .collect { entries ->
          val mapped = entries.map { e ->
            PlayerRecord(
              nickname = e.nickname,
              highScoreCoins = e.highScoreCoins.toInt(),
              bestWinPayout = e.bestWinPayout.toInt(),
              fastestRaceTimeSec = e.fastestRaceTimeMs?.let { it / 1000f },
              totalRaces = e.totalRaces.toInt(),
              totalWins = e.totalWins.toInt(),
            )
          }
          _uiState.update { it.copy(cloudLeaderboard = mapped) }
        }
    }
  }

  private fun pushCurrentStateToCloud() {
    val state = _uiState.value
    if (state.signedInUserId.isNullOrBlank()) return
    val rec = state.playerRecords.firstOrNull { it.nickname.equals(state.playerNickname, ignoreCase = true) }
    val highScore = maxOf(rec?.highScoreCoins ?: STARTING_COINS, state.coins)
    val bestTimeMs = rec?.fastestRaceTimeSec?.let { (it * 1000f).toLong().coerceAtLeast(1L) }
    viewModelScope.launch {
      cloudRepo.syncProfileAndLeaderboard(
        nickname = state.playerNickname,
        coins = state.coins,
        winStreak = state.winStreak,
        bestWin = state.bestWin,
        highScoreCoins = highScore,
        fastestRaceTimeMs = bestTimeMs,
        totalRaces = state.totalRaces,
        totalWins = state.totalWins,
      )
    }
  }

  fun setNickname(rawName: String) {
    val clean = rawName.trim().take(16).ifEmpty { "Player" }
    sound.playChipSelect()
    _uiState.update { state ->
      val exists = state.playerRecords.any { it.nickname.equals(clean, ignoreCase = true) }
      val nextRecords = if (exists) {
        state.playerRecords.map {
          if (it.nickname.equals(clean, ignoreCase = true)) {
            it.copy(nickname = clean, lastPlayedMs = System.currentTimeMillis())
          } else {
            it
          }
        }
      } else {
        state.playerRecords + PlayerRecord(
          nickname = clean,
          highScoreCoins = STARTING_COINS,
          lastPlayedMs = System.currentTimeMillis(),
        )
      }
      val updated = state.copy(
        playerNickname = clean,
        playerRecords = sortRecords(nextRecords),
        showNicknameDialog = false,
      )
      persistCurrentState(updated)
      updated
    }
    pushCurrentStateToCloud()
  }

  private fun sortRecords(records: List<PlayerRecord>): List<PlayerRecord> {
    return records.sortedWith(
      compareByDescending<PlayerRecord> { it.highScoreCoins }
        .thenBy { it.fastestRaceTimeSec ?: Float.MAX_VALUE }
    )
  }

  fun toggleSound() {
    _uiState.update { state ->
      val enabled = !state.soundEnabled
      sound.isEnabled = enabled
      if (enabled) sound.playChipSelect()
      val updated = state.copy(soundEnabled = enabled)
      persistCurrentState(updated)
      updated
    }
  }

  fun setHistorySheetVisible(visible: Boolean) {
    if (visible) sound.playChipSelect()
    _uiState.update { it.copy(showHistorySheet = visible) }
  }

  fun selectMarble(marbleId: Int) {
    if (_uiState.value.phase != RacePhase.BETTING) return
    sound.playChipSelect()
    _uiState.update { it.copy(selectedMarbleId = marbleId) }
  }

  fun requestAiScout() {
    val state = _uiState.value
    val track = state.track ?: return
    if (state.phase != RacePhase.BETTING || state.marbles.isEmpty()) return
    sound.playChipSelect()
    aiScoutJob?.cancel()
    _uiState.update { it.copy(aiScoutState = AiScoutState.Loading) }
    aiScoutJob = viewModelScope.launch {
      val result = aiAnalyst.scoutNextRace(
        track = track,
        marbles = state.marbles,
        currentCoins = state.coins,
      )
      _uiState.update { it.copy(aiScoutState = result) }
    }
  }

  fun dismissAiScout() {
    aiScoutJob?.cancel()
    _uiState.update { it.copy(aiScoutState = AiScoutState.Idle) }
  }

  fun requestAiRecap() {
    val result = _uiState.value.lastResult ?: return
    sound.playChipSelect()
    aiRecapJob?.cancel()
    aiRecapJob = viewModelScope.launch {
      aiAnalyst.streamRaceRecap(result) { nextState ->
        _uiState.update { it.copy(aiRecapState = nextState) }
      }
    }
  }

  fun setStake(amount: Int) {
    if (_uiState.value.phase != RacePhase.BETTING) return
    sound.playCoinTick()
    _uiState.update { state ->
      val clamped = amount.coerceIn(0, state.coins)
      state.copy(stakeAmount = clamped)
    }
  }

  fun adjustStake(delta: Int) {
    setStake(_uiState.value.stakeAmount + delta)
  }

  fun setMaxStake() {
    setStake(_uiState.value.coins)
  }

  fun remainingResetCooldownMs(nowMs: Long = System.currentTimeMillis()): Long {
    val last = _uiState.value.lastBankrollResetMs
    if (last <= 0L) return 0L
    return (last + BANKROLL_RESET_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
  }

  fun openCoinFlipResetDialog() {
    sound.playChipSelect()
    _uiState.update { it.copy(showCoinFlipResetDialog = true) }
  }

  fun dismissCoinFlipResetDialog() {
    _uiState.update { it.copy(showCoinFlipResetDialog = false) }
  }

  /**
   * Flips to reset the bankroll to 100, 250, 500, or 750 coins.
   * Enforces a strict 3-minute persisted cooldown between resets.
   * Returns the awarded coin amount, or null if still on cooldown.
   */
  fun performCoinFlipBankrollReset(): Int? {
    val now = System.currentTimeMillis()
    if (remainingResetCooldownMs(now) > 0L) {
      return null
    }
    val awardedCoins = RESET_COIN_OPTIONS[rng.nextInt(RESET_COIN_OPTIONS.size)]
    if (awardedCoins >= 500) {
      sound.playWinFanfare()
    } else {
      sound.playChipSelect()
    }
    _uiState.update { state ->
      val updated = state.copy(
        coins = awardedCoins,
        winStreak = 0,
        stakeAmount = 100.coerceAtMost(awardedCoins),
        lastBankrollResetMs = now,
      )
      persistCurrentState(updated)
      updated
    }
    showCoinBanner(awardedCoins, "COIN FLIP: $awardedCoins!")
    pushCurrentStateToCloud()
    return awardedCoins
  }

  fun refillCoins() {
    openCoinFlipResetDialog()
  }

  fun resetBankroll() {
    openCoinFlipResetDialog()
  }

  /**
   * Lets players spend coins/winnings during a live solo race to trigger sabotages.
   * Pricing scales with race impact: Oil Slick (120), Add Bomb (160), Boost (220),
   * Track Switch (300), and Random Ball Switch (450).
   */
  fun triggerSabotage(type: SabotageType) {
    val state = _uiState.value
    if (state.phase != RacePhase.RACING) return
    if (state.gameMode != GameMode.SOLO) return
    val currentTrack = state.track ?: return
    if (state.coins < type.cost) return

    val unfinished = state.marbles.filter { !it.finished && !it.eliminated }
    if (unfinished.isEmpty()) return
    val leader = unfinished.maxByOrNull { it.y } ?: return
    val targetY = (leader.y + 185f).coerceIn(START_LINE_Y + 120f, FINISH_LINE_Y - 120f)
    val nextCalloutBaseId = (state.callouts.maxOfOrNull { it.id } ?: 0) + 1
    val remainingCoins = state.coins - type.cost

    when (type) {
      SabotageType.OIL_SLICK -> {
        val oilX = leader.x.coerceIn(130f, TRACK_WORLD_WIDTH - 130f)
        val nextTrapId = (currentTrack.traps.maxOfOrNull { it.id } ?: 0) + 1
        val slick = TrapZone(
          id = nextTrapId,
          x = oilX,
          y = targetY,
          radius = 78f,
          type = TrapType.OIL_SLICK,
          pulseOffset = rng.nextFloat() * 6.28f,
          triggerFlash = 0.9f,
          cooldownTimer = 0f,
        )
        sound.playTrackShift()
        _uiState.update { s ->
          val updated = s.copy(
            coins = remainingCoins,
            track = currentTrack.copy(traps = currentTrack.traps + slick),
            shockwaves = s.shockwaves + Shockwave(oilX, targetY, 16f, 125f, 0.45f, 0.45f, type.accentColor),
            callouts = (s.callouts + FloatingCallout(nextCalloutBaseId, "OIL SLICK!", oilX, targetY - 40f, 1.0f, 1.0f, type.accentColor)).takeLast(8),
            shakeIntensity = maxOf(s.shakeIntensity, 5f),
          )
          persistCurrentState(updated)
          updated
        }
      }

      SabotageType.ADD_BOMB -> {
        val bombX = (leader.x + (rng.nextFloat() - 0.5f) * 80f).coerceIn(120f, TRACK_WORLD_WIDTH - 120f)
        val bombY = (leader.y + 195f).coerceIn(START_LINE_Y + 120f, FINISH_LINE_Y - 120f)
        val nextBombId = (currentTrack.bombs.maxOfOrNull { it.id } ?: 0) + 1
        val bomb = HazardBomb(
          id = nextBombId,
          x = bombX,
          y = bombY,
          radius = 30f,
          armed = true,
          pulseOffset = rng.nextFloat() * 6.28f,
        )
        sound.playBomb()
        _uiState.update { s ->
          val updated = s.copy(
            coins = remainingCoins,
            track = currentTrack.copy(bombs = currentTrack.bombs + bomb),
            shockwaves = s.shockwaves + Shockwave(bombX, bombY, 14f, 120f, 0.42f, 0.42f, type.accentColor),
            callouts = (s.callouts + FloatingCallout(nextCalloutBaseId, "BOMB ADDED!", bombX, bombY - 42f, 1.0f, 1.0f, type.accentColor)).takeLast(8),
            shakeIntensity = maxOf(s.shakeIntensity, 8f),
          )
          persistCurrentState(updated)
          updated
        }
      }

      SabotageType.BOOST -> {
        val targetMarbleId = state.activeBet?.marbleId ?: state.selectedMarbleId
        val targetMarble = unfinished.firstOrNull { it.profile.id == targetMarbleId } ?: leader
        val boostedMarbles = state.marbles.map { m ->
          if (m.profile.id == targetMarble.profile.id && !m.finished && !m.eliminated) {
            m.copy(
              boostTimer = maxOf(m.boostTimer, 2.6f),
              vy = maxOf(m.vy, 620f),
              stunTimer = 0f,
              hitFlashTimer = 0.4f,
            )
          } else {
            m
          }
        }
        sound.playBoost()
        _uiState.update { s ->
          val updated = s.copy(
            coins = remainingCoins,
            marbles = boostedMarbles,
            shockwaves = s.shockwaves + Shockwave(targetMarble.x, targetMarble.y, 14f, 130f, 0.45f, 0.45f, type.accentColor),
            callouts = (s.callouts + FloatingCallout(nextCalloutBaseId, "BOOSTED #${targetMarble.profile.id}!", targetMarble.x, targetMarble.y - 42f, 1.05f, 1.05f, type.accentColor)).takeLast(8),
            shakeIntensity = maxOf(s.shakeIntensity, 7f),
          )
          persistCurrentState(updated)
          updated
        }
      }

      SabotageType.TRACK_SWITCH -> {
        _uiState.update { s ->
          val updated = s.copy(coins = remainingCoins)
          persistCurrentState(updated)
          updated
        }
        triggerInlineMidRaceShift(state.marbles, currentTrack)
      }

      SabotageType.RANDOM_BALL_SWITCH -> {
        if (unfinished.size < 2) return
        val picked = unfinished.shuffled(rng).take(2)
        val a = picked[0]
        val b = picked[1]
        val swappedMarbles = state.marbles.map { m ->
          when (m.profile.id) {
            a.profile.id -> m.copy(
              x = b.x,
              y = b.y,
              vx = b.vx,
              vy = b.vy,
              trail = emptyList(),
              hitFlashTimer = 0.55f,
            )
            b.profile.id -> m.copy(
              x = a.x,
              y = a.y,
              vx = a.vx,
              vy = a.vy,
              trail = emptyList(),
              hitFlashTimer = 0.55f,
            )
            else -> m
          }
        }
        val reranked = TrackGenerator.recalculateOdds(swappedMarbles, currentTrack, isPreRace = false, rng = rng)
        sound.playWinFanfare()
        _uiState.update { s ->
          val swapLabel = "SWAP! #${a.profile.id} ↔ #${b.profile.id}"
          val updated = s.copy(
            coins = remainingCoins,
            marbles = reranked,
            oddsVersion = s.oddsVersion + 1,
            shockwaves = s.shockwaves +
              Shockwave(a.x, a.y, 14f, 140f, 0.52f, 0.52f, type.accentColor) +
              Shockwave(b.x, b.y, 14f, 140f, 0.52f, 0.52f, com.example.ui.theme.ElectricCyan),
            callouts = (s.callouts + FloatingCallout(nextCalloutBaseId, swapLabel, (a.x + b.x) / 2f, maxOf(a.y, b.y) - 44f, 1.3f, 1.3f, type.accentColor)).takeLast(8),
            shakeIntensity = maxOf(s.shakeIntensity, 12f),
          )
          persistCurrentState(updated)
          updated
        }
      }
    }

    showCoinBanner(-type.cost, "${type.shortLabel} DEPLOYED!")
    pushCurrentStateToCloud()
  }

  fun clearHistory() {
    sound.playChipSelect()
    _uiState.update { state ->
      val updated = state.copy(history = emptyList())
      persistCurrentState(updated)
      updated
    }
  }

  fun manualShiftTrack() {
    val state = _uiState.value
    if (state.phase != RacePhase.BETTING) return
    performTrackShift(isMidRace = false)
    _uiState.update { it.copy(shiftCountdownSeconds = PRE_RACE_SHIFT_INTERVAL_SEC) }
  }

  private fun startPreRaceShiftTimer() {
    preRaceShiftJob?.cancel()
    // Track shifts now happen strictly when a marble hits a Change Track trap during a race.
  }

  private fun performTrackShift(isMidRace: Boolean) {
    val current = _uiState.value
    val currentTrack = current.track ?: return
    val nextLayout = TrackGenerator.pickNextLayout(currentTrack.layoutType, rng)
    val nextTrack = TrackGenerator.generateTrack(
      layoutType = nextLayout,
      seed = rng.nextLong(),
      existingMarbles = if (isMidRace) current.marbles else emptyList(),
    )
    val updatedMarbles = TrackGenerator.recalculateOdds(
      marbles = current.marbles,
      track = nextTrack,
      isPreRace = !isMidRace,
      rng = rng,
    )
    if (isMidRace) raceShiftCount++
    sound.playTrackShift()
    _uiState.update { state ->
      state.copy(
        track = nextTrack,
        marbles = updatedMarbles,
        shiftFlashAlpha = 1f,
        shiftWarningActive = false,
        midRaceShiftsDone = if (isMidRace) raceShiftCount else 0,
        oddsVersion = state.oddsVersion + 1,
        shakeIntensity = maxOf(state.shakeIntensity, if (isMidRace) 12f else 5f),
        aiScoutState = if (!isMidRace && state.aiScoutState is AiScoutState.Success) AiScoutState.Idle else state.aiScoutState,
      )
    }
  }

  fun startRace() {
    val state = _uiState.value
    if (state.phase != RacePhase.BETTING) return

    preRaceShiftJob?.cancel()
    countdownJob?.cancel()

    val validStake = state.stakeAmount.coerceIn(0, state.coins)
    val pickedMarble = state.marbles.firstOrNull { it.profile.id == state.selectedMarbleId }
    val betSlip = if (validStake > 0 && pickedMarble != null) {
      BetSlip(
        marbleId = pickedMarble.profile.id,
        stake = validStake,
        lockedOdds = pickedMarble.oddsMultiplier,
        isLocked = true,
      )
    } else {
      null
    }

    val updatedCoins = if (betSlip != null) state.coins - betSlip.stake else state.coins
    if (betSlip != null) {
      showCoinBanner(-betSlip.stake, "WAGER LOCKED @ x${formatOdds(betSlip.lockedOdds)}")
    }

    shiftTriggerProgress1 = 0.46f + rng.nextFloat() * 0.14f
    shiftTriggerProgress2 = 1.0f
    midShift1Triggered = false
    midShift2Triggered = true
    midShift1WarningSent = false
    midShift2WarningSent = true
    lastOddsTickTime = 0f
    raceShiftCount = 0

    _uiState.update { s ->
      val updated = s.copy(
        phase = RacePhase.COUNTDOWN,
        coins = updatedCoins,
        activeBet = betSlip,
        countdownNumber = 3,
        gateOpenProgress = 0f,
        raceElapsedSeconds = 0f,
        cameraY = 0f,
        particles = emptyList(),
        shockwaves = emptyList(),
        callouts = emptyList(),
        confetti = emptyList(),
        lastResult = null,
        aiRecapState = AiRecapState.Idle,
        shiftWarningActive = false,
        midRaceShiftsDone = 0,
      )
      persistCurrentState(updated)
      updated
    }

    countdownJob = viewModelScope.launch {
      sound.playCountdownBeep(isGo = false)
      delay(650L)
      _uiState.update { it.copy(countdownNumber = 2) }
      sound.playCountdownBeep(isGo = false)
      delay(650L)
      _uiState.update { it.copy(countdownNumber = 1) }
      sound.playCountdownBeep(isGo = false)
      delay(650L)
      _uiState.update { it.copy(countdownNumber = 0, phase = RacePhase.RACING) }
      sound.playCountdownBeep(isGo = true)
      sound.playGateDrop()
    }
  }

  fun stepFrame(rawDt: Float) {
    val dt = rawDt.coerceIn(0.001f, 0.045f)
    val state = _uiState.value
    val track = state.track ?: return

    val nextTime = state.timeSeconds + dt
    val nextShiftFlash = (state.shiftFlashAlpha - dt * 1.4f).coerceAtLeast(0f)

    // Decay screen shake
    val nextShake = (state.shakeIntensity - dt * 36f).coerceAtLeast(0f)
    val shakeX = if (nextShake > 0.2f) (rng.nextFloat() - 0.5f) * 2f * nextShake else 0f
    val shakeY = if (nextShake > 0.2f) (rng.nextFloat() - 0.5f) * 2f * nextShake else 0f

    if (state.phase == RacePhase.BETTING || state.phase == RacePhase.COUNTDOWN) {
      _uiState.update {
        it.copy(
          timeSeconds = nextTime,
          shiftFlashAlpha = nextShiftFlash,
          shakeIntensity = nextShake,
          shakeOffsetX = shakeX,
          shakeOffsetY = shakeY,
        )
      }
      return
    }

    val isRacing = state.phase == RacePhase.RACING
    val nextGate = (state.gateOpenProgress + dt * 4.5f).coerceAtMost(1f)
    val nextElapsed = if (isRacing) state.raceElapsedSeconds + dt else state.raceElapsedSeconds

    val playerMarbleId = state.activeBet?.marbleId ?: state.selectedMarbleId
    val result = MarblePhysicsEngine.step(
      dt = dt,
      raceTime = state.raceElapsedSeconds,
      isRacing = true, // keep marbles coasting smoothly after finish!
      marblesInput = state.marbles,
      trackInput = track,
      particlesInput = state.particles,
      shockwavesInput = state.shockwaves,
      calloutsInput = state.callouts,
      confettiInput = state.confetti,
      rng = raceRng,
      graphicsQuality = state.graphicsQuality,
      playerMarbleId = playerMarbleId,
    )

    if (result.pegHits > 0) sound.playPegClink()
    if (result.boostHits > 0) sound.playBoost()
    if (result.bombHits > 0) sound.playBomb()

    val earnedBonusCoins = if (isRacing) result.bonusCoinsCollected else 0
    if (earnedBonusCoins > 0) {
      sound.playCoinTick()
      showCoinBanner(earnedBonusCoins, "TRACK COIN BONUS!")
    }

    // Compute camera tracking the surviving lead pack smoothly
    val leadY = result.marbles.filter { !it.eliminated }.maxOfOrNull { it.y }
      ?: result.marbles.maxOfOrNull { it.y }
      ?: START_LINE_Y
    val targetCameraY = (leadY - 620f).coerceIn(0f, TRACK_WORLD_LENGTH - 1500f)
    val smoothCamY = state.cameraY + (targetCameraY - state.cameraY) * (dt * 6.5f).coerceAtMost(1f)

    // Track changes happen ONLY when a marble hits a Change Track trap!
    if (isRacing && result.winnerMarbleId == null && result.trackShiftTriggered) {
      triggerInlineMidRaceShift(result.marbles, result.track)
      return
    }
    val showShiftWarning = false

    // Live odds recalculation during race every 0.55s
    var updatedMarbles = result.marbles
    var updatedOddsVersion = state.oddsVersion
    if (isRacing && nextElapsed - lastOddsTickTime >= 0.55f) {
      lastOddsTickTime = nextElapsed
      updatedMarbles = TrackGenerator.recalculateOdds(updatedMarbles, result.track, isPreRace = false, rng = rng)
      updatedOddsVersion++
    }

    // Handle finish! Strictly 1 winner (or top winner takes the pot in Multiplayer).
    if (isRacing && result.winnerMarbleId != null) {
      val winner = updatedMarbles.first { it.profile.id == result.winnerMarbleId }
      val bet = state.activeBet
      val isMultiplayer = state.gameMode == GameMode.MULTIPLAYER_ROOM && state.activeRoom != null
      val finishRaceTime = if (winner.finishTime < Float.MAX_VALUE) winner.finishTime else nextElapsed
      val activeNick = state.playerNickname

      val potInfo: MultiplayerPotInfo?
      val didBet: Boolean
      val wonBet: Boolean
      val payout: Int
      val netDelta: Int

      if (isMultiplayer) {
        val room = state.activeRoom!!
        val players = state.roomPlayers
        val totalPot = players.sumOf { it.stake.toInt().coerceAtLeast(0) }
        val rankByMarbleId = updatedMarbles.associate { it.profile.id to it.rank }
        val contenders = players.filter { it.stake > 0L }.ifEmpty { players }
        val bestRank = contenders.minOfOrNull { rankByMarbleId[it.selectedMarbleId.toInt()] ?: 11 } ?: 1
        val topWinners = contenders.filter { (rankByMarbleId[it.selectedMarbleId.toInt()] ?: 11) == bestRank }
        val sharePerWinner = if (topWinners.isNotEmpty() && totalPot > 0) totalPot / topWinners.size else 0
        val myUid = state.signedInUserId
        val iAmWinner = myUid != null && topWinners.any { it.userId == myUid }
        didBet = bet != null && bet.stake > 0
        wonBet = iAmWinner && totalPot > 0
        payout = if (wonBet) sharePerWinner else 0
        netDelta = payout - (bet?.stake ?: 0)
        potInfo = MultiplayerPotInfo(
          roomId = room.roomId,
          totalPot = totalPot,
          playerCount = players.size,
          winnerNicknames = topWinners.map { it.nickname }.ifEmpty { listOf(activeNick) },
          winnerMarbleRank = bestRank,
          myPayout = payout,
          iAmWinner = iAmWinner,
          isSplitPot = topWinners.size > 1,
        )
        if (myUid != null && myUid == room.hostUserId) {
          viewModelScope.launch {
            multiplayerRepo.finishRace(room.roomId, winner.profile.id)
          }
        }
      } else {
        potInfo = null
        didBet = bet != null
        wonBet = bet != null && bet.marbleId == winner.profile.id
        payout = if (wonBet && bet != null) (bet.stake * bet.lockedOdds).roundToInt() else 0
        netDelta = when {
          bet == null -> 0
          wonBet -> payout - bet.stake
          else -> -bet.stake
        }
      }

      val newCoins = state.coins + earnedBonusCoins + payout
      val newStreak = if (wonBet) state.winStreak + 1 else if (didBet) 0 else state.winStreak
      val newBestWin = if (wonBet && payout > state.bestWin) payout else state.bestWin
      val newTotalRaces = state.totalRaces + 1
      val newTotalWins = state.totalWins + (if (wonBet) 1 else 0)

      val betMarbleName = bet?.let { b -> MARBLE_ROSTER.firstOrNull { it.id == b.marbleId }?.shortName }
      val existingRec = state.playerRecords.firstOrNull { it.nickname.equals(activeNick, ignoreCase = true) }
      val prevBestTime = existingRec?.fastestRaceTimeSec
      val prevHighScore = existingRec?.highScoreCoins ?: STARTING_COINS
      val isNewBestTime = prevBestTime == null || finishRaceTime < prevBestTime
      val isNewHighScore = newCoins > prevHighScore

      val updatedRec = PlayerRecord(
        nickname = activeNick,
        highScoreCoins = maxOf(prevHighScore, newCoins),
        bestWinPayout = maxOf(existingRec?.bestWinPayout ?: 0, if (wonBet) payout else 0),
        fastestRaceTimeSec = if (isNewBestTime) finishRaceTime else prevBestTime,
        totalRaces = (existingRec?.totalRaces ?: 0) + 1,
        totalWins = (existingRec?.totalWins ?: 0) + (if (wonBet) 1 else 0),
        lastPlayedMs = System.currentTimeMillis(),
      )
      val nextRecords = sortRecords(
        state.playerRecords.filterNot { it.nickname.equals(activeNick, ignoreCase = true) } + updatedRec
      )

      val raceReceipt = RaceResult(
        raceNumber = state.raceNumber,
        playerNickname = activeNick,
        raceTimeSec = finishRaceTime,
        isNewBestTime = isNewBestTime,
        isNewHighScore = isNewHighScore,
        winnerMarbleId = winner.profile.id,
        winnerName = winner.profile.name,
        winnerColorArgb = colorToArgbLong(winner.profile.primaryColor),
        trackName = result.track.layoutType.displayName,
        shiftCount = raceShiftCount,
        betMarbleId = bet?.marbleId,
        betMarbleName = betMarbleName,
        betStake = bet?.stake ?: 0,
        lockedOdds = bet?.lockedOdds ?: 0f,
        winnerOdds = winner.oddsMultiplier,
        payout = payout,
        netDelta = netDelta,
        balanceAfter = newCoins,
        timestampMs = SystemClock.elapsedRealtime(),
        potInfo = potInfo,
      )

      if (wonBet) {
        sound.playWinFanfare()
        showCoinBanner(
          payout,
          when {
            potInfo != null && potInfo.isSplitPot -> "SPLIT POT WIN!"
            potInfo != null -> "WINNER TAKES POT!"
            isNewHighScore -> "NEW HIGHSCORE!"
            else -> "WIN PAYOUT!"
          },
        )
      } else if (didBet) {
        sound.playLoseTone()
      } else {
        sound.playWinFanfare()
      }

      _uiState.update { s ->
        val updated = s.copy(
          phase = RacePhase.FINISHED,
          coins = newCoins,
          winStreak = newStreak,
          bestWin = newBestWin,
          totalRaces = newTotalRaces,
          totalWins = newTotalWins,
          playerRecords = nextRecords,
          marbles = updatedMarbles,
          track = result.track,
          gateOpenProgress = nextGate,
          raceElapsedSeconds = nextElapsed,
          cameraY = smoothCamY,
          shakeIntensity = maxOf(nextShake, result.shakeAdded),
          shakeOffsetX = shakeX,
          shakeOffsetY = shakeY,
          particles = result.particles,
          shockwaves = result.shockwaves,
          callouts = result.callouts,
          confetti = result.confetti,
          shiftFlashAlpha = nextShiftFlash,
          shiftWarningActive = false,
          lastResult = raceReceipt,
          history = (listOf(raceReceipt) + s.history).take(25),
          oddsVersion = updatedOddsVersion,
          timeSeconds = nextTime,
        )
        persistCurrentState(updated)
        updated
      }
      pushCurrentStateToCloud()
      return
    }

    _uiState.update { s ->
      val updated = s.copy(
        coins = s.coins + earnedBonusCoins,
        marbles = updatedMarbles,
        track = result.track,
        gateOpenProgress = nextGate,
        raceElapsedSeconds = nextElapsed,
        cameraY = smoothCamY,
        shakeIntensity = maxOf(nextShake, result.shakeAdded),
        shakeOffsetX = shakeX,
        shakeOffsetY = shakeY,
        particles = result.particles,
        shockwaves = result.shockwaves,
        callouts = result.callouts,
        confetti = result.confetti,
        shiftFlashAlpha = nextShiftFlash,
        shiftWarningActive = showShiftWarning,
        oddsVersion = updatedOddsVersion,
        timeSeconds = nextTime,
      )
      if (earnedBonusCoins > 0) {
        persistCurrentState(updated)
      }
      updated
    }
  }

  private fun triggerInlineMidRaceShift(marbles: List<MarbleState>, currentTrack: TrackData) {
    val nextLayout = TrackGenerator.pickNextLayout(currentTrack.layoutType, raceRng)
    val nextTrack = TrackGenerator.generateTrack(
      layoutType = nextLayout,
      seed = raceRng.nextLong(),
      existingMarbles = marbles,
    )
    val updatedMarbles = TrackGenerator.recalculateOdds(marbles, nextTrack, isPreRace = false, rng = raceRng)
    raceShiftCount++
    sound.playTrackShift()
    _uiState.update { s ->
      s.copy(
        track = nextTrack,
        marbles = updatedMarbles,
        shiftFlashAlpha = 1f,
        shiftWarningActive = false,
        midRaceShiftsDone = raceShiftCount,
        shakeIntensity = maxOf(s.shakeIntensity, 14f),
        oddsVersion = s.oddsVersion + 1,
      )
    }
  }

  fun nextRace() {
    sound.playChipSelect()
    countdownJob?.cancel()
    val state = _uiState.value
    val nextLayout = TrackGenerator.pickNextLayout(state.track?.layoutType, rng)
    val nextTrack = TrackGenerator.generateTrack(nextLayout, rng.nextLong())
    val nextMarbles = TrackGenerator.createStartingMarbles(nextTrack, rng)
    val clampedStake = when {
      state.coins <= 0 -> 0
      state.stakeAmount in 1..state.coins -> state.stakeAmount
      else -> 100.coerceAtMost(state.coins)
    }

    _uiState.update { s ->
      val updated = s.copy(
        raceNumber = s.raceNumber + 1,
        phase = RacePhase.BETTING,
        stakeAmount = clampedStake,
        activeBet = null,
        marbles = nextMarbles,
        track = nextTrack,
        shiftCountdownSeconds = PRE_RACE_SHIFT_INTERVAL_SEC,
        shiftWarningActive = false,
        shiftFlashAlpha = 0f,
        midRaceShiftsDone = 0,
        gateOpenProgress = 0f,
        raceElapsedSeconds = 0f,
        cameraY = 0f,
        shakeIntensity = 0f,
        shakeOffsetX = 0f,
        shakeOffsetY = 0f,
        particles = emptyList(),
        shockwaves = emptyList(),
        callouts = emptyList(),
        confetti = emptyList(),
        lastResult = null,
        aiScoutState = AiScoutState.Idle,
        aiRecapState = AiRecapState.Idle,
        oddsVersion = s.oddsVersion + 1,
      )
      persistCurrentState(updated)
      updated
    }
    startPreRaceShiftTimer()
  }

  fun prepareReturnToMenu() {
    val state = _uiState.value
    when (state.phase) {
      RacePhase.COUNTDOWN -> {
        countdownJob?.cancel()
        val refundedCoins = state.coins + (state.activeBet?.stake ?: 0)
        _uiState.update { s ->
          val updated = s.copy(
            phase = RacePhase.BETTING,
            coins = refundedCoins,
            activeBet = null,
            countdownNumber = 3,
          )
          persistCurrentState(updated)
          updated
        }
        startPreRaceShiftTimer()
      }
      RacePhase.FINISHED -> {
        if (state.gameMode == GameMode.SOLO) {
          nextRace()
        }
      }
      RacePhase.BETTING, RacePhase.RACING -> Unit
    }
  }

  /**
   * Called when the player confirms leaving during an active match (COUNTDOWN or RACING).
   * Any locked bet is forfeited (not refunded), the streak resets, and multiplayer peers
   * are left cleanly before resetting the board back to BETTING for the next visit.
   */
  fun forfeitAndReturnToMenu() {
    val state = _uiState.value
    val forfeitedStake = state.activeBet?.stake ?: 0
    countdownJob?.cancel()
    preRaceShiftJob?.cancel()

    if (state.gameMode == GameMode.MULTIPLAYER_ROOM) {
      leaveMultiplayerRoom()
    }

    if (forfeitedStake > 0) {
      _uiState.update { s ->
        val updated = s.copy(
          winStreak = 0,
          totalRaces = s.totalRaces + 1,
          activeBet = null,
          countdownNumber = 3,
          coinDeltaBanner = null,
        )
        persistCurrentState(updated)
        updated
      }
    } else {
      _uiState.update { s ->
        s.copy(
          activeBet = null,
          countdownNumber = 3,
          coinDeltaBanner = null,
        )
      }
    }
    nextRace()
  }

  fun enterSoloMode() {
    raceRng = rng
    lastLaunchedRoomSeed = null
    _uiState.update { it.copy(gameMode = GameMode.SOLO) }
    if (_uiState.value.phase == RacePhase.FINISHED) {
      nextRace()
    }
  }

  // --- Multiplayer Pot Rooms (Up to 10 Players, Winner Takes The Pot) ---

  fun startLobbyObservers() {
    val uid = _uiState.value.signedInUserId ?: return
    if (uid.isBlank()) return
    if (openRoomsJob?.isActive != true) {
      openRoomsJob = viewModelScope.launch {
        multiplayerRepo.observeOpenRooms().collect { rooms ->
          _uiState.update { it.copy(openRooms = rooms) }
        }
      }
    }
    if (myRoomsJob?.isActive != true) {
      myRoomsJob = viewModelScope.launch {
        multiplayerRepo.observeMyRooms().collect { rooms ->
          _uiState.update { it.copy(myRooms = rooms) }
        }
      }
    }
  }

  fun stopLobbyObservers() {
    openRoomsJob?.cancel()
    openRoomsJob = null
    myRoomsJob?.cancel()
    myRoomsJob = null
  }

  private fun stopActiveRoomObservers() {
    activeRoomJob?.cancel()
    activeRoomJob = null
    roomPlayersJob?.cancel()
    roomPlayersJob = null
  }

  private fun observeActiveRoom(roomId: String) {
    stopActiveRoomObservers()
    activeRoomJob = viewModelScope.launch {
      multiplayerRepo.observeRoom(roomId).collect { room ->
        if (room == null) {
          _uiState.update {
            it.copy(
              activeRoom = null,
              activeRoomId = null,
              roomPlayers = emptyList(),
              multiplayerError = "Room closed by host.",
            )
          }
          stopActiveRoomObservers()
          return@collect
        }
        val prevRoom = _uiState.value.activeRoom
        _uiState.update { it.copy(activeRoom = room, activeRoomId = room.roomId) }

        // Synchronize race launch for EVERY player in the room when host starts!
        if (room.resolvedStatus() == RoomStatus.RACING && lastLaunchedRoomSeed != room.trackSeed) {
          lastLaunchedRoomSeed = room.trackSeed
          launchMultiplayerRace(room)
        } else if (room.resolvedStatus() == RoomStatus.WAITING && prevRoom?.resolvedStatus() != RoomStatus.WAITING) {
          lastLaunchedRoomSeed = null
        }
      }
    }
    roomPlayersJob = viewModelScope.launch {
      multiplayerRepo.observeRoomPlayers(roomId).collect { players ->
        val myUid = _uiState.value.signedInUserId
        val me = players.firstOrNull { it.userId == myUid }
        _uiState.update { s ->
          s.copy(
            roomPlayers = players,
            multiplayerDraftMarbleId = if (me != null && me.ready) me.selectedMarbleId.toInt() else s.multiplayerDraftMarbleId,
            multiplayerDraftStake = if (me != null && me.ready) me.stake.toInt() else s.multiplayerDraftStake,
          )
        }
      }
    }
  }

  fun setMultiplayerDraftLayout(layout: TrackLayoutType) {
    sound.playChipSelect()
    _uiState.update { it.copy(multiplayerSelectedLayout = layout) }
  }

  fun setMultiplayerDraftMarble(marbleId: Int) {
    sound.playChipSelect()
    _uiState.update { it.copy(multiplayerDraftMarbleId = marbleId.coerceIn(1, 10)) }
  }

  fun setMultiplayerDraftStake(stake: Int) {
    sound.playCoinTick()
    _uiState.update { state ->
      state.copy(multiplayerDraftStake = stake.coerceIn(0, state.coins))
    }
  }

  fun clearMultiplayerError() {
    _uiState.update { it.copy(multiplayerError = null) }
  }

  fun createMultiplayerRoom(layout: TrackLayoutType = _uiState.value.multiplayerSelectedLayout) {
    val state = _uiState.value
    if (state.signedInUserId.isNullOrBlank()) {
      _uiState.update { it.copy(multiplayerError = "Sign in with Google first.") }
      return
    }
    sound.playChipSelect()
    _uiState.update { it.copy(multiplayerBusy = true, multiplayerError = null) }
    viewModelScope.launch {
      multiplayerRepo.createRoomWithNickname(
        trackLayout = layout,
        nickname = state.playerNickname,
        maxPlayers = MultiplayerRepository.MAX_ROOM_PLAYERS,
      ).onSuccess { room ->
        lastLaunchedRoomSeed = null
        _uiState.update {
          it.copy(
            multiplayerBusy = false,
            activeRoom = room,
            activeRoomId = room.roomId,
            gameMode = GameMode.MULTIPLAYER_ROOM,
            multiplayerDraftStake = 100.coerceAtMost(it.coins),
          )
        }
        observeActiveRoom(room.roomId)
      }.onFailure { err ->
        _uiState.update {
          it.copy(multiplayerBusy = false, multiplayerError = err.message ?: "Could not create room.")
        }
      }
    }
  }

  fun joinMultiplayerRoom(roomCode: String) {
    val state = _uiState.value
    if (state.signedInUserId.isNullOrBlank()) {
      _uiState.update { it.copy(multiplayerError = "Sign in with Google first.") }
      return
    }
    sound.playChipSelect()
    _uiState.update { it.copy(multiplayerBusy = true, multiplayerError = null) }
    viewModelScope.launch {
      multiplayerRepo.joinRoom(roomCode, state.playerNickname)
        .onSuccess { room ->
          lastLaunchedRoomSeed = null
          _uiState.update {
            it.copy(
              multiplayerBusy = false,
              activeRoom = room,
              activeRoomId = room.roomId,
              gameMode = GameMode.MULTIPLAYER_ROOM,
              multiplayerDraftStake = 100.coerceAtMost(it.coins),
            )
          }
          observeActiveRoom(room.roomId)
        }.onFailure { err ->
          _uiState.update {
            it.copy(multiplayerBusy = false, multiplayerError = err.message ?: "Could not join room.")
          }
        }
    }
  }

  fun leaveMultiplayerRoom() {
    val roomId = _uiState.value.activeRoomId ?: return
    sound.playChipSelect()
    stopActiveRoomObservers()
    lastLaunchedRoomSeed = null
    _uiState.update {
      it.copy(
        activeRoom = null,
        activeRoomId = null,
        roomPlayers = emptyList(),
        gameMode = GameMode.SOLO,
      )
    }
    raceRng = rng
    viewModelScope.launch {
      multiplayerRepo.leaveRoom(roomId)
    }
  }

  fun toggleMultiplayerReady() {
    val state = _uiState.value
    val roomId = state.activeRoomId ?: return
    val myUid = state.signedInUserId ?: return
    val me = state.roomPlayers.firstOrNull { it.userId == myUid }
    val nextReady = !(me?.ready ?: false)
    val stakeToLock = state.multiplayerDraftStake.coerceIn(0, state.coins)
    sound.playChipSelect()
    _uiState.update { it.copy(multiplayerBusy = true, multiplayerError = null) }
    viewModelScope.launch {
      multiplayerRepo.submitBetAndReadyWithNickname(
        roomId = roomId,
        nickname = state.playerNickname,
        marbleId = state.multiplayerDraftMarbleId,
        stake = stakeToLock,
        ready = nextReady,
      ).onSuccess {
        _uiState.update { it.copy(multiplayerBusy = false) }
      }.onFailure { err ->
        _uiState.update {
          it.copy(multiplayerBusy = false, multiplayerError = err.message ?: "Could not lock wager.")
        }
      }
    }
  }

  fun hostStartMultiplayerRace() {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    if (state.signedInUserId != room.hostUserId) return
    sound.playChipSelect()
    _uiState.update { it.copy(multiplayerBusy = true, multiplayerError = null) }
    viewModelScope.launch {
      // Auto-lock host's draft bet if host tapped Start without toggling Ready first
      val me = state.roomPlayers.firstOrNull { it.userId == state.signedInUserId }
      if (me != null && !me.ready) {
        multiplayerRepo.submitBetAndReadyWithNickname(
          roomId = room.roomId,
          nickname = state.playerNickname,
          marbleId = state.multiplayerDraftMarbleId,
          stake = state.multiplayerDraftStake.coerceIn(0, state.coins),
          ready = true,
        )
      }
      multiplayerRepo.startRace(room.roomId)
        .onSuccess {
          _uiState.update { it.copy(multiplayerBusy = false) }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(multiplayerBusy = false, multiplayerError = err.message ?: "Could not start race.")
          }
        }
    }
  }

  fun hostNextMultiplayerRound() {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    if (state.signedInUserId != room.hostUserId) return
    sound.playChipSelect()
    lastLaunchedRoomSeed = null
    val nextLayout = TrackGenerator.pickNextLayout(room.resolvedTrackLayout(), rng)
    viewModelScope.launch {
      multiplayerRepo.resetRoomForNextRound(room.roomId, nextLayout)
      // Reset host player's ready state so everyone can re-bet cleanly
      multiplayerRepo.submitBetAndReadyWithNickname(
        roomId = room.roomId,
        nickname = state.playerNickname,
        marbleId = state.multiplayerDraftMarbleId,
        stake = state.multiplayerDraftStake.coerceIn(0, state.coins),
        ready = false,
      )
    }
  }

  private fun launchMultiplayerRace(room: com.example.game.multiplayer.MultiplayerRoomDoc) {
    val spec = RaceSeedSpec(
      roomId = room.roomId,
      trackLayout = room.resolvedTrackLayout(),
      trackSeed = room.trackSeed,
    )
    loadDeterministicRace(spec)
    val state = _uiState.value
    val myPlayer = state.roomPlayers.firstOrNull { it.userId == state.signedInUserId }
    val pickedId = myPlayer?.selectedMarbleId?.toInt() ?: state.multiplayerDraftMarbleId
    val stake = (myPlayer?.stake?.toInt() ?: 0).coerceIn(0, state.coins)
    val betMarble = _uiState.value.marbles.firstOrNull { it.profile.id == pickedId }
    val betSlip = if (stake > 0 && betMarble != null) {
      BetSlip(
        marbleId = pickedId,
        stake = stake,
        lockedOdds = betMarble.oddsMultiplier,
        isLocked = true,
      )
    } else {
      null
    }
    val updatedCoins = if (betSlip != null) state.coins - betSlip.stake else state.coins
    if (betSlip != null) {
      showCoinBanner(-betSlip.stake, "POT WAGER LOCKED")
    }

    _uiState.update { s ->
      val updated = s.copy(
        phase = RacePhase.COUNTDOWN,
        coins = updatedCoins,
        selectedMarbleId = pickedId,
        activeBet = betSlip,
        countdownNumber = 3,
        multiplayerStartSignal = System.currentTimeMillis(),
      )
      persistCurrentState(updated)
      updated
    }

    countdownJob?.cancel()
    countdownJob = viewModelScope.launch {
      sound.playCountdownBeep(isGo = false)
      delay(650L)
      _uiState.update { it.copy(countdownNumber = 2) }
      sound.playCountdownBeep(isGo = false)
      delay(650L)
      _uiState.update { it.copy(countdownNumber = 1) }
      sound.playCountdownBeep(isGo = false)
      delay(650L)
      _uiState.update { it.copy(countdownNumber = 0, phase = RacePhase.RACING) }
      sound.playCountdownBeep(isGo = true)
      sound.playGateDrop()
    }
  }

  /**
   * Deterministic race loader reserved for multiplayer rooms so all peers
   * generate identical layouts, hazards, boosts, starting lanes, and shift timings.
   */
  fun loadDeterministicRace(spec: RaceSeedSpec) {
    preRaceShiftJob?.cancel()
    countdownJob?.cancel()
    val seededRng = Random(spec.trackSeed)
    raceRng = seededRng
    val track = TrackGenerator.generateTrack(spec.trackLayout, spec.trackSeed)
    val marbles = TrackGenerator.createStartingMarbles(track, seededRng)
    shiftTriggerProgress1 = spec.shiftTriggerProgress1.coerceIn(0.22f, 0.48f)
    shiftTriggerProgress2 = spec.shiftTriggerProgress2.coerceIn(0.55f, 0.80f)
    midShift1Triggered = false
    midShift2Triggered = false
    midShift1WarningSent = false
    midShift2WarningSent = false
    lastOddsTickTime = 0f
    raceShiftCount = 0

    _uiState.update { s ->
      s.copy(
        gameMode = if (spec.roomId != null) GameMode.MULTIPLAYER_ROOM else GameMode.SOLO,
        activeRoomId = spec.roomId,
        phase = RacePhase.BETTING,
        activeBet = null,
        marbles = marbles,
        track = track,
        shiftCountdownSeconds = PRE_RACE_SHIFT_INTERVAL_SEC,
        shiftWarningActive = false,
        shiftFlashAlpha = 0f,
        midRaceShiftsDone = 0,
        gateOpenProgress = 0f,
        raceElapsedSeconds = 0f,
        cameraY = 0f,
        particles = emptyList(),
        shockwaves = emptyList(),
        callouts = emptyList(),
        confetti = emptyList(),
        lastResult = null,
        oddsVersion = s.oddsVersion + 1,
      )
    }
  }

  private fun showCoinBanner(delta: Int, label: String) {
    bannerClearJob?.cancel()
    val id = bannerIdCounter++
    _uiState.update { it.copy(coinDeltaBanner = CoinDeltaBanner(id, delta, label)) }
    bannerClearJob = viewModelScope.launch {
      delay(1850L)
      _uiState.update { state ->
        if (state.coinDeltaBanner?.id == id) state.copy(coinDeltaBanner = null) else state
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    preRaceShiftJob?.cancel()
    countdownJob?.cancel()
    bannerClearJob?.cancel()
    leaderboardJob?.cancel()
    stopLobbyObservers()
    stopActiveRoomObservers()
    aiScoutJob?.cancel()
    aiRecapJob?.cancel()
    sound.release()
  }

  private fun colorToArgbLong(c: androidx.compose.ui.graphics.Color): Long {
    val a = (c.alpha * 255).toInt() and 0xFF
    val r = (c.red * 255).toInt() and 0xFF
    val g = (c.green * 255).toInt() and 0xFF
    val b = (c.blue * 255).toInt() and 0xFF
    return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
  }

  companion object {
    const val PRE_RACE_SHIFT_INTERVAL_SEC = 14

    fun formatOdds(odds: Float): String = String.format(java.util.Locale.US, "%.1f", odds)

    fun formatRaceTime(seconds: Float): String = String.format(java.util.Locale.US, "%.2fs", seconds.coerceAtLeast(0f))
  }
}
