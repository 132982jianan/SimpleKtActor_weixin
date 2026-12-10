package chat.common.db

import chat.proto.MomentComment
import kotlinx.serialization.Serializable

@Serializable
data class DbMomentComment(
    val commentId: String,
    val playerId: Long,
    val username: String,
    val content: String,
    val createdAt: Long,
) {
    fun toProto(): MomentComment =
        MomentComment.newBuilder()
            .setCommentId(commentId)
            .setPlayerId(playerId)
            .setUsername(username)
            .setContent(content)
            .setCreatedAt(createdAt)
            .build()
}
