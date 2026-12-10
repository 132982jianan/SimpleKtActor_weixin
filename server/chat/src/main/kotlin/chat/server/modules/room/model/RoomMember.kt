package chat.server.modules.room.model

import chat.proto.PlayerBrief

/*
 功能：ChatRoomActor 内部维护的在线群成员路由信息。
 */
data class RoomMember(
    // 成员玩家唯一 ID
    val playerId: Long,
    // 成员用户名
    val username: String,
    // 成员所在 Game 节点标识
    val gameId: String,
    // 成员所在 Game 节点的 SessionActor 会话 ID
    val sessionId: Long,
    // 成员登录时间戳（毫秒）
    val loginTime: Long,
) {
    /*
     功能：将房间成员信息转换为客户端协议结构 PlayerBrief。
     */
    fun toBrief(online: Boolean = true): PlayerBrief {
        return PlayerBrief.newBuilder()
            .setPlayerId(playerId)
            .setUsername(username)
            .setGameId(gameId)
            .setOnline(online)
            .setLoginTime(loginTime)
            .build()
    }
}
