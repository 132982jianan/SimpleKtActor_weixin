package chat.game.modules.actorHandler

import chat.common.actor.ActorManagerService
import chat.common.service.IActorHandler
import chat.common.service.SingletonFactory
import chat.game.modules.player.PlayerService
import chat.game.modules.player.model.Player
import chat.game.modules.player.model.PlayerActorId
import chat.rpc.proto.ActorShutdownAnswer
import chat.rpc.proto.ActorShutdownAsk
import chat.rpc.proto.GamePlayerLoginAnswer
import chat.rpc.proto.GamePlayerLoginAsk
import chat.rpc.proto.GamePlayerOfflineAnswer
import chat.rpc.proto.GamePlayerOfflineAsk
import chat.rpc.proto.PlayerClientMsgAnswer
import chat.rpc.proto.PlayerClientMsgAsk

/*
 功能：PlayerActor 的消息注册入口（严格对齐 SimpleKtActor PlayerActorHandler）。
 */
class PlayerActorHandler : IActorHandler {
    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override fun registerHandlers() {
        actorManagerService.serve<PlayerActorId, Player> {

            /*******************玩家请求*******************/

            // 功能：（Game.AccountActor -> Game.PlayerActor）加载/创建 MongoDB 玩家档案并向 Center 发起上线与顶号校验。
            protoRequestSpawn<GamePlayerLoginAsk, GamePlayerLoginAnswer> { actor, _ ->
                playerService.handlePlayerLogin(actor, this)
            }

            // 功能：（Game.AccountActor -> Game.PlayerActor）通过 PlayerRequestRegistry 自动分发至对应 Msg*Handler。
            protoRequest<PlayerClientMsgAsk, PlayerClientMsgAnswer> { actor ->
                playerService.dispatchPlayerClientMsg(actor, this)
                PlayerClientMsgAnswer.newBuilder().setOk(true).build()
            }

            /*******************非玩家请求*******************/

            // 功能：（Game.AccountActor -> Game.PlayerActor）通知 Center 下线并回写玩家主档，结束 PlayerActor。
            protoRequest<GamePlayerOfflineAsk, GamePlayerOfflineAnswer> { actor ->
                playerService.handlePlayerOffline(actor, this)
            }

            // 功能：（PlayerActorHandler.onShutdown -> Game.PlayerActor）停服时安全关闭玩家 Actor。
            protoRequest<ActorShutdownAsk, ActorShutdownAnswer> { actor ->
                actor.close()
                ActorShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    /*
     功能：Game 节点停机时广播关闭全部 PlayerActor。
     */
    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(PlayerActorId::class, ActorShutdownAsk.getDefaultInstance())
    }
}
