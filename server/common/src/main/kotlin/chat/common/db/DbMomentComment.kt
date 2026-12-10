package chat.common.db

import chat.proto.MomentComment
import kotlinx.serialization.Serializable

@Serializable
data class DbMomentComment(
    val commentId: String,
    val userId: Long,
    val username: String,
    val content: String,
    val createdAt: Long,
) {
    fun toProto(): MomentComment =
        MomentComment.newBuilder()
            .setCommentId(commentId)
            .setUserId(userId)
            .setUsername(username)
            .setContent(content)
            .setCreatedAt(createdAt)
            .build()
}
