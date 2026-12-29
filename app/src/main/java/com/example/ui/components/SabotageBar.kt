package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.SabotageType
import com.example.ui.theme.ArenaElevated
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SabotageBar(
  currentCoins: Int,
  enabled: Boolean,
  onTriggerSabotage: (SabotageType) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = ArenaSurface.copy(alpha = 0.94f),
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    border = BorderStroke(1.dp, ArenaOutline.copy(alpha = 0.7f)),
    tonalElevation = 8.dp,
    modifier = modifier
      .fillMaxWidth()
      .testTag("sabotage_bar"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 8.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.sabotages_header),
          style = MaterialTheme.typography.labelLarge.copy(
            color = GoldBright,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            fontSize = 11.sp,
          ),
        )
        Text(
          text = stringResource(R.string.sabotages_hint),
          style = MaterialTheme.typography.labelSmall.copy(
            color = TextSecondary,
            fontSize = 10.sp,
          ),
        )
      }

      LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(SabotageType.entries, key = { it.name }) { type ->
          val affordable = enabled && currentCoins >= type.cost
          SabotageChip(
            type = type,
            affordable = affordable,
            onClick = { onTriggerSabotage(type) },
          )
        }
      }
    }
  }
}

@Composable
private fun SabotageChip(
  type: SabotageType,
  affordable: Boolean,
  onClick: () -> Unit,
) {
  val icon: ImageVector = when (type) {
    SabotageType.OIL_SLICK -> Icons.Rounded.Opacity
    SabotageType.ADD_BOMB -> Icons.Rounded.LocalFireDepartment
    SabotageType.BOOST -> Icons.Rounded.Bolt
    SabotageType.TRACK_SWITCH -> Icons.Rounded.Shuffle
    SabotageType.RANDOM_BALL_SWITCH -> Icons.Rounded.SwapVert
  }

  Surface(
    onClick = onClick,
    enabled = affordable,
    shape = RoundedCornerShape(14.dp),
    color = if (affordable) type.accentColor.copy(alpha = 0.14f) else ArenaElevated.copy(alpha = 0.55f),
    border = BorderStroke(
      width = if (affordable) 1.5.dp else 1.dp,
      color = if (affordable) type.accentColor.copy(alpha = 0.78f) else ArenaOutline.copy(alpha = 0.4f),
    ),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .alpha(if (affordable) 1f else 0.5f)
      .height(58.dp)
      .testTag("sabotage_${type.name.lowercase()}_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(type.accentColor.copy(alpha = if (affordable) 0.22f else 0.12f)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = type.displayName,
          tint = if (affordable) type.accentColor else TextMuted,
          modifier = Modifier.size(17.dp),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = type.shortLabel,
          style = MaterialTheme.typography.labelMedium.copy(
            color = if (affordable) TextPrimary else TextMuted,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            tint = if (affordable) GoldAccent else TextMuted,
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = "${type.cost}",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = JetBrainsMonoFamily,
              fontWeight = FontWeight.Bold,
              color = if (affordable) GoldBright else TextMuted,
              fontSize = 11.sp,
            ),
            maxLines = 1,
          )
        }
      }
    }
  }
}
