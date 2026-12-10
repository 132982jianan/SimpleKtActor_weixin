package chat.server.modules.room.model

import chat.proto.PlayerBrief

data class RoomMember(
    val playerId: Long,
    val username: String,
    val gameId: String,
    val sessionId: Long,
    val loginTime: Long,
) {
    fun toBrief(online: Boolean = true): PlayerBrief =
        PlayerBrief.newBuilder()
            .setPlayerId(playerId)
            .setUsername(username)
            .setGameId(gameId)
            .setOnline(online)
            .setLoginTime(loginTime)
            .build()
}
