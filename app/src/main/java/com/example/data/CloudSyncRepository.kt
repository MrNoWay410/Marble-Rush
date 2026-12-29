package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
    ?: causes.firstOrNull { it !is CancellationException }
    ?: exception

  val currentUser = Firebase.auth.currentUser
  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("email", provider.email)
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("userId", currentUser?.uid)
    put("email", currentUser?.email)
    put("emailVerified", currentUser?.isEmailVerified)
    put("tenantId", currentUser?.tenantId)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorInfoJson = JSONObject().apply {
    put("error", rootError.message ?: rootError.toString())
    put("operationType", operationType.value)
    put("path", path)
    put("authInfo", authInfoJson)
  }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nickname: String = "Player",
  val coins: Long = 1000L,
  val winStreak: Long = 0L,
  val bestWin: Long = 0L,
  val highScoreCoins: Long = 1000L,
  val fastestRaceTimeMs: Long? = null,
  val totalRaces: Long = 0L,
  val totalWins: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudLeaderboardEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nickname: String = "Player",
  val highScoreCoins: Long = 1000L,
  val bestWinPayout: Long = 0L,
  val fastestRaceTimeMs: Long? = null,
  val totalRaces: Long = 0L,
  val totalWins: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

class CloudSyncRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  suspend fun fetchMyProfile(): Result<CloudUserProfile?> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val snap = docRef.get().await()
      if (!snap.exists()) {
        Result.success(null)
      } else {
        Result.success(snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docPath)
      Result.failure(e)
    }
  }

  suspend fun syncProfileAndLeaderboard(
    nickname: String,
    coins: Int,
    winStreak: Int,
    bestWin: Int,
    highScoreCoins: Int,
    fastestRaceTimeMs: Long?,
    totalRaces: Int,
    totalWins: Int,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val cleanNick = nickname.trim().take(16).ifEmpty { "Player" }
      val safeCoins = coins.coerceIn(0, 100_000_000).toLong()
      val safeStreak = winStreak.coerceIn(0, 100_000).toLong()
      val safeBestWin = bestWin.coerceIn(0, 100_000_000).toLong()
      val safeHighScore = maxOf(highScoreCoins, coins).coerceIn(0, 100_000_000).toLong()
      val safeRaces = totalRaces.coerceIn(0, 1_000_000).toLong()
      val safeWins = totalWins.coerceIn(0, 1_000_000).toLong()
      val safeTimeMs = fastestRaceTimeMs?.takeIf { it in 1L..300_000L }

      // 1. Upsert /users/{uid} preserving createdAt on update
      val userRef = db.collection("users").document(uid)
      docPath = userRef.path
      val existingUser = userRef.get().await()
      if (!existingUser.exists()) {
        val createPayload = mutableMapOf<String, Any?>(
          "userId" to uid,
          "nickname" to cleanNick,
          "coins" to safeCoins,
          "winStreak" to safeStreak,
          "bestWin" to safeBestWin,
          "highScoreCoins" to safeHighScore,
          "fastestRaceTimeMs" to safeTimeMs,
          "totalRaces" to safeRaces,
          "totalWins" to safeWins,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        userRef.set(createPayload).await()
      } else {
        val updatePayload = mutableMapOf<String, Any?>(
          "nickname" to cleanNick,
          "coins" to safeCoins,
          "winStreak" to safeStreak,
          "bestWin" to safeBestWin,
          "highScoreCoins" to safeHighScore,
          "fastestRaceTimeMs" to safeTimeMs,
          "totalRaces" to safeRaces,
          "totalWins" to safeWins,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        userRef.update(updatePayload).await()
      }

      // 2. Upsert /leaderboard/{uid} preserving createdAt on update
      val boardRef = db.collection("leaderboard").document(uid)
      docPath = boardRef.path
      val existingBoard = boardRef.get().await()
      if (!existingBoard.exists()) {
        val createBoard = mutableMapOf<String, Any?>(
          "userId" to uid,
          "nickname" to cleanNick,
          "highScoreCoins" to safeHighScore,
          "bestWinPayout" to safeBestWin,
          "fastestRaceTimeMs" to safeTimeMs,
          "totalRaces" to safeRaces,
          "totalWins" to safeWins,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        boardRef.set(createBoard).await()
      } else {
        val updateBoard = mutableMapOf<String, Any?>(
          "nickname" to cleanNick,
          "highScoreCoins" to safeHighScore,
          "bestWinPayout" to safeBestWin,
          "fastestRaceTimeMs" to safeTimeMs,
          "totalRaces" to safeRaces,
          "totalWins" to safeWins,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        boardRef.update(updateBoard).await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeLeaderboard(): Flow<List<CloudLeaderboardEntry>> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "leaderboard"
    emitAll(
      db.collection(path)
        .whereGreaterThanOrEqualTo("highScoreCoins", 0L)
        .orderBy("highScoreCoins", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { snap ->
          snap.toObjects(CloudLeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val ex = firestoreError ?: (error as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          throw error
        }
    )
  }
}
