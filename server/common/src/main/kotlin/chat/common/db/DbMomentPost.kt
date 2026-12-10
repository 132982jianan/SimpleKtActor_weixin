package chat.common.db

import chat.common.mongo.DbDocument
import chat.proto.MomentPost
import kotlinx.serialization.Serializable

/**
 * 好友朋友圈纯文字动态持久化文档（集合名：MomentPost）。
 */
@Serializable
data class DbMomentPost(
    override val _id: Long,
    val authorPlayerId: Long,
    val authorUsername: String,
    val content: String,
    val createdAt: Long,
    val likedUsernames: List<String> = emptyList(),
    val likedPlayerIds: List<Long> = emptyList(),
    val comments: List<DbMomentComment> = emptyList(),
) : DbDocument<Long> {
    fun toProto(): MomentPost =
        MomentPost.newBuilder()
            .setPostId(_id)
            .setAuthorPlayerId(authorPlayerId)
            .setAuthorUsername(authorUsername)
            .setContent(content)
            .setCreatedAt(createdAt)
            .addAllLikedUsernames(likedUsernames)
            .addAllLikedPlayerIds(likedPlayerIds)
            .addAllComments(comments.map { it.toProto() })
            .build()
}
