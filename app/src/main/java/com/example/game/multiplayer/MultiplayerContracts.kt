package com.example.game.multiplayer

import androidx.annotation.Keep
import com.example.game.TrackLayoutType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.flow.Flow

/**
 * Distinguishes solo play from a future synchronized multiplayer room.
 */
enum class GameMode {
  SOLO,
  MULTIPLAYER_ROOM,
}

/**
 * Room lifecycle states mirrored 1:1 in `firestore.rules` and `firebase-blueprint.json`.
 */
enum class RoomStatus {
  WAITING,
  BETTING,
  RACING,
  FINISHED,
}

/**
 * Deterministic race configuration so future multiplayer peers simulate identical
 * track layouts, bomb/boost placements, and mid-race shifts from shared seeds.
 */
data class RaceSeedSpec(
  val roomId: String? = null,
  val trackLayout: TrackLayoutType,
  val trackSeed: Long,
  val shiftSeed1: Long = trackSeed xor 0x5A5A_1234L,
  val shiftSeed2: Long = trackSeed xor 0x3C3C_789AL,
  val shiftTriggerProgress1: Float = 0.34f,
  val shiftTriggerProgress2: Float = 0.67f,
)

/**
 * Firestore DTO reserved for `/rooms/{roomId}`.
 * Uses `@Keep`, `@IgnoreExtraProperties`, and default values for safe deserialization.
 */
@Keep
@IgnoreExtraProperties
data class MultiplayerRoomDoc(
  @DocumentId val id: String = "",
  val roomId: String = "",
  val hostUserId: String = "",
  val status: String = RoomStatus.WAITING.name,
  val trackLayout: String = TrackLayoutType.PINBALL_PEGS.name,
  val trackSeed: Long = 0L,
  val maxPlayers: Long = 4L,
  val memberUids: List<String> = emptyList(),
  val winnerMarbleId: Long? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun resolvedStatus(): RoomStatus =
    enumValues<RoomStatus>().firstOrNull { it.name == status } ?: RoomStatus.WAITING

  fun resolvedTrackLayout(): TrackLayoutType =
    enumValues<TrackLayoutType>().firstOrNull { it.name == trackLayout }
      ?: TrackLayoutType.PINBALL_PEGS
}

/**
 * Firestore DTO reserved for `/rooms/{roomId}/players/{userId}`.
 * Uses `ready` instead of `isReady` so Firestore `CustomClassMapper` field names match rules 1:1.
 */
@Keep
@IgnoreExtraProperties
data class RoomPlayerDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nickname: String = "Player",
  val selectedMarbleId: Long = 1L,
  val stake: Long = 0L,
  val ready: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Clean architectural boundary for a future Firestore-backed multiplayer lobby & race sync layer.
 */
interface MultiplayerLobbyGateway {
  suspend fun createRoom(trackLayout: TrackLayoutType, maxPlayers: Int): Result<MultiplayerRoomDoc>
  suspend fun joinRoom(roomId: String, nickname: String): Result<MultiplayerRoomDoc>
  suspend fun leaveRoom(roomId: String): Result<Unit>
  suspend fun submitBetAndReady(roomId: String, marbleId: Int, stake: Int, ready: Boolean): Result<Unit>
  fun observeMyRooms(): Flow<List<MultiplayerRoomDoc>>
  fun observeRoom(roomId: String): Flow<MultiplayerRoomDoc?>
  fun observeRoomPlayers(roomId: String): Flow<List<RoomPlayerDoc>>
}
