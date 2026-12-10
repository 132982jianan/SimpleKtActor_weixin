package chat.game.modules.session.model

import chat.common.actor.ActorStateBase
import io.netty.channel.Channel

/*
 功能：SessionActor 独占状态，持有 Netty WebSocket 通道与已绑定的账号/玩家信息。
 */
class SessionActorState(
    // 本地会话唯一 ID
    val sessionId: Long,
    // 客户端对应的 Netty 连接通道
    val channel: Channel,
) : ActorStateBase<SessionActorId> {
    // 登录成功后绑定的账号唯一 ID（未登录时为空）
    var accountId: String? = null
    // 登录成功后绑定的玩家唯一 ID（未登录时为 0）
    var playerId: Long = 0L
    // 是否已被服务端主动踢出或强制下线
    var kicked: Boolean = false
}
