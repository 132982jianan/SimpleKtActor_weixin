package chat.common.db

import chat.proto.MomentComment
import kotlinx.serialization.Serializable

/*
 功能：持久化朋友圈评论子条目。
 */
@Serializable
data class DbMomentComment(
    // 评论唯一 ID
    val commentId: String = "",
    // 评论人玩家 ID
    val playerId: Long = 0L,
    // 评论人用户名
    val username: String = "",
    // 评论正文内容
    val content: String = "",
    // 评论发布时间戳（毫秒）
    val createdAt: Long = 0L,
) {
    /*
     功能：将持久化评论子条目转换为客户端协议结构 MomentComment。
     */
    fun toProto(): MomentComment {
        return MomentComment.newBuilder()
            .setCommentId(commentId)
            .setPlayerId(playerId)
            .setUsername(username)
            .setContent(content)
            .setCreatedAt(createdAt)
            .build()
    }
}
