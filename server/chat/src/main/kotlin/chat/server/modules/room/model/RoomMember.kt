package chat.server.modules.room.model

import chat.proto.UserBrief

data class RoomMember(
    val userId: Long,
    val username: String,
    val gameId: String,
    val sessionId: Long,
    val loginTime: Long,
) {
    fun toBrief(online: Boolean = true): UserBrief =
        UserBrief.newBuilder()
            .setUserId(userId)
            .setUsername(username)
            .setGameId(gameId)
            .setOnline(online)
            .setLoginTime(loginTime)
            .build()
}
