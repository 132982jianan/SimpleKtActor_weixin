package chat.common.db

import chat.common.mongo.DbDocument
import chat.proto.MomentPost
import kotlinx.serialization.Serializable

/*
 功能：好友朋友圈纯文字动态持久化文档（集合名：MomentPost）。
 */
@Serializable
data class DbMomentPost(
    // 动态唯一 ID
    override val _id: Long,
    // 发布者玩家 ID
    val authorPlayerId: Long = 0L,
    // 发布者用户名
    val authorUsername: String = "",
    // 动态正文内容
    val content: String = "",
    // 动态发布时间戳（毫秒）
    val createdAt: Long = 0L,
    // 点赞该动态的用户名列表
    val likedUsernames: List<String> = emptyList(),
    // 点赞该动态的玩家 ID 列表
    val likedPlayerIds: List<Long> = emptyList(),
    // 该动态下的文字评论列表
    val comments: List<DbMomentComment> = emptyList(),
) : DbDocument<Long> {
    /*
     功能：将持久化动态文档转换为客户端协议结构 MomentPost。
     */
    fun toProto(): MomentPost {
        return MomentPost.newBuilder()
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
}
