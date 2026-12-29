package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.MARBLE_ROSTER
import com.example.game.MarbleProfile
import com.example.game.TrackLayoutType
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
import com.example.ui.theme.ShiftViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurboLime
import com.example.ui.theme.WinEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallGuideSheet(
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var activeTab by remember { mutableIntStateOf(0) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ArenaSurface,
    contentColor = TextPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    modifier = Modifier.testTag("ball_guide_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.90f)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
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
              .size(40.dp)
              .clip(CircleShape)
              .background(ElectricCyan.copy(alpha = 0.16f))
              .border(1.dp, ElectricCyan.copy(alpha = 0.5f), CircleShape),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = ElectricCyan,
              modifier = Modifier.size(20.dp),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.ball_guide_title),
              style = MaterialTheme.typography.titleLarge.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = stringResource(R.string.ball_guide_subtitle),
              style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("ball_guide_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.close_dialog),
            tint = TextSecondary,
          )
        }
      }

      // Tab Switcher: 10 Marbles | 9 Levels
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(ArenaVoid.copy(alpha = 0.8f))
          .border(1.dp, ArenaOutline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        GuideTabPill(
          label = stringResource(R.string.ball_guide_tab_balls),
          selected = activeTab == 0,
          accentColor = GoldBright,
          onClick = { activeTab = 0 },
          modifier = Modifier
            .weight(1f)
            .testTag("ball_guide_tab_balls"),
        )
        GuideTabPill(
          label = stringResource(R.string.ball_guide_tab_tracks),
          selected = activeTab == 1,
          accentColor = ElectricCyan,
          onClick = { activeTab = 1 },
          modifier = Modifier
            .weight(1f)
            .testTag("ball_guide_tab_tracks"),
        )
      }

      if (activeTab == 0) {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(MARBLE_ROSTER, key = { it.id }) { profile ->
            MarbleGuideCard(profile = profile)
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Surface(
              color = TurboLime.copy(alpha = 0.12f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, TurboLime.copy(alpha = 0.45f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = stringResource(R.string.track_home_bonus_note),
                style = MaterialTheme.typography.labelMedium.copy(
                  color = TurboLime,
                  fontWeight = FontWeight.SemiBold,
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
          items(TrackLayoutType.entries, key = { it.name }) { track ->
            TrackGuideCard(track = track)
          }
        }
      }
    }
  }
}

@Composable
private fun GuideTabPill(
  label: String,
  selected: Boolean,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) accentColor.copy(alpha = 0.2f) else Color.Transparent,
    border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)) else null,
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          color = if (selected) accentColor else TextSecondary,
          fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarbleGuideCard(profile: MarbleProfile) {
  Surface(
    color = ArenaElevated.copy(alpha = 0.85f),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.2.dp, profile.primaryColor.copy(alpha = 0.48f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ball_guide_card_${profile.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Top identity row: Glossy sphere + name + specialty + best track badge
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        GlossyMarbleBadge(profile = profile, sizeDp = 50)

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "#${profile.id}",
              style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                color = GoldBright,
                fontWeight = FontWeight.Bold,
              ),
            )
            Text(
              text = profile.name,
              style = MaterialTheme.typography.titleMedium.copy(
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(profile.primaryColor.copy(alpha = 0.2f))
                .border(1.dp, profile.primaryColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = profile.specialtyTitle.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                ),
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(profile.preferredTrack.accentColor.copy(alpha = 0.16f))
                .border(
                  1.dp,
                  profile.preferredTrack.accentColor.copy(alpha = 0.55f),
                  RoundedCornerShape(8.dp),
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = stringResource(R.string.ball_best_track_fmt, profile.preferredTrack.displayName.uppercase()),
                style = MaterialTheme.typography.labelSmall.copy(
                  color = profile.preferredTrack.accentColor,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                ),
              )
            }
          }
        }
      }

      // What it does & Best advantage boxes
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(ArenaVoid.copy(alpha = 0.72f))
          .border(1.dp, ArenaOutline.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.ball_ability_label),
            style = MaterialTheme.typography.labelSmall.copy(
              color = ElectricCyan,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
            ),
          )
          Text(
            text = profile.abilityDescription,
            style = MaterialTheme.typography.bodySmall.copy(
              color = TextPrimary,
              lineHeight = 17.sp,
            ),
          )
        }

        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.35f))

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.ball_advantage_label),
            style = MaterialTheme.typography.labelSmall.copy(
              color = WinEmerald,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
            ),
          )
          Text(
            text = profile.advantageSummary,
            style = MaterialTheme.typography.bodySmall.copy(
              color = TextSecondary,
              lineHeight = 17.sp,
            ),
          )
        }
      }

      // 5 Live Stat Bars mapped cleanly to actual physics multipliers
      val speedNorm = ((profile.baseSpeedFactor - 0.97f) / 0.065f).coerceIn(0.18f, 1f)
      val armorNorm = ((profile.bombResistFactor - 0.94f) / 0.19f).coerceIn(0.18f, 1f)
      val turboNorm = ((profile.boostDurationFactor - 0.96f) / 0.31f).coerceIn(0.18f, 1f)
      val trapNorm = ((profile.trapResistFactor - 0.91f) / 0.32f).coerceIn(0.18f, 1f)
      val bounceNorm = ((profile.pegBounceFactor - 0.95f) / 0.22f).coerceIn(0.18f, 1f)

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MarbleStatBar(
            label = stringResource(R.string.stat_speed),
            progress = speedNorm,
            barColor = GoldBright,
            modifier = Modifier.weight(1f),
          )
          MarbleStatBar(
            label = stringResource(R.string.stat_armor),
            progress = armorNorm,
            barColor = ElectricCyan,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MarbleStatBar(
            label = stringResource(R.string.stat_turbo),
            progress = turboNorm,
            barColor = TurboLime,
            modifier = Modifier.weight(1f),
          )
          MarbleStatBar(
            label = stringResource(R.string.stat_trap),
            progress = trapNorm,
            barColor = WinEmerald,
            modifier = Modifier.weight(1f),
          )
        }
        MarbleStatBar(
          label = stringResource(R.string.stat_bounce),
          progress = bounceNorm,
          barColor = ShiftViolet,
          modifier = Modifier.fillMaxWidth(0.49f),
        )
      }
    }
  }
}

@Composable
private fun MarbleStatBar(
  label: String,
  progress: Float,
  barColor: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          color = TextSecondary,
          fontSize = 10.5.sp,
        ),
      )
      Text(
        text = "${(progress * 100).toInt()}%",
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = JetBrainsMonoFamily,
          color = barColor,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold,
        ),
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(ArenaVoid),
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(progress)
          .height(6.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(barColor),
      )
    }
  }
}

@Composable
private fun GlossyMarbleBadge(
  profile: MarbleProfile,
  sizeDp: Int,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier.size(sizeDp.dp),
  ) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
      val radius = size.minDimension * 0.46f
      val center = Offset(size.width * 0.5f, size.height * 0.5f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.85f),
            profile.primaryColor,
            profile.secondaryColor,
          ),
          center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f),
          radius = radius * 1.35f,
        ),
        radius = radius,
        center = center,
      )
      val swirl = Path().apply {
        moveTo(center.x - radius * 0.55f, center.y + radius * 0.12f)
        quadraticTo(
          center.x,
          center.y - radius * 0.48f,
          center.x + radius * 0.56f,
          center.y - radius * 0.08f,
        )
      }
      drawPath(
        path = swirl,
        color = profile.swirlColor.copy(alpha = 0.65f),
        style = Stroke(width = radius * 0.18f, cap = StrokeCap.Round),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = radius * 0.19f,
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.36f),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.32f),
        radius = radius,
        center = center,
        style = Stroke(width = 2.dp.toPx()),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackGuideCard(track: TrackLayoutType) {
  val isNewTrack = track in setOf(
    TrackLayoutType.BUMPER_GAUNTLET,
    TrackLayoutType.NEON_SLALOM,
    TrackLayoutType.TWISTER_CANYON,
    TrackLayoutType.METEOR_SHOWER,
  )
  val description = remember(track) { describeTrackLayout(track) }
  val specialists = remember(track) { MARBLE_ROSTER.filter { it.preferredTrack == track } }

  Surface(
    color = ArenaElevated.copy(alpha = 0.85f),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.2.dp, track.accentColor.copy(alpha = 0.5f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("track_guide_card_${track.name}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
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
              .background(track.accentColor.copy(alpha = 0.18f))
              .border(1.dp, track.accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = track.shortTag,
              style = MaterialTheme.typography.labelSmall.copy(
                color = track.accentColor,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
          Text(
            text = track.displayName,
            style = MaterialTheme.typography.titleMedium.copy(
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (isNewTrack) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(GoldAccent)
              .padding(horizontal = 8.dp, vertical = 3.dp),
          ) {
            Text(
              text = "NEW",
              style = MaterialTheme.typography.labelSmall.copy(
                color = ArenaVoid,
                fontWeight = FontWeight.Bold,
              ),
            )
          }
        }
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall.copy(
          color = TextSecondary,
          lineHeight = 17.sp,
        ),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ArenaVoid.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.LocalFireDepartment,
            contentDescription = null,
            tint = BombCrimson,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = stringResource(R.string.track_bombs_fmt, track.bombCount),
            style = MaterialTheme.typography.labelSmall.copy(color = BombAmber),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ArenaVoid.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = TurboLime,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = stringResource(R.string.track_boosts_fmt, track.boostCount),
            style = MaterialTheme.typography.labelSmall.copy(color = TurboLime),
          )
        }

        if (specialists.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(ArenaVoid.copy(alpha = 0.72f))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = null,
              tint = track.accentColor,
              modifier = Modifier.size(14.dp),
            )
            specialists.forEach { m ->
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(m.primaryColor),
              )
            }
            Text(
              text = specialists.joinToString(", ") { "#${it.id} ${it.shortName}" },
              style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

private fun describeTrackLayout(track: TrackLayoutType): String = when (track) {
  TrackLayoutType.PINBALL_PEGS ->
    "Classic staggered peg rows with alternating bank barriers that reward crisp ricochets and quick recovery."
  TrackLayoutType.VORTEX_SPLIT ->
    "Center diamond splitters divide the pack into outer chutes before funneling everyone back through mid-track traps."
  TrackLayoutType.ZIGZAG_CHICANES ->
    "Wide wall-to-wall diagonal chicanes push marbles across every lane where trap resistance and grip shine."
  TrackLayoutType.TURBO_HIGHWAY ->
    "High-speed open lanes loaded with 34 boost pads, favoring pure downhill sprinters and turbo sustain."
  TrackLayoutType.FUNNEL_CHAOS ->
    "Heavy 29-bomb funnel gates crush leaders together, giving armored and trap-resistant underdogs comeback lanes."
  TrackLayoutType.BUMPER_GAUNTLET ->
    "New Level: Alternating outer V-wings and inverted center splitters ricochet marbles through diamond peg clusters."
  TrackLayoutType.NEON_SLALOM ->
    "New Level: Rhythmic staggered slalom gates force sharp S-curve weaves with fast boost pads in the sweep lines."
  TrackLayoutType.TWISTER_CANYON ->
    "New Level: Steep canyon narrows drop marbles into wide rebound arenas packed with cross-lane kicker bars."
  TrackLayoutType.METEOR_SHOWER ->
    "New Level: Diagonal falling meteor peg streaks and shield bars test bounce control amid 30 explosive hazards."
}
