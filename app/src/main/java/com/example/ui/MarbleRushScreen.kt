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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GoogleAuthHelper
import com.example.data.findActivity
import com.example.game.MarbleRushViewModel
import com.example.game.RacePhase
import com.example.ui.components.AboutDialog
import com.example.ui.components.BettingPanel
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.LiveStandingsStrip
import com.example.ui.components.MainMenuScreen
import com.example.ui.components.NicknameDialog
import com.example.ui.components.OpeningScene
import com.example.ui.components.RaceHistorySheet
import com.example.ui.components.RaceResultOverlay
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
  var showAboutDialog by remember { mutableStateOf(false) }
  var historyInitialTab by remember { mutableStateOf(0) }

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

  val navigateToMenu: () -> Unit = {
    viewModel.prepareReturnToMenu()
    destination = AppDestination.MENU
  }

  // BackHandler closes open modal dialogs/sheets first, or returns from Race back to Main Menu
  BackHandler(enabled = state.showHistorySheet || state.showNicknameDialog || state.showSettingsDialog || showAboutDialog || destination == AppDestination.RACE) {
    when {
      showAboutDialog -> showAboutDialog = false
      state.showSettingsDialog -> viewModel.setSettingsDialogVisible(false)
      state.showNicknameDialog -> viewModel.setNicknameDialogVisible(false)
      state.showHistorySheet -> viewModel.setHistorySheetVisible(false)
      destination == AppDestination.RACE -> navigateToMenu()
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

  // Smooth render-synced frame loop (runs while inside the active race arena at 60 / 90 / 120Hz!)
  LaunchedEffect(destination) {
    if (destination != AppDestination.RACE) return@LaunchedEffect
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
        onFinished = { destination = AppDestination.MENU },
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
          onGoRace = { destination = AppDestination.RACE },
          onViewHighestWinnings = {
            historyInitialTab = 1
            viewModel.setHistorySheetVisible(true)
          },
          onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
          onOpenAbout = { showAboutDialog = true },
          onEditNickname = { viewModel.setNicknameDialogVisible(true) },
          onQuit = { context.findActivity()?.finishAffinity() },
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
              .fillMaxHeight(),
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
                onNextRace = { viewModel.nextRace() },
                onRefillCoins = { viewModel.refillCoins() },
                onBackToMenu = navigateToMenu,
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
              onBackToMenu = navigateToMenu,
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
            onBackToMenu = navigateToMenu,
          )

          AnimatedVisibility(
            visible = state.phase == RacePhase.RACING || state.phase == RacePhase.COUNTDOWN,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
          ) {
            Column {
              LiveStandingsStrip(state = state)
              Spacer(Modifier.height(6.dp))
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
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
                onNextRace = { viewModel.nextRace() },
                onRefillCoins = { viewModel.refillCoins() },
                onBackToMenu = navigateToMenu,
                modifier = Modifier.align(Alignment.Center),
              )
            }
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
        onBackToMenu = if (destination == AppDestination.RACE) navigateToMenu else null,
        onDismiss = { viewModel.setSettingsDialogVisible(false) },
      )
    }

    if (showAboutDialog) {
      AboutDialog(
        onDismiss = { showAboutDialog = false },
      )
    }
  }
}
