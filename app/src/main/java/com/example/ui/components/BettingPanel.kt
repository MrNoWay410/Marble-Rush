package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiScoutState
import com.example.game.GameUiState
import com.example.game.MarbleRushViewModel
import com.example.game.MarbleState
import com.example.ui.theme.ArenaElevated
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BombAmber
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
import kotlin.math.roundToInt

@Composable
fun BettingPanel(
  state: GameUiState,
  onSelectMarble: (Int) -> Unit,
  onSetStake: (Int) -> Unit,
  onAdjustStake: (Int) -> Unit,
  onMaxStake: () -> Unit,
  onManualShift: () -> Unit,
  onRequestAiScout: () -> Unit,
  onDismissAiScout: () -> Unit,
  onStartRace: () -> Unit,
  onRefillCoins: () -> Unit,
  isExpandedLayout: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val selectedMarble = state.marbles.firstOrNull { it.profile.id == state.selectedMarbleId }
  val trackLayout = state.track?.layoutType
  val estPayout = if (selectedMarble != null && state.stakeAmount > 0) {
    (state.stakeAmount * selectedMarble.oddsMultiplier).roundToInt()
  } else {
    0
  }
  val estProfit = (estPayout - state.stakeAmount).coerceAtLeast(0)

  val payoutPulseScale by animateFloatAsState(
    targetValue = if (state.shiftFlashAlpha > 0.25f) 1.08f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "payout_pulse",
  )

  val shiftProgress by animateFloatAsState(
    targetValue = (state.shiftCountdownSeconds.toFloat() / MarbleRushViewModel.PRE_RACE_SHIFT_INTERVAL_SEC)
      .coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 850, easing = LinearEasing),
    label = "shift_progress",
  )

  Surface(
    color = ArenaSurface.copy(alpha = 0.96f),
    shape = if (isExpandedLayout) RoundedCornerShape(24.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    border = BorderStroke(1.dp, (trackLayout?.accentColor ?: ArenaOutline).copy(alpha = 0.45f)),
    tonalElevation = 8.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // 1. Track Info + Live Shift Countdown + Manual Shift Button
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
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background((trackLayout?.accentColor ?: ElectricCyan).copy(alpha = 0.18f))
              .border(1.dp, (trackLayout?.accentColor ?: ElectricCyan).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = trackLayout?.shortTag ?: "TRACK",
              style = MaterialTheme.typography.labelSmall.copy(
                color = trackLayout?.accentColor ?: ElectricCyan,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = trackLayout?.displayName ?: "",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = stringResource(R.string.shift_countdown_fmt, state.shiftCountdownSeconds),
                style = MaterialTheme.typography.labelSmall.copy(color = ShiftViolet),
              )
              LinearProgressIndicator(
                progress = { shiftProgress },
                modifier = Modifier
                  .width(56.dp)
                  .height(4.dp)
                  .clip(RoundedCornerShape(2.dp)),
                color = ShiftViolet,
                trackColor = ArenaElevated,
              )
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            onClick = onRequestAiScout,
            shape = RoundedCornerShape(12.dp),
            color = ElectricCyan.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("ai_scout_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = stringResource(R.string.ai_scout_button),
                tint = ElectricCyan,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(R.string.ai_scout_button),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, color = ElectricCyan),
              )
            }
          }

          Surface(
            onClick = onManualShift,
            shape = RoundedCornerShape(12.dp),
            color = ShiftViolet.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ShiftViolet.copy(alpha = 0.6f)),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("shift_track_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.shift_track),
                tint = ShiftViolet,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(R.string.shift_track),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, color = ShiftViolet),
              )
            }
          }
        }
      }

      if (state.aiScoutState != AiScoutState.Idle) {
        AiScoutCard(
          scoutState = state.aiScoutState,
          onSelectPick = onSelectMarble,
          onDismiss = onDismissAiScout,
        )
      }

      // 2. Marble Odds Selector (2 rows x 5 on expanded, scrollable sleek row on compact)
      if (isExpandedLayout) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          state.marbles.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              pair.forEach { m ->
                MarbleOddsCard(
                  marble = m,
                  isSelected = m.profile.id == state.selectedMarbleId,
                  onClick = { onSelectMarble(m.profile.id) },
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      } else {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(horizontal = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(state.marbles, key = { it.profile.id }) { m ->
            MarbleOddsCard(
              marble = m,
              isSelected = m.profile.id == state.selectedMarbleId,
              onClick = { onSelectMarble(m.profile.id) },
              modifier = Modifier.width(88.dp),
            )
          }
        }
      }

      // 3. Selected Bet Preview + Est. Payout Card
      if (selectedMarble != null) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ArenaVoid.copy(alpha = 0.72f))
            .border(1.dp, selectedMarble.profile.primaryColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            MarbleAvatarDot(marble = selectedMarble, sizeDp = 30)
            Column {
              Text(
                text = "#${selectedMarble.profile.id} ${selectedMarble.profile.name}",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "x${MarbleRushViewModel.formatOdds(selectedMarble.oddsMultiplier)}",
                  style = MaterialTheme.typography.labelMedium.copy(color = GoldBright),
                )
                Text(
                  text = "${(selectedMarble.winProbability * 100f).roundToInt()}% WIN",
                  style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
                )
              }
            }
          }

          Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.scale(payoutPulseScale),
          ) {
            Text(
              text = stringResource(R.string.est_payout_label),
              style = MaterialTheme.typography.labelSmall.copy(color = TextMuted),
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = if (state.stakeAmount > 0) "$estPayout" else "0",
                style = MaterialTheme.typography.titleLarge.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = if (state.stakeAmount > 0) WinEmerald else TextMuted,
                ),
              )
              if (estProfit > 0) {
                Text(
                  text = "(+$estProfit)",
                  style = MaterialTheme.typography.labelSmall.copy(color = WinEmerald),
                )
              }
            }
          }
        }
      }

      // 4. Quick Wager Chips + Stepper
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        IconButton(
          onClick = { onAdjustStake(-25) },
          enabled = state.stakeAmount > 0,
          modifier = Modifier.testTag("stake_minus_button"),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(ArenaElevated)
              .border(1.dp, ArenaOutline, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease wager", tint = TextPrimary, modifier = Modifier.size(18.dp))
          }
        }

        val presets = listOf(50, 100, 250, 500)
        Row(
          modifier = Modifier.weight(1f),
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          presets.forEach { preset ->
            val enabled = state.coins >= preset
            val selected = state.stakeAmount == preset
            StakeChip(
              label = "$preset",
              selected = selected,
              enabled = enabled,
              onClick = { onSetStake(preset) },
              modifier = Modifier
                .weight(1f)
                .testTag("stake_chip_$preset"),
            )
          }
          StakeChip(
            label = stringResource(R.string.max_bet),
            selected = state.coins > 0 && state.stakeAmount == state.coins,
            enabled = state.coins > 0,
            onClick = onMaxStake,
            modifier = Modifier
              .weight(1.05f)
              .testTag("stake_chip_max"),
          )
        }

        IconButton(
          onClick = { onAdjustStake(25) },
          enabled = state.stakeAmount < state.coins,
          modifier = Modifier.testTag("stake_plus_button"),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(ArenaElevated)
              .border(1.dp, ArenaOutline, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase wager", tint = TextPrimary, modifier = Modifier.size(18.dp))
          }
        }
      }

      // 5. Primary Action Button (RACE! / WATCH RACE / REFILL +500)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (state.coins <= 0) {
          Button(
            onClick = onRefillCoins,
            colors = ButtonDefaults.buttonColors(containerColor = WinEmerald, contentColor = ArenaVoid),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("refill_coins_button"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.refill_coins),
              style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
            )
          }
        }

        Button(
          onClick = onStartRace,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (state.stakeAmount > 0) GoldAccent else ElectricCyan,
            contentColor = ArenaVoid,
          ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .weight(if (state.coins <= 0) 1f else 1f)
            .height(52.dp)
            .testTag("start_race_button"),
        ) {
          Icon(
            imageVector = if (state.stakeAmount > 0) Icons.Rounded.Bolt else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (state.stakeAmount > 0) {
              stringResource(R.string.lock_bet_and_race, state.stakeAmount)
            } else {
              stringResource(R.string.watch_race)
            },
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp),
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun MarbleOddsCard(
  marble: MarbleState,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor by animateColorAsState(
    targetValue = if (isSelected) GoldAccent else ArenaOutline.copy(alpha = 0.7f),
    label = "card_border",
  )
  val bgColor by animateColorAsState(
    targetValue = if (isSelected) marble.profile.primaryColor.copy(alpha = 0.22f) else ArenaElevated.copy(alpha = 0.8f),
    label = "card_bg",
  )

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .testTag("marble_card_${marble.profile.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        MarbleAvatarDot(marble = marble, sizeDp = 24)
        Spacer(Modifier.width(4.dp))
        Text(
          text = "#${marble.profile.id}",
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.sp,
            color = if (isSelected) GoldBright else TextSecondary,
          ),
        )
      }

      Text(
        text = marble.profile.shortName,
        style = MaterialTheme.typography.labelSmall.copy(
          color = TextPrimary,
          fontSize = 10.sp,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "x${MarbleRushViewModel.formatOdds(marble.oddsMultiplier)}",
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 13.sp,
            color = when {
              isSelected -> GoldBright
              marble.oddsTrend > 0 -> WinEmerald
              marble.oddsTrend < 0 -> BombAmber
              else -> TextPrimary
            },
          ),
        )
        if (marble.oddsTrend != 0) {
          Icon(
            imageVector = if (marble.oddsTrend > 0) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
            contentDescription = null,
            tint = if (marble.oddsTrend > 0) WinEmerald else BombAmber,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
fun MarbleAvatarDot(marble: MarbleState, sizeDp: Int) {
  Box(
    modifier = Modifier
      .size(sizeDp.dp)
      .clip(CircleShape)
      .background(
        Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.9f), marble.profile.primaryColor, marble.profile.secondaryColor),
        )
      )
      .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape),
  )
}

@Composable
private fun StakeChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = when {
    !enabled -> ArenaElevated.copy(alpha = 0.35f)
    selected -> GoldAccent
    else -> ArenaElevated
  }
  val fg = when {
    !enabled -> TextMuted.copy(alpha = 0.5f)
    selected -> ArenaVoid
    else -> TextPrimary
  }
  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(40.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(bg)
      .border(1.dp, if (selected) GoldBright else ArenaOutline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
      .clickable(enabled = enabled, onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, color = fg),
      maxLines = 1,
    )
  }
}

@Composable
private fun AiScoutCard(
  scoutState: AiScoutState,
  onSelectPick: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val borderColor = when (scoutState) {
    is AiScoutState.Error -> LossCoral.copy(alpha = 0.7f)
    is AiScoutState.Success -> ElectricCyan.copy(alpha = 0.7f)
    else -> ElectricCyan.copy(alpha = 0.45f)
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(ArenaVoid.copy(alpha = 0.85f))
      .border(1.dp, borderColor, RoundedCornerShape(14.dp))
      .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
      .testTag("ai_scout_card"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    when (scoutState) {
      AiScoutState.Idle -> Unit
      AiScoutState.Loading -> {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          color = ElectricCyan,
          strokeWidth = 2.dp,
        )
        Text(
          text = stringResource(R.string.ai_scout_loading),
          style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan),
          modifier = Modifier.weight(1f),
        )
      }
      is AiScoutState.Error -> {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LossCoral, modifier = Modifier.size(18.dp))
        Text(
          text = scoutState.message,
          style = MaterialTheme.typography.labelSmall.copy(color = LossCoral),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
      is AiScoutState.Success -> {
        val pick = scoutState.pick
        val badgeColor = when (pick.confidence) {
          "HIGH" -> WinEmerald
          "WILD" -> BombAmber
          else -> ElectricCyan
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
            Text(
              text = "${stringResource(R.string.ai_scout_title)} · ${pick.headline}",
              style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = pick.confidence,
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = badgeColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
              ),
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor.copy(alpha = 0.16f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
            )
          }
          Text(
            text = pick.reasoning,
            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          onClick = { onSelectPick(pick.marbleId) },
          shape = RoundedCornerShape(10.dp),
          color = ElectricCyan,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("ai_use_pick_button"),
        ) {
          Text(
            text = stringResource(R.string.ai_use_pick_fmt, pick.marbleId),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, color = ArenaVoid),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
    }

    IconButton(
      onClick = onDismiss,
      modifier = Modifier.testTag("ai_scout_dismiss_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Close,
        contentDescription = stringResource(R.string.ai_dismiss),
        tint = TextMuted,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
