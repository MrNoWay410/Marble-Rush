package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.game.GameUiState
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

@Composable
fun MainMenuScreen(
  state: GameUiState,
  onGoRace: () -> Unit,
  onOpenMultiplayer: () -> Unit,
  onOpenBallGuide: () -> Unit,
  onViewHighestWinnings: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAbout: () -> Unit,
  onEditNickname: () -> Unit,
  onQuit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val entranceAlpha = remember { Animatable(0f) }
  var menuInteractive by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) {
    entranceAlpha.animateTo(1f, animationSpec = tween(durationMillis = 260))
  }
  LaunchedEffect(Unit) {
    delay(350L)
    menuInteractive = true
  }

  val pulse = rememberInfiniteTransition(label = "menu_pulse")
  val crestScale by pulse.animateFloat(
    initialValue = 0.97f,
    targetValue = 1.03f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "crest_scale",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .graphicsLayer { alpha = entranceAlpha.value }
      .padding(horizontal = 18.dp, vertical = 10.dp)
      .testTag("main_menu_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 500.dp)
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Player Summary Pill (Nickname + Coins + Best Win)
      Surface(
        color = ArenaSurface.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onEditNickname)
              .padding(end = 6.dp)
              .testTag("menu_nickname_button"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background((if (state.signedInUserId != null) WinEmerald else ElectricCyan).copy(alpha = 0.16f)),
            ) {
              Icon(
                imageVector = if (state.signedInUserId != null) Icons.Rounded.CloudDone else Icons.Rounded.Person,
                contentDescription = stringResource(R.string.edit_nickname),
                tint = if (state.signedInUserId != null) WinEmerald else ElectricCyan,
                modifier = Modifier.size(18.dp),
              )
            }
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = state.playerNickname,
                  style = MaterialTheme.typography.titleMedium.copy(
                    color = TextPrimary,
                    fontSize = 14.sp,
                  ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = null,
                  tint = TextSecondary,
                  modifier = Modifier.size(12.dp),
                )
              }
              Text(
                text = stringResource(R.string.best_win_fmt, "%,d".format(state.bestWin)),
                style = MaterialTheme.typography.labelSmall.copy(color = GoldBright),
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(ArenaVoid.copy(alpha = 0.72f))
              .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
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
      }

      Spacer(Modifier.height(4.dp))

      // Glowing Marble Rush Emblem
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(72.dp)
          .graphicsLayer {
            scaleX = crestScale
            scaleY = crestScale
          }
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(Color.White, ElectricCyan, Color(0xFF0E3E8C))
            )
          )
          .border(3.dp, GoldBright.copy(alpha = 0.9f), CircleShape),
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = GoldBright,
          modifier = Modifier.size(34.dp),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = stringResource(R.string.app_name).uppercase(),
          style = MaterialTheme.typography.displayMedium.copy(
            color = TextPrimary,
            fontSize = 36.sp,
            letterSpacing = 2.5.sp,
            fontWeight = FontWeight.Bold,
          ),
          textAlign = TextAlign.Center,
        )
        Text(
          text = stringResource(R.string.tagline),
          style = MaterialTheme.typography.labelSmall.copy(
            color = GoldBright,
            letterSpacing = 1.6.sp,
          ),
          textAlign = TextAlign.Center,
        )
      }

      Spacer(Modifier.height(6.dp))

      // Primary Hero CTA: GO RACE
      Button(
        onClick = { if (menuInteractive) onGoRace() },
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = ArenaVoid,
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(62.dp)
          .border(2.dp, GoldBright.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
          .testTag("menu_go_race_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.menu_go_race),
          style = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
            color = ArenaVoid,
          ),
        )
      }

      // Secondary Hero CTA: MULTIPLAYER (Up to 10 Players · Winner Takes Pot)
      Surface(
        onClick = { if (menuInteractive) onOpenMultiplayer() },
        shape = RoundedCornerShape(16.dp),
        color = ArenaSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.7f)),
        tonalElevation = 6.dp,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .testTag("menu_multiplayer_button"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Groups,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(24.dp),
          )
          Spacer(Modifier.width(10.dp))
          Column(horizontalAlignment = Alignment.Start) {
            Text(
              text = stringResource(R.string.menu_multiplayer),
              style = MaterialTheme.typography.titleMedium.copy(
                color = ElectricCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
              ),
            )
            Text(
              text = stringResource(R.string.menu_multiplayer_sub),
              style = MaterialTheme.typography.labelSmall.copy(
                color = TextSecondary,
                fontSize = 10.5.sp,
              ),
            )
          }
        }
      }

      // About Each Ball Showcase Selection
      Surface(
        onClick = { if (menuInteractive) onOpenBallGuide() },
        shape = RoundedCornerShape(16.dp),
        color = ArenaSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.5f)),
        tonalElevation = 5.dp,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("menu_ball_guide_button"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = stringResource(R.string.menu_ball_guide),
              style = MaterialTheme.typography.titleMedium.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.menu_ball_guide_sub),
              style = MaterialTheme.typography.labelSmall.copy(
                color = GoldBright.copy(alpha = 0.9f),
                fontSize = 10.5.sp,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(8.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            com.example.game.MARBLE_ROSTER.take(5).forEach { m ->
              Box(
                modifier = Modifier
                  .size(11.dp)
                  .clip(CircleShape)
                  .background(m.primaryColor)
                  .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
              )
            }
          }
        }
      }

      // 2x2 Menu Selection Grid
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MenuTileButton(
            title = stringResource(R.string.menu_highest_winnings),
            subtitle = "%,d".format(maxOf(state.bestWin, state.coins)),
            icon = Icons.Rounded.EmojiEvents,
            accentColor = GoldBright,
            onClick = onViewHighestWinnings,
            modifier = Modifier
              .weight(1f)
              .testTag("menu_highest_winnings_button"),
          )
          MenuTileButton(
            title = stringResource(R.string.menu_settings),
            subtitle = "${state.graphicsQuality.label} · ${if (state.soundEnabled) "SFX ON" else "MUTED"}",
            icon = Icons.Rounded.Tune,
            accentColor = ElectricCyan,
            onClick = onOpenSettings,
            modifier = Modifier
              .weight(1f)
              .testTag("menu_settings_button"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MenuTileButton(
            title = stringResource(R.string.menu_about),
            subtitle = "NoWayGaming410",
            icon = Icons.Rounded.Info,
            accentColor = ShiftViolet,
            onClick = onOpenAbout,
            modifier = Modifier
              .weight(1f)
              .testTag("menu_about_button"),
          )
          MenuTileButton(
            title = stringResource(R.string.menu_quit),
            subtitle = "Exit to Home",
            icon = Icons.AutoMirrored.Rounded.ExitToApp,
            accentColor = LossCoral,
            onClick = onQuit,
            modifier = Modifier
              .weight(1f)
              .testTag("menu_quit_button"),
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      // Subtle Studio Footer
      Text(
        text = stringResource(R.string.about_production),
        style = MaterialTheme.typography.labelSmall.copy(
          color = TextMuted.copy(alpha = 0.85f),
          letterSpacing = 0.8.sp,
        ),
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun MenuTileButton(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = ArenaSurface.copy(alpha = 0.90f),
    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
    tonalElevation = 4.dp,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(92.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.Start,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(32.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.16f)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 13.5.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall.copy(
            color = accentColor.copy(alpha = 0.9f),
            fontSize = 10.5.sp,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun AboutDialog(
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
        Icon(
          imageVector = Icons.Rounded.Info,
          contentDescription = null,
          tint = ShiftViolet,
        )
        Text(
          text = stringResource(R.string.about_title),
          style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.about_created_by),
            style = MaterialTheme.typography.titleMedium.copy(
              color = GoldBright,
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
            ),
            textAlign = TextAlign.Center,
          )
          Text(
            text = stringResource(R.string.about_production),
            style = MaterialTheme.typography.bodyMedium.copy(
              color = TextPrimary,
              fontWeight = FontWeight.SemiBold,
            ),
            textAlign = TextAlign.Center,
          )
        }

        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.5f))

        Surface(
          color = ArenaElevated.copy(alpha = 0.72f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.about_socials),
            style = MaterialTheme.typography.bodyMedium.copy(
              color = ElectricCyan,
              fontWeight = FontWeight.SemiBold,
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          )
        }

        Text(
          text = stringResource(R.string.about_version_fmt, BuildConfig.VERSION_NAME),
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = JetBrainsMonoFamily,
            color = TurboLime,
          ),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = ArenaVoid),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("about_close_button"),
      ) {
        Text(
          text = stringResource(R.string.close_dialog).uppercase(),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}

@Composable
fun LeaveMatchConfirmDialog(
  activeBetStake: Int,
  onStay: () -> Unit,
  onConfirmLeave: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onStay,
    containerColor = ArenaSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Info,
          contentDescription = null,
          tint = LossCoral,
        )
        Text(
          text = stringResource(R.string.leave_match_title),
          style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary),
        )
      }
    },
    text = {
      Text(
        text = if (activeBetStake > 0) {
          stringResource(R.string.leave_match_bet_warning_fmt, "%,d".format(activeBetStake))
        } else {
          stringResource(R.string.leave_match_no_bet_warning)
        },
        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
      )
    },
    dismissButton = {
      Surface(
        onClick = onStay,
        shape = RoundedCornerShape(12.dp),
        color = ArenaElevated,
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("leave_match_stay_button"),
      ) {
        Text(
          text = stringResource(R.string.stay_in_match),
          style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary),
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirmLeave,
        colors = ButtonDefaults.buttonColors(containerColor = LossCoral, contentColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.testTag("leave_match_confirm_button"),
      ) {
        Text(
          text = stringResource(
            if (activeBetStake > 0) R.string.leave_lose_bet else R.string.leave_match_confirm
          ),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    },
  )
}
