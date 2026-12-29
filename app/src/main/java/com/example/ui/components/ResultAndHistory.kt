package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.GoogleAuthHelper
import com.example.game.GraphicsQuality
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiRecapState
import com.example.game.GameUiState
import com.example.game.MARBLE_ROSTER
import com.example.game.MarbleRushViewModel
import com.example.game.PlayerRecord
import com.example.game.RaceResult
import com.example.ui.theme.ArenaElevated
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboLime
import com.example.ui.theme.WinEmerald
import kotlin.math.abs

@Composable
fun RaceResultOverlay(
  result: RaceResult,
  currentCoins: Int,
  aiRecapState: AiRecapState,
  onRequestAiRecap: () -> Unit,
  onNextRace: () -> Unit,
  onRefillCoins: () -> Unit,
  onBackToMenu: (() -> Unit)? = null,
  onBackToLobby: (() -> Unit)? = null,
  isMultiplayerHost: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val potInfo = result.potInfo
  val didBet = result.betMarbleId != null && result.betStake > 0
  val wonBet = if (potInfo != null) {
    potInfo.iAmWinner
  } else {
    didBet && result.betMarbleId == result.winnerMarbleId
  }
  val winnerProfile = MARBLE_ROSTER.firstOrNull { it.id == result.winnerMarbleId }
  val headerColor = when {
    wonBet -> WinEmerald
    didBet || potInfo != null -> LossCoral
    else -> GoldBright
  }
  val headerTitle = when {
    potInfo != null && potInfo.iAmWinner && potInfo.isSplitPot -> stringResource(R.string.mp_pot_split_fmt, potInfo.myPayout)
    potInfo != null && potInfo.iAmWinner -> stringResource(R.string.mp_pot_won_fmt, potInfo.myPayout)
    potInfo != null -> stringResource(R.string.you_lost_title)
    wonBet -> stringResource(R.string.you_won_title)
    didBet -> stringResource(R.string.you_lost_title)
    else -> stringResource(R.string.no_bet_title)
  }

  AnimatedVisibility(
    visible = true,
    enter = fadeIn() + scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
    modifier = modifier,
  ) {
    Surface(
      color = ArenaSurface.copy(alpha = 0.96f),
      shape = RoundedCornerShape(26.dp),
      border = BorderStroke(2.dp, headerColor.copy(alpha = 0.8f)),
      tonalElevation = 12.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .testTag("race_result_card"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        // Trophy & Title
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = headerTitle,
            style = MaterialTheme.typography.headlineMedium.copy(
              color = headerColor,
              letterSpacing = 1.sp,
            ),
          )
        }

        // New Record Badges (Highscore / Fastest Time)
        if (result.isNewBestTime || result.isNewHighScore) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (result.isNewHighScore) {
              Text(
                text = stringResource(R.string.new_highscore_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = ArenaVoid,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(GoldAccent)
                  .padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            if (result.isNewBestTime) {
              Text(
                text = stringResource(R.string.new_best_time_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = ArenaVoid,
                  fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(TurboLime)
                  .padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        // Winning Marble Showcase + Race Time
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArenaVoid.copy(alpha = 0.82f))
            .border(
              1.5.dp,
              (winnerProfile?.primaryColor ?: GoldAccent).copy(alpha = 0.7f),
              RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                  Brush.radialGradient(
                    colors = listOf(
                      Color.White.copy(alpha = 0.9f),
                      winnerProfile?.primaryColor ?: GoldAccent,
                      winnerProfile?.secondaryColor ?: ArenaElevated,
                    )
                  )
                )
                .border(2.dp, GoldBright, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${result.winnerMarbleId}",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = if (result.winnerMarbleId in listOf(3, 9, 10)) ArenaVoid else Color.White,
                ),
              )
            }
            Column {
              Text(
                text = "${result.playerNickname} · ${stringResource(R.string.winner_banner)}",
                style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = result.winnerName,
                style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary, fontSize = 17.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${result.trackName} · ${result.shiftCount} shifts",
                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
              )
            }
          }
        }

        // Multiplayer Winner-Takes-The-Pot Summary Card
        if (potInfo != null) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(
                    (if (potInfo.iAmWinner) WinEmerald else GoldAccent).copy(alpha = 0.20f),
                    ArenaElevated.copy(alpha = 0.85f),
                  )
                )
              )
              .border(
                1.5.dp,
                (if (potInfo.iAmWinner) WinEmerald else GoldAccent).copy(alpha = 0.72f),
                RoundedCornerShape(16.dp),
              )
              .padding(horizontal = 14.dp, vertical = 10.dp)
              .testTag("race_result_pot_card"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = if (potInfo.iAmWinner) WinEmerald else GoldBright,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "${stringResource(R.string.mp_total_pot)}: %,d".format(potInfo.totalPot),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = GoldBright,
                  fontWeight = FontWeight.Bold,
                ),
              )
            }
            Text(
              text = stringResource(
                R.string.mp_pot_winner_fmt,
                potInfo.winnerNicknames.joinToString(", "),
              ),
              style = MaterialTheme.typography.bodySmall.copy(
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
              ),
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${potInfo.playerCount} players · ${stringResource(R.string.mp_winner_takes_pot)}",
              style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary, fontSize = 10.sp),
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Payout Receipt Grid (Odds | Time | Payout | Balance)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ReceiptStatCell(
            label = if (potInfo != null) {
              stringResource(R.string.mp_total_pot)
            } else if (didBet) {
              stringResource(R.string.locked_odds_label)
            } else {
              stringResource(R.string.final_odds_label)
            },
            value = if (potInfo != null) {
              "%,d".format(potInfo.totalPot)
            } else {
              "x${MarbleRushViewModel.formatOdds(if (didBet) result.lockedOdds else result.winnerOdds)}"
            },
            valueColor = GoldBright,
            modifier = Modifier.weight(1f),
          )
          ReceiptStatCell(
            label = stringResource(R.string.race_time_label),
            value = MarbleRushViewModel.formatRaceTime(result.raceTimeSec),
            valueColor = TurboLime,
            modifier = Modifier.weight(1f),
          )
          ReceiptStatCell(
            label = stringResource(R.string.payout_label),
            value = when {
              potInfo != null && potInfo.iAmWinner -> "+%,d".format(potInfo.myPayout)
              wonBet -> "+%,d".format(result.payout)
              didBet -> "-%,d".format(result.betStake)
              else -> "—"
            },
            valueColor = headerColor,
            modifier = Modifier.weight(1f),
          )
          ReceiptStatCell(
            label = stringResource(R.string.new_balance_label),
            value = "%,d".format(currentCoins),
            valueColor = ElectricCyan,
            modifier = Modifier.weight(1f),
          )
        }

        // Gemini AI Streaming Race Recap
        AiRecapSection(
          recapState = aiRecapState,
          onRequestRecap = onRequestAiRecap,
        )

        // Actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (potInfo != null) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                val lobbyAction = onBackToLobby ?: onBackToMenu
                if (lobbyAction != null) {
                  OutlinedButton(
                    onClick = lobbyAction,
                    border = BorderStroke(1.5.dp, ArenaOutline),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                      .weight(if (isMultiplayerHost) 0.95f else 1f)
                      .height(50.dp)
                      .testTag("result_lobby_button"),
                  ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = stringResource(R.string.mp_back_to_lobby),
                      style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                      maxLines = 1,
                    )
                  }
                }
                if (isMultiplayerHost) {
                  Button(
                    onClick = onNextRace,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                      .weight(1.35f)
                      .height(50.dp)
                      .testTag("result_next_round_button"),
                  ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = stringResource(R.string.mp_next_round),
                      style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                      maxLines = 1,
                    )
                  }
                }
              }
              if (onBackToMenu != null) {
                OutlinedButton(
                  onClick = onBackToMenu,
                  border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("result_menu_button"),
                ) {
                  Icon(Icons.Rounded.Home, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = stringResource(R.string.main_menu_button),
                    style = MaterialTheme.typography.labelLarge.copy(color = GoldBright),
                    maxLines = 1,
                  )
                }
              }
            }
          } else if (currentCoins <= 0) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onRefillCoins,
                border = BorderStroke(1.5.dp, WinEmerald),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("result_refill_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = WinEmerald, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = stringResource(R.string.refill_coins),
                  style = MaterialTheme.typography.labelLarge.copy(color = WinEmerald),
                  maxLines = 1,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (onBackToMenu != null) {
                  OutlinedButton(
                    onClick = onBackToMenu,
                    border = BorderStroke(1.5.dp, ArenaOutline),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(50.dp)
                      .testTag("result_menu_button"),
                  ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                      text = stringResource(R.string.menu_short),
                      style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
                Button(
                  onClick = onNextRace,
                  colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp),
                  modifier = Modifier
                    .weight(if (onBackToMenu != null) 1.35f else 1f)
                    .height(50.dp)
                    .testTag("next_race_button"),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = stringResource(R.string.next_race),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
            }
          } else {
            if (onBackToMenu != null) {
              OutlinedButton(
                onClick = onBackToMenu,
                border = BorderStroke(1.5.dp, ArenaOutline),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .testTag("result_menu_button"),
              ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                  text = stringResource(R.string.menu_short),
                  style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
            Button(
              onClick = onNextRace,
              colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
              shape = RoundedCornerShape(14.dp),
              contentPadding = PaddingValues(horizontal = 12.dp),
              modifier = Modifier
                .weight(if (onBackToMenu != null) 1.35f else 1f)
                .height(50.dp)
                .testTag("next_race_button"),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
              Spacer(Modifier.width(4.dp))
              Text(
                text = stringResource(R.string.next_race),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReceiptStatCell(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(ArenaElevated.copy(alpha = 0.72f))
      .padding(vertical = 8.dp, horizontal = 4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(color = TextMuted, fontSize = 8.5.sp),
      maxLines = 1,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium.copy(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        color = valueColor,
      ),
      maxLines = 1,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NicknameDialog(
  currentNickname: String,
  savedPlayers: List<PlayerRecord>,
  signedInEmail: String?,
  authErrorMessage: String?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String?) -> Unit,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(currentNickname) { mutableStateOf(currentNickname) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ArenaSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(androidx.compose.material.icons.Icons.Rounded.Person, contentDescription = null, tint = ElectricCyan)
        Text(
          text = stringResource(R.string.nickname_dialog_title),
          style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = stringResource(R.string.nickname_switch_hint),
          style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
        )
        OutlinedTextField(
          value = text,
          onValueChange = { if (it.length <= 16) text = it },
          label = { Text(stringResource(R.string.nickname_hint)) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onSave(text) }),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = ArenaOutline,
            focusedLabelColor = ElectricCyan,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = GoldAccent,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("nickname_input"),
        )
        if (savedPlayers.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = stringResource(R.string.recent_players_label),
              style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              savedPlayers.take(6).forEach { rec ->
                val active = rec.nickname.equals(text.trim(), ignoreCase = true)
                Surface(
                  onClick = { text = rec.nickname },
                  shape = RoundedCornerShape(10.dp),
                  color = if (active) ElectricCyan.copy(alpha = 0.22f) else ArenaElevated,
                  border = BorderStroke(1.dp, if (active) ElectricCyan else ArenaOutline),
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Text(
                    text = rec.nickname,
                    style = MaterialTheme.typography.labelMedium.copy(
                      fontSize = 11.sp,
                      color = if (active) ElectricCyan else TextPrimary,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.5f))
        GoogleAccountSection(
          signedInEmail = signedInEmail,
          authErrorMessage = authErrorMessage,
          onAuthSuccess = onAuthSuccess,
          onAuthError = onAuthError,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(text) },
        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("save_nickname_button"),
      ) {
        Text(
          text = stringResource(R.string.save_nickname),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = stringResource(R.string.cancel),
          style = MaterialTheme.typography.labelLarge.copy(color = TextSecondary),
        )
      }
    },
  )
}

@Composable
fun GoogleAccountSection(
  signedInEmail: String?,
  authErrorMessage: String?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (signedInEmail != null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(WinEmerald.copy(alpha = 0.14f))
          .border(1.dp, WinEmerald.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = androidx.compose.material.icons.Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = WinEmerald,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.signed_in_as_fmt, signedInEmail),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, color = WinEmerald),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        TextButton(
          onClick = {
            GoogleAuthHelper.signOut(credentialManager, scope, onSignOutComplete = onAuthSuccess)
          },
          modifier = Modifier.testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Logout,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(15.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.sign_out),
            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
          )
        }
      }
    } else {
      Text(
        text = stringResource(R.string.cloud_account_hint),
        style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
      )
      OutlinedButton(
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
            onAuthCancelled = {
              isLoading = false
            },
          )
        },
        enabled = !isLoading,
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = ElectricCyan,
            strokeWidth = 2.dp,
          )
        } else {
          Icon(
            imageVector = androidx.compose.material.icons.Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.sign_in_with_google),
            style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan),
          )
        }
      }
      if (!authErrorMessage.isNullOrBlank()) {
        Text(
          text = authErrorMessage,
          style = MaterialTheme.typography.labelSmall.copy(color = LossCoral),
        )
      }
    }
  }
}

@Composable
fun SettingsDialog(
  state: GameUiState,
  onSelectGraphics: (GraphicsQuality) -> Unit,
  onToggleSound: () -> Unit,
  onEditNickname: () -> Unit,
  onAuthSuccess: () -> Unit,
  onAuthError: (String?) -> Unit,
  onBackToMenu: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ArenaSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(androidx.compose.material.icons.Icons.Rounded.Tune, contentDescription = null, tint = ElectricCyan)
        Text(
          text = stringResource(R.string.settings_title),
          style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Graphics & Refresh Rate (up to 120Hz!)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.graphics_quality_label),
            style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontWeight = FontWeight.Bold),
          )
          Text(
            text = stringResource(R.string.device_max_hz_fmt, state.maxDisplayHz),
            style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val items = listOf(
            Triple(GraphicsQuality.BALANCED, stringResource(R.string.graphics_balanced), stringResource(R.string.graphics_balanced_desc)),
            Triple(GraphicsQuality.HIGH, stringResource(R.string.graphics_high), stringResource(R.string.graphics_high_desc)),
            Triple(GraphicsQuality.ULTRA, stringResource(R.string.graphics_ultra), stringResource(R.string.graphics_ultra_desc)),
          )
          items.forEach { (quality, title, desc) ->
            val selected = state.graphicsQuality == quality
            Surface(
              onClick = { onSelectGraphics(quality) },
              shape = RoundedCornerShape(14.dp),
              color = if (selected) ElectricCyan.copy(alpha = 0.16f) else ArenaElevated.copy(alpha = 0.65f),
              border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ElectricCyan else ArenaOutline.copy(alpha = 0.5f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("graphics_option_${quality.name.lowercase()}"),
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
                  Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = if (selected) ElectricCyan else TextSecondary,
                    modifier = Modifier.size(20.dp),
                  )
                  Column {
                    Text(
                      text = title,
                      style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (selected) ElectricCyan else TextPrimary,
                        fontWeight = FontWeight.Bold,
                      ),
                    )
                    Text(
                      text = desc,
                      style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                    )
                  }
                }
                Text(
                  text = quality.label,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = if (selected) GoldBright else TextMuted,
                  ),
                )
              }
            }
          }
        }

        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.5f))

        // 2. Sound Toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (state.soundEnabled) {
                androidx.compose.material.icons.Icons.AutoMirrored.Rounded.VolumeUp
              } else {
                androidx.compose.material.icons.Icons.AutoMirrored.Rounded.VolumeOff
              },
              contentDescription = null,
              tint = if (state.soundEnabled) ElectricCyan else TextSecondary,
            )
            Column {
              Text(
                text = stringResource(R.string.sound_effects_label),
                style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold),
              )
              Text(
                text = stringResource(if (state.soundEnabled) R.string.sound_on else R.string.sound_off),
                style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
              )
            }
          }
          Switch(
            checked = state.soundEnabled,
            onCheckedChange = { onToggleSound() },
            colors = SwitchDefaults.colors(
              checkedThumbColor = ArenaVoid,
              checkedTrackColor = ElectricCyan,
              uncheckedThumbColor = TextSecondary,
              uncheckedTrackColor = ArenaElevated,
            ),
            modifier = Modifier.testTag("settings_sound_switch"),
          )
        }

        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.5f))

        // 3. Player Nickname shortcut
        Surface(
          onClick = {
            onDismiss()
            onEditNickname()
          },
          shape = RoundedCornerShape(12.dp),
          color = ArenaElevated.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, ArenaOutline),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = stringResource(R.string.nickname_dialog_title),
              style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
            )
            Text(
              text = state.playerNickname,
              style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan),
            )
          }
        }

        // 4. Google Sign-In / Synced Account
        GoogleAccountSection(
          signedInEmail = state.signedInEmail,
          authErrorMessage = state.authErrorMessage,
          onAuthSuccess = onAuthSuccess,
          onAuthError = onAuthError,
        )

        // 5. Return to Home Menu shortcut (shown when opened during gameplay)
        if (onBackToMenu != null) {
          HorizontalDivider(color = ArenaOutline.copy(alpha = 0.5f))
          OutlinedButton(
            onClick = {
              onDismiss()
              onBackToMenu()
            },
            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_return_menu_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Home,
              contentDescription = null,
              tint = GoldBright,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.return_to_home_menu),
              style = MaterialTheme.typography.labelLarge.copy(color = GoldBright),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(text = "DONE", style = MaterialTheme.typography.labelLarge)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RaceHistorySheet(
  state: GameUiState,
  initialTab: Int = 0,
  onDismiss: () -> Unit,
  onResetBankroll: () -> Unit,
  onClearHistory: () -> Unit,
  onEditNickname: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember(initialTab) { mutableStateOf(initialTab) } // 0 = History, 1 = Leaderboard
  val winRate = if (state.totalRaces > 0) (state.totalWins * 100) / state.totalRaces else 0
  val activeBestTime = state.playerRecords
    .firstOrNull { it.nickname.equals(state.playerNickname, ignoreCase = true) }
    ?.fastestRaceTimeSec

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ArenaSurface,
    contentColor = TextPrimary,
    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = if (selectedTab == 0) stringResource(R.string.history_title) else stringResource(R.string.tab_leaderboard),
            style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary),
          )
          Text(
            text = state.playerNickname,
            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold),
            modifier = Modifier.clickable(onClick = onEditNickname),
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.close_dialog),
            tint = TextSecondary,
          )
        }
      }

      // Segmented Tab Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ArenaVoid.copy(alpha = 0.7f))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        SheetTabButton(
          label = stringResource(R.string.tab_history),
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          modifier = Modifier
            .weight(1f)
            .testTag("tab_history_button"),
        )
        SheetTabButton(
          label = stringResource(R.string.tab_leaderboard),
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          modifier = Modifier
            .weight(1f)
            .testTag("tab_leaderboard_button"),
        )
      }

      // Lifetime Stats Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ReceiptStatCell("RACES", "${state.totalRaces}", TextPrimary, Modifier.weight(1f))
        ReceiptStatCell(stringResource(R.string.win_rate_label), "$winRate%", ElectricCyan, Modifier.weight(1f))
        ReceiptStatCell(stringResource(R.string.best_win_label), "%,d".format(state.bestWin), GoldBright, Modifier.weight(1f))
        ReceiptStatCell(
          stringResource(R.string.best_time_label),
          activeBestTime?.let { MarbleRushViewModel.formatRaceTime(it) } ?: "—",
          TurboLime,
          Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = ArenaOutline.copy(alpha = 0.5f))

      if (selectedTab == 0) {
        if (state.history.isEmpty()) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp),
          ) {
            Text(
              text = stringResource(R.string.history_empty),
              style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
              textAlign = TextAlign.Center,
            )
          }
        } else {
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 300.dp),
          ) {
            items(state.history, key = { "${it.raceNumber}_${it.timestampMs}" }) { item ->
              HistoryRow(item)
            }
          }
        }
      } else {
        val combinedLeaderboard = (state.cloudLeaderboard + state.playerRecords)
          .groupBy { it.nickname.lowercase() }
          .map { (_, entries) ->
            entries.maxBy { it.highScoreCoins }.copy(
              fastestRaceTimeSec = entries.mapNotNull { it.fastestRaceTimeSec }.minOrNull()
            )
          }
          .sortedWith(
            compareByDescending<PlayerRecord> { it.highScoreCoins }
              .thenBy { it.fastestRaceTimeSec ?: Float.MAX_VALUE }
          )

        if (combinedLeaderboard.isEmpty()) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp),
          ) {
            Text(
              text = stringResource(R.string.leaderboard_empty),
              style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
              textAlign = TextAlign.Center,
            )
          }
        } else {
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 300.dp),
          ) {
            itemsIndexed(combinedLeaderboard, key = { _, r -> r.nickname.lowercase() }) { idx, rec ->
              LeaderboardRow(
                rank = idx + 1,
                record = rec,
                isCurrent = rec.nickname.equals(state.playerNickname, ignoreCase = true),
              )
            }
          }
        }
      }

      var nowMs by remember(state.lastBankrollResetMs) {
        mutableStateOf(System.currentTimeMillis())
      }
      androidx.compose.runtime.LaunchedEffect(state.lastBankrollResetMs) {
        while (true) {
          nowMs = System.currentTimeMillis()
          val left = (state.lastBankrollResetMs + com.example.game.BANKROLL_RESET_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
          if (left <= 0L) break
          kotlinx.coroutines.delay(1000L)
        }
      }
      val resetCooldownMs = (state.lastBankrollResetMs + com.example.game.BANKROLL_RESET_COOLDOWN_MS - nowMs).coerceAtLeast(0L)
      val resetOnCooldown = resetCooldownMs > 0L

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onResetBankroll,
          border = BorderStroke(1.dp, (if (resetOnCooldown) ElectricCyan else GoldAccent).copy(alpha = 0.6f)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("reset_bankroll_button"),
        ) {
          Icon(
            imageVector = if (resetOnCooldown) Icons.Rounded.Timer else Icons.Rounded.Refresh,
            contentDescription = null,
            tint = if (resetOnCooldown) ElectricCyan else GoldAccent,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (resetOnCooldown) {
              stringResource(R.string.reset_cooldown_btn_fmt, formatResetCooldown(resetCooldownMs))
            } else {
              stringResource(R.string.reset_bankroll)
            },
            style = MaterialTheme.typography.labelLarge.copy(
              fontSize = 11.sp,
              color = if (resetOnCooldown) ElectricCyan else GoldAccent,
            ),
            maxLines = 1,
          )
        }
        if (state.history.isNotEmpty() && selectedTab == 0) {
          OutlinedButton(
            onClick = onClearHistory,
            border = BorderStroke(1.dp, ArenaOutline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .height(48.dp)
              .testTag("clear_history_button"),
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.clear_history), tint = TextSecondary, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun SheetTabButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) ArenaElevated else Color.Transparent,
    border = if (selected) BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)) else null,
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(vertical = 8.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontSize = 13.sp,
          color = if (selected) ElectricCyan else TextSecondary,
        ),
      )
    }
  }
}

@Composable
private fun LeaderboardRow(
  rank: Int,
  record: PlayerRecord,
  isCurrent: Boolean,
) {
  val medalColor = when (rank) {
    1 -> GoldBright
    2 -> Color(0xFFDDE7F5)
    3 -> Color(0xFFE09F63)
    else -> TextMuted
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(if (isCurrent) ElectricCyan.copy(alpha = 0.14f) else ArenaElevated.copy(alpha = 0.65f))
      .border(1.dp, if (isCurrent) ElectricCyan.copy(alpha = 0.6f) else ArenaOutline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      Text(
        text = "#$rank",
        style = MaterialTheme.typography.titleMedium.copy(
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          color = medalColor,
        ),
      )
      Column {
        Text(
          text = record.nickname,
          style = MaterialTheme.typography.bodyMedium.copy(
            color = if (isCurrent) ElectricCyan else TextPrimary,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${record.totalRaces} races · ${record.totalWins} wins · Best +%,d".format(record.bestWinPayout),
          style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = "%,d".format(record.highScoreCoins),
        style = MaterialTheme.typography.labelMedium.copy(
          fontFamily = JetBrainsMonoFamily,
          color = GoldBright,
        ),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Icon(Icons.Rounded.Timer, contentDescription = null, tint = TurboLime, modifier = Modifier.size(11.dp))
        Text(
          text = record.fastestRaceTimeSec?.let { MarbleRushViewModel.formatRaceTime(it) } ?: "—",
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            color = TurboLime,
          ),
        )
      }
    }
  }
}

@Composable
private fun HistoryRow(item: RaceResult) {
  val didBet = item.betMarbleId != null && item.betStake > 0
  val won = item.netDelta > 0
  val dotColor = Color(item.winnerColorArgb.toInt())

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(ArenaElevated.copy(alpha = 0.65f))
      .border(1.dp, ArenaOutline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
      .padding(horizontal = 12.dp, vertical = 9.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      Box(
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(dotColor)
          .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${item.winnerMarbleId}",
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.sp,
            color = if (item.winnerMarbleId in listOf(3, 9, 10)) ArenaVoid else Color.White,
          ),
        )
      }
      Column {
        Text(
          text = "#${item.raceNumber} · ${item.winnerName} · ${MarbleRushViewModel.formatRaceTime(item.raceTimeSec)}",
          style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (didBet) {
            "${item.playerNickname} · Bet #${item.betMarbleId} (${item.betStake} @ x${MarbleRushViewModel.formatOdds(item.lockedOdds)})"
          } else {
            "${item.playerNickname} · No bet · ${item.trackName}"
          },
          style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Text(
      text = when {
        !didBet -> "WATCH"
        won -> "+%,d".format(item.netDelta)
        else -> "-%,d".format(abs(item.netDelta))
      },
      style = MaterialTheme.typography.labelMedium.copy(
        fontFamily = JetBrainsMonoFamily,
        color = when {
          !didBet -> TextMuted
          won -> WinEmerald
          else -> LossCoral
        },
      ),
    )
  }
}

@Composable
private fun AiRecapSection(
  recapState: AiRecapState,
  onRequestRecap: () -> Unit,
) {
  when (recapState) {
    AiRecapState.Idle -> {
      OutlinedButton(
        onClick = onRequestRecap,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("ai_recap_button"),
      ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.ai_recap_button),
          style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan),
        )
      }
    }
    AiRecapState.Loading -> {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ArenaVoid.copy(alpha = 0.8f))
          .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ElectricCyan, strokeWidth = 2.dp)
        Text(
          text = stringResource(R.string.ai_recap_loading),
          style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan),
        )
      }
    }
    is AiRecapState.Streaming -> {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ArenaVoid.copy(alpha = 0.84f))
          .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp)
          .testTag("ai_recap_streaming_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
          Text(
            text = stringResource(R.string.ai_recap_title),
            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold),
          )
        }
        Text(
          text = recapState.text,
          style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
        )
      }
    }
    is AiRecapState.Success -> {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ArenaVoid.copy(alpha = 0.84f))
          .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp)
          .testTag("ai_recap_success_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
          Text(
            text = stringResource(R.string.ai_recap_title),
            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold),
          )
        }
        Text(
          text = recapState.text,
          style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
        )
      }
    }
    is AiRecapState.Error -> {
      Text(
        text = recapState.message,
        style = MaterialTheme.typography.labelSmall.copy(color = LossCoral),
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(LossCoral.copy(alpha = 0.12f))
          .border(1.dp, LossCoral.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 8.dp)
          .testTag("ai_recap_error_text"),
      )
    }
  }
}
