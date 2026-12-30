package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.foundation.clickable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.game.CoinDeltaBanner
import com.example.game.GameUiState
import com.example.game.MarbleRushViewModel
import com.example.ui.theme.ArenaElevated
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaVoid
import com.example.ui.theme.BombAmber
import com.example.ui.theme.BombCrimson
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LossCoral
import com.example.ui.theme.ShiftViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboLime
import com.example.ui.theme.WinEmerald
import kotlin.math.abs

@Composable
fun TopGameBar(
  state: GameUiState,
  onOpenSettings: () -> Unit,
  onOpenHistory: () -> Unit,
  onEditNickname: () -> Unit,
  onBackToMenu: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val animatedCoins by animateIntAsState(
    targetValue = state.coins,
    animationSpec = tween(durationMillis = 480),
    label = "animated_coins",
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Left: Prominent labeled Main Menu button so players can always return easily
      if (onBackToMenu != null) {
        Surface(
          onClick = onBackToMenu,
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurface.copy(alpha = 0.94f),
          border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.85f)),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("top_bar_menu_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Home,
              contentDescription = stringResource(R.string.back_to_menu),
              tint = GoldBright,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.main_menu_button),
              style = MaterialTheme.typography.labelLarge.copy(
                color = GoldBright,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.3.sp,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      } else {
        Text(
          text = stringResource(R.string.app_name).uppercase(),
          style = MaterialTheme.typography.titleLarge.copy(
            fontSize = 18.sp,
            letterSpacing = 1.sp,
            color = TextPrimary,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Right: Streak + Coins Bankroll + History + Settings
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        // Streak badge when active
        AnimatedVisibility(visible = state.winStreak >= 2) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(BombAmber.copy(alpha = 0.2f))
              .border(1.dp, BombAmber.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
              .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalFireDepartment,
              contentDescription = stringResource(R.string.streak_label),
              tint = BombAmber,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${state.winStreak}",
              style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, color = BombAmber),
            )
          }
        }

        // Virtual Coins Bankroll Pill
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurface.copy(alpha = 0.92f),
          border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.72f)),
          modifier = Modifier.testTag("coins_balance_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = stringResource(R.string.coins_label),
              tint = GoldAccent,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "%,d".format(animatedCoins),
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
              ),
              maxLines = 1,
            )
          }
        }

        IconButton(
          onClick = onOpenHistory,
          modifier = Modifier.testTag("history_button"),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(ArenaSurface.copy(alpha = 0.85f))
              .border(1.dp, ArenaOutline, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.History,
              contentDescription = stringResource(R.string.open_history),
              tint = TextPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("settings_button"),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(ArenaSurface.copy(alpha = 0.85f))
              .border(1.dp, ElectricCyan.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.open_settings),
              tint = ElectricCyan,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // Compact second strip: Brand + Player Nickname pill + Refresh Rate
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (onBackToMenu != null) {
        Text(
          text = stringResource(R.string.app_name).uppercase(),
          style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 13.sp,
            letterSpacing = 1.sp,
            color = TextPrimary.copy(alpha = 0.9f),
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onEditNickname)
          .padding(horizontal = 6.dp, vertical = 2.dp)
          .testTag("nickname_pill_button"),
      ) {
        Icon(
          imageVector = if (state.signedInUserId != null) Icons.Rounded.CloudDone else Icons.Rounded.Person,
          contentDescription = stringResource(R.string.edit_nickname),
          tint = if (state.signedInUserId != null) WinEmerald else ElectricCyan,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = state.playerNickname,
          style = MaterialTheme.typography.labelSmall.copy(
            color = if (state.signedInUserId != null) WinEmerald else ElectricCyan,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = Icons.Rounded.Edit,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(11.dp),
        )
        Text(
          text = "· ${state.graphicsQuality.label}",
          style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
          maxLines = 1,
        )
      }
    }

    // Dynamic Coin Delta Banner (+460 WIN PAYOUT / -100 WAGER LOCKED)
    AnimatedVisibility(
      visible = state.coinDeltaBanner != null,
      enter = slideInVertically { -it } + fadeIn(),
      exit = slideOutVertically { -it } + fadeOut(),
    ) {
      state.coinDeltaBanner?.let { banner ->
        CoinDeltaChip(banner)
      }
    }
  }
}

@Composable
private fun CoinDeltaChip(banner: CoinDeltaBanner) {
  val isGain = banner.delta >= 0
  val tint = if (isGain) WinEmerald else BombAmber
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(10.dp))
      .background(tint.copy(alpha = 0.18f))
      .border(1.dp, tint.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
      .padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = if (isGain) "+%,d".format(banner.delta) else "-%,d".format(abs(banner.delta)),
      style = MaterialTheme.typography.labelMedium.copy(color = tint, fontWeight = FontWeight.Bold),
    )
    Text(
      text = banner.label,
      style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
      maxLines = 1,
    )
  }
}

@Composable
fun LiveStandingsStrip(
  state: GameUiState,
  modifier: Modifier = Modifier,
) {
  val ranked = state.marbles.sortedBy { it.rank }
  val topThree = ranked.take(3)
  val betMarble = state.activeBet?.let { bet -> state.marbles.firstOrNull { it.profile.id == bet.marbleId } }

  Surface(
    color = ArenaVoid.copy(alpha = 0.88f),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, (state.track?.layoutType?.accentColor ?: ElectricCyan).copy(alpha = 0.45f)),
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 7.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      // Top 3 live leaders + track type
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          topThree.forEach { m ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ArenaElevated.copy(alpha = 0.85f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
              Text(
                text = "${m.rank}.",
                style = MaterialTheme.typography.labelSmall.copy(
                  color = if (m.rank == 1) GoldBright else TextSecondary,
                  fontWeight = FontWeight.Bold,
                ),
              )
              MarbleAvatarDot(marble = m, sizeDp = 12)
              Text(
                text = if (m.eliminated) "OUT" else "x${MarbleRushViewModel.formatOdds(m.oddsMultiplier)}",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontFamily = JetBrainsMonoFamily,
                  color = if (m.eliminated) LossCoral else TextPrimary,
                ),
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(ArenaElevated)
              .padding(horizontal = 6.dp, vertical = 3.dp)
              .testTag("live_race_timer"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = stringResource(R.string.race_time_label),
              tint = GoldBright,
              modifier = Modifier.size(12.dp),
            )
            Text(
              text = MarbleRushViewModel.formatRaceTime(state.raceElapsedSeconds),
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = GoldBright,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
          state.track?.layoutType?.let { layout ->
            Text(
              text = layout.shortTag,
              style = MaterialTheme.typography.labelSmall.copy(
                color = layout.accentColor,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
        }
      }

      // Pinned player bet status during race
      val aliveCount = state.marbles.count { !it.eliminated }
      if (state.activeBet != null && betMarble != null) {
        val bet = state.activeBet
        val hpPct = ((betMarble.health / betMarble.maxHealth.coerceAtLeast(1f)) * 100f).toInt().coerceIn(0, 100)
        val hpColor = when {
          betMarble.eliminated -> LossCoral
          hpPct > 60 -> WinEmerald
          hpPct > 30 -> BombAmber
          else -> BombCrimson
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background((if (betMarble.eliminated) LossCoral else GoldAccent).copy(alpha = 0.14f))
            .border(1.dp, (if (betMarble.eliminated) LossCoral else GoldAccent).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
          ) {
            MarbleAvatarDot(marble = betMarble, sizeDp = 16)
            Text(
              text = stringResource(R.string.marble_locked_fmt, betMarble.profile.id, betMarble.profile.shortName),
              style = MaterialTheme.typography.labelSmall.copy(color = GoldBright, fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Text(
              text = if (betMarble.eliminated) "· OUT" else "· P${betMarble.rank}",
              style = MaterialTheme.typography.labelSmall.copy(
                color = if (betMarble.eliminated) LossCoral else TextPrimary,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
            )
          }
          Spacer(Modifier.width(8.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (betMarble.eliminated) "ELIMINATED" else "HP $hpPct%",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = hpColor,
                fontWeight = FontWeight.Bold,
              ),
            )
            Text(
              text = if (betMarble.eliminated) "${aliveCount}/10" else "LIVE x${MarbleRushViewModel.formatOdds(betMarble.oddsMultiplier)}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = if (betMarble.eliminated) TextSecondary else ElectricCyan,
              ),
            )
          }
        }
      } else if (aliveCount < state.marbles.size) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BombCrimson.copy(alpha = 0.14f))
            .border(1.dp, BombCrimson.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "SURVIVORS",
            style = MaterialTheme.typography.labelSmall.copy(color = BombAmber, fontWeight = FontWeight.Bold),
          )
          Text(
            text = "$aliveCount / ${state.marbles.size} ACTIVE",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
      }

      if (state.gameMode == com.example.game.multiplayer.GameMode.MULTIPLAYER_ROOM && state.roomPlayers.isNotEmpty()) {
        val totalPot = state.roomPlayers.sumOf { it.stake.toInt().coerceAtLeast(0) }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ElectricCyan.copy(alpha = 0.14f))
            .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.mp_pot_badge_fmt, "%,d".format(totalPot)),
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              color = GoldBright,
              fontWeight = FontWeight.Bold,
            ),
          )
          Text(
            text = "${state.roomPlayers.size} / ${state.activeRoom?.maxPlayers ?: 10} PLAYERS · WINNER TAKES ALL",
            style = MaterialTheme.typography.labelSmall.copy(
              color = ElectricCyan,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
            ),
          )
        }
      }
    }
  }
}

@Composable
fun CountdownOverlay(
  countdownNumber: Int,
  modifier: Modifier = Modifier,
) {
  val label = if (countdownNumber <= 0) stringResource(R.string.countdown_go) else "$countdownNumber"
  val tint = when (countdownNumber) {
    3 -> BombCrimson
    2 -> BombAmber
    1 -> GoldAccent
    else -> TurboLime
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier,
  ) {
    AnimatedContent(
      targetState = label,
      transitionSpec = {
        (scaleIn(initialScale = 1.6f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
          (scaleOut(targetScale = 0.6f) + fadeOut())
      },
      label = "countdown_anim",
    ) { txt ->
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(116.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(tint.copy(alpha = 0.35f), ArenaVoid.copy(alpha = 0.88f)),
            )
          )
          .border(4.dp, tint, CircleShape),
      ) {
        Text(
          text = txt,
          style = MaterialTheme.typography.displayLarge.copy(
            fontSize = if (countdownNumber <= 0) 40.sp else 58.sp,
            color = tint,
          ),
        )
      }
    }
  }
}

@Composable
fun TrackShiftWarningBanner(
  visible: Boolean,
  modifier: Modifier = Modifier,
) {
  val inf = rememberInfiniteTransition(label = "shift_warn")
  val pulseAlpha by inf.animateFloat(
    initialValue = 0.72f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(220), RepeatMode.Reverse),
    label = "warn_alpha",
  )

  AnimatedVisibility(
    visible = visible,
    enter = slideInVertically { -it } + fadeIn(),
    exit = slideOutVertically { -it } + fadeOut(),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .alpha(pulseAlpha)
        .clip(RoundedCornerShape(14.dp))
        .background(ShiftViolet.copy(alpha = 0.92f))
        .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Warning,
        contentDescription = null,
        tint = ArenaVoid,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = stringResource(R.string.track_shifting_banner),
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = 15.sp,
          color = ArenaVoid,
          letterSpacing = 1.sp,
        ),
      )
    }
  }
}
