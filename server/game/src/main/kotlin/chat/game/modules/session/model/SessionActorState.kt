package chat.game.modules.session.model

import chat.common.actor.ActorStateBase
import io.netty.channel.Channel

/**
 * SessionActor 独占状态：持有 Netty Channel 与已绑定的账号/玩家信息。
 */
class SessionActorState(
    val sessionId: Long,
    val channel: Channel,
) : ActorStateBase<SessionActorId> {
    var accountId: String? = null
    var playerId: Long = 0L
    var kicked: Boolean = false
}
