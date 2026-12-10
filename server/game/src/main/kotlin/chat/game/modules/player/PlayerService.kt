package chat.game.modules.player

import chat.common.actor.Actor
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.player.manager.PlayerManager
import chat.game.modules.player.model.Player
import chat.game.modules.player.model.PlayerActorId
import chat.proto.LogoutReq
import chat.proto.MsgId
import chat.rpc.proto.GamePlayerLoginAnswer
import chat.rpc.proto.GamePlayerLoginAsk
import chat.rpc.proto.GamePlayerOfflineAnswer
import chat.rpc.proto.GamePlayerOfflineAsk
import chat.rpc.proto.PlayerClientMsgAsk
import com.google.protobuf.MessageLite

/**
 * Player 领域服务对外唯一入口（SingletonFactory 注入 PlayerManager）。
 */
object PlayerService : IService {
    private val playerManager: PlayerManager
        get() = SingletonFactory.getInst(PlayerManager::class.java)

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）调用 PlayerActor 执行玩家上线流程。
     */
    suspend fun callPlayerLogin(playerId: Long, ask: GamePlayerLoginAsk): GamePlayerLoginAnswer {
        return playerManager.callPlayerLogin(playerId, ask)
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）调用 PlayerActor 执行玩家下线与数据回写。
     */
    suspend fun callPlayerOffline(playerId: Long, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer {
        return playerManager.callPlayerOffline(playerId, ask)
    }

    /*
     功能：（Game.AccountActor -> Game.PlayerActor）异步投递客户端业务上行消息至 PlayerActor。
     */
    fun postPlayerClientMsg(playerId: Long, ask: PlayerClientMsgAsk) {
        playerManager.postPlayerClientMsg(playerId, ask)
    }

    /*
     功能：（Game.PlayerActor -> Game.SessionActor）向玩家绑定的客户端会话推送下行消息。
     */
    fun pushToClient(player: Player, msgId: MsgId, payload: MessageLite) {
        playerManager.pushToClient(player, msgId, payload)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）加载玩家主档并向 Center 完成上线与顶号校验。
     */
    suspend fun handlePlayerLogin(actor: Actor<PlayerActorId, Player>, ask: GamePlayerLoginAsk): GamePlayerLoginAnswer {
        return playerManager.handlePlayerLogin(actor, ask)
    }

    /*
     功能：（Game.PlayerActor 内部执行）经 PlayerRequestRegistry 自动分发至对应业务 Handler。
     */
    suspend fun dispatchPlayerClientMsg(actor: Actor<PlayerActorId, Player>, ask: PlayerClientMsgAsk) {
        playerManager.dispatchPlayerClientMsg(actor, ask)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor / Game.SessionActor）处理玩家主动退出登录并触发会话断开。
     */
    suspend fun handleLogoutReq(player: Player, request: LogoutReq) {
        playerManager.handleLogoutReq(player, request)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）上报玩家断连下线并保存主档后关闭 PlayerActor。
     */
    suspend fun handlePlayerOffline(actor: Actor<PlayerActorId, Player>, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer {
        return playerManager.handlePlayerOffline(actor, ask)
    }
}
