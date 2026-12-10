package chat.center.modules.center.manager

import chat.center.modules.center.model.CenterActorState
import chat.center.modules.center.model.SessionKey
import chat.common.constant.ChatConstants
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

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）加载并返回玩家的好友列表、分组列表与待审批申请。
     */
    suspend fun handleFriendData(state: CenterActorState, ask: CenterFriendDataAsk): CenterFriendDataAnswer {
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendDataAnswer.newBuilder()
                .setResponse(FriendDataResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val friendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        val friendSyncPush = buildSyncPush(state, friendProfile, "")
        return CenterFriendDataAnswer.newBuilder()
            .setResponse(
                FriendDataResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .addAllGroups(friendSyncPush.groupsList)
                    .addAllFriends(friendSyncPush.friendsList)
                    .addAllIncomingApplies(friendSyncPush.incomingAppliesList)
                    .addAllOutgoingApplies(friendSyncPush.outgoingAppliesList),
            )
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）发起好友申请，落库并向双方在线客户端推送最新申请状态。
     */
    suspend fun handleFriendApply(state: CenterActorState, ask: CenterFriendApplyAsk): CenterFriendApplyAnswer {
        // 1. 校验申请人登录态与请求参数（目标 ID 或用户名至少填一项）
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val targetName = ask.request.targetUsername.trim()
        val reqTargetPlayerId = ask.request.targetPlayerId
        if (reqTargetPlayerId <= 0L && targetName.isEmpty()) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("请指定对方玩家 ID 或用户名"))
                .build()
        }

        // 2. 解析目标玩家身份，并校验非本人且尚未互为好友
        var resolvedTarget: Pair<Long, String>? = null
        if (reqTargetPlayerId > 0L) {
            resolvedTarget = state.resolvePlayerById(reqTargetPlayerId)
            if (resolvedTarget == null && targetName.isNotEmpty()) {
                resolvedTarget = state.resolvePlayerByName(targetName)
            }
        } else {
            resolvedTarget = state.resolvePlayerByName(targetName)
        }
        if (resolvedTarget == null) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrFriendNotFound).setMessage("目标玩家不存在"))
                .build()
        }

        val (targetPlayerId, targetUsername) = resolvedTarget
        if (targetPlayerId == onlinePlayer.playerId) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrFriendCannotSelf).setMessage("不能添加自己为好友"))
                .build()
        }

        val defaultGroup = GlobalConfigModule.global.defaultFriendGroupName
        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        if (myFriendProfile.playerId2FriendEntryMap.containsKey(targetPlayerId)) {
            return CenterFriendApplyAnswer.newBuilder()
                .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrFriendAlready).setMessage("「$targetUsername」已经是您的好友"))
                .build()
        }

        // 3. 确定申请人预设分组与备注文本，构造好友申请记录
        val candidateGroup = ask.request.groupName.trim()
        val chosenGroup = if (candidateGroup.isNotEmpty() && myFriendProfile.groups.contains(candidateGroup)) {
            candidateGroup
        } else {
            defaultGroup
        }
        val remark = ask.request.remark.trim().take(ChatConstants.MAX_FRIEND_APPLY_REMARK_LEN)
        val friendApply = DbFriendApply(
            fromPlayerId = onlinePlayer.playerId,
            fromUsername = onlinePlayer.username,
            toPlayerId = targetPlayerId,
            toUsername = targetUsername,
            remark = remark.ifEmpty { "你好，我是 ${onlinePlayer.username}" },
            fromGroupName = chosenGroup,
            createdAt = System.currentTimeMillis(),
        )

        // 4. 双向去重写入申请双方档案并持久化至 MongoDB，实时推送最新申请状态
        val targetFriendProfile = state.loadFriendProfile(targetPlayerId, targetUsername)
        val updatedMyFriendProfile = myFriendProfile.copy(
            outgoingApplies = myFriendProfile.outgoingApplies.filterNot { it.toPlayerId == targetPlayerId } + friendApply,
        )
        val updatedTargetFriendProfile = targetFriendProfile.copy(
            incomingApplies = targetFriendProfile.incomingApplies.filterNot { it.fromPlayerId == onlinePlayer.playerId } + friendApply,
        )
        state.saveFriendProfile(updatedMyFriendProfile)
        state.saveFriendProfile(updatedTargetFriendProfile)

        pushProfile(state, updatedMyFriendProfile, "已向「$targetUsername」发送好友申请")
        pushProfile(state, updatedTargetFriendProfile, "「${onlinePlayer.username}」请求添加您为好友")

        return CenterFriendApplyAnswer.newBuilder()
            .setResponse(FriendApplyResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("好友申请已发送"))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）审批收到的好友申请（同意时双向建立好友关系并归入各自选定分组，拒绝时移除申请）。
     */
    suspend fun handleFriendHandleApply(
        state: CenterActorState,
        ask: CenterFriendHandleApplyAsk,
    ): CenterFriendHandleApplyAnswer {
        // 1. 校验审批人登录态并定位待审批的入站好友申请记录
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        val fromPlayerId = ask.request.fromPlayerId
        val friendApply = myFriendProfile.incomingApplies.firstOrNull { it.fromPlayerId == fromPlayerId }
        if (friendApply == null) {
            return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrFriendApplyNotFound).setMessage("好友申请不存在或已处理"))
                .build()
        }

        // 2. 加载申请人档案，解析双方归属分组并计算待移除的申请列表
        val senderFriendProfile = state.loadFriendProfile(friendApply.fromPlayerId, friendApply.fromUsername)
        val defaultGroup = GlobalConfigModule.global.defaultFriendGroupName
        val candidateGroup = ask.request.groupName.trim()
        val myGroup = if (candidateGroup.isNotEmpty() && myFriendProfile.groups.contains(candidateGroup)) {
            candidateGroup
        } else {
            defaultGroup
        }
        val senderGroup = if (senderFriendProfile.groups.contains(friendApply.fromGroupName)) {
            friendApply.fromGroupName
        } else {
            defaultGroup
        }

        val myRemainingIncoming = myFriendProfile.incomingApplies.filterNot { it.fromPlayerId == friendApply.fromPlayerId }
        val senderRemainingOutgoing = senderFriendProfile.outgoingApplies.filterNot { it.toPlayerId == onlinePlayer.playerId }

        // 3. 按审批结果执行双向加好友或拒绝清理，持久化落库并向双方推送同步通知
        if (ask.request.accept) {
            val now = System.currentTimeMillis()
            val playerId2MyFriendEntryMap = myFriendProfile.playerId2FriendEntryMap.toMutableMap()
            playerId2MyFriendEntryMap[friendApply.fromPlayerId] = DbFriendEntry(
                friendPlayerId = friendApply.fromPlayerId,
                friendUsername = friendApply.fromUsername,
                groupName = myGroup,
                addedAt = now,
            )
            val playerId2SenderFriendEntryMap = senderFriendProfile.playerId2FriendEntryMap.toMutableMap()
            playerId2SenderFriendEntryMap[onlinePlayer.playerId] = DbFriendEntry(
                friendPlayerId = onlinePlayer.playerId,
                friendUsername = onlinePlayer.username,
                groupName = senderGroup,
                addedAt = now,
            )
            val updatedMyFriendProfile = myFriendProfile.copy(
                playerId2FriendEntryMap = playerId2MyFriendEntryMap,
                incomingApplies = myRemainingIncoming,
                outgoingApplies = myFriendProfile.outgoingApplies.filterNot { it.toPlayerId == friendApply.fromPlayerId },
            )
            val updatedSenderFriendProfile = senderFriendProfile.copy(
                playerId2FriendEntryMap = playerId2SenderFriendEntryMap,
                outgoingApplies = senderRemainingOutgoing,
                incomingApplies = senderFriendProfile.incomingApplies.filterNot { it.fromPlayerId == onlinePlayer.playerId },
            )
            state.saveFriendProfile(updatedMyFriendProfile)
            state.saveFriendProfile(updatedSenderFriendProfile)

            pushProfile(state, updatedMyFriendProfile, "已同意「${friendApply.fromUsername}」的好友申请")
            pushProfile(state, updatedSenderFriendProfile, "「${onlinePlayer.username}」已同意您的好友申请")

            return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已添加「${friendApply.fromUsername}」为好友"))
                .build()
        } else {
            val updatedMyFriendProfile = myFriendProfile.copy(incomingApplies = myRemainingIncoming)
            val updatedSenderFriendProfile = senderFriendProfile.copy(outgoingApplies = senderRemainingOutgoing)
            state.saveFriendProfile(updatedMyFriendProfile)
            state.saveFriendProfile(updatedSenderFriendProfile)

            pushProfile(state, updatedMyFriendProfile, "已拒绝「${friendApply.fromUsername}」的好友申请")
            pushProfile(state, updatedSenderFriendProfile, "「${onlinePlayer.username}」拒绝了您的好友申请")

            return CenterFriendHandleApplyAnswer.newBuilder()
                .setResponse(FriendHandleApplyResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已拒绝该好友申请"))
                .build()
        }
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）双向解除好友关系并同步推送双方客户端。
     */
    suspend fun handleFriendDelete(state: CenterActorState, ask: CenterFriendDeleteAsk): CenterFriendDeleteAnswer {
        // 1. 校验登录态并确认目标玩家确实在当前玩家的好友列表中
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendDeleteAnswer.newBuilder()
                .setResponse(FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val targetPlayerId = ask.request.targetPlayerId
        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        val existingFriendEntry = myFriendProfile.playerId2FriendEntryMap[targetPlayerId]
        if (existingFriendEntry == null) {
            return CenterFriendDeleteAnswer.newBuilder()
                .setResponse(FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrFriendNotFound).setMessage("对方不在您的好友列表中"))
                .build()
        }

        // 2. 双向从双方好友档案中移除关系并持久化至 MongoDB
        val updatedMyFriendProfile = myFriendProfile.copy(playerId2FriendEntryMap = myFriendProfile.playerId2FriendEntryMap - targetPlayerId)
        val targetFriendProfile = state.loadFriendProfile(targetPlayerId, existingFriendEntry.friendUsername)
        val updatedTargetFriendProfile = targetFriendProfile.copy(playerId2FriendEntryMap = targetFriendProfile.playerId2FriendEntryMap - onlinePlayer.playerId)
        state.saveFriendProfile(updatedMyFriendProfile)
        state.saveFriendProfile(updatedTargetFriendProfile)

        // 3. 向双方在线客户端推送最新好友数据并返回结果
        pushProfile(state, updatedMyFriendProfile, "已删除好友「${existingFriendEntry.friendUsername}」")
        pushProfile(state, updatedTargetFriendProfile, "")

        return CenterFriendDeleteAnswer.newBuilder()
            .setResponse(FriendDeleteResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已删除好友"))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）新建自定义好友分组并持久化同步。
     */
    suspend fun handleFriendGroupCreate(
        state: CenterActorState,
        ask: CenterFriendGroupCreateAsk,
    ): CenterFriendGroupCreateAnswer {
        // 1. 校验登录态、分组名长度限制以及分组重名约束
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendGroupCreateAnswer.newBuilder()
                .setResponse(FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val groupName = ask.request.groupName.trim()
        if (groupName.isEmpty() || groupName.length > globalConfig.maxFriendGroupNameLen) {
            return CenterFriendGroupCreateAnswer.newBuilder()
                .setResponse(
                    FriendGroupCreateResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("分组名不能为空且不能超过 ${globalConfig.maxFriendGroupNameLen} 个字符"),
                )
                .build()
        }

        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        if (myFriendProfile.groups.contains(groupName)) {
            return CenterFriendGroupCreateAnswer.newBuilder()
                .setResponse(FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrFriendGroupExists).setMessage("分组「$groupName」已存在"))
                .build()
        }

        // 2. 追加新分组到档案并持久化，推送最新好友分组列表给客户端
        val updatedFriendProfile = myFriendProfile.copy(groups = myFriendProfile.groups + groupName)
        state.saveFriendProfile(updatedFriendProfile)
        pushProfile(state, updatedFriendProfile, "")

        return CenterFriendGroupCreateAnswer.newBuilder()
            .setResponse(FriendGroupCreateResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("分组创建成功"))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）重命名自定义好友分组，并同步迁移该分组下全部好友的分组标签。
     */
    suspend fun handleFriendGroupRename(
        state: CenterActorState,
        ask: CenterFriendGroupRenameAsk,
    ): CenterFriendGroupRenameAnswer {
        // 1. 校验登录态、禁止重命名默认分组、新名称长度以及原分组存在与新分组不冲突
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val oldName = ask.request.oldName.trim()
        val newName = ask.request.newName.trim()
        if (oldName == globalConfig.defaultFriendGroupName) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(
                    FriendGroupRenameResp.newBuilder()
                        .setCode(ErrorCode.ErrFriendGroupCannotDeleteDefault)
                        .setMessage("默认分组「${globalConfig.defaultFriendGroupName}」不能重命名"),
                )
                .build()
        }
        if (newName.isEmpty() || newName.length > globalConfig.maxFriendGroupNameLen) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(
                    FriendGroupRenameResp.newBuilder()
                        .setCode(ErrorCode.ErrInvalidParam)
                        .setMessage("新分组名不能为空且不能超过 ${globalConfig.maxFriendGroupNameLen} 个字符"),
                )
                .build()
        }

        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        if (!myFriendProfile.groups.contains(oldName)) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("原分组不存在"))
                .build()
        }
        if (myFriendProfile.groups.contains(newName)) {
            return CenterFriendGroupRenameAnswer.newBuilder()
                .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrFriendGroupExists).setMessage("分组「$newName」已存在"))
                .build()
        }

        // 2. 替换分组列表名称并同步更新归属该分组的全部好友标签，落库后推送同步
        val newGroups = myFriendProfile.groups.map {
            if (it == oldName) {
                newName
            } else {
                it
            }
        }
        val updatedPlayerId2FriendEntryMap = myFriendProfile.playerId2FriendEntryMap.mapValues { (_, friendEntry) ->
            if (friendEntry.groupName == oldName) {
                friendEntry.copy(groupName = newName)
            } else {
                friendEntry
            }
        }
        val updatedFriendProfile = myFriendProfile.copy(groups = newGroups, playerId2FriendEntryMap = updatedPlayerId2FriendEntryMap)
        state.saveFriendProfile(updatedFriendProfile)
        pushProfile(state, updatedFriendProfile, "")

        return CenterFriendGroupRenameAnswer.newBuilder()
            .setResponse(FriendGroupRenameResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("分组已重命名"))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）删除自定义好友分组，组内好友自动移回默认分组。
     */
    suspend fun handleFriendGroupDelete(
        state: CenterActorState,
        ask: CenterFriendGroupDeleteAsk,
    ): CenterFriendGroupDeleteAnswer {
        // 1. 校验登录态、禁止删除默认分组及目标分组存在性
        val globalConfig = GlobalConfigModule.global
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendGroupDeleteAnswer.newBuilder()
                .setResponse(FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val groupName = ask.request.groupName.trim()
        if (groupName == globalConfig.defaultFriendGroupName) {
            return CenterFriendGroupDeleteAnswer.newBuilder()
                .setResponse(
                    FriendGroupDeleteResp.newBuilder()
                        .setCode(ErrorCode.ErrFriendGroupCannotDeleteDefault)
                        .setMessage("默认分组「${globalConfig.defaultFriendGroupName}」不能删除"),
                )
                .build()
        }

        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        if (!myFriendProfile.groups.contains(groupName)) {
            return CenterFriendGroupDeleteAnswer.newBuilder()
                .setResponse(FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("分组不存在"))
                .build()
        }

        // 2. 移除目标分组并将原组内好友归入默认分组，落库后推送最新档案
        val newGroups = myFriendProfile.groups.filterNot { it == groupName }
        val updatedPlayerId2FriendEntryMap = myFriendProfile.playerId2FriendEntryMap.mapValues { (_, friendEntry) ->
            if (friendEntry.groupName == groupName) {
                friendEntry.copy(groupName = globalConfig.defaultFriendGroupName)
            } else {
                friendEntry
            }
        }
        val updatedFriendProfile = myFriendProfile.copy(groups = newGroups, playerId2FriendEntryMap = updatedPlayerId2FriendEntryMap)
        state.saveFriendProfile(updatedFriendProfile)
        pushProfile(state, updatedFriendProfile, "")

        return CenterFriendGroupDeleteAnswer.newBuilder()
            .setResponse(FriendGroupDeleteResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("分组已删除，组内好友已移回默认分组"))
            .build()
    }

    /*
     功能：（Game.PlayerActor -> Center.CenterActor）将指定好友移动至目标好友分组并持久化同步。
     */
    suspend fun handleFriendMoveGroup(
        state: CenterActorState,
        ask: CenterFriendMoveGroupAsk,
    ): CenterFriendMoveGroupAnswer {
        // 1. 校验登录态、目标好友关系及目标分组存在性
        val onlinePlayer = state.sessionKey2OnlinePlayerMap[SessionKey(ask.gameId, ask.sessionId)]
        if (onlinePlayer == null) {
            return CenterFriendMoveGroupAnswer.newBuilder()
                .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrNotLoggedIn).setMessage("请先登录"))
                .build()
        }

        val targetGroupName = ask.request.targetGroupName.trim()
        val myFriendProfile = state.loadFriendProfile(onlinePlayer.playerId, onlinePlayer.username)
        val targetPlayerId = ask.request.targetPlayerId
        val existingFriendEntry = myFriendProfile.playerId2FriendEntryMap[targetPlayerId]
        if (existingFriendEntry == null) {
            return CenterFriendMoveGroupAnswer.newBuilder()
                .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrFriendNotFound).setMessage("对方不是您的好友"))
                .build()
        }

        if (!myFriendProfile.groups.contains(targetGroupName)) {
            return CenterFriendMoveGroupAnswer.newBuilder()
                .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMessage("目标分组不存在"))
                .build()
        }

        // 2. 更新该好友的分组标签，落库持久化并向客户端推送最新好友数据
        val updatedPlayerId2FriendEntryMap = myFriendProfile.playerId2FriendEntryMap.toMutableMap()
        updatedPlayerId2FriendEntryMap[targetPlayerId] = existingFriendEntry.copy(groupName = targetGroupName)
        val updatedFriendProfile = myFriendProfile.copy(playerId2FriendEntryMap = updatedPlayerId2FriendEntryMap)
        state.saveFriendProfile(updatedFriendProfile)
        pushProfile(state, updatedFriendProfile, "")

        return CenterFriendMoveGroupAnswer.newBuilder()
            .setResponse(FriendMoveGroupResp.newBuilder().setCode(ErrorCode.ErrOk).setMessage("已移动至分组「$targetGroupName」"))
            .build()
    }

    /*
     功能：（Center.CenterActor -> Game.SessionActor）若目标玩家在线则向其推送全量好友关系同步包。
     */
    private fun pushProfile(state: CenterActorState, friendProfile: DbFriendProfile, notice: String) {
        val onlinePlayer = state.playerId2OnlinePlayerMap[friendProfile._id]
        if (onlinePlayer == null) {
            return
        }
        state.broadcastToPlayers(listOf(onlinePlayer), MsgId.MsgFriendSyncPush, buildSyncPush(state, friendProfile, notice))
    }

    /*
     功能：将持久化好友档案组装为含实时在线态的 FriendSyncPush 协议体。
     */
    private fun buildSyncPush(state: CenterActorState, friendProfile: DbFriendProfile, notice: String): FriendSyncPush {
        // 1. 按添加时间排序并结合全服在线表填充每位好友的实时在线态与所在 Game 节点
        val friendItems = friendProfile.playerId2FriendEntryMap.values
            .sortedBy { it.addedAt }
            .map { friendEntry ->
                val onlinePlayer = state.playerId2OnlinePlayerMap[friendEntry.friendPlayerId]
                FriendItem.newBuilder()
                    .setPlayerId(friendEntry.friendPlayerId)
                    .setUsername(onlinePlayer?.username ?: friendEntry.friendUsername)
                    .setGroupName(friendEntry.groupName)
                    .setOnline(onlinePlayer != null)
                    .setGameId(onlinePlayer?.gameId.orEmpty())
                    .setAddedAt(friendEntry.addedAt)
                    .build()
            }

        // 2. 按时间倒序整理入站/出站好友申请，并汇总构建 FriendSyncPush 协议包
        val incomingApplies = friendProfile.incomingApplies.sortedByDescending { it.createdAt }.map { it.toProto() }
        val outgoingApplies = friendProfile.outgoingApplies.sortedByDescending { it.createdAt }.map { it.toProto() }
        return FriendSyncPush.newBuilder()
            .addAllGroups(friendProfile.groups)
            .addAllFriends(friendItems)
            .addAllIncomingApplies(incomingApplies)
            .addAllOutgoingApplies(outgoingApplies)
            .setNotice(notice)
            .build()
    }

    /*
     功能：将数据库好友申请条目转换为客户端协议结构 FriendApplyItem。
     */
    private fun DbFriendApply.toProto(): FriendApplyItem {
        return FriendApplyItem.newBuilder()
            .setFromPlayerId(fromPlayerId)
            .setFromUsername(fromUsername)
            .setToPlayerId(toPlayerId)
            .setToUsername(toUsername)
            .setRemark(remark)
            .setCreatedAt(createdAt)
            .build()
    }
}
