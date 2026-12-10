package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.SessionKey
import chat.common.db.DbFriendApply
import chat.common.db.DbFriendEntry
import chat.common.db.DbFriendProfile
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.service.IService
import chat.proto.ErrorCode
import chat.proto.FriendApplyItem
import chat.proto.FriendApplyResp
import chat.proto.FriendDataResp
import chat.proto.FriendDeleteResp
import chat.proto.FriendGroupCreateResp
import chat.proto.FriendGroupDeleteResp
import chat.proto.FriendGroupRenameResp
import chat.proto.FriendHandleApplyResp
import chat.proto.FriendItem
import chat.proto.FriendMoveGroupResp
import chat.proto.FriendSyncPush
import chat.proto.MsgId
import chat.rpc.proto.CenterFriendApplyAnswer
import chat.rpc.proto.CenterFriendApplyAsk
import chat.rpc.proto.CenterFriendDataAnswer
import chat.rpc.proto.CenterFriendDataAsk
import chat.rpc.proto.CenterFriendDeleteAnswer
import chat.rpc.proto.CenterFriendDeleteAsk
import chat.rpc.proto.CenterFriendGroupCreateAnswer
import chat.rpc.proto.CenterFriendGroupCreateAsk
import chat.rpc.proto.CenterFriendGroupDeleteAnswer
import chat.rpc.proto.CenterFriendGroupDeleteAsk
import chat.rpc.proto.CenterFriendGroupRenameAnswer
import chat.rpc.proto.CenterFriendGroupRenameAsk
import chat.rpc.proto.CenterFriendHandleApplyAnswer
import chat.rpc.proto.CenterFriendHandleApplyAsk
import chat.rpc.proto.CenterFriendMoveGroupAnswer
import chat.rpc.proto.CenterFriendMoveGroupAsk

/**
 * Center 好友关系、好友申请与好友分组管理器（由 CenterService 对外暴露）。
 */
object CenterFriendManager : IService {

    suspend fun handleFriendData(state: CenterActorState, ask: CenterFriendDataAsk): CenterFriendDataAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendDataAnswer.newBuilder()
                .setResponse(FriendDataResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val profile = state.loadFriendProfile(user.playerId, user.username)
        val sync = buildSyncPush(state, profile, "")
        return CenterFriendDataAnswer.newBuilder()
            .setResponse(
                FriendDataResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .addAllGroups(sync.groupsList)
                    .addAllFriends(sync.friendsList)
                    .addAllIncomingApplies(sync.incomingAppliesList)
                    .addAllOutgoingApplies(sync.outgoingAppliesList),
            )
            .build()
    }

    suspend fun handleFriendApply(state: CenterActorState, ask: CenterFriendApplyAsk): CenterFriendApplyAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val targetName = ask.request.targetUsername.trim()
        val reqTargetPlayerId = ask.request.targetPlayerId
        if (reqTargetPlayerId <= 0L && targetName.isEmpty()) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("请指定对方玩家 ID 或用户名"))
                .build()
        }

        val resolved = when {
            reqTargetPlayerId > 0L -> state.resolvePlayerById(reqTargetPlayerId)
                ?: targetName.takeIf { it.isNotEmpty() }?.let { state.resolvePlayerByName(it) }
            else -> state.resolvePlayerByName(targetName)
        } ?: return CenterFriendApplyAnswer.newBuilder()
            .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrFriendNotFound).setMessage("目标玩家不存在"))
            .build()

        val (targetPlayerId, targetUsername) = resolved
        if (targetPlayerId == user.playerId) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrFriendCannotSelf).setMessage("不能添加自己为好友"))
                .build()
        }

        val defaultGroup = GlobalConfigModule.global.defaultFriendGroupName
        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        if (myProfile.friends.containsKey(targetPlayerId.toString())) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrFriendAlready).setMessage("「$targetUsername」已经是您的好友"))
                .build()
        }

        val chosenGroup = ask.request.groupName.trim().let { candidate ->
            if (candidate.isNotEmpty() && myProfile.groups.contains(candidate)) candidate else defaultGroup
        }
        val remark = ask.request.remark.trim().take(100)
        val apply = DbFriendApply(
            fromPlayerId = user.playerId,
            fromUsername = user.username,
            toPlayerId = targetPlayerId,
            toUsername = targetUsername,
            remark = remark.ifEmpty { "你好，我是 ${user.username}" },
            fromGroupName = chosenGroup,
            createdAt = System.currentTimeMillis(),
        )

        val targetProfile = state.loadFriendProfile(targetPlayerId, targetUsername)
        val updatedMyProfile = myProfile.copy(
            outgoingApplies = myProfile.outgoingApplies.filterNot { it.toPlayerId == targetPlayerId } + apply,
        )
        val updatedTargetProfile = targetProfile.copy(
            incomingApplies = targetProfile.incomingApplies.filterNot { it.fromPlayerId == user.playerId } + apply,
        )
        state.saveFriendProfile(updatedMyProfile)
        state.saveFriendProfile(updatedTargetProfile)

        pushProfile(state, updatedMyProfile, "已向「$targetUsername」发送好友申请")
        pushProfile(state, updatedTargetProfile, "「${user.username}」请求添加您为好友")

        return CenterFriendApplyAnswer.newBuilder()
            .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("好友申请已发送"))
            .build()
    }

    suspend fun handleFriendHandleApply(
        state: CenterActorState,
        ask: CenterFriendHandleApplyAsk,
    ): CenterFriendHandleApplyAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        val fromPlayerId = ask.request.fromPlayerId
        val apply = myProfile.incomingApplies.firstOrNull { it.fromPlayerId == fromPlayerId }
            ?: return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrFriendApplyNotFound).setMessage("好友申请不存在或已处理"))
                .build()

        val senderProfile = state.loadFriendProfile(apply.fromPlayerId, apply.fromUsername)
        val defaultGroup = GlobalConfigModule.global.defaultFriendGroupName
        val myGroup = ask.request.groupName.trim().let { candidate ->
            if (candidate.isNotEmpty() && myProfile.groups.contains(candidate)) candidate else defaultGroup
        }
        val senderGroup = if (senderProfile.groups.contains(apply.fromGroupName)) apply.fromGroupName else defaultGroup

        val myRemainingIncoming = myProfile.incomingApplies.filterNot { it.fromPlayerId == apply.fromPlayerId }
        val senderRemainingOutgoing = senderProfile.outgoingApplies.filterNot { it.toPlayerId == user.playerId }

        if (ask.request.accept) {
            val now = System.currentTimeMillis()
            val myFriends = myProfile.friends.toMutableMap()
            myFriends[apply.fromPlayerId.toString()] = DbFriendEntry(
                friendPlayerId = apply.fromPlayerId,
                friendUsername = apply.fromUsername,
                groupName = myGroup,
                addedAt = now,
            )
            val senderFriends = senderProfile.friends.toMutableMap()
            senderFriends[user.playerId.toString()] = DbFriendEntry(
                friendPlayerId = user.playerId,
                friendUsername = user.username,
                groupName = senderGroup,
                addedAt = now,
            )
            val updatedMy = myProfile.copy(
                friends = myFriends,
                incomingApplies = myRemainingIncoming,
                outgoingApplies = myProfile.outgoingApplies.filterNot { it.toPlayerId == apply.fromPlayerId },
            )
            val updatedSender = senderProfile.copy(
                friends = senderFriends,
                outgoingApplies = senderRemainingOutgoing,
                incomingApplies = senderProfile.incomingApplies.filterNot { it.fromPlayerId == user.playerId },
            )
            state.saveFriendProfile(updatedMy)
            state.saveFriendProfile(updatedSender)

            pushProfile(state, updatedMy, "已同意「${apply.fromUsername}」的好友申请")
            pushProfile(state, updatedSender, "「${user.username}」已同意您的好友申请")

            return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已添加「${apply.fromUsername}」为好友"))
                .build()
        } else {
            val updatedMy = myProfile.copy(incomingApplies = myRemainingIncoming)
            val updatedSender = senderProfile.copy(outgoingApplies = senderRemainingOutgoing)
            state.saveFriendProfile(updatedMy)
            state.saveFriendProfile(updatedSender)

            pushProfile(state, updatedMy, "已拒绝「${apply.fromUsername}」的好友申请")
            pushProfile(state, updatedSender, "「${user.username}」拒绝了您的好友申请")

            return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已拒绝该好友申请"))
                .build()
        }
    }

    suspend fun handleFriendDelete(state: CenterActorState, ask: CenterFriendDeleteAsk): CenterFriendDeleteAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendDeleteAnswer.newBuilder()
                .setResponse(FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val targetId = ask.request.targetPlayerId
        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        val existingEntry = myProfile.friends[targetId.toString()]
            ?: return CenterFriendDeleteAnswer.newBuilder()
                .setResponse(FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrFriendNotFound).setMessage("对方不在您的好友列表中"))
                .build()

        val updatedMy = myProfile.copy(friends = myProfile.friends - targetId.toString())
        val targetProfile = state.loadFriendProfile(targetId, existingEntry.friendUsername)
        val updatedTarget = targetProfile.copy(friends = targetProfile.friends - user.playerId.toString())
        state.saveFriendProfile(updatedMy)
        state.saveFriendProfile(updatedTarget)

        pushProfile(state, updatedMy, "已删除好友「${existingEntry.friendUsername}」")
        pushProfile(state, updatedTarget, "")

        return CenterFriendDeleteAnswer.newBuilder()
            .setResponse(FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已删除好友"))
            .build()
    }

    suspend fun handleFriendGroupCreate(
        state: CenterActorState,
        ask: CenterFriendGroupCreateAsk,
    ): CenterFriendGroupCreateAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendGroupCreateAnswer.newBuilder()
                .setResponse(FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val groupName = ask.request.groupName.trim()
        if (groupName.isEmpty() || groupName.length > cfg.maxFriendGroupNameLen) {
            return CenterFriendGroupCreateAnswer.newBuilder()
                .setResponse(
                    FriendGroupCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("分组名不能为空且不能超过 ${cfg.maxFriendGroupNameLen} 个字符"),
                )
                .build()
        }

        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        if (myProfile.groups.contains(groupName)) {
            return CenterFriendGroupCreateAnswer.newBuilder()
                .setResponse(FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrFriendGroupExists).setMessage("分组「$groupName」已存在"))
                .build()
        }

        val updated = myProfile.copy(groups = myProfile.groups + groupName)
        state.saveFriendProfile(updated)
        pushProfile(state, updated, "")

        return CenterFriendGroupCreateAnswer.newBuilder()
            .setResponse(FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("分组创建成功"))
            .build()
    }

    suspend fun handleFriendGroupRename(
        state: CenterActorState,
        ask: CenterFriendGroupRenameAsk,
    ): CenterFriendGroupRenameAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val oldName = ask.request.oldName.trim()
        val newName = ask.request.newName.trim()
        if (oldName == cfg.defaultFriendGroupName) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(
                    FriendGroupRenameResp.newBuilder()
                        .setCode(ErrorCode.ErrFriendGroupCannotDeleteDefault)
                        .setMessage("默认分组「${cfg.defaultFriendGroupName}」不能重命名"),
                )
                .build()
        }
        if (newName.isEmpty() || newName.length > cfg.maxFriendGroupNameLen) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(
                    FriendGroupRenameResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("新分组名不能为空且不能超过 ${cfg.maxFriendGroupNameLen} 个字符"),
                )
                .build()
        }

        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        if (!myProfile.groups.contains(oldName)) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("原分组不存在"))
                .build()
        }
        if (myProfile.groups.contains(newName)) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrFriendGroupExists).setMessage("分组「$newName」已存在"))
                .build()
        }

        val newGroups = myProfile.groups.map { if (it == oldName) newName else it }
        val newFriends = myProfile.friends.mapValues { (_, entry) ->
            if (entry.groupName == oldName) entry.copy(groupName = newName) else entry
        }
        val updated = myProfile.copy(groups = newGroups, friends = newFriends)
        state.saveFriendProfile(updated)
        pushProfile(state, updated, "")

        return CenterFriendGroupRenameAnswer.newBuilder()
            .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("分组已重命名"))
            .build()
    }

    suspend fun handleFriendGroupDelete(
        state: CenterActorState,
        ask: CenterFriendGroupDeleteAsk,
    ): CenterFriendGroupDeleteAnswer {
        val cfg = GlobalConfigModule.global
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendGroupDeleteAnswer.newBuilder()
                .setResponse(FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val groupName = ask.request.groupName.trim()
        if (groupName == cfg.defaultFriendGroupName) {
            return CenterFriendGroupDeleteAnswer.newBuilder()
                .setResponse(
                    FriendGroupDeleteResp.newBuilder()
                        .setCode(ErrorCode.ErrFriendGroupCannotDeleteDefault)
                        .setMessage("默认分组「${cfg.defaultFriendGroupName}」不能删除"),
                )
                .build()
        }

        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        if (!myProfile.groups.contains(groupName)) {
            return CenterFriendGroupDeleteAnswer.newBuilder()
                .setResponse(FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("分组不存在"))
                .build()
        }

        val newGroups = myProfile.groups.filterNot { it == groupName }
        val newFriends = myProfile.friends.mapValues { (_, entry) ->
            if (entry.groupName == groupName) entry.copy(groupName = cfg.defaultFriendGroupName) else entry
        }
        val updated = myProfile.copy(groups = newGroups, friends = newFriends)
        state.saveFriendProfile(updated)
        pushProfile(state, updated, "")

        return CenterFriendGroupDeleteAnswer.newBuilder()
            .setResponse(FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("分组已删除，组内好友已移回默认分组"))
            .build()
    }

    suspend fun handleFriendMoveGroup(
        state: CenterActorState,
        ask: CenterFriendMoveGroupAsk,
    ): CenterFriendMoveGroupAnswer {
        val user = state.sessionIndex[SessionKey(ask.gameId, ask.sessionId)]
            ?: return CenterFriendMoveGroupAnswer.newBuilder()
                .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()

        val targetGroupName = ask.request.targetGroupName.trim()
        val myProfile = state.loadFriendProfile(user.playerId, user.username)
        val key = ask.request.targetPlayerId.toString()
        val existing = myProfile.friends[key]
            ?: return CenterFriendMoveGroupAnswer.newBuilder()
                .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrFriendNotFound).setMessage("对方不是您的好友"))
                .build()

        if (!myProfile.groups.contains(targetGroupName)) {
            return CenterFriendMoveGroupAnswer.newBuilder()
                .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("目标分组不存在"))
                .build()
        }

        val newFriends = myProfile.friends.toMutableMap()
        newFriends[key] = existing.copy(groupName = targetGroupName)
        val updated = myProfile.copy(friends = newFriends)
        state.saveFriendProfile(updated)
        pushProfile(state, updated, "")

        return CenterFriendMoveGroupAnswer.newBuilder()
            .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已移动至分组「$targetGroupName」"))
            .build()
    }

    private fun pushProfile(state: CenterActorState, profile: DbFriendProfile, notice: String) {
        val online = state.onlineUsersById[profile._id] ?: return
        state.broadcastToUsers(listOf(online), MsgId.MsgFriendSyncPush, buildSyncPush(state, profile, notice))
    }

    private fun buildSyncPush(state: CenterActorState, profile: DbFriendProfile, notice: String): FriendSyncPush {
        val friendItems = profile.friends.values
            .sortedBy { it.addedAt }
            .map { entry ->
                val onlineUser = state.onlineUsersById[entry.friendPlayerId]
                FriendItem.newBuilder()
                    .setPlayerId(entry.friendPlayerId)
                    .setUsername(onlineUser?.username ?: entry.friendUsername)
                    .setGroupName(entry.groupName)
                    .setOnline(onlineUser != null)
                    .setGameId(onlineUser?.gameId.orEmpty())
                    .setAddedAt(entry.addedAt)
                    .build()
            }
        val incoming = profile.incomingApplies.sortedByDescending { it.createdAt }.map { it.toProto() }
        val outgoing = profile.outgoingApplies.sortedByDescending { it.createdAt }.map { it.toProto() }
        return FriendSyncPush.newBuilder()
            .addAllGroups(profile.groups)
            .addAllFriends(friendItems)
            .addAllIncomingApplies(incoming)
            .addAllOutgoingApplies(outgoing)
            .setNotice(notice)
            .build()
    }

    private fun DbFriendApply.toProto(): FriendApplyItem =
        FriendApplyItem.newBuilder()
            .setFromPlayerId(fromPlayerId)
            .setFromUsername(fromUsername)
            .setToPlayerId(toPlayerId)
            .setToUsername(toUsername)
            .setRemark(remark)
            .setCreatedAt(createdAt)
            .build()
}
