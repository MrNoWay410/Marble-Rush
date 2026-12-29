package com.example

import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ai.configureAppCheck
import com.example.ui.MarbleRushScreen
import com.example.ui.theme.MarbleRushTheme
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
  private var maxSupportedHz: Int = 60

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    maxSupportedHz = detectMaxRefreshRateHz()
    setContent {
      MarbleRushTheme {
        MarbleRushScreen(
          maxDisplayHz = maxSupportedHz,
          onTargetHzChanged = { targetHz -> applyPreferredRefreshRate(targetHz) },
        )
      }
    }
  }

  private fun detectMaxRefreshRateHz(): Int {
    val dm = getSystemService(DisplayManager::class.java)
    val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 60
    val maxRate = display.supportedModes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
    return maxRate.roundToInt().coerceAtLeast(60)
  }

  private fun applyPreferredRefreshRate(targetHz: Int) {
    window.decorView.post {
      if (isFinishing || isDestroyed) return@post
      val dm = getSystemService(DisplayManager::class.java)
      val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return@post
      val modes = display.supportedModes
      if (modes.size <= 1) return@post

      val clampedTarget = targetHz.coerceIn(60, 120).toFloat()
      val currentMode = display.mode
      // Match current resolution so we never downgrade sharpness, and pick best refresh rate up to targetHz
      val matchingResModes = modes.filter {
        it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight
      }.ifEmpty { modes.toList() }

      val bestMode = matchingResModes
        .filter { it.refreshRate <= clampedTarget + 1f }
        .maxByOrNull { it.refreshRate }
        ?: matchingResModes.minByOrNull { abs(it.refreshRate - clampedTarget) }

      val desiredRate = bestMode?.refreshRate ?: clampedTarget
      val desiredModeId = bestMode?.modeId ?: 0
      val lp = window.attributes
      if (lp.preferredDisplayModeId == desiredModeId && abs(lp.preferredRefreshRate - desiredRate) < 0.5f) {
        return@post
      }
      lp.preferredRefreshRate = desiredRate
      if (bestMode != null) {
        lp.preferredDisplayModeId = bestMode.modeId
      }
      window.attributes = lp
    }
  }
}
