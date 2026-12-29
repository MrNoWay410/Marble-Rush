package com.example.ai

import android.util.Log
import com.example.game.MarbleState
import com.example.game.RaceResult
import com.example.game.TrackData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiRaceAnalyst"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class AiScoutPick(
  val marbleId: Int,
  val marbleName: String,
  val confidence: String, // HIGH | MEDIUM | WILD
  val headline: String,
  val reasoning: String,
)

sealed interface AiScoutState {
  data object Idle : AiScoutState
  data object Loading : AiScoutState
  data class Success(val pick: AiScoutPick) : AiScoutState
  data class Error(val message: String) : AiScoutState
}

sealed interface AiRecapState {
  data object Idle : AiRecapState
  data object Loading : AiRecapState
  data class Streaming(val text: String) : AiRecapState
  data class Success(val text: String) : AiRecapState
  data class Error(val message: String) : AiRecapState
}

class GeminiRaceAnalyst {

  private val scoutSchema = Schema.obj(
    properties = mapOf(
      "pickMarbleId" to Schema.integer(description = "Marble ID number from 1 to 10"),
      "pickName" to Schema.string(description = "Name of the picked marble"),
      "confidence" to Schema.enumeration(
        values = listOf("HIGH", "MEDIUM", "WILD"),
        description = "Scout confidence rating",
      ),
      "headline" to Schema.string(description = "Short punchy callout, max 6 words"),
      "reasoning" to Schema.string(description = "Concise track & odds breakdown, 1 sentence max 22 words"),
    ),
  )

  private val scoutSystemInstruction = content {
    text(
      "You are the energetic arcade race analyst for Marble Rush, a fun virtual-coin marble racing game. " +
        "Analyze the live track layout, boost/bomb density, and shifting odds to suggest one exciting marble pick for entertainment. " +
        "Keep language playful, punchy, and strictly focused on the arcade game."
    )
  }

  private val recapSystemInstruction = content {
    text(
      "You are a hyped sports broadcaster calling the finish of Marble Rush, an arcade marble race. " +
        "Write exactly 2 punchy, thrilling sentences recapping the winner, race time, track shifts, and the player's virtual coin result. " +
        "No markdown, no hashtags, no bullet lists."
    )
  }

  private fun createScoutModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = scoutSystemInstruction,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scoutSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private fun createRecapModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = recapSystemInstruction,
      generationConfig = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private val primaryScoutModel by lazy {
    createScoutModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
  }
  private val fallbackScoutModel by lazy {
    createScoutModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
  }
  private val primaryRecapModel by lazy {
    createRecapModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
  }
  private val fallbackRecapModel by lazy {
    createRecapModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun scoutNextRace(
    track: TrackData,
    marbles: List<MarbleState>,
    currentCoins: Int,
  ): AiScoutState {
    val marbleSummary = marbles.joinToString("\n") { m ->
      val affinity = if (m.profile.preferredTrack == track.layoutType) "PREFERRED TRACK (+2% pace)" else "neutral"
      "#${m.profile.id} ${m.profile.name} (${m.profile.specialtyTitle}) | odds x${String.format(java.util.Locale.US, "%.1f", m.oddsMultiplier)} " +
        "| win ${(m.winProbability * 100).toInt()}% | speed ${m.profile.baseSpeedFactor} | bombResist ${m.profile.bombResistFactor} " +
        "| boostDur ${m.profile.boostDurationFactor} | trapResist ${m.profile.trapResistFactor} | bounce ${m.profile.pegBounceFactor} | $affinity"
    }
    val prompt = buildString {
      appendLine("Track layout: ${track.layoutType.displayName} (${track.layoutType.shortTag})")
      appendLine("Random hazards on track: ${track.bombs.size} bombs, ${track.boostPads.size} speed boosts, ${track.spinningWheels.size} spinning wheels, ${track.traps.size} traps, ${track.pegs.size} pegs.")
      appendLine("Player virtual coin balance: $currentCoins.")
      appendLine("Marbles and live odds:")
      appendLine(marbleSummary)
      append("Pick one marble to spotlight (balance excitement and live odds). Respond in the required JSON schema.")
    }

    return try {
      val jsonString = runWithFallback(primaryScoutModel, fallbackScoutModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }
      if (jsonString.isBlank()) {
        return AiScoutState.Error("Gemini returned an empty response.")
      }
      val obj = JSONObject(jsonString)
      val pickedId = obj.getInt("pickMarbleId").coerceIn(1, 10)
      val fallbackName = marbles.firstOrNull { it.profile.id == pickedId }?.profile?.name ?: "Marble #$pickedId"
      AiScoutState.Success(
        AiScoutPick(
          marbleId = pickedId,
          marbleName = obj.optString("pickName", fallbackName).ifBlank { fallbackName },
          confidence = obj.optString("confidence", "MEDIUM").uppercase(),
          headline = obj.optString("headline", "Hot Track Pick").ifBlank { "Hot Track Pick" },
          reasoning = obj.optString("reasoning", "").ifBlank { "Strong balance on this layout." },
        )
      )
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI Scout timed out after fallback attempt", e)
      AiScoutState.Error("Scout request timed out. Please try again.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI Scout generation failed", e)
      AiScoutState.Error(e.localizedMessage ?: "AI Scout failed.")
    }
  }

  suspend fun streamRaceRecap(
    result: RaceResult,
    onState: (AiRecapState) -> Unit,
  ) {
    val betText = when {
      result.betMarbleId == null || result.betStake <= 0 -> "watched without placing a wager"
      result.netDelta > 0 -> "won +${result.netDelta} virtual coins betting #${result.betMarbleId} ${result.betMarbleName} at x${String.format(java.util.Locale.US, "%.1f", result.lockedOdds)}"
      else -> "missed on #${result.betMarbleId} ${result.betMarbleName} (${result.betStake} virtual coins)"
    }
    val prompt = buildString {
      append("Race #${result.raceNumber} on ${result.trackName} (${result.shiftCount} mid-race track shifts). ")
      append("Winner: #${result.winnerMarbleId} ${result.winnerName} in ${String.format(java.util.Locale.US, "%.2fs", result.raceTimeSec)} at x${String.format(java.util.Locale.US, "%.1f", result.winnerOdds)} odds. ")
      append("Player ${result.playerNickname} $betText.")
      if (result.isNewBestTime) append(" New fastest race time!")
      if (result.isNewHighScore) append(" New highscore!")
    }

    onState(AiRecapState.Loading)
    try {
      val fullText = runWithFallback(primaryRecapModel, fallbackRecapModel) { model ->
        val accumulated = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            accumulated.append(delta)
            onState(AiRecapState.Streaming(accumulated.toString()))
          }
        }
        accumulated.toString()
      }
      if (fullText.isNotBlank()) {
        onState(AiRecapState.Success(fullText.trim()))
      } else {
        onState(AiRecapState.Error("Gemini returned an empty recap."))
      }
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "AI Recap timed out after fallback attempt", e)
      onState(AiRecapState.Error("Recap timed out. Please try again."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "AI Recap generation failed", e)
      onState(AiRecapState.Error(e.localizedMessage ?: "AI Recap failed."))
    }
  }
}
