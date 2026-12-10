package chat.game.modules.actorHandler

import chat.common.actor.ActorManagerService
import chat.common.service.IActorHandler
import chat.common.service.SingletonFactory
import chat.game.modules.account.AccountService
import chat.game.modules.account.model.AccountActorId
import chat.game.modules.account.model.AccountActorState
import chat.rpc.proto.ActorShutdownAnswer
import chat.rpc.proto.ActorShutdownAsk
import chat.rpc.proto.GameAccountLoginAnswer
import chat.rpc.proto.GameAccountLoginAsk
import chat.rpc.proto.GameAccountLogoutAnswer
import chat.rpc.proto.GameAccountLogoutAsk
import chat.rpc.proto.GameClientMsgAnswer
import chat.rpc.proto.GameClientMsgAsk

/*
 功能：AccountActor 的消息注册入口（严格对齐 SimpleKtActor AccountActorHandler）。
 */
class AccountActorHandler : IActorHandler {
    private val accountService: AccountService
        get() = SingletonFactory.getInst(AccountService::class.java)

    private val actorManagerService: ActorManagerService
        get() = SingletonFactory.getInst(ActorManagerService::class.java)

    override fun registerHandlers() {
        actorManagerService.serve<AccountActorId, AccountActorState> {

            /*******************玩家请求*******************/

            // 功能：（Game.SessionActor -> Game.AccountActor）LoginType + loginName 加载/创建 MongoDB 账号并转发至 PlayerActor。
            protoRequestSpawn<GameAccountLoginAsk, GameAccountLoginAnswer> { actor, _ ->
                accountService.handleAccountLogin(actor, this)
            }

            // 功能：（Game.SessionActor -> Game.AccountActor）将已登录账号的业务消息投递给 PlayerActor。
            protoRequest<GameClientMsgAsk, GameClientMsgAnswer> { actor ->
                accountService.dispatchAccountRequest(actor, this)
                GameClientMsgAnswer.newBuilder().setOk(true).build()
            }

            /*******************非玩家请求*******************/

            // 功能：（Game.SessionActor -> Game.AccountActor）连接断开或被踢时释放账号占位并通知 PlayerActor 下线。
            protoRequest<GameAccountLogoutAsk, GameAccountLogoutAnswer> { actor ->
                accountService.handleAccountLogout(actor, this)
                GameAccountLogoutAnswer.newBuilder().setOk(true).build()
            }

            // 功能：（AccountActorHandler.onShutdown -> Game.AccountActor）停服时安全关闭账号 Actor。
            protoRequest<ActorShutdownAsk, ActorShutdownAnswer> { actor ->
                actor.close()
                ActorShutdownAnswer.newBuilder().setOk(true).build()
            }
        }
    }

    /*
     功能：Game 节点停机时广播关闭全部 AccountActor。
     */
    override suspend fun onShutdown() {
        actorManagerService.finalizeProto(AccountActorId::class, ActorShutdownAsk.getDefaultInstance())
    }
}
