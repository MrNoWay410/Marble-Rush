package com.example.data

import android.content.Context
import com.example.game.GraphicsQuality
import com.example.game.PlayerRecord
import com.example.game.RaceResult
import com.example.game.STARTING_COINS
import org.json.JSONArray
import org.json.JSONObject

data class SavedBankSnapshot(
  val playerNickname: String,
  val playerRecords: List<PlayerRecord>,
  val coins: Int,
  val winStreak: Int,
  val bestWin: Int,
  val totalRaces: Int,
  val totalWins: Int,
  val soundEnabled: Boolean,
  val graphicsQuality: GraphicsQuality,
  val raceNumber: Int,
  val history: List<RaceResult>,
  val lastBankrollResetMs: Long = 0L,
)

class MarbleBankPrefs(context: Context) {
  private val prefs = context.getSharedPreferences("marble_rush_prefs", Context.MODE_PRIVATE)

  fun load(): SavedBankSnapshot {
    val activeNick = prefs.getString(KEY_NICKNAME, DEFAULT_NICKNAME)?.trim().orEmpty()
      .ifEmpty { DEFAULT_NICKNAME }

    val historyJson = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
    val parsedHistory = mutableListOf<RaceResult>()
    try {
      val arr = JSONArray(historyJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        parsedHistory += RaceResult(
          raceNumber = obj.optInt("raceNumber", 1),
          playerNickname = obj.optString("playerNickname", activeNick),
          raceTimeSec = obj.optDouble("raceTimeSec", 0.0).toFloat(),
          isNewBestTime = obj.optBoolean("isNewBestTime", false),
          isNewHighScore = obj.optBoolean("isNewHighScore", false),
          winnerMarbleId = obj.optInt("winnerMarbleId", 1),
          winnerName = obj.optString("winnerName", "Marble"),
          winnerColorArgb = obj.optLong("winnerColorArgb", 0xFF22D3EE),
          trackName = obj.optString("trackName", "Arena"),
          shiftCount = obj.optInt("shiftCount", 0),
          betMarbleId = if (obj.isNull("betMarbleId")) null else obj.optInt("betMarbleId"),
          betMarbleName = if (obj.isNull("betMarbleName")) null else obj.optString("betMarbleName"),
          betStake = obj.optInt("betStake", 0),
          lockedOdds = obj.optDouble("lockedOdds", 0.0).toFloat(),
          winnerOdds = obj.optDouble("winnerOdds", 0.0).toFloat(),
          payout = obj.optInt("payout", 0),
          netDelta = obj.optInt("netDelta", 0),
          balanceAfter = obj.optInt("balanceAfter", STARTING_COINS),
          timestampMs = obj.optLong("timestampMs", 0L),
        )
      }
    } catch (_: Throwable) {
      // Fall back to empty list if stored JSON was malformed
    }

    val recordsJson = prefs.getString(KEY_RECORDS, "[]") ?: "[]"
    val parsedRecords = mutableListOf<PlayerRecord>()
    try {
      val arr = JSONArray(recordsJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val fastObj = if (obj.isNull("fastestRaceTimeSec")) null else obj.optDouble("fastestRaceTimeSec").toFloat()
        parsedRecords += PlayerRecord(
          nickname = obj.optString("nickname", DEFAULT_NICKNAME),
          highScoreCoins = obj.optInt("highScoreCoins", STARTING_COINS),
          bestWinPayout = obj.optInt("bestWinPayout", 0),
          fastestRaceTimeSec = fastObj,
          totalRaces = obj.optInt("totalRaces", 0),
          totalWins = obj.optInt("totalWins", 0),
          lastPlayedMs = obj.optLong("lastPlayedMs", 0L),
        )
      }
    } catch (_: Throwable) {
      // Ignore malformed leaderboard cache
    }

    val qualityName = prefs.getString(KEY_GRAPHICS_QUALITY, GraphicsQuality.HIGH.name)
    val savedQuality = GraphicsQuality.entries.firstOrNull { it.name == qualityName } ?: GraphicsQuality.HIGH

    return SavedBankSnapshot(
      playerNickname = activeNick,
      playerRecords = parsedRecords,
      coins = prefs.getInt(KEY_COINS, STARTING_COINS),
      winStreak = prefs.getInt(KEY_WIN_STREAK, 0),
      bestWin = prefs.getInt(KEY_BEST_WIN, 0),
      totalRaces = prefs.getInt(KEY_TOTAL_RACES, 0),
      totalWins = prefs.getInt(KEY_TOTAL_WINS, 0),
      soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
      graphicsQuality = savedQuality,
      raceNumber = prefs.getInt(KEY_RACE_NUMBER, 1),
      history = parsedHistory,
      lastBankrollResetMs = prefs.getLong(KEY_LAST_RESET_MS, 0L),
    )
  }

  fun save(snapshot: SavedBankSnapshot) {
    val histArr = JSONArray()
    snapshot.history.take(MAX_HISTORY).forEach { r ->
      val obj = JSONObject()
      obj.put("raceNumber", r.raceNumber)
      obj.put("playerNickname", r.playerNickname)
      obj.put("raceTimeSec", r.raceTimeSec.toDouble())
      obj.put("isNewBestTime", r.isNewBestTime)
      obj.put("isNewHighScore", r.isNewHighScore)
      obj.put("winnerMarbleId", r.winnerMarbleId)
      obj.put("winnerName", r.winnerName)
      obj.put("winnerColorArgb", r.winnerColorArgb)
      obj.put("trackName", r.trackName)
      obj.put("shiftCount", r.shiftCount)
      if (r.betMarbleId != null) obj.put("betMarbleId", r.betMarbleId) else obj.put("betMarbleId", JSONObject.NULL)
      if (r.betMarbleName != null) obj.put("betMarbleName", r.betMarbleName) else obj.put("betMarbleName", JSONObject.NULL)
      obj.put("betStake", r.betStake)
      obj.put("lockedOdds", r.lockedOdds.toDouble())
      obj.put("winnerOdds", r.winnerOdds.toDouble())
      obj.put("payout", r.payout)
      obj.put("netDelta", r.netDelta)
      obj.put("balanceAfter", r.balanceAfter)
      obj.put("timestampMs", r.timestampMs)
      histArr.put(obj)
    }

    val recArr = JSONArray()
    snapshot.playerRecords.take(MAX_RECORDS).forEach { rec ->
      val obj = JSONObject()
      obj.put("nickname", rec.nickname)
      obj.put("highScoreCoins", rec.highScoreCoins)
      obj.put("bestWinPayout", rec.bestWinPayout)
      if (rec.fastestRaceTimeSec != null) {
        obj.put("fastestRaceTimeSec", rec.fastestRaceTimeSec.toDouble())
      } else {
        obj.put("fastestRaceTimeSec", JSONObject.NULL)
      }
      obj.put("totalRaces", rec.totalRaces)
      obj.put("totalWins", rec.totalWins)
      obj.put("lastPlayedMs", rec.lastPlayedMs)
      recArr.put(obj)
    }

    prefs.edit()
      .putString(KEY_NICKNAME, snapshot.playerNickname)
      .putString(KEY_RECORDS, recArr.toString())
      .putInt(KEY_COINS, snapshot.coins)
      .putInt(KEY_WIN_STREAK, snapshot.winStreak)
      .putInt(KEY_BEST_WIN, snapshot.bestWin)
      .putInt(KEY_TOTAL_RACES, snapshot.totalRaces)
      .putInt(KEY_TOTAL_WINS, snapshot.totalWins)
      .putBoolean(KEY_SOUND_ENABLED, snapshot.soundEnabled)
      .putString(KEY_GRAPHICS_QUALITY, snapshot.graphicsQuality.name)
      .putInt(KEY_RACE_NUMBER, snapshot.raceNumber)
      .putString(KEY_HISTORY, histArr.toString())
      .putLong(KEY_LAST_RESET_MS, snapshot.lastBankrollResetMs)
      .apply()
  }

  private companion object {
    const val DEFAULT_NICKNAME = "Player"
    const val KEY_NICKNAME = "player_nickname"
    const val KEY_RECORDS = "player_records_json"
    const val KEY_COINS = "coins"
    const val KEY_WIN_STREAK = "win_streak"
    const val KEY_BEST_WIN = "best_win"
    const val KEY_TOTAL_RACES = "total_races"
    const val KEY_TOTAL_WINS = "total_wins"
    const val KEY_SOUND_ENABLED = "sound_enabled"
    const val KEY_GRAPHICS_QUALITY = "graphics_quality"
    const val KEY_RACE_NUMBER = "race_number"
    const val KEY_HISTORY = "history_json"
    const val KEY_LAST_RESET_MS = "last_bankroll_reset_ms"
    const val MAX_HISTORY = 25
    const val MAX_RECORDS = 20
  }
}
