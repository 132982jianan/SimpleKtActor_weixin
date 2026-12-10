package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.OnlinePlayer
import chat.center.modules.center.model.SessionKey
import chat.common.db.DbMomentComment
import chat.common.db.DbMomentPost
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.common.service.IService
import chat.proto.ErrorCode
import chat.proto.MomentCommentResp
import chat.proto.MomentDeleteResp
import chat.proto.MomentFeedResp
import chat.proto.MomentLikeResp
import chat.proto.MomentPublishResp
import chat.proto.MomentPush
import chat.proto.MsgId
import chat.rpc.proto.CenterMomentCommentAnswer
import chat.rpc.proto.CenterMomentCommentAsk
import chat.rpc.proto.CenterMomentDeleteAnswer
import chat.rpc.proto.CenterMomentDeleteAsk
import chat.rpc.proto.CenterMomentFeedAnswer
import chat.rpc.proto.CenterMomentFeedAsk
import chat.rpc.proto.CenterMomentLikeAnswer
import chat.rpc.proto.CenterMomentLikeAsk
import chat.rpc.proto.CenterMomentPublishAnswer
import chat.rpc.proto.CenterMomentPublishAsk
import com.mongodb.client.model.Filters
import com.mongodb.client.model.Sorts
import java.util.UUID

/**
 * Center 好友朋友圈（纯文字动态、点赞、评论与 MongoDB 持久化）管理器（由 CenterService 对外暴露）。
 */
object CenterMomentManager : IService {

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）拉取仅自己与全部好友可见的朋友圈动态时间线（按时间倒序）。
     */
    suspend fun handleMomentFeed(state: CenterActorState, ask: CenterMomentFeedAsk): CenterMomentFeedAnswer {
        // 1. 校验玩家登录态并确定拉取条数上限
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterMomentFeedAnswer.newBuilder()
                .setResponse(MomentFeedResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val maxLimit = GlobalConfigModule.global.maxHistorySize
        val limit = if (ask.request.limit in 1..maxLimit) {
            ask.request.limit
        } else {
            maxLimit
        }

        // 2. 计算可见作者集合（本人 + 全部好友）并从 MongoDB 按发布时间倒序查询动态
        val visibleAuthorIds = visibleAuthorIds(state, onlinePlayer)
        val momentPosts = Db.dbMomentPost.findSortedLimit(
            filter = Filters.`in`(DbMomentPost::authorPlayerId.name, visibleAuthorIds),
            sort = Sorts.descending(DbMomentPost::createdAt.name, DbMomentPost::_id.name),
            limit = limit,
        )

        // 3. 回填动态内存缓存并组装协议响应返回客户端
        for (momentPost in momentPosts) {
            state.postId2MomentPostMap[momentPost._id] = momentPost
        }

        return CenterMomentFeedAnswer.newBuilder()
            .setResponse(
                MomentFeedResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .addAllPosts(momentPosts.map { it.toProto() }),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）发布纯文字朋友圈动态，持久化至 MongoDB 并实时推送给本人与好友。
     */
    suspend fun handleMomentPublish(state: CenterActorState, ask: CenterMomentPublishAsk): CenterMomentPublishAnswer {
        // 1. 校验发布者登录态与动态正文非空及长度上限
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterMomentPublishAnswer.newBuilder()
                .setResponse(MomentPublishResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val content = ask.request.content.trim()
        if (content.isEmpty() || content.length > globalConfig.maxMessageLen) {
            return CenterMomentPublishAnswer.newBuilder()
                .setResponse(
                    MomentPublishResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("朋友圈文字内容不能为空且不能超过 ${globalConfig.maxMessageLen} 个字符"),
                )
                .build()
        }

        // 2. 分配全局唯一 postId，构建动态文档并同步写入内存缓存与 MongoDB
        val momentPost = DbMomentPost(
            _id = state.allocateMomentId(),
            authorPlayerId = onlinePlayer.playerId,
            authorUsername = onlinePlayer.username,
            content = content,
            createdAt = System.currentTimeMillis(),
        )
        savePost(state, momentPost)

        // 3. 实时推送给作者本人与全部在线好友，并返回发布结果
        val momentPostProto = momentPost.toProto()
        notifyAudience(
            state = state,
            authorPlayerId = momentPost.authorPlayerId,
            authorUsername = momentPost.authorUsername,
            momentPush = MomentPush.newBuilder().setPost(momentPostProto).setDeleted(false).build(),
        )

        return CenterMomentPublishAnswer.newBuilder()
            .setResponse(
                MomentPublishResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("朋友圈发布成功")
                    .setPost(momentPostProto),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）对好友可见动态执行点赞或取消点赞，持久化并实时推送。
     */
    suspend fun handleMomentLike(state: CenterActorState, ask: CenterMomentLikeAsk): CenterMomentLikeAnswer {
        // 1. 校验玩家登录态、动态存在性及好友可见权限
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterMomentLikeAnswer.newBuilder()
                .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val momentPost = loadPost(state, ask.request.postId)
        if (momentPost == null) {
            return CenterMomentLikeAnswer.newBuilder()
                .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("该朋友圈动态不存在"))
                .build()
        }

        if (!canSeePost(state, onlinePlayer, momentPost)) {
            return CenterMomentLikeAnswer.newBuilder()
                .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅好友可见该动态"))
                .build()
        }

        // 2. 切换点赞状态（已赞则取消，未赞则追加）并持久化至缓存与 MongoDB
        val likedUsernames = momentPost.likedUsernames.toMutableList()
        val likedPlayerIds = momentPost.likedPlayerIds.toMutableList()
        val existed = likedPlayerIds.remove(onlinePlayer.playerId) || likedUsernames.remove(onlinePlayer.username)
        if (existed) {
            likedUsernames.remove(onlinePlayer.username)
            likedPlayerIds.remove(onlinePlayer.playerId)
        } else {
            likedUsernames.add(onlinePlayer.username)
            likedPlayerIds.add(onlinePlayer.playerId)
        }
        val updatedMomentPost = momentPost.copy(likedUsernames = likedUsernames, likedPlayerIds = likedPlayerIds)
        savePost(state, updatedMomentPost)

        // 3. 向作者及全部在线好友推送更新后的动态并返回响应
        val momentPostProto = updatedMomentPost.toProto()
        notifyAudience(
            state = state,
            authorPlayerId = updatedMomentPost.authorPlayerId,
            authorUsername = updatedMomentPost.authorUsername,
            momentPush = MomentPush.newBuilder().setPost(momentPostProto).setDeleted(false).build(),
        )

        return CenterMomentLikeAnswer.newBuilder()
            .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrOk).setPost(momentPostProto))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）对好友可见动态发表文字评论，持久化并实时推送。
     */
    suspend fun handleMomentComment(state: CenterActorState, ask: CenterMomentCommentAsk): CenterMomentCommentAnswer {
        // 1. 校验登录态、评论正文长度、目标动态存在性及好友可见权限
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterMomentCommentAnswer.newBuilder()
                .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val content = ask.request.content.trim()
        if (content.isEmpty() || content.length > globalConfig.maxMessageLen) {
            return CenterMomentCommentAnswer.newBuilder()
                .setResponse(
                    MomentCommentResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("评论内容不能为空且不能超过 ${globalConfig.maxMessageLen} 个字符"),
                )
                .build()
        }

        val momentPost = loadPost(state, ask.request.postId)
        if (momentPost == null) {
            return CenterMomentCommentAnswer.newBuilder()
                .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("该朋友圈动态不存在"))
                .build()
        }

        if (!canSeePost(state, onlinePlayer, momentPost)) {
            return CenterMomentCommentAnswer.newBuilder()
                .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅好友可评论该动态"))
                .build()
        }

        // 2. 构造评论条目追加至动态评论列表，并持久化更新至缓存与 MongoDB
        val momentComment = DbMomentComment(
            commentId = UUID.randomUUID().toString().replace("-", ""),
            playerId = onlinePlayer.playerId,
            username = onlinePlayer.username,
            content = content,
            createdAt = System.currentTimeMillis(),
        )
        val updatedMomentPost = momentPost.copy(comments = momentPost.comments + momentComment)
        savePost(state, updatedMomentPost)

        // 3. 向作者及全部在线好友推送更新后的动态并返回评论结果
        val momentPostProto = updatedMomentPost.toProto()
        notifyAudience(
            state = state,
            authorPlayerId = updatedMomentPost.authorPlayerId,
            authorUsername = updatedMomentPost.authorUsername,
            momentPush = MomentPush.newBuilder().setPost(momentPostProto).setDeleted(false).build(),
        )

        return CenterMomentCommentAnswer.newBuilder()
            .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("评论成功").setPost(momentPostProto))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）删除本人发布的朋友圈动态并通知可见好友移除。
     */
    suspend fun handleMomentDelete(state: CenterActorState, ask: CenterMomentDeleteAsk): CenterMomentDeleteAnswer {
        // 1. 校验登录态、目标动态存在性以及仅作者本人可删除权限
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterMomentDeleteAnswer.newBuilder()
                .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val momentPost = loadPost(state, ask.request.postId)
        if (momentPost == null) {
            return CenterMomentDeleteAnswer.newBuilder()
                .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("该朋友圈动态不存在"))
                .build()
        }

        if (momentPost.authorPlayerId != onlinePlayer.playerId) {
            return CenterMomentDeleteAnswer.newBuilder()
                .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("只能删除自己发布的朋友圈"))
                .build()
        }

        // 2. 从内存缓存与 MongoDB 中删除该动态
        state.postId2MomentPostMap.remove(momentPost._id)
        Db.dbMomentPost.delete(momentPost._id)

        // 3. 向作者本人与在线好友推送动态删除通知并返回结果
        notifyAudience(
            state = state,
            authorPlayerId = momentPost.authorPlayerId,
            authorUsername = momentPost.authorUsername,
            momentPush = MomentPush.newBuilder().setDeleted(true).setDeletedPostId(momentPost._id).build(),
        )

        return CenterMomentDeleteAnswer.newBuilder()
            .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("动态已删除").setPostId(momentPost._id))
            .build()
    }

    /*
     功能：计算当前玩家可见的全部朋友圈作者玩家 ID 集合（自己 + 全部好友）。
     */
    private suspend fun visibleAuthorIds(state: CenterActorState, onlinePlayer: OnlinePlayer): Set<Long> {
        val friendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        val authorPlayerIdSet = LinkedHashSet<Long>()
        authorPlayerIdSet.add(onlinePlayer.playerId)
        for (friendEntry in friendProfile.playerId2FriendEntryMap.values) {
            authorPlayerIdSet.add(friendEntry.friendPlayerId)
        }
        return authorPlayerIdSet
    }

    /*
     功能：校验玩家是否有权查看或互动目标朋友圈动态。
     */
    private suspend fun canSeePost(state: CenterActorState, onlinePlayer: OnlinePlayer, momentPost: DbMomentPost): Boolean {
        return momentPost.authorPlayerId == onlinePlayer.playerId || visibleAuthorIds(state, onlinePlayer).contains(momentPost.authorPlayerId)
    }

    /*
     功能：优先从内存缓存读取动态，未命中时从 MongoDB 加载并回填缓存。
     */
    private suspend fun loadPost(state: CenterActorState, postId: Long): DbMomentPost? {
        val cachedPost = state.postId2MomentPostMap[postId]
        if (cachedPost != null) {
            return cachedPost
        }
        val momentPost = Db.dbMomentPost.findOne(postId)
        if (momentPost == null) {
            return null
        }
        state.postId2MomentPostMap[postId] = momentPost
        return momentPost
    }

    /*
     功能：将朋友圈动态同步更新至内存缓存与 MongoDB 持久化集合。
     */
    private suspend fun savePost(state: CenterActorState, momentPost: DbMomentPost) {
        state.postId2MomentPostMap[momentPost._id] = momentPost
        Db.dbMomentPost.replace(momentPost)
    }

    /*
     功能：（Center.CenterActor -> Game.SessionActor）将朋友圈动态变更实时推送给作者本人及全部在线好友。
     */
    private suspend fun notifyAudience(
        state: CenterActorState,
        authorPlayerId: Long,
        authorUsername: String,
        momentPush: MomentPush,
    ) {
        // 1. 加载作者好友档案并汇总受众 ID 集合（作者本人 + 全部好友）
        val authorFriendProfile = state.loadFriendProfile(authorPlayerId, authorUsername)
        val recipientPlayerIdSet = LinkedHashSet<Long>()
        recipientPlayerIdSet.add(authorPlayerId)
        for (friendEntry in authorFriendProfile.playerId2FriendEntryMap.values) {
            recipientPlayerIdSet.add(friendEntry.friendPlayerId)
        }

        // 2. 筛选当前在线的受众玩家并批量推送朋友圈变更消息
        val recipientOnlinePlayers = recipientPlayerIdSet.mapNotNull { state.playerId2OnlinePlayerMap[it] }
        state.broadcastToPlayers(recipientOnlinePlayers, MsgId.MsgMomentPush, momentPush)
    }
}
