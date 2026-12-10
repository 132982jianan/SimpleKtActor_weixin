package chat.center.modules.center.model

import chat.proto.PlayerBrief
import chat.rpc.proto.ChatMemberRef

/*
 功能：Center 内存维护的在线玩家会话路由与所在群聊索引对象。
 */
class OnlinePlayer(
    // 玩家唯一 ID
    val playerId: Long,
    // 账号唯一 ID（格式：{loginType}_{loginName}）
    val accountId: String,
    // 玩家用户名/昵称
    val username: String,
    // 当前接入的 Game 节点标识
    val gameId: String,
    // 当前所在的 SessionActor 会话 ID
    val sessionId: Long,
    // 本次登录时间戳（毫秒）
    val loginTime: Long,
    // 当前在线会话已加入的群聊 ID 集合
    val joinedRoomIdSet: LinkedHashSet<Long> = linkedSetOf(),
) {
    // 组合后的集群会话唯一键
    val sessionKey: SessionKey get() = SessionKey(gameId, sessionId)

    /*
     功能：将在线玩家信息转换为客户端协议结构 PlayerBrief。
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

    /*
     功能：将在线玩家信息转换为跨节点传递的 ChatMemberRef 成员引用。
     */
    fun toMemberRef(): ChatMemberRef {
        return ChatMemberRef.newBuilder()
            .setPlayerId(playerId)
            .setUsername(username)
            .setGameId(gameId)
            .setSessionId(sessionId)
            .setLoginTime(loginTime)
            .build()
    }
}
