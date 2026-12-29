package com.example.data

import android.content.Context
import com.example.R
import com.example.game.TrackLayoutType
import com.example.game.multiplayer.MultiplayerLobbyGateway
import com.example.game.multiplayer.MultiplayerRoomDoc
import com.example.game.multiplayer.RoomPlayerDoc
import com.example.game.multiplayer.RoomStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class MultiplayerRepository(private val db: FirebaseFirestore) : MultiplayerLobbyGateway {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Sign in with Google to use multiplayer rooms.")
  }

  private fun generateRoomCode(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return buildString(6) {
      repeat(6) {
        append(chars[Random.nextInt(chars.length)])
      }
    }
  }

  override suspend fun createRoom(
    trackLayout: TrackLayoutType,
    maxPlayers: Int,
  ): Result<MultiplayerRoomDoc> {
    return createRoomWithNickname(trackLayout, "Player", maxPlayers)
  }

  suspend fun createRoomWithNickname(
    trackLayout: TrackLayoutType,
    nickname: String,
    maxPlayers: Int = MAX_ROOM_PLAYERS,
  ): Result<MultiplayerRoomDoc> {
    val roomId = generateRoomCode()
    val roomPath = "rooms/$roomId"
    return try {
      val uid = requireUserId()
      val safeMax = maxPlayers.coerceIn(2, MAX_ROOM_PLAYERS).toLong()
      val cleanNick = nickname.trim().take(16).ifEmpty { "Player" }
      val seed = Random.nextLong(1L, Long.MAX_VALUE)

      val roomRef = db.collection("rooms").document(roomId)
      val roomPayload = mapOf(
        "roomId" to roomId,
        "hostUserId" to uid,
        "status" to RoomStatus.WAITING.name,
        "trackLayout" to trackLayout.name,
        "trackSeed" to seed,
        "maxPlayers" to safeMax,
        "memberUids" to listOf(uid),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      roomRef.set(roomPayload).await()

      val playerRef = roomRef.collection("players").document(uid)
      val playerPayload = mapOf(
        "userId" to uid,
        "nickname" to cleanNick,
        "selectedMarbleId" to 1L,
        "stake" to 0L,
        "ready" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      playerRef.set(playerPayload).await()

      val snap = roomRef.get().await()
      val doc = snap.toObject(MultiplayerRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: MultiplayerRoomDoc(
          id = roomId,
          roomId = roomId,
          hostUserId = uid,
          status = RoomStatus.WAITING.name,
          trackLayout = trackLayout.name,
          trackSeed = seed,
          maxPlayers = safeMax,
          memberUids = listOf(uid),
        )
      Result.success(doc)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, roomPath)
      Result.failure(e)
    }
  }

  override suspend fun joinRoom(roomId: String, nickname: String): Result<MultiplayerRoomDoc> {
    val cleanCode = roomId.trim().uppercase().replace(" ", "")
    if (cleanCode.length !in 4..12 || !cleanCode.matches(Regex("^[A-Z0-9\\-]+$"))) {
      return Result.failure(IllegalArgumentException("Enter a valid 4–12 character room code."))
    }
    val roomPath = "rooms/$cleanCode"
    return try {
      val uid = requireUserId()
      val cleanNick = nickname.trim().take(16).ifEmpty { "Player" }
      val roomRef = db.collection("rooms").document(cleanCode)

      val joinedDoc = db.runTransaction { tx ->
        val snap = tx.get(roomRef)
        if (!snap.exists()) {
          throw IllegalStateException("Room $cleanCode was not found.")
        }
        val status = snap.getString("status") ?: RoomStatus.WAITING.name
        val maxPlayers = (snap.get("maxPlayers") as? Number)?.toInt() ?: MAX_ROOM_PLAYERS
        @Suppress("UNCHECKED_CAST")
        val members = (snap.get("memberUids") as? List<String>) ?: emptyList()

        if (uid !in members) {
          if (status != RoomStatus.WAITING.name) {
            throw IllegalStateException("Room $cleanCode is already racing.")
          }
          if (members.size >= maxPlayers) {
            throw IllegalStateException("Room $cleanCode is full ($maxPlayers/$maxPlayers).")
          }
          tx.update(
            roomRef,
            mapOf(
              "memberUids" to (members + uid),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        snap.toObject(MultiplayerRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }.await()

      val playerRef = roomRef.collection("players").document(uid)
      val existingPlayer = playerRef.get().await()
      if (!existingPlayer.exists()) {
        playerRef.set(
          mapOf(
            "userId" to uid,
            "nickname" to cleanNick,
            "selectedMarbleId" to 1L,
            "stake" to 0L,
            "ready" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      val freshSnap = roomRef.get().await()
      val doc = freshSnap.toObject(MultiplayerRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?: joinedDoc
        ?: throw IllegalStateException("Could not load room $cleanCode.")
      Result.success(doc)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, roomPath)
      Result.failure(e)
    }
  }

  override suspend fun leaveRoom(roomId: String): Result<Unit> {
    val cleanCode = roomId.trim().uppercase()
    val roomPath = "rooms/$cleanCode"
    return try {
      val uid = requireUserId()
      val roomRef = db.collection("rooms").document(cleanCode)
      val snap = roomRef.get().await()
      if (!snap.exists()) return Result.success(Unit)

      val hostId = snap.getString("hostUserId")
      val playerRef = roomRef.collection("players").document(uid)
      try {
        playerRef.delete().await()
      } catch (_: Exception) {
        // Ignore if player doc already removed
      }

      if (hostId == uid) {
        roomRef.delete().await()
      } else {
        db.runTransaction { tx ->
          val current = tx.get(roomRef)
          if (!current.exists()) return@runTransaction null
          @Suppress("UNCHECKED_CAST")
          val members = (current.get("memberUids") as? List<String>) ?: emptyList()
          if (uid in members) {
            tx.update(
              roomRef,
              mapOf(
                "memberUids" to members.filterNot { it == uid },
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }.await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, roomPath)
      Result.failure(e)
    }
  }

  override suspend fun submitBetAndReady(
    roomId: String,
    marbleId: Int,
    stake: Int,
    ready: Boolean,
  ): Result<Unit> {
    return submitBetAndReadyWithNickname(roomId, "Player", marbleId, stake, ready)
  }

  suspend fun submitBetAndReadyWithNickname(
    roomId: String,
    nickname: String,
    marbleId: Int,
    stake: Int,
    ready: Boolean,
  ): Result<Unit> {
    val cleanCode = roomId.trim().uppercase()
    val path = "rooms/$cleanCode/players/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val cleanNick = nickname.trim().take(16).ifEmpty { "Player" }
      val safeMarble = marbleId.coerceIn(1, 10).toLong()
      val safeStake = stake.coerceIn(0, 100_000_000).toLong()
      val playerRef = db.collection("rooms").document(cleanCode).collection("players").document(uid)
      val existing = playerRef.get().await()
      if (!existing.exists()) {
        playerRef.set(
          mapOf(
            "userId" to uid,
            "nickname" to cleanNick,
            "selectedMarbleId" to safeMarble,
            "stake" to safeStake,
            "ready" to ready,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        playerRef.update(
          mapOf(
            "nickname" to cleanNick,
            "selectedMarbleId" to safeMarble,
            "stake" to safeStake,
            "ready" to ready,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun startRace(roomId: String): Result<Unit> {
    val cleanCode = roomId.trim().uppercase()
    val path = "rooms/$cleanCode"
    return try {
      requireUserId()
      db.collection("rooms").document(cleanCode).update(
        mapOf(
          "status" to RoomStatus.RACING.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun finishRace(roomId: String, winnerMarbleId: Int): Result<Unit> {
    val cleanCode = roomId.trim().uppercase()
    val path = "rooms/$cleanCode"
    return try {
      requireUserId()
      db.collection("rooms").document(cleanCode).update(
        mapOf(
          "status" to RoomStatus.FINISHED.name,
          "winnerMarbleId" to winnerMarbleId.coerceIn(1, 10).toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun resetRoomForNextRound(roomId: String, trackLayout: TrackLayoutType): Result<Unit> {
    val cleanCode = roomId.trim().uppercase()
    val path = "rooms/$cleanCode"
    return try {
      requireUserId()
      val newSeed = Random.nextLong(1L, Long.MAX_VALUE)
      db.collection("rooms").document(cleanCode).update(
        mapOf(
          "status" to RoomStatus.WAITING.name,
          "trackLayout" to trackLayout.name,
          "trackSeed" to newSeed,
          "winnerMarbleId" to FieldValue.delete(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeOpenRooms(): Flow<List<MultiplayerRoomDoc>> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "rooms"
    emitAll(
      db.collection(path)
        .whereEqualTo("status", RoomStatus.WAITING.name)
        .limit(20)
        .snapshots()
        .map { snap ->
          snap.toObjects(MultiplayerRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val ex = fsError ?: (error as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  override fun observeMyRooms(): Flow<List<MultiplayerRoomDoc>> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "rooms"
    emitAll(
      db.collection(path)
        .whereArrayContains("memberUids", uid)
        .limit(10)
        .snapshots()
        .map { snap ->
          snap.toObjects(MultiplayerRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val ex = fsError ?: (error as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  override fun observeRoom(roomId: String): Flow<MultiplayerRoomDoc?> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank() || roomId.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "rooms/$roomId"
    emitAll(
      db.collection("rooms").document(roomId)
        .snapshots()
        .map { snap ->
          if (!snap.exists()) null
          else snap.toObject(MultiplayerRoomDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val ex = fsError ?: (error as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.GET, path)
          }
          emit(null)
        }
    )
  }

  override fun observeRoomPlayers(roomId: String): Flow<List<RoomPlayerDoc>> = flow {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank() || roomId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "rooms/$roomId/players"
    emitAll(
      db.collection("rooms").document(roomId).collection("players")
        .snapshots()
        .map { snap ->
          snap.toObjects(RoomPlayerDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareByDescending<RoomPlayerDoc> { it.stake }.thenBy { it.nickname.lowercase() })
        }
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val ex = fsError ?: (error as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          emit(emptyList())
        }
    )
  }

  companion object {
    const val MAX_ROOM_PLAYERS = 10
  }
}
