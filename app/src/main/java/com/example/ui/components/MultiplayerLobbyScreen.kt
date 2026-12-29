package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.GoogleAuthHelper
import com.example.game.GameUiState
import com.example.game.MARBLE_ROSTER
import com.example.game.TrackLayoutType
import com.example.game.multiplayer.MultiplayerRoomDoc
import com.example.game.multiplayer.RoomPlayerDoc
import com.example.game.multiplayer.RoomStatus
import com.example.ui.theme.ArenaElevated
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCoral
import com.example.ui.theme.ShiftViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboLime
import com.example.ui.theme.WinEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MultiplayerLobbyScreen(
  state: GameUiState,
  onBack: () -> Unit,
  onAuthSuccess: () -> Unit,
  onAuthError: (String?) -> Unit,
  onSelectLayout: (TrackLayoutType) -> Unit,
  onCreateRoom: () -> Unit,
  onJoinRoom: (String) -> Unit,
  onLeaveRoom: () -> Unit,
  onSelectMarble: (Int) -> Unit,
  onSetStake: (Int) -> Unit,
  onToggleReady: () -> Unit,
  onHostStartRace: () -> Unit,
  onHostNextRound: () -> Unit,
  onClearError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp, vertical = 10.dp)
      .testTag("multiplayer_lobby_screen"),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          IconButton(
            onClick = {
              if (state.activeRoom != null) onLeaveRoom() else onBack()
            },
            modifier = Modifier.testTag("mp_back_button"),
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(ArenaSurface.copy(alpha = 0.9f))
                .border(1.2.dp, ElectricCyan.copy(alpha = 0.65f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back_to_menu),
                tint = ElectricCyan,
                modifier = Modifier.size(19.dp),
              )
            }
          }
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = stringResource(R.string.mp_title).uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(
                  color = TextPrimary,
                  fontSize = 18.sp,
                  letterSpacing = 1.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(R.string.mp_max_players_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = ElectricCyan,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                ),
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(ElectricCyan.copy(alpha = 0.16f))
                  .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = state.playerNickname,
              style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
              maxLines = 1,
            )
          }
        }

        // Balance pill
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaSurface.copy(alpha = 0.92f))
            .border(1.2.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "%,d".format(state.coins),
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              color = GoldBright,
              fontSize = 14.sp,
            ),
          )
        }
      }

      // Error banner if any
      if (!state.multiplayerError.isNullOrBlank()) {
        Surface(
          onClick = onClearError,
          color = LossCoral.copy(alpha = 0.16f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, LossCoral.copy(alpha = 0.65f)),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        ) {
          Text(
            text = state.multiplayerError,
            style = MaterialTheme.typography.labelMedium.copy(color = LossCoral),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          )
        }
      }

      if (state.signedInUserId.isNullOrBlank()) {
        MultiplayerSignInGate(
          authErrorMessage = state.authErrorMessage,
          onAuthSuccess = onAuthSuccess,
          onAuthError = onAuthError,
        )
      } else if (state.activeRoom != null) {
        ActiveRoomContent(
          state = state,
          room = state.activeRoom,
          onSelectMarble = onSelectMarble,
          onSetStake = onSetStake,
          onToggleReady = onToggleReady,
          onHostStartRace = onHostStartRace,
          onHostNextRound = onHostNextRound,
          onLeaveRoom = onLeaveRoom,
        )
      } else {
        LobbyBrowserContent(
          state = state,
          onSelectLayout = onSelectLayout,
          onCreateRoom = onCreateRoom,
          onJoinRoom = onJoinRoom,
        )
      }
    }
  }
}

@Composable
private fun MultiplayerSignInGate(
  authErrorMessage: String?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String?) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }

  Surface(
    color = ArenaSurface.copy(alpha = 0.94f),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 18.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(ElectricCyan.copy(alpha = 0.16f))
          .border(2.dp, ElectricCyan.copy(alpha = 0.65f), CircleShape),
      ) {
        Icon(
          imageVector = Icons.Rounded.Groups,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(34.dp),
        )
      }
      Text(
        text = stringResource(R.string.mp_sign_in_title),
        style = MaterialTheme.typography.headlineSmall.copy(
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        ),
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.mp_sign_in_desc),
        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
        textAlign = TextAlign.Center,
      )
      Button(
        onClick = {
          isLoading = true
          onAuthError(null)
          GoogleAuthHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              onAuthError(msg)
            },
            scope = scope,
            onAuthCancelled = { isLoading = false },
          )
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ArenaVoid),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("mp_google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ArenaVoid, strokeWidth = 2.dp)
        } else {
          Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.sign_in_with_google),
            style = MaterialTheme.typography.titleMedium.copy(color = ArenaVoid, fontWeight = FontWeight.Bold),
          )
        }
      }
      if (!authErrorMessage.isNullOrBlank()) {
        Text(
          text = authErrorMessage,
          style = MaterialTheme.typography.labelSmall.copy(color = LossCoral),
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun LobbyBrowserContent(
  state: GameUiState,
  onSelectLayout: (TrackLayoutType) -> Unit,
  onCreateRoom: () -> Unit,
  onJoinRoom: (String) -> Unit,
) {
  var roomCodeInput by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    // 1. Create Pot Room Card
    item {
      Surface(
        color = ArenaSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(20.dp))
              Text(
                text = stringResource(R.string.mp_winner_takes_pot),
                style = MaterialTheme.typography.labelMedium.copy(color = GoldBright, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          // Track layout picker chips
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            items(TrackLayoutType.entries) { layout ->
              val selected = state.multiplayerSelectedLayout == layout
              Surface(
                onClick = { onSelectLayout(layout) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) layout.accentColor.copy(alpha = 0.22f) else ArenaElevated.copy(alpha = 0.65f),
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) layout.accentColor else ArenaOutline),
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Text(
                  text = layout.shortTag,
                  style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) layout.accentColor else TextSecondary,
                    fontWeight = FontWeight.Bold,
                  ),
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
              }
            }
          }

          Button(
            onClick = onCreateRoom,
            enabled = !state.multiplayerBusy,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("mp_create_room_button"),
          ) {
            if (state.multiplayerBusy) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ArenaVoid, strokeWidth = 2.dp)
            } else {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = stringResource(R.string.mp_create_room),
                style = MaterialTheme.typography.titleMedium.copy(color = ArenaVoid, fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }
    }

    // 2. Join by Code Card
    item {
      Surface(
        color = ArenaSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = roomCodeInput,
            onValueChange = { if (it.length <= 12) roomCodeInput = it.uppercase() },
            placeholder = { Text(stringResource(R.string.mp_room_code_hint), fontSize = 13.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              capitalization = KeyboardCapitalization.Characters,
              imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { if (roomCodeInput.length >= 4) onJoinRoom(roomCodeInput) }),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = ElectricCyan,
              unfocusedBorderColor = ArenaOutline,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("mp_join_code_input"),
          )
          Button(
            onClick = { onJoinRoom(roomCodeInput) },
            enabled = !state.multiplayerBusy && roomCodeInput.trim().length >= 4,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ArenaVoid),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(52.dp)
              .testTag("mp_join_code_button"),
          ) {
            Text(
              text = stringResource(R.string.mp_join_room),
              style = MaterialTheme.typography.labelLarge.copy(color = ArenaVoid),
            )
          }
        }
      }
    }

    // 3. My Active Rooms (if any)
    if (state.myRooms.isNotEmpty()) {
      item {
        Text(
          text = stringResource(R.string.mp_my_rooms),
          style = MaterialTheme.typography.labelSmall.copy(
            color = GoldBright,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
          ),
          modifier = Modifier.padding(top = 4.dp),
        )
      }
      items(state.myRooms, key = { "my_${it.roomId}" }) { room ->
        RoomListCard(room = room, isMember = true, onJoin = { onJoinRoom(room.roomId) })
      }
    }

    // 4. Open Waiting Rooms
    item {
      Text(
        text = stringResource(R.string.mp_open_rooms),
        style = MaterialTheme.typography.labelSmall.copy(
          color = ElectricCyan,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.2.sp,
        ),
        modifier = Modifier.padding(top = 4.dp),
      )
    }

    val otherOpenRooms = state.openRooms.filterNot { r -> state.myRooms.any { it.roomId == r.roomId } }
    if (otherOpenRooms.isEmpty()) {
      item {
        Surface(
          color = ArenaSurface.copy(alpha = 0.65f),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.mp_no_open_rooms),
            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(otherOpenRooms, key = { "open_${it.roomId}" }) { room ->
        RoomListCard(room = room, isMember = false, onJoin = { onJoinRoom(room.roomId) })
      }
    }
  }
}

@Composable
private fun RoomListCard(
  room: MultiplayerRoomDoc,
  isMember: Boolean,
  onJoin: () -> Unit,
) {
  val layout = room.resolvedTrackLayout()
  val isFull = room.memberUids.size >= room.maxPlayers.toInt()
  Surface(
    color = ArenaSurface.copy(alpha = 0.9f),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, (if (isMember) GoldAccent else layout.accentColor).copy(alpha = 0.45f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = room.roomId,
            style = MaterialTheme.typography.titleMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              color = if (isMember) GoldBright else ElectricCyan,
              fontWeight = FontWeight.Bold,
            ),
          )
          Text(
            text = room.resolvedStatus().name,
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (room.resolvedStatus() == RoomStatus.WAITING) WinEmerald else ShiftViolet,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
        Text(
          text = "${layout.displayName} · ${room.memberUids.size}/${room.maxPlayers} players",
          style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Button(
        onClick = onJoin,
        enabled = isMember || (!isFull && room.resolvedStatus() == RoomStatus.WAITING),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isMember) GoldAccent else ElectricCyan,
          contentColor = ArenaVoid,
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(
          text = if (isMember) "OPEN" else if (isFull) "FULL" else stringResource(R.string.mp_join_room),
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        )
      }
    }
  }
}

@Composable
private fun ActiveRoomContent(
  state: GameUiState,
  room: MultiplayerRoomDoc,
  onSelectMarble: (Int) -> Unit,
  onSetStake: (Int) -> Unit,
  onToggleReady: () -> Unit,
  onHostStartRace: () -> Unit,
  onHostNextRound: () -> Unit,
  onLeaveRoom: () -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  var copied by remember { mutableStateOf(false) }

  val isHost = state.signedInUserId == room.hostUserId
  val me = state.roomPlayers.firstOrNull { it.userId == state.signedInUserId }
  val isReady = me?.ready == true
  val totalPot = state.roomPlayers.sumOf { it.stake.toInt().coerceAtLeast(0) }
  val layout = room.resolvedTrackLayout()
  val isWaiting = room.resolvedStatus() == RoomStatus.WAITING

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    // 1. Room Code + Live Total Pot Hero Card
    item {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArenaSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.8.dp, GoldAccent.copy(alpha = 0.72f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(
                colors = listOf(GoldAccent.copy(alpha = 0.14f), Color.Transparent)
              )
            )
            .padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ArenaVoid.copy(alpha = 0.72f))
                .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable {
                  clipboard.setText(AnnotatedString(room.roomId))
                  copied = true
                  scope.launch {
                    delay(1600L)
                    copied = false
                  }
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("mp_copy_code_button"),
            ) {
              Text(
                text = if (copied) stringResource(R.string.mp_copied) else "${stringResource(R.string.mp_room_code_label)}: ${room.roomId}",
                style = MaterialTheme.typography.labelMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = ElectricCyan,
                  fontWeight = FontWeight.Bold,
                ),
              )
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy room code",
                tint = ElectricCyan,
                modifier = Modifier.size(14.dp),
              )
            }

            Text(
              text = layout.shortTag,
              style = MaterialTheme.typography.labelSmall.copy(
                color = layout.accentColor,
                fontWeight = FontWeight.Bold,
              ),
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(layout.accentColor.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Text(
            text = stringResource(R.string.mp_total_pot),
            style = MaterialTheme.typography.labelSmall.copy(
              color = GoldBright,
              letterSpacing = 1.6.sp,
              fontWeight = FontWeight.Bold,
            ),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldBright, modifier = Modifier.size(28.dp))
            Text(
              text = "%,d".format(totalPot),
              style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = GoldBright,
                fontWeight = FontWeight.Bold,
              ),
              modifier = Modifier.testTag("mp_total_pot_text"),
            )
          }
          Text(
            text = stringResource(R.string.mp_winner_takes_pot),
            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
          )
        }
      }
    }

    // 2. Your Bet & Marble Picker (when room is WAITING)
    if (isWaiting) {
      item {
        Surface(
          color = ArenaSurface.copy(alpha = 0.94f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, (if (isReady) WinEmerald else ElectricCyan).copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.mp_pick_marble),
              style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold),
            )
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              items(MARBLE_ROSTER, key = { it.id }) { profile ->
                val selected = state.multiplayerDraftMarbleId == profile.id
                Surface(
                  onClick = { if (!isReady) onSelectMarble(profile.id) },
                  enabled = !isReady,
                  shape = RoundedCornerShape(14.dp),
                  color = if (selected) profile.primaryColor.copy(alpha = 0.24f) else ArenaElevated.copy(alpha = 0.7f),
                  border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GoldBright else ArenaOutline),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mp_marble_${profile.id}"),
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(profile.primaryColor)
                        .border(1.5.dp, if (selected) GoldBright else Color.White.copy(alpha = 0.5f), CircleShape),
                    ) {
                      Text(
                        text = "${profile.id}",
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontFamily = JetBrainsMonoFamily,
                          color = if (profile.id in listOf(3, 9, 10)) ArenaVoid else Color.White,
                          fontWeight = FontWeight.Bold,
                        ),
                      )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                      text = profile.shortName.take(5),
                      style = MaterialTheme.typography.labelSmall.copy(
                        color = if (selected) TextPrimary else TextSecondary,
                        fontSize = 9.sp,
                      ),
                    )
                  }
                }
              }
            }

            // Stake controls
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.mp_your_wager),
                style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontWeight = FontWeight.Bold),
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                IconButton(
                  onClick = { if (!isReady) onSetStake(state.multiplayerDraftStake - 50) },
                  enabled = !isReady && state.multiplayerDraftStake > 0,
                ) {
                  Icon(Icons.Rounded.Remove, contentDescription = "Decrease wager", tint = TextPrimary)
                }
                Text(
                  text = "%,d".format(state.multiplayerDraftStake),
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold,
                  ),
                )
                IconButton(
                  onClick = { if (!isReady) onSetStake(state.multiplayerDraftStake + 50) },
                  enabled = !isReady && state.multiplayerDraftStake < state.coins,
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = "Increase wager", tint = TextPrimary)
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf(50, 100, 250, 500).forEach { chip ->
                Surface(
                  onClick = { if (!isReady) onSetStake(chip) },
                  enabled = !isReady && state.coins >= chip,
                  shape = RoundedCornerShape(10.dp),
                  color = if (state.multiplayerDraftStake == chip) GoldAccent.copy(alpha = 0.24f) else ArenaElevated.copy(alpha = 0.65f),
                  border = BorderStroke(1.dp, if (state.multiplayerDraftStake == chip) GoldBright else ArenaOutline),
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize(),
                ) {
                  Text(
                    text = "$chip",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontFamily = JetBrainsMonoFamily,
                      color = if (state.multiplayerDraftStake == chip) GoldBright else TextPrimary,
                    ),
                    modifier = Modifier.padding(vertical = 10.dp),
                  )
                }
              }
              Surface(
                onClick = { if (!isReady) onSetStake(state.coins) },
                enabled = !isReady && state.coins > 0,
                shape = RoundedCornerShape(10.dp),
                color = if (state.multiplayerDraftStake == state.coins && state.coins > 0) TurboLime.copy(alpha = 0.24f) else ArenaElevated.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, TurboLime.copy(alpha = 0.6f)),
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize(),
              ) {
                Text(
                  text = stringResource(R.string.max_bet),
                  textAlign = TextAlign.Center,
                  style = MaterialTheme.typography.labelMedium.copy(color = TurboLime, fontWeight = FontWeight.Bold),
                  modifier = Modifier.padding(vertical = 10.dp),
                )
              }
            }

            Button(
              onClick = onToggleReady,
              enabled = !state.multiplayerBusy,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isReady) WinEmerald else ElectricCyan,
                contentColor = ArenaVoid,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("mp_ready_button"),
            ) {
              Text(
                text = stringResource(if (isReady) R.string.mp_ready_locked else R.string.mp_lock_ready),
                style = MaterialTheme.typography.titleMedium.copy(color = ArenaVoid, fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }
    }

    // 3. Players Roster (X / 10)
    item {
      Text(
        text = stringResource(R.string.mp_players_fmt, state.roomPlayers.size, room.maxPlayers.toInt()),
        style = MaterialTheme.typography.labelSmall.copy(
          color = TextSecondary,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.2.sp,
        ),
      )
    }

    items(state.roomPlayers, key = { it.userId }) { player ->
      RoomPlayerRow(
        player = player,
        isHost = player.userId == room.hostUserId,
        isMe = player.userId == state.signedInUserId,
      )
    }

    // 4. Host / Player Action Buttons
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isHost && isWaiting) {
          Button(
            onClick = onHostStartRace,
            enabled = !state.multiplayerBusy,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("mp_start_race_button"),
          ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.mp_start_race),
              style = MaterialTheme.typography.titleLarge.copy(color = ArenaVoid, fontWeight = FontWeight.Bold),
            )
          }
        } else if (isHost && room.resolvedStatus() == RoomStatus.FINISHED) {
          Button(
            onClick = onHostNextRound,
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("mp_next_round_button"),
          ) {
            Text(
              text = stringResource(R.string.mp_next_round),
              style = MaterialTheme.typography.titleMedium.copy(color = ArenaVoid, fontWeight = FontWeight.Bold),
            )
          }
        } else if (!isHost && isWaiting) {
          Surface(
            color = ArenaSurface.copy(alpha = 0.8f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Schedule, contentDescription = null, tint = ShiftViolet, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.mp_waiting_host),
                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
              )
            }
          }
        }

        OutlinedButton(
          onClick = onLeaveRoom,
          border = BorderStroke(1.dp, LossCoral.copy(alpha = 0.6f)),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("mp_leave_room_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = LossCoral, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.mp_leave_room),
            style = MaterialTheme.typography.labelLarge.copy(color = LossCoral),
          )
        }
      }
    }
  }
}

@Composable
private fun RoomPlayerRow(
  player: RoomPlayerDoc,
  isHost: Boolean,
  isMe: Boolean,
) {
  val marble = MARBLE_ROSTER.firstOrNull { it.id == player.selectedMarbleId.toInt() }
  Surface(
    color = ArenaSurface.copy(alpha = if (isMe) 0.96f else 0.84f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, if (isMe) ElectricCyan.copy(alpha = 0.65f) else ArenaOutline.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(marble?.primaryColor ?: ArenaElevated)
            .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        ) {
          Text(
            text = "${player.selectedMarbleId}",
            style = MaterialTheme.typography.labelMedium.copy(
              fontFamily = JetBrainsMonoFamily,
              color = if (player.selectedMarbleId.toInt() in listOf(3, 9, 10)) ArenaVoid else Color.White,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = player.nickname,
              style = MaterialTheme.typography.bodyMedium.copy(
                color = TextPrimary,
                fontWeight = if (isMe) FontWeight.Bold else FontWeight.SemiBold,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (isHost) {
              Text(
                text = stringResource(R.string.mp_host_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = GoldBright,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(GoldAccent.copy(alpha = 0.18f))
                  .padding(horizontal = 4.dp, vertical = 1.dp),
              )
            }
          }
          Text(
            text = "${marble?.shortName ?: "#${player.selectedMarbleId}"} · %,d coins".format(player.stake),
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              color = TextSecondary,
            ),
          )
        }
      }

      if (player.ready) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(WinEmerald.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = WinEmerald, modifier = Modifier.size(14.dp))
          Text(
            text = stringResource(R.string.mp_ready_badge),
            style = MaterialTheme.typography.labelSmall.copy(color = WinEmerald, fontWeight = FontWeight.Bold),
          )
        }
      } else {
        Text(
          text = stringResource(R.string.mp_picking_badge),
          style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
        )
      }
    }
  }
}
