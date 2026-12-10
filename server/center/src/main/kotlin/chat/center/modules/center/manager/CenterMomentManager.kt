package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.OnlineUser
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

    suspend fun handleMomentFeed(state: CenterActorState, ask: CenterMomentFeedAsk): CenterMomentFeedAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterMomentFeedAnswer.newBuilder()
                .setResponse(MomentFeedResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val maxLimit = GlobalConfigModule.global.maxHistorySize
        val limit = if (ask.request.limit in 1..maxLimit) ask.request.limit else maxLimit
        val visibleAuthors = visibleAuthorIds(state, user)

        val posts = if (Db.initialized) {
            Db.dbMomentPost.findSortedLimit(
                filter = Filters.`in`("authorPlayerId", visibleAuthors),
                sort = Sorts.descending("createdAt", "_id"),
                limit = limit,
            )
        } else {
            state.momentPosts.values
                .filter { visibleAuthors.contains(it.authorPlayerId) }
                .sortedWith(compareByDescending<DbMomentPost> { it.createdAt }.thenByDescending { it._id })
                .take(limit)
        }

        return CenterMomentFeedAnswer.newBuilder()
            .setResponse(
                MomentFeedResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .addAllPosts(posts.map { it.toProto() }),
            )
            .build()
    }

    suspend fun handleMomentPublish(state: CenterActorState, ask: CenterMomentPublishAsk): CenterMomentPublishAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterMomentPublishAnswer.newBuilder()
                .setResponse(MomentPublishResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val content = ask.request.content.trim()
        if (content.isEmpty() || content.length > cfg.maxMessageLen) {
            return CenterMomentPublishAnswer.newBuilder()
                .setResponse(
                    MomentPublishResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("朋友圈文字内容不能为空且不能超过 ${cfg.maxMessageLen} 个字符"),
                )
                .build()
        }

        val post = DbMomentPost(
            _id = state.allocateMomentId(),
            authorPlayerId = user.playerId,
            authorUsername = user.username,
            content = content,
            createdAt = System.currentTimeMillis(),
        )
        savePost(state, post)

        val proto = post.toProto()
        notifyAudience(
            state = state,
            authorPlayerId = post.authorPlayerId,
            authorUsername = post.authorUsername,
            push = MomentPush.newBuilder().setPost(proto).setDeleted(false).build(),
        )

        return CenterMomentPublishAnswer.newBuilder()
            .setResponse(
                MomentPublishResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage("朋友圈发布成功")
                    .setPost(proto),
            )
            .build()
    }

    suspend fun handleMomentLike(state: CenterActorState, ask: CenterMomentLikeAsk): CenterMomentLikeAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterMomentLikeAnswer.newBuilder()
                .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val post = loadPost(state, ask.request.postId)
            ?: return CenterMomentLikeAnswer.newBuilder()
                .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("该朋友圈动态不存在"))
                .build()

        if (!canSeePost(state, user, post)) {
            return CenterMomentLikeAnswer.newBuilder()
                .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅好友可见该动态"))
                .build()
        }

        val likes = post.likedUsernames.toMutableList()
        val likeIds = post.likedPlayerIds.toMutableList()
        val existed = likeIds.remove(user.playerId) || likes.remove(user.username)
        if (existed) {
            likes.remove(user.username)
            likeIds.remove(user.playerId)
        } else {
            likes.add(user.username)
            likeIds.add(user.playerId)
        }
        val updated = post.copy(likedUsernames = likes, likedPlayerIds = likeIds)
        savePost(state, updated)

        val proto = updated.toProto()
        notifyAudience(
            state = state,
            authorPlayerId = updated.authorPlayerId,
            authorUsername = updated.authorUsername,
            push = MomentPush.newBuilder().setPost(proto).setDeleted(false).build(),
        )

        return CenterMomentLikeAnswer.newBuilder()
            .setResponse(MomentLikeResp.newBuilder().setCode(ErrorCode.ErrOk).setPost(proto))
            .build()
    }

    suspend fun handleMomentComment(state: CenterActorState, ask: CenterMomentCommentAsk): CenterMomentCommentAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterMomentCommentAnswer.newBuilder()
                .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val content = ask.request.content.trim()
        if (content.isEmpty() || content.length > cfg.maxMessageLen) {
            return CenterMomentCommentAnswer.newBuilder()
                .setResponse(
                    MomentCommentResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("评论内容不能为空且不能超过 ${cfg.maxMessageLen} 个字符"),
                )
                .build()
        }

        val post = loadPost(state, ask.request.postId)
            ?: return CenterMomentCommentAnswer.newBuilder()
                .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("该朋友圈动态不存在"))
                .build()

        if (!canSeePost(state, user, post)) {
            return CenterMomentCommentAnswer.newBuilder()
                .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("仅好友可评论该动态"))
                .build()
        }

        val comment = DbMomentComment(
            commentId = UUID.randomUUID().toString().replace("-", ""),
            playerId = user.playerId,
            username = user.username,
            content = content,
            createdAt = System.currentTimeMillis(),
        )
        val updated = post.copy(comments = post.comments + comment)
        savePost(state, updated)

        val proto = updated.toProto()
        notifyAudience(
            state = state,
            authorPlayerId = updated.authorPlayerId,
            authorUsername = updated.authorUsername,
            push = MomentPush.newBuilder().setPost(proto).setDeleted(false).build(),
        )

        return CenterMomentCommentAnswer.newBuilder()
            .setResponse(MomentCommentResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("评论成功").setPost(proto))
            .build()
    }

    suspend fun handleMomentDelete(state: CenterActorState, ask: CenterMomentDeleteAsk): CenterMomentDeleteAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterMomentDeleteAnswer.newBuilder()
                .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val post = loadPost(state, ask.request.postId)
            ?: return CenterMomentDeleteAnswer.newBuilder()
                .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("该朋友圈动态不存在"))
                .build()

        if (post.authorPlayerId != user.playerId) {
            return CenterMomentDeleteAnswer.newBuilder()
                .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrNoPermission).setMessage("只能删除自己发布的朋友圈"))
                .build()
        }

        state.momentPosts.remove(post._id)
        if (Db.initialized) {
            Db.dbMomentPost.delete(post._id)
        }

        notifyAudience(
            state = state,
            authorPlayerId = post.authorPlayerId,
            authorUsername = post.authorUsername,
            push = MomentPush.newBuilder().setDeleted(true).setDeletedPostId(post._id).build(),
        )

        return CenterMomentDeleteAnswer.newBuilder()
            .setResponse(MomentDeleteResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("动态已删除").setPostId(post._id))
            .build()
    }

    private suspend fun visibleAuthorIds(state: CenterActorState, user: OnlineUser): Set<Long> {
        val profile = state.loadFriendProfile(user.playerId, user.username)
        val ids = LinkedHashSet<Long>()
        ids.add(user.playerId)
        for (friend in profile.friends.values) {
            ids.add(friend.friendPlayerId)
        }
        return ids
    }

    private suspend fun canSeePost(state: CenterActorState, user: OnlineUser, post: DbMomentPost): Boolean =
        post.authorPlayerId == user.playerId || visibleAuthorIds(state, user).contains(post.authorPlayerId)

    private suspend fun loadPost(state: CenterActorState, postId: Long): DbMomentPost? {
        state.momentPosts[postId]?.let { return it }
        if (!Db.initialized) return null
        val fromDb = Db.dbMomentPost.findOne(postId) ?: return null
        state.momentPosts[postId] = fromDb
        return fromDb
    }

    private suspend fun savePost(state: CenterActorState, post: DbMomentPost) {
        state.momentPosts[post._id] = post
        if (Db.initialized) {
            Db.dbMomentPost.replace(post)
        }
    }

    private suspend fun notifyAudience(
        state: CenterActorState,
        authorPlayerId: Long,
        authorUsername: String,
        push: MomentPush,
    ) {
        val authorProfile = state.loadFriendProfile(authorPlayerId, authorUsername)
        val recipientIds = LinkedHashSet<Long>()
        recipientIds.add(authorPlayerId)
        for (friend in authorProfile.friends.values) {
            recipientIds.add(friend.friendPlayerId)
        }
        val targets = recipientIds.mapNotNull { state.onlineUsersById[it] }
        state.broadcastToUsers(targets, MsgId.MsgMomentPush, push)
    }
}
