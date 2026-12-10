package chat.center.modules.center.model

import chat.proto.PlayerBrief
import chat.rpc.proto.ChatMemberRef

class OnlineUser(
    val playerId: Long,
    val accountId: String,
    val username: String,
    val gameId: String,
    val sessionId: Long,
    val loginTime: Long,
    val joinedRoomIds: LinkedHashSet<Long> = linkedSetOf(),
) {
    val sessionKey: SessionKey get() = SessionKey(gameId, sessionId)

    fun toBrief(online: Boolean = true): PlayerBrief =
        PlayerBrief.newBuilder()
            .setPlayerId(playerId)
            .setUsername(username)
            .setGameId(gameId)
            .setOnline(online)
            .setLoginTime(loginTime)
            .build()

    fun toMemberRef(): ChatMemberRef =
        ChatMemberRef.newBuilder()
            .setPlayerId(playerId)
            .setUsername(username)
            .setGameId(gameId)
            .setSessionId(sessionId)
            .setLoginTime(loginTime)
            .build()
}
