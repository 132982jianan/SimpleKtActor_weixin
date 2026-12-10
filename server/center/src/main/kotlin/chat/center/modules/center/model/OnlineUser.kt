package chat.center.modules.center.model

import chat.proto.UserBrief
import chat.rpc.proto.ChatMemberRef

class OnlineUser(
    val userId: Long,
    val accountId: String,
    val username: String,
    val gameId: String,
    val sessionId: Long,
    val loginTime: Long,
    val joinedRoomIds: LinkedHashSet<Long> = linkedSetOf(),
) {
    val sessionKey: SessionKey get() = SessionKey(gameId, sessionId)

    fun toBrief(online: Boolean = true): UserBrief =
        UserBrief.newBuilder()
            .setUserId(userId)
            .setUsername(username)
            .setGameId(gameId)
            .setOnline(online)
            .setLoginTime(loginTime)
            .build()

    fun toMemberRef(): ChatMemberRef =
        ChatMemberRef.newBuilder()
            .setUserId(userId)
            .setUsername(username)
            .setGameId(gameId)
            .setSessionId(sessionId)
            .setLoginTime(loginTime)
            .build()
}
