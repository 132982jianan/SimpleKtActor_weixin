package chat.game.modules.friend

import chat.common.rpc.Cluster
import chat.common.service.IService
import chat.common.service.SingletonFactory
import chat.game.modules.player.PlayerService
import chat.game.modules.player.model.Player
import chat.game.modules.session.SessionService
import chat.proto.ErrorCode
import chat.proto.FriendApplyReq
import chat.proto.FriendApplyResp
import chat.proto.FriendDataReq
import chat.proto.FriendDataResp
import chat.proto.FriendDeleteReq
import chat.proto.FriendDeleteResp
import chat.proto.FriendGroupCreateReq
import chat.proto.FriendGroupCreateResp
import chat.proto.FriendGroupDeleteReq
import chat.proto.FriendGroupDeleteResp
import chat.proto.FriendGroupRenameReq
import chat.proto.FriendGroupRenameResp
import chat.proto.FriendHandleApplyReq
import chat.proto.FriendHandleApplyResp
import chat.proto.FriendMoveGroupReq
import chat.proto.FriendMoveGroupResp
import chat.proto.MomentCommentReq
import chat.proto.MomentCommentResp
import chat.proto.MomentDeleteReq
import chat.proto.MomentDeleteResp
import chat.proto.MomentFeedReq
import chat.proto.MomentFeedResp
import chat.proto.MomentLikeReq
import chat.proto.MomentLikeResp
import chat.proto.MomentPublishReq
import chat.proto.MomentPublishResp
import chat.proto.MsgId
import chat.rpc.proto.CenterFriendApplyAsk
import chat.rpc.proto.CenterFriendDataAsk
import chat.rpc.proto.CenterFriendDeleteAsk
import chat.rpc.proto.CenterFriendGroupCreateAsk
import chat.rpc.proto.CenterFriendGroupDeleteAsk
import chat.rpc.proto.CenterFriendGroupRenameAsk
import chat.rpc.proto.CenterFriendHandleApplyAsk
import chat.rpc.proto.CenterFriendMoveGroupAsk
import chat.rpc.proto.CenterMomentCommentAsk
import chat.rpc.proto.CenterMomentDeleteAsk
import chat.rpc.proto.CenterMomentFeedAsk
import chat.rpc.proto.CenterMomentLikeAsk
import chat.rpc.proto.CenterMomentPublishAsk

/**
 * Game 好友、分组与朋友圈领域服务对外唯一入口（通过 Cluster 委托 Center 节点处理）。
 */
object FriendService : IService {
    private val playerService: PlayerService
        get() = SingletonFactory.getInst(PlayerService::class.java)

    private val sessionService: SessionService
        get() = SingletonFactory.getInst(SessionService::class.java)

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发获取好友列表、分组与申请数据请求并回包给客户端。
     */
    suspend fun handleFriendData(player: Player, @Suppress("UNUSED_PARAMETER") request: FriendDataReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendData(
                CenterFriendDataAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendDataResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendDataResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发发起好友申请请求并回包给客户端。
     */
    suspend fun handleFriendApply(player: Player, request: FriendApplyReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendApply(
                CenterFriendApplyAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendApplyResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendApplyResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发审批好友申请请求并回包给客户端。
     */
    suspend fun handleFriendHandleApply(player: Player, request: FriendHandleApplyReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendHandleApply(
                CenterFriendHandleApplyAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendHandleApplyResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发双向删除好友请求并回包给客户端。
     */
    suspend fun handleFriendDelete(player: Player, request: FriendDeleteReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendDelete(
                CenterFriendDeleteAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendDeleteResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发创建好友分组请求并回包给客户端。
     */
    suspend fun handleFriendGroupCreate(player: Player, request: FriendGroupCreateReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendGroupCreate(
                CenterFriendGroupCreateAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendGroupCreateResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发重命名好友分组请求并回包给客户端。
     */
    suspend fun handleFriendGroupRename(player: Player, request: FriendGroupRenameReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendGroupRename(
                CenterFriendGroupRenameAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendGroupRenameResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发删除好友分组请求并回包给客户端。
     */
    suspend fun handleFriendGroupDelete(player: Player, request: FriendGroupDeleteReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendGroupDelete(
                CenterFriendGroupDeleteAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendGroupDeleteResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发移动好友分组请求并回包给客户端。
     */
    suspend fun handleFriendMoveGroup(player: Player, request: FriendMoveGroupReq) {
        val answer = Cluster.callCenter { stub ->
            stub.friendMoveGroup(
                CenterFriendMoveGroupAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgFriendMoveGroupResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发拉取好友朋友圈时间线请求并回包给客户端。
     */
    suspend fun handleMomentFeed(player: Player, request: MomentFeedReq) {
        val answer = Cluster.callCenter { stub ->
            stub.momentFeed(
                CenterMomentFeedAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: MomentFeedResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgMomentFeedResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发发布纯文字朋友圈动态请求并回包给客户端。
     */
    suspend fun handleMomentPublish(player: Player, request: MomentPublishReq) {
        val answer = Cluster.callCenter { stub ->
            stub.momentPublish(
                CenterMomentPublishAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: MomentPublishResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgMomentPublishResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发朋友圈点赞或取消点赞请求并回包给客户端。
     */
    suspend fun handleMomentLike(player: Player, request: MomentLikeReq) {
        val answer = Cluster.callCenter { stub ->
            stub.momentLike(
                CenterMomentLikeAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: MomentLikeResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgMomentLikeResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发朋友圈文字评论请求并回包给客户端。
     */
    suspend fun handleMomentComment(player: Player, request: MomentCommentReq) {
        val answer = Cluster.callCenter { stub ->
            stub.momentComment(
                CenterMomentCommentAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: MomentCommentResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgMomentCommentResp, resp)
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）转发删除本人朋友圈动态请求并回包给客户端。
     */
    suspend fun handleMomentDelete(player: Player, request: MomentDeleteReq) {
        val answer = Cluster.callCenter { stub ->
            stub.momentDelete(
                CenterMomentDeleteAsk.newBuilder()
                    .setGameId(sessionService.gameId)
                    .setSessionId(player.sessionId)
                    .setPlayerId(player.playerId)
                    .setRequest(request)
                    .build(),
            )
        }
        val resp = answer?.response
            ?: MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrServerUnavailable).setMessage("中心服暂不可用").build()
        playerService.pushToClient(player, MsgId.MsgMomentDeleteResp, resp)
    }
}
