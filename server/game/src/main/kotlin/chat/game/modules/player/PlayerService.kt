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
    private val manager: PlayerManager
        get() = SingletonFactory.getInst(PlayerManager::class.java)

    suspend fun callPlayerLogin(playerId: Long, ask: GamePlayerLoginAsk): GamePlayerLoginAnswer =
        manager.callPlayerLogin(playerId, ask)

    suspend fun callPlayerOffline(playerId: Long, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer =
        manager.callPlayerOffline(playerId, ask)

    fun postPlayerClientMsg(playerId: Long, ask: PlayerClientMsgAsk) =
        manager.postPlayerClientMsg(playerId, ask)

    fun pushToClient(player: Player, msgId: MsgId, payload: MessageLite) =
        manager.pushToClient(player, msgId, payload)

    suspend fun handlePlayerLogin(actor: Actor<PlayerActorId, Player>, ask: GamePlayerLoginAsk): GamePlayerLoginAnswer =
        manager.handlePlayerLogin(actor, ask)

    suspend fun dispatchPlayerClientMsg(actor: Actor<PlayerActorId, Player>, ask: PlayerClientMsgAsk) =
        manager.dispatchPlayerClientMsg(actor, ask)

    suspend fun handleLogoutReq(player: Player, request: LogoutReq) =
        manager.handleLogoutReq(player, request)

    suspend fun handlePlayerOffline(actor: Actor<PlayerActorId, Player>, ask: GamePlayerOfflineAsk): GamePlayerOfflineAnswer =
        manager.handlePlayerOffline(actor, ask)
}
