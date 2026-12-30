package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GoogleAuthHelper
import com.example.data.findActivity
import com.example.game.MarbleRushViewModel
import com.example.game.RacePhase
import com.example.game.multiplayer.GameMode
import com.example.ui.components.AboutDialog
import com.example.ui.components.BallGuideSheet
import com.example.ui.components.BettingPanel
import com.example.ui.components.CoinFlipResetDialog
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.LiveStandingsStrip
import com.example.ui.components.LeaveMatchConfirmDialog
import com.example.ui.components.MainMenuScreen
import com.example.ui.components.MultiplayerLobbyScreen
import com.example.ui.components.NicknameDialog
import com.example.ui.components.OpeningScene
import com.example.ui.components.RaceHistorySheet
import com.example.ui.components.RaceResultOverlay
import com.example.ui.components.SabotageBar
import com.example.ui.components.SettingsDialog
import com.example.ui.components.TopGameBar
import com.example.ui.components.TrackCanvas
import com.example.ui.components.TrackShiftWarningBanner
import com.example.ui.theme.ArenaVoid
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppDestination {
  OPENING,
  MENU,
  MULTIPLAYER,
  RACE,
}

@Composable
fun MarbleRushScreen(
  onTargetHzChanged: (Int) -> Unit = {},
  maxDisplayHz: Int = 120,
  viewModel: MarbleRushViewModel = viewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var destination by remember { mutableStateOf(AppDestination.OPENING) }
  val setDestination: (AppDestination) -> Unit = { destination = it }
  var showAboutDialog by remember { mutableStateOf(false) }
  var showBallGuide by remember { mutableStateOf(false) }
  var showLeaveMatchDialog by remember { mutableStateOf(false) }
  var historyInitialTab by remember { mutableStateOf(0) }
  var handledStartSignal by remember { mutableStateOf(state.multiplayerStartSignal) }

  // Sync device max refresh rate & active preferred Hz (60 / 90 / 120Hz)
  LaunchedEffect(maxDisplayHz) {
    viewModel.setMaxDisplayHz(maxDisplayHz)
  }
  LaunchedEffect(state.graphicsQuality) {
    onTargetHzChanged(state.graphicsQuality.targetHz)
  }

  // Observe Firebase Auth state & attempt silent Google auto sign-in after the first frame renders
  LaunchedEffect(Unit) {
    withFrameNanos { }
    val auth = try { Firebase.auth } catch (_: Exception) { null }
    val listener = FirebaseAuth.AuthStateListener { viewModel.onAuthStateChanged() }
    auth?.addAuthStateListener(listener)
    viewModel.onAuthStateChanged()
    try {
      val cm = CredentialManager.create(context)
      GoogleAuthHelper.attemptAutoSignIn(
        context = context,
        credentialManager = cm,
        onAuthSuccess = { viewModel.onAuthStateChanged() },
        onUnauthenticated = { viewModel.onAuthStateChanged() },
        scope = scope,
      )
    } catch (_: Exception) {
      // Guest mode remains fully available
    }
    try {
      kotlinx.coroutines.awaitCancellation()
    } finally {
      auth?.removeAuthStateListener(listener)
    }
  }

  // Observe open/my multiplayer rooms when inside the multiplayer lobby
  LaunchedEffect(destination, state.signedInUserId) {
    if (destination == AppDestination.MULTIPLAYER && state.signedInUserId != null) {
      viewModel.startLobbyObservers()
    } else if (destination == AppDestination.MENU || (destination == AppDestination.RACE && state.gameMode == GameMode.SOLO)) {
      viewModel.stopLobbyObservers()
    }
  }

  // Jump all players in the room straight into the live race when the host starts it
  LaunchedEffect(state.multiplayerStartSignal, destination) {
    if (destination == AppDestination.MULTIPLAYER && state.multiplayerStartSignal > handledStartSignal) {
      handledStartSignal = state.multiplayerStartSignal
      setDestination(AppDestination.RACE)
    } else if (state.multiplayerStartSignal > handledStartSignal && destination != AppDestination.MULTIPLAYER) {
      handledStartSignal = state.multiplayerStartSignal
    }
  }

  val isMultiplayerRace = state.gameMode == GameMode.MULTIPLAYER_ROOM
  val isMultiplayerHost = state.activeRoom != null &&
    state.signedInUserId != null &&
    state.activeRoom?.hostUserId == state.signedInUserId

  val isMatchInProgress = state.phase == RacePhase.COUNTDOWN || state.phase == RacePhase.RACING

  val navigateToMenu: () -> Unit = {
    viewModel.prepareReturnToMenu()
    setDestination(AppDestination.MENU)
  }

  val requestReturnToMenu: () -> Unit = {
    if (destination == AppDestination.RACE && isMatchInProgress) {
      showLeaveMatchDialog = true
    } else {
      navigateToMenu()
    }
  }

  val navigateToLobby: () -> Unit = {
    viewModel.prepareReturnToMenu()
    setDestination(AppDestination.MULTIPLAYER)
  }

  // BackHandler closes open modal dialogs/sheets first, or steps back through Multiplayer / Race / Menu
  BackHandler(
    enabled = state.showCoinFlipResetDialog ||
      showLeaveMatchDialog ||
      showBallGuide ||
      state.showHistorySheet ||
      state.showNicknameDialog ||
      state.showSettingsDialog ||
      showAboutDialog ||
      destination == AppDestination.RACE ||
      destination == AppDestination.MULTIPLAYER,
  ) {
    when {
      state.showCoinFlipResetDialog -> viewModel.dismissCoinFlipResetDialog()
      showLeaveMatchDialog -> showLeaveMatchDialog = false
      showBallGuide -> showBallGuide = false
      showAboutDialog -> showAboutDialog = false
      state.showSettingsDialog -> viewModel.setSettingsDialogVisible(false)
      state.showNicknameDialog -> viewModel.setNicknameDialogVisible(false)
      state.showHistorySheet -> viewModel.setHistorySheetVisible(false)
      destination == AppDestination.RACE && isMatchInProgress -> showLeaveMatchDialog = true
      destination == AppDestination.RACE && isMultiplayerRace -> navigateToLobby()
      destination == AppDestination.RACE -> navigateToMenu()
      destination == AppDestination.MULTIPLAYER -> navigateToMenu()
    }
  }

  // Trigger crisp haptic pulses on big race events
  LaunchedEffect(state.midRaceShiftsDone, state.oddsVersion) {
    if (state.phase == RacePhase.RACING && state.shiftFlashAlpha > 0.7f) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }
  LaunchedEffect(state.phase) {
    if (state.phase == RacePhase.RACING || state.phase == RacePhase.FINISHED) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }

  // Smooth render-synced frame loop (pauses in solo mode while the Leave Match warning is open)
  val pauseSoloLoop = showLeaveMatchDialog && !isMultiplayerRace
  LaunchedEffect(destination, pauseSoloLoop) {
    if (destination != AppDestination.RACE || pauseSoloLoop) return@LaunchedEffect
    var lastNanos = 0L
    while (true) {
      withFrameNanos { frameNanos ->
        if (lastNanos != 0L) {
          val dt = (frameNanos - lastNanos) / 1_000_000_000f
          viewModel.stepFrame(dt)
        }
        lastNanos = frameNanos
      }
    }
  }

  val previewBg = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_stadium_backdrop)
  } else {
    null
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ArenaVoid),
  ) {
    if (destination == AppDestination.OPENING) {
      OpeningScene(
        onFinished = { setDestination(AppDestination.MENU) },
      )
      return@Box
    }
    // Sleek full-bleed stadium shaft backdrop
    AsyncImage(
      model = R.drawable.img_stadium_backdrop,
      contentDescription = null,
      placeholder = previewBg,
      error = previewBg,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle dark scrim for crisp readability
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ArenaVoid.copy(alpha = if (destination == AppDestination.MENU) 0.56f else 0.44f)),
    )

    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
      if (destination == AppDestination.MENU) {
        MainMenuScreen(
          state = state,
          onGoRace = {
            viewModel.enterSoloMode()
            setDestination(AppDestination.RACE)
          },
          onOpenMultiplayer = { setDestination(AppDestination.MULTIPLAYER) },
          onOpenBallGuide = { showBallGuide = true },
          onViewHighestWinnings = {
            historyInitialTab = 1
            viewModel.setHistorySheetVisible(true)
          },
          onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
          onOpenAbout = { showAboutDialog = true },
          onEditNickname = { viewModel.setNicknameDialogVisible(true) },
          onQuit = { context.findActivity()?.finishAffinity() },
        )
      } else if (destination == AppDestination.MULTIPLAYER) {
        MultiplayerLobbyScreen(
          state = state,
          onBack = navigateToMenu,
          onAuthSuccess = { viewModel.onAuthStateChanged() },
          onAuthError = { viewModel.setAuthError(it) },
          onSelectLayout = { viewModel.setMultiplayerDraftLayout(it) },
          onCreateRoom = { viewModel.createMultiplayerRoom() },
          onJoinRoom = { viewModel.joinMultiplayerRoom(it) },
          onLeaveRoom = { viewModel.leaveMultiplayerRoom() },
          onSelectMarble = { viewModel.setMultiplayerDraftMarble(it) },
          onSetStake = { viewModel.setMultiplayerDraftStake(it) },
          onToggleReady = { viewModel.toggleMultiplayerReady() },
          onHostStartRace = { viewModel.hostStartMultiplayerRace() },
          onHostNextRound = { viewModel.hostNextMultiplayerRound() },
          onClearError = { viewModel.clearMultiplayerError() },
        )
      } else {
      val isExpanded = maxWidth >= 700.dp

      if (isExpanded) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(1.3f)
              .fillMaxHeight()
              .clipToBounds(),
          ) {
            TrackCanvas(
              state = state,
              onMarbleTapped = { viewModel.selectMarble(it) },
              modifier = Modifier.fillMaxSize(),
            )
            TrackShiftWarningBanner(
              visible = state.shiftWarningActive,
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp),
            )
            if (state.phase == RacePhase.COUNTDOWN) {
              CountdownOverlay(
                countdownNumber = state.countdownNumber,
                modifier = Modifier.align(Alignment.Center),
              )
            }
            if (state.phase == RacePhase.FINISHED && state.lastResult != null) {
              RaceResultOverlay(
                result = state.lastResult!!,
                currentCoins = state.coins,
                aiRecapState = state.aiRecapState,
                onRequestAiRecap = { viewModel.requestAiRecap() },
                onNextRace = {
                  if (isMultiplayerRace) {
                    viewModel.hostNextMultiplayerRound()
                    setDestination(AppDestination.MULTIPLAYER)
                  } else {
                    viewModel.nextRace()
                  }
                },
                onRefillCoins = { viewModel.refillCoins() },
                onBackToMenu = navigateToMenu,
                onBackToLobby = if (isMultiplayerRace) navigateToLobby else null,
                isMultiplayerHost = isMultiplayerHost,
                modifier = Modifier.align(Alignment.Center),
              )
            }
          }

          Column(
            modifier = Modifier
              .weight(0.95f)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TopGameBar(
              state = state,
              onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
              onOpenHistory = {
                historyInitialTab = 0
                viewModel.setHistorySheetVisible(true)
              },
              onEditNickname = { viewModel.setNicknameDialogVisible(true) },
              onBackToMenu = requestReturnToMenu,
            )
            if (state.phase == RacePhase.BETTING) {
              BettingPanel(
                state = state,
                onSelectMarble = { viewModel.selectMarble(it) },
                onSetStake = { viewModel.setStake(it) },
                onAdjustStake = { viewModel.adjustStake(it) },
                onMaxStake = { viewModel.setMaxStake() },
                onManualShift = { viewModel.manualShiftTrack() },
                onRequestAiScout = { viewModel.requestAiScout() },
                onDismissAiScout = { viewModel.dismissAiScout() },
                onStartRace = { viewModel.startRace() },
                onRefillCoins = { viewModel.refillCoins() },
                isExpandedLayout = true,
              )
            } else {
              LiveStandingsStrip(state = state)
              if (state.phase == RacePhase.RACING && !isMultiplayerRace) {
                SabotageBar(
                  currentCoins = state.coins,
                  enabled = true,
                  onTriggerSabotage = { viewModel.triggerSabotage(it) },
                )
              }
            }
          }
        }
      } else {
        Column(modifier = Modifier.fillMaxSize()) {
          TopGameBar(
            state = state,
            onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
            onOpenHistory = {
              historyInitialTab = 0
              viewModel.setHistorySheetVisible(true)
            },
            onEditNickname = { viewModel.setNicknameDialogVisible(true) },
            onBackToMenu = requestReturnToMenu,
            modifier = Modifier.zIndex(2f),
          )

          AnimatedVisibility(
            visible = state.phase == RacePhase.RACING || state.phase == RacePhase.COUNTDOWN,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
            modifier = Modifier.zIndex(2f),
          ) {
            Column {
              LiveStandingsStrip(state = state)
              Spacer(Modifier.height(6.dp))
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .clipToBounds()
              .zIndex(0f),
          ) {
            TrackCanvas(
              state = state,
              onMarbleTapped = { viewModel.selectMarble(it) },
              modifier = Modifier.fillMaxSize(),
            )

            TrackShiftWarningBanner(
              visible = state.shiftWarningActive,
              modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp),
            )

            if (state.phase == RacePhase.COUNTDOWN) {
              CountdownOverlay(
                countdownNumber = state.countdownNumber,
                modifier = Modifier.align(Alignment.Center),
              )
            }

            if (state.phase == RacePhase.FINISHED && state.lastResult != null) {
              RaceResultOverlay(
                result = state.lastResult!!,
                currentCoins = state.coins,
                aiRecapState = state.aiRecapState,
                onRequestAiRecap = { viewModel.requestAiRecap() },
                onNextRace = {
                  if (isMultiplayerRace) {
                    viewModel.hostNextMultiplayerRound()
                    setDestination(AppDestination.MULTIPLAYER)
                  } else {
                    viewModel.nextRace()
                  }
                },
                onRefillCoins = { viewModel.refillCoins() },
                onBackToMenu = navigateToMenu,
                onBackToLobby = if (isMultiplayerRace) navigateToLobby else null,
                isMultiplayerHost = isMultiplayerHost,
                modifier = Modifier.align(Alignment.Center),
              )
            }
          }

          AnimatedVisibility(
            visible = state.phase == RacePhase.RACING && !isMultiplayerRace,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
            modifier = Modifier.zIndex(2f),
          ) {
            SabotageBar(
              currentCoins = state.coins,
              enabled = true,
              onTriggerSabotage = { viewModel.triggerSabotage(it) },
              modifier = Modifier.navigationBarsPadding(),
            )
          }

          AnimatedVisibility(
            visible = state.phase == RacePhase.BETTING,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
          ) {
            BettingPanel(
              state = state,
              onSelectMarble = { viewModel.selectMarble(it) },
              onSetStake = { viewModel.setStake(it) },
              onAdjustStake = { viewModel.adjustStake(it) },
              onMaxStake = { viewModel.setMaxStake() },
              onManualShift = { viewModel.manualShiftTrack() },
              onRequestAiScout = { viewModel.requestAiScout() },
              onDismissAiScout = { viewModel.dismissAiScout() },
              onStartRace = { viewModel.startRace() },
              onRefillCoins = { viewModel.refillCoins() },
              isExpandedLayout = false,
              modifier = Modifier.navigationBarsPadding(),
            )
          }
        }
      }
      }
    }

    if (state.showHistorySheet) {
      RaceHistorySheet(
        state = state,
        initialTab = historyInitialTab,
        onDismiss = { viewModel.setHistorySheetVisible(false) },
        onResetBankroll = { viewModel.resetBankroll() },
        onClearHistory = { viewModel.clearHistory() },
        onEditNickname = { viewModel.setNicknameDialogVisible(true) },
      )
    }

    if (state.showNicknameDialog) {
      NicknameDialog(
        currentNickname = state.playerNickname,
        savedPlayers = state.playerRecords,
        signedInEmail = state.signedInEmail,
        authErrorMessage = state.authErrorMessage,
        onAuthSuccess = { viewModel.onAuthStateChanged() },
        onAuthError = { viewModel.setAuthError(it) },
        onSave = { viewModel.setNickname(it) },
        onDismiss = { viewModel.setNicknameDialogVisible(false) },
      )
    }

    if (state.showSettingsDialog) {
      SettingsDialog(
        state = state,
        onSelectGraphics = { viewModel.setGraphicsQuality(it) },
        onToggleSound = { viewModel.toggleSound() },
        onEditNickname = { viewModel.setNicknameDialogVisible(true) },
        onAuthSuccess = { viewModel.onAuthStateChanged() },
        onAuthError = { viewModel.setAuthError(it) },
        onBackToMenu = if (destination == AppDestination.RACE) requestReturnToMenu else null,
        onDismiss = { viewModel.setSettingsDialogVisible(false) },
      )
    }

    if (showAboutDialog) {
      AboutDialog(
        onDismiss = { showAboutDialog = false },
      )
    }

    if (showBallGuide) {
      BallGuideSheet(
        onDismiss = { showBallGuide = false },
      )
    }

    if (showLeaveMatchDialog) {
      LeaveMatchConfirmDialog(
        activeBetStake = state.activeBet?.stake ?: 0,
        onStay = { showLeaveMatchDialog = false },
        onConfirmLeave = {
          showLeaveMatchDialog = false
          viewModel.forfeitAndReturnToMenu()
          setDestination(AppDestination.MENU)
        },
      )
    }

    if (state.showCoinFlipResetDialog) {
      CoinFlipResetDialog(
        lastResetMs = state.lastBankrollResetMs,
        onFlipRequested = { viewModel.performCoinFlipBankrollReset() },
        onDismiss = { viewModel.dismissCoinFlipResetDialog() },
      )
    }
  }
}
