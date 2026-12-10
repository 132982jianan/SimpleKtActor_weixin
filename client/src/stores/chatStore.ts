import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { ChatSocket } from '../net/chatSocket'
import {
  fetchAllocatedGame,
  fetchGameList,
  fetchPortalHealth,
  type IGameNodeItem,
  type IHealthResponse,
} from '../net/portalApi'
import { proto } from '../proto/chat_proto'

export interface PlayerItem {
  playerId: number
  username: string
  gameId: string
  online: boolean
  loginTime: number
}

export interface RoomMemberItem {
  player: PlayerItem
  role: number
}

export interface RoomItem {
  roomId: number
  roomName: string
  isLobby: boolean
  memberCount: number
  joined: boolean
  creatorPlayerId: number
  creatorName: string
  createdAt: number
  notice: string
}

export interface MessageItem {
  messageId: number
  channel: number
  messageType: number
  roomId: number
  senderPlayerId: number
  senderName: string
  targetPlayerId: number
  targetUsername: string
  content: string
  timestamp: number
}

export interface FriendItem {
  playerId: number
  username: string
  groupName: string
  online: boolean
  gameId: string
  addedAt: number
}

export interface FriendApplyItem {
  fromPlayerId: number
  fromUsername: string
  toPlayerId: number
  toUsername: string
  remark: string
  createdAt: number
}

export interface MomentCommentItem {
  commentId: string
  playerId: number
  username: string
  content: string
  createdAt: number
}

export interface MomentPostItem {
  postId: number
  authorPlayerId: number
  authorUsername: string
  content: string
  createdAt: number
  likedUsernames: string[]
  likedPlayerIds: number[]
  comments: MomentCommentItem[]
}

export type MainTab = 'messages' | 'contacts' | 'moments'

export type ActiveConversation =
  | { type: 'room'; roomId: number }
  | { type: 'private'; username: string }

function toNum(v: number | { toNumber?: () => number; toString: () => string } | null | undefined): number {
  if (v === null || v === undefined) return 0
  if (typeof v === 'number') return v
  return typeof v.toNumber === 'function' ? v.toNumber() : Number(v.toString())
}

function mapPlayer(u: proto.IPlayerBrief): PlayerItem {
  return {
    playerId: toNum(u.playerId),
    username: u.username || '',
    gameId: u.gameId || '',
    online: Boolean(u.online),
    loginTime: toNum(u.loginTime),
  }
}

function mapRoomMember(m: proto.IRoomMemberBrief): RoomMemberItem {
  return {
    player: m.player ? mapPlayer(m.player) : { playerId: 0, username: '', gameId: '', online: false, loginTime: 0 },
    role: m.role ?? proto.RoomRole.RoomRoleMember,
  }
}

function mapRoom(r: proto.IRoomBrief): RoomItem {
  return {
    roomId: toNum(r.roomId),
    roomName: r.roomName || '',
    isLobby: Boolean(r.isLobby),
    memberCount: r.memberCount ?? 0,
    joined: Boolean(r.joined),
    creatorPlayerId: toNum(r.creatorPlayerId),
    creatorName: r.creatorName || '',
    createdAt: toNum(r.createdAt),
    notice: r.notice || '',
  }
}

function mapMessage(m: proto.IChatMessage): MessageItem {
  return {
    messageId: toNum(m.messageId),
    channel: m.channel ?? 0,
    messageType: m.messageType ?? 0,
    roomId: toNum(m.roomId),
    senderPlayerId: toNum(m.senderPlayerId),
    senderName: m.senderName || '',
    targetPlayerId: toNum(m.targetPlayerId),
    targetUsername: m.targetUsername || '',
    content: m.content || '',
    timestamp: toNum(m.timestamp),
  }
}

function mapFriend(f: proto.IFriendItem): FriendItem {
  return {
    playerId: toNum(f.playerId),
    username: f.username || '',
    groupName: f.groupName || globalConfig.defaultFriendGroupName,
    online: Boolean(f.online),
    gameId: f.gameId || '',
    addedAt: toNum(f.addedAt),
  }
}

function mapApply(a: proto.IFriendApplyItem): FriendApplyItem {
  return {
    fromPlayerId: toNum(a.fromPlayerId),
    fromUsername: a.fromUsername || '',
    toPlayerId: toNum(a.toPlayerId),
    toUsername: a.toUsername || '',
    remark: a.remark || '',
    createdAt: toNum(a.createdAt),
  }
}

function mapMomentPost(p: proto.IMomentPost): MomentPostItem {
  return {
    postId: toNum(p.postId),
    authorPlayerId: toNum(p.authorPlayerId),
    authorUsername: p.authorUsername || '',
    content: p.content || '',
    createdAt: toNum(p.createdAt),
    likedUsernames: [...(p.likedUsernames || [])],
    likedPlayerIds: (p.likedPlayerIds || []).map(toNum),
    comments: (p.comments || []).map((c) => ({
      commentId: c.commentId || '',
      playerId: toNum(c.playerId),
      username: c.username || '',
      content: c.content || '',
      createdAt: toNum(c.createdAt),
    })),
  }
}

export const useChatStore = defineStore('chat', () => {
  const socket = new ChatSocket()

  // 连接与 Portal 发现状态
  const status = ref<'idle' | 'connecting' | 'logged_in'>('idle')
  const connectedGameId = ref('')
  const connectedWsUrl = ref('')
  const portalHealth = ref<IHealthResponse | null>(null)
  const discoveredGames = ref<IGameNodeItem[]>([])
  const bannerMessage = ref('')
  const bannerType = ref<'error' | 'warning' | 'info'>('info')
  const toastMessage = ref('')

  // 导航与会话状态
  const mainTab = ref<MainTab>('messages')
  const selfUser = ref<PlayerItem | null>(null)
  const rooms = ref<RoomItem[]>([])
  const onlineUsers = ref<PlayerItem[]>([])
  const roomMembers = ref<Record<number, RoomMemberItem[]>>({})
  const roomMessages = ref<Record<number, MessageItem[]>>({})
  const roomUnread = ref<Record<number, number>>({})
  const privatePeers = ref<string[]>([])
  const privateMessages = ref<Record<string, MessageItem[]>>({})
  const privateUnread = ref<Record<string, number>>({})
  const active = ref<ActiveConversation>({ type: 'room', roomId: globalConfig.lobbyRoomId })

  // 好友、分组与朋友圈状态
  const friendGroups = ref<string[]>([globalConfig.defaultFriendGroupName])
  const friends = ref<FriendItem[]>([])
  const incomingApplies = ref<FriendApplyItem[]>([])
  const outgoingApplies = ref<FriendApplyItem[]>([])
  const momentPosts = ref<MomentPostItem[]>([])

  let intentionalLogout = false
  let pendingLoginResolve: (() => void) | null = null
  let pendingLoginReject: ((err: Error) => void) | null = null
  let pendingCreateResolve: (() => void) | null = null
  let pendingCreateReject: ((err: Error) => void) | null = null
  let toastTimer: number | null = null

  function showToast(msg: string) {
    if (!msg) return
    toastMessage.value = msg
    if (toastTimer !== null) clearTimeout(toastTimer)
    toastTimer = window.setTimeout(() => {
      toastMessage.value = ''
      toastTimer = null
    }, 3200)
  }

  function setBanner(msg: string, type: 'error' | 'warning' | 'info' = 'error') {
    bannerMessage.value = msg
    bannerType.value = type
  }

  function clearBanner() {
    bannerMessage.value = ''
  }

  function resetSessionState() {
    status.value = 'idle'
    mainTab.value = 'messages'
    selfUser.value = null
    rooms.value = []
    onlineUsers.value = []
    roomMembers.value = {}
    roomMessages.value = {}
    roomUnread.value = {}
    privatePeers.value = []
    privateMessages.value = {}
    privateUnread.value = {}
    friendGroups.value = [globalConfig.defaultFriendGroupName]
    friends.value = []
    incomingApplies.value = []
    outgoingApplies.value = []
    momentPosts.value = []
    active.value = { type: 'room', roomId: globalConfig.lobbyRoomId }
  }

  function appendUniqueMessage(list: MessageItem[], msg: MessageItem): MessageItem[] {
    if (list.some((item) => item.messageId === msg.messageId && msg.messageId > 0)) {
      return list
    }
    const next = [...list, msg]
    if (next.length > globalConfig.maxHistorySize) {
      return next.slice(next.length - globalConfig.maxHistorySize)
    }
    return next
  }

  function sortRooms() {
    rooms.value = [...rooms.value].sort((a, b) => {
      if (a.isLobby !== b.isLobby) return a.isLobby ? -1 : 1
      return a.roomId - b.roomId
    })
  }

  function upsertMomentPost(post: MomentPostItem) {
    const idx = momentPosts.value.findIndex((p) => p.postId === post.postId)
    if (idx >= 0) {
      const next = [...momentPosts.value]
      next[idx] = post
      momentPosts.value = next
    } else {
      momentPosts.value = [post, ...momentPosts.value].sort(
        (a, b) => b.createdAt - a.createdAt || b.postId - a.postId,
      )
    }
  }

  function applyFriendSync(
    groups: string[] | null | undefined,
    friendList: proto.IFriendItem[] | null | undefined,
    incoming: proto.IFriendApplyItem[] | null | undefined,
    outgoing: proto.IFriendApplyItem[] | null | undefined,
    notice?: string | null,
  ) {
    const g = groups && groups.length > 0 ? [...groups] : [globalConfig.defaultFriendGroupName]
    friendGroups.value = g
    friends.value = (friendList || []).map(mapFriend)
    incomingApplies.value = (incoming || []).map(mapApply)
    outgoingApplies.value = (outgoing || []).map(mapApply)
    if (notice) showToast(notice)
  }

  function handleServerMessage(msgId: number, body: Uint8Array) {
    switch (msgId) {
      case proto.MsgId.MsgHeartBeatResp:
        return

      case proto.MsgId.MsgLoginResp: {
        const resp = proto.LoginResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          const errText = resp.message || '登录失败'
          const isConflict = resp.code === proto.ErrorCode.ErrDuplicateLoginConflict
          setBanner(errText, isConflict ? 'warning' : 'error')
          socket.disconnect()
          resetSessionState()
          pendingLoginReject?.(new Error(errText))
          pendingLoginResolve = null
          pendingLoginReject = null
          return
        }

        clearBanner()
        const me = resp.self ? mapPlayer(resp.self) : null
        selfUser.value = me
        if (me?.gameId) {
          connectedGameId.value = me.gameId
        }
        rooms.value = (resp.rooms || []).map(mapRoom)
        sortRooms()
        onlineUsers.value = (resp.onlinePlayers || []).map(mapPlayer)
        privatePeers.value = [...(resp.recentPrivatePeers || [])]

        const lobbyId = globalConfig.lobbyRoomId
        roomMessages.value = {
          [lobbyId]: (resp.lobbyHistory || []).map(mapMessage),
        }
        roomMembers.value = {
          [lobbyId]: (resp.lobbyMembers || []).map((u) => ({
            player: mapPlayer(u),
            role: proto.RoomRole.RoomRoleMember,
          })),
        }
        active.value = { type: 'room', roomId: lobbyId }
        mainTab.value = 'messages'
        status.value = 'logged_in'

        // 登录后自动拉取大厅成员详情、好友与分组、朋友圈动态及最近私聊记录
        fetchRoomMembers(lobbyId)
        fetchFriendData()
        fetchMomentFeed()
        for (const peer of privatePeers.value.slice(0, 20)) {
          fetchPrivateHistory(peer)
        }

        pendingLoginResolve?.()
        pendingLoginResolve = null
        pendingLoginReject = null
        return
      }

      case proto.MsgId.MsgLogoutResp: {
        intentionalLogout = true
        socket.disconnect()
        resetSessionState()
        setBanner('您已安全退出登录', 'info')
        return
      }

      case proto.MsgId.MsgAccountLogoutPush: {
        const push = proto.AccountLogoutPush.decode(body)
        intentionalLogout = true
        const isConflict = push.reason === proto.LogoutReason.LogoutDuplicateConflict
        setBanner(
          push.message || '您已被服务端强制下线，请重新登录',
          isConflict ? 'warning' : 'error',
        )
        socket.disconnect()
        resetSessionState()
        return
      }

      case proto.MsgId.MsgPlayerOnlinePush: {
        const push = proto.PlayerOnlinePush.decode(body)
        if (!push.player) return
        const u = mapPlayer(push.player)
        if (push.online) {
          const idx = onlineUsers.value.findIndex((x) => x.playerId === u.playerId || x.username === u.username)
          if (idx >= 0) onlineUsers.value[idx] = u
          else onlineUsers.value.push(u)
        } else {
          onlineUsers.value = onlineUsers.value.filter((x) => x.playerId !== u.playerId && x.username !== u.username)
        }
        // 同步更新好友列表在线态
        friends.value = friends.value.map((f) =>
          f.playerId === u.playerId || f.username === u.username
            ? { ...f, online: Boolean(push.online), gameId: push.online ? u.gameId : '' }
            : f,
        )
        // 同步更新群成员在线态
        const updatedRoomMembers: Record<number, RoomMemberItem[]> = {}
        for (const [ridStr, list] of Object.entries(roomMembers.value)) {
          updatedRoomMembers[Number(ridStr)] = list.map((m) =>
            m.player.playerId === u.playerId || m.player.username === u.username
              ? { ...m, player: { ...m.player, online: Boolean(push.online), gameId: push.online ? u.gameId : '' } }
              : m,
          )
        }
        roomMembers.value = updatedRoomMembers
        return
      }

      case proto.MsgId.MsgRoomListResp: {
        const resp = proto.RoomListResp.decode(body)
        if (resp.code === proto.ErrorCode.ErrOk) {
          rooms.value = (resp.rooms || []).map(mapRoom)
          sortRooms()
        }
        return
      }

      case proto.MsgId.MsgRoomCreateResp: {
        const resp = proto.RoomCreateResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          const msg = resp.message || '创建群聊失败'
          pendingCreateReject?.(new Error(msg))
          pendingCreateResolve = null
          pendingCreateReject = null
          showToast(msg)
          return
        }
        if (resp.room) {
          const r = mapRoom(resp.room)
          r.joined = true
          const idx = rooms.value.findIndex((x) => x.roomId === r.roomId)
          if (idx >= 0) rooms.value[idx] = r
          else rooms.value.push(r)
          sortRooms()
          roomMembers.value[r.roomId] =
            resp.detailedMembers && resp.detailedMembers.length > 0
              ? resp.detailedMembers.map(mapRoomMember)
              : (resp.members || []).map((u) => ({ player: mapPlayer(u), role: proto.RoomRole.RoomRoleOwner }))
          roomMessages.value[r.roomId] = (resp.history || []).map(mapMessage)
          roomUnread.value[r.roomId] = 0
          mainTab.value = 'messages'
          active.value = { type: 'room', roomId: r.roomId }
        }
        showToast('群聊创建成功')
        pendingCreateResolve?.()
        pendingCreateResolve = null
        pendingCreateReject = null
        return
      }

      case proto.MsgId.MsgRoomJoinResp: {
        const resp = proto.RoomJoinResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '加入群聊失败')
          return
        }
        if (resp.room) {
          const r = mapRoom(resp.room)
          r.joined = true
          const idx = rooms.value.findIndex((x) => x.roomId === r.roomId)
          if (idx >= 0) rooms.value[idx] = r
          else rooms.value.push(r)
          sortRooms()
          roomMembers.value[r.roomId] =
            resp.detailedMembers && resp.detailedMembers.length > 0
              ? resp.detailedMembers.map(mapRoomMember)
              : (resp.members || []).map((u) => ({ player: mapPlayer(u), role: proto.RoomRole.RoomRoleMember }))
          roomMessages.value[r.roomId] = (resp.history || []).map(mapMessage)
          roomUnread.value[r.roomId] = 0
          mainTab.value = 'messages'
          active.value = { type: 'room', roomId: r.roomId }
        }
        return
      }

      case proto.MsgId.MsgRoomLeaveResp: {
        const resp = proto.RoomLeaveResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '退出群聊失败')
          return
        }
        const leftId = toNum(resp.roomId)
        const target = rooms.value.find((r) => r.roomId === leftId)
        if (target) {
          target.joined = false
          target.memberCount = Math.max(0, target.memberCount - 1)
        }
        delete roomMembers.value[leftId]
        if (active.value.type === 'room' && active.value.roomId === leftId) {
          active.value = { type: 'room', roomId: globalConfig.lobbyRoomId }
        }
        showToast('已退出群聊')
        return
      }

      case proto.MsgId.MsgRoomMembersResp: {
        const resp = proto.RoomMembersResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) return
        if (resp.room) {
          const r = mapRoom(resp.room)
          const existing = rooms.value.find((x) => x.roomId === r.roomId)
          if (existing) {
            existing.notice = r.notice
            existing.memberCount = r.memberCount
            existing.joined = r.joined
          }
          roomMembers.value[r.roomId] = (resp.members || []).map(mapRoomMember)
        }
        return
      }

      case proto.MsgId.MsgRoomSetRoleResp: {
        const resp = proto.RoomSetRoleResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '设置群角色失败')
          return
        }
        const rid = toNum(resp.roomId)
        if (resp.members && resp.members.length > 0) {
          roomMembers.value[rid] = resp.members.map(mapRoomMember)
        }
        showToast(resp.message || '群角色已更新')
        return
      }

      case proto.MsgId.MsgRoomKickResp: {
        const resp = proto.RoomKickResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '移出群成员失败')
          return
        }
        const rid = toNum(resp.roomId)
        roomMembers.value[rid] = (resp.members || []).map(mapRoomMember)
        showToast(resp.message || '已移出群成员')
        return
      }

      case proto.MsgId.MsgRoomUpdateNoticeResp: {
        const resp = proto.RoomUpdateNoticeResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '更新群公告失败')
          return
        }
        if (resp.room) {
          const r = mapRoom(resp.room)
          const existing = rooms.value.find((x) => x.roomId === r.roomId)
          if (existing) existing.notice = r.notice
        }
        showToast(resp.message || '群公告已更新')
        return
      }

      case proto.MsgId.MsgRoomUpdatePush: {
        const push = proto.RoomUpdatePush.decode(body)
        if (!push.room) return
        const incoming = mapRoom(push.room)
        if (push.deleted) {
          rooms.value = rooms.value.filter((r) => r.roomId !== incoming.roomId)
          delete roomMembers.value[incoming.roomId]
          delete roomMessages.value[incoming.roomId]
          delete roomUnread.value[incoming.roomId]
          if (active.value.type === 'room' && active.value.roomId === incoming.roomId) {
            active.value = { type: 'room', roomId: globalConfig.lobbyRoomId }
          }
          return
        }
        const existing = rooms.value.find((r) => r.roomId === incoming.roomId)
        if (existing) {
          existing.roomName = incoming.roomName
          existing.memberCount = incoming.memberCount
          existing.notice = incoming.notice
        } else {
          rooms.value.push(incoming)
          sortRooms()
        }
        return
      }

      case proto.MsgId.MsgRoomMemberEventPush: {
        const push = proto.RoomMemberEventPush.decode(body)
        const rid = toNum(push.roomId)
        const room = rooms.value.find((r) => r.roomId === rid)
        if (room) {
          room.memberCount = push.memberCount ?? room.memberCount
        }
        if (push.systemMessage) {
          const sysMsg = mapMessage(push.systemMessage)
          const prev = roomMessages.value[rid] || []
          roomMessages.value[rid] = appendUniqueMessage(prev, sysMsg)
        }
        if (active.value.type === 'room' && active.value.roomId === rid) {
          fetchRoomMembers(rid)
        }
        return
      }

      case proto.MsgId.MsgRoomNoticePush: {
        const push = proto.RoomNoticePush.decode(body)
        const rid = toNum(push.roomId)
        const room = rooms.value.find((r) => r.roomId === rid)
        if (push.kickedSelf) {
          if (room) room.joined = false
          delete roomMembers.value[rid]
          if (active.value.type === 'room' && active.value.roomId === rid) {
            active.value = { type: 'room', roomId: globalConfig.lobbyRoomId }
          }
          showToast(`您已被「${push.operatorName || '管理员'}」移出群聊`)
          return
        }
        if (room) {
          room.notice = push.notice || ''
        }
        if (push.members && push.members.length > 0) {
          roomMembers.value[rid] = push.members.map(mapRoomMember)
        }
        if (push.systemMessage) {
          const sysMsg = mapMessage(push.systemMessage)
          const prev = roomMessages.value[rid] || []
          roomMessages.value[rid] = appendUniqueMessage(prev, sysMsg)
        }
        return
      }

      case proto.MsgId.MsgChatSendResp: {
        const resp = proto.ChatSendResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '发送消息失败')
          return
        }
        if (resp.chatMessage) {
          ingestChatMessage(mapMessage(resp.chatMessage), false)
        }
        return
      }

      case proto.MsgId.MsgChatHistoryResp: {
        const resp = proto.ChatHistoryResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '拉取历史记录失败')
          return
        }
        const list = (resp.messages || []).map(mapMessage)
        if (resp.channel === proto.ChatChannel.ChatChannelRoom) {
          roomMessages.value[toNum(resp.roomId)] = list
        } else if (resp.channel === proto.ChatChannel.ChatChannelPrivate && resp.targetUsername) {
          privateMessages.value[resp.targetUsername] = list
        }
        return
      }

      case proto.MsgId.MsgChatMessagePush: {
        const push = proto.ChatMessagePush.decode(body)
        if (push.chatMessage) {
          ingestChatMessage(mapMessage(push.chatMessage), true)
        }
        return
      }

      // ==================== 好友与分组 ====================
      case proto.MsgId.MsgFriendDataResp: {
        const resp = proto.FriendDataResp.decode(body)
        if (resp.code === proto.ErrorCode.ErrOk) {
          applyFriendSync(resp.groups, resp.friends, resp.incomingApplies, resp.outgoingApplies)
        }
        return
      }

      case proto.MsgId.MsgFriendSyncPush: {
        const push = proto.FriendSyncPush.decode(body)
        applyFriendSync(push.groups, push.friends, push.incomingApplies, push.outgoingApplies, push.notice)
        return
      }

      case proto.MsgId.MsgFriendApplyResp: {
        const resp = proto.FriendApplyResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) showToast(resp.message || '好友申请失败')
        return
      }

      case proto.MsgId.MsgFriendHandleApplyResp: {
        const resp = proto.FriendHandleApplyResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) showToast(resp.message || '处理好友申请失败')
        else fetchMomentFeed()
        return
      }

      case proto.MsgId.MsgFriendDeleteResp: {
        const resp = proto.FriendDeleteResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) showToast(resp.message || '删除好友失败')
        else fetchMomentFeed()
        return
      }

      case proto.MsgId.MsgFriendGroupCreateResp: {
        const resp = proto.FriendGroupCreateResp.decode(body)
        showToast(resp.message || (resp.code === proto.ErrorCode.ErrOk ? '分组创建成功' : '分组创建失败'))
        return
      }

      case proto.MsgId.MsgFriendGroupRenameResp: {
        const resp = proto.FriendGroupRenameResp.decode(body)
        showToast(resp.message || (resp.code === proto.ErrorCode.ErrOk ? '分组已重命名' : '重命名失败'))
        return
      }

      case proto.MsgId.MsgFriendGroupDeleteResp: {
        const resp = proto.FriendGroupDeleteResp.decode(body)
        showToast(resp.message || (resp.code === proto.ErrorCode.ErrOk ? '分组已删除' : '删除失败'))
        return
      }

      case proto.MsgId.MsgFriendMoveGroupResp: {
        const resp = proto.FriendMoveGroupResp.decode(body)
        showToast(resp.message || (resp.code === proto.ErrorCode.ErrOk ? '移动分组成功' : '移动失败'))
        return
      }

      // ==================== 好友朋友圈 ====================
      case proto.MsgId.MsgMomentFeedResp: {
        const resp = proto.MomentFeedResp.decode(body)
        if (resp.code === proto.ErrorCode.ErrOk) {
          momentPosts.value = (resp.posts || []).map(mapMomentPost)
        }
        return
      }

      case proto.MsgId.MsgMomentPublishResp: {
        const resp = proto.MomentPublishResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '发布朋友圈失败')
          return
        }
        if (resp.post) upsertMomentPost(mapMomentPost(resp.post))
        showToast('朋友圈发布成功')
        return
      }

      case proto.MsgId.MsgMomentLikeResp: {
        const resp = proto.MomentLikeResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '点赞操作失败')
          return
        }
        if (resp.post) upsertMomentPost(mapMomentPost(resp.post))
        return
      }

      case proto.MsgId.MsgMomentCommentResp: {
        const resp = proto.MomentCommentResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '评论失败')
          return
        }
        if (resp.post) upsertMomentPost(mapMomentPost(resp.post))
        return
      }

      case proto.MsgId.MsgMomentDeleteResp: {
        const resp = proto.MomentDeleteResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(resp.message || '删除动态失败')
          return
        }
        const delId = toNum(resp.postId)
        momentPosts.value = momentPosts.value.filter((p) => p.postId !== delId)
        showToast('动态已删除')
        return
      }

      case proto.MsgId.MsgMomentPush: {
        const push = proto.MomentPush.decode(body)
        if (push.deleted) {
          const delId = toNum(push.deletedPostId)
          momentPosts.value = momentPosts.value.filter((p) => p.postId !== delId)
        } else if (push.post) {
          upsertMomentPost(mapMomentPost(push.post))
        }
        return
      }
    }
  }

  function ingestChatMessage(msg: MessageItem, countUnread: boolean) {
    if (msg.channel === proto.ChatChannel.ChatChannelRoom) {
      const prev = roomMessages.value[msg.roomId] || []
      const existed = prev.some((m) => m.messageId === msg.messageId && msg.messageId > 0)
      roomMessages.value[msg.roomId] = appendUniqueMessage(prev, msg)
      if (
        countUnread &&
        !existed &&
        !(mainTab.value === 'messages' && active.value.type === 'room' && active.value.roomId === msg.roomId) &&
        msg.senderName !== selfUser.value?.username
      ) {
        roomUnread.value[msg.roomId] = (roomUnread.value[msg.roomId] || 0) + 1
      }
      return
    }

    if (msg.channel === proto.ChatChannel.ChatChannelPrivate) {
      const myName = selfUser.value?.username || ''
      const peerName = msg.senderName === myName ? msg.targetUsername : msg.senderName
      if (!peerName) return
      if (!privatePeers.value.includes(peerName)) {
        privatePeers.value = [peerName, ...privatePeers.value]
      }
      const prev = privateMessages.value[peerName] || []
      const existed = prev.some((m) => m.messageId === msg.messageId && msg.messageId > 0)
      privateMessages.value[peerName] = appendUniqueMessage(prev, msg)
      if (
        countUnread &&
        !existed &&
        !(mainTab.value === 'messages' && active.value.type === 'private' && active.value.username === peerName) &&
        msg.senderName !== myName
      ) {
        privateUnread.value[peerName] = (privateUnread.value[peerName] || 0) + 1
      }
    }
  }

  socket.onMessage(handleServerMessage)
  socket.onClose((reason) => {
    if (intentionalLogout) {
      intentionalLogout = false
      return
    }
    if (status.value === 'logged_in') {
      setBanner(`网络连接已断开（${reason}），请重新登录`, 'error')
      resetSessionState()
    }
  })

  async function refreshPortalStatus(portalBaseUrl = '') {
    try {
      const [health, list] = await Promise.all([
        fetchPortalHealth(portalBaseUrl),
        fetchGameList(portalBaseUrl),
      ])
      portalHealth.value = health
      discoveredGames.value = list.games || []
    } catch {
      portalHealth.value = null
      discoveredGames.value = []
    }
  }

  async function login(usernameInput: string, mode: 'portal' | 'direct', directWsUrl = '', portalBaseUrl = '') {
    const username = usernameInput.trim()
    if (!username) {
      throw new Error('请输入用户名')
    }
    if (username.length > globalConfig.maxUsernameLen) {
      throw new Error(`用户名长度不能超过 ${globalConfig.maxUsernameLen} 个字符`)
    }

    clearBanner()
    intentionalLogout = false
    status.value = 'connecting'

    try {
      let wsUrl = directWsUrl.trim()
      let gameLabel = ''
      if (mode === 'portal') {
        const allocated = await fetchAllocatedGame(portalBaseUrl)
        wsUrl = allocated.wsUrl
        gameLabel = allocated.processName
      } else if (!wsUrl) {
        throw new Error('请输入有效的 Game WebSocket 地址')
      }

      connectedWsUrl.value = wsUrl
      connectedGameId.value = gameLabel
      await socket.connect(wsUrl)

      await new Promise<void>((resolve, reject) => {
        pendingLoginResolve = resolve
        pendingLoginReject = reject
        const body = proto.LoginReq.encode(
          proto.LoginReq.create({
            loginType: proto.LoginType.LoginDebug,
            loginName: username,
            token: '',
          }),
        ).finish()
        socket.send(proto.MsgId.MsgLoginReq, body)
      })
    } catch (err) {
      status.value = 'idle'
      socket.disconnect()
      const msg = err instanceof Error ? err.message : String(err)
      if (!bannerMessage.value) {
        setBanner(msg, 'error')
      }
      throw err
    }
  }

  function logout() {
    intentionalLogout = true
    try {
      if (socket.isConnected()) {
        socket.send(proto.MsgId.MsgLogoutReq, proto.LogoutReq.encode(proto.LogoutReq.create({})).finish())
      }
    } catch {
      // ignore send errors during logout
    }
    window.setTimeout(() => {
      socket.disconnect()
      if (status.value !== 'idle') {
        resetSessionState()
      }
    }, 150)
  }

  function setMainTab(tab: MainTab) {
    mainTab.value = tab
    if (tab === 'contacts') {
      fetchFriendData()
    } else if (tab === 'moments') {
      fetchMomentFeed()
    }
  }

  function fetchRoomMembers(roomId: number) {
    if (!socket.isConnected()) return
    const body = proto.RoomMembersReq.encode(proto.RoomMembersReq.create({ roomId })).finish()
    socket.send(proto.MsgId.MsgRoomMembersReq, body)
  }

  function selectRoom(roomId: number) {
    const target = rooms.value.find((r) => r.roomId === roomId)
    if (!target) return
    mainTab.value = 'messages'
    if (!target.joined) {
      const body = proto.RoomJoinReq.encode(proto.RoomJoinReq.create({ roomId })).finish()
      socket.send(proto.MsgId.MsgRoomJoinReq, body)
      return
    }
    active.value = { type: 'room', roomId }
    roomUnread.value[roomId] = 0
    fetchRoomMembers(roomId)
    if (!roomMessages.value[roomId]) {
      const body = proto.ChatHistoryReq.encode(
        proto.ChatHistoryReq.create({
          channel: proto.ChatChannel.ChatChannelRoom,
          roomId,
          limit: globalConfig.maxHistorySize,
        }),
      ).finish()
      socket.send(proto.MsgId.MsgChatHistoryReq, body)
    }
  }

  async function createRoom(roomNameInput: string): Promise<void> {
    const roomName = roomNameInput.trim()
    if (!roomName) {
      throw new Error('群聊名称不能为空')
    }
    if (roomName.length > globalConfig.maxRoomNameLen) {
      throw new Error(`群聊名称长度不能超过 ${globalConfig.maxRoomNameLen} 个字符`)
    }
    return new Promise((resolve, reject) => {
      pendingCreateResolve = resolve
      pendingCreateReject = reject
      const body = proto.RoomCreateReq.encode(proto.RoomCreateReq.create({ roomName })).finish()
      socket.send(proto.MsgId.MsgRoomCreateReq, body)
    })
  }

  function leaveRoom(roomId: number) {
    const body = proto.RoomLeaveReq.encode(proto.RoomLeaveReq.create({ roomId })).finish()
    socket.send(proto.MsgId.MsgRoomLeaveReq, body)
  }

  function setRoomRole(roomId: number, targetPlayerId: number, role: number) {
    const body = proto.RoomSetRoleReq.encode(
      proto.RoomSetRoleReq.create({ roomId, targetPlayerId, role }),
    ).finish()
    socket.send(proto.MsgId.MsgRoomSetRoleReq, body)
  }

  function kickRoomMember(roomId: number, targetPlayerId: number) {
    const body = proto.RoomKickReq.encode(
      proto.RoomKickReq.create({ roomId, targetPlayerId }),
    ).finish()
    socket.send(proto.MsgId.MsgRoomKickReq, body)
  }

  function updateRoomNotice(roomId: number, notice: string) {
    const body = proto.RoomUpdateNoticeReq.encode(
      proto.RoomUpdateNoticeReq.create({ roomId, notice: notice.trim() }),
    ).finish()
    socket.send(proto.MsgId.MsgRoomUpdateNoticeReq, body)
  }

  function fetchPrivateHistory(username: string) {
    if (!socket.isConnected() || !username) return
    const body = proto.ChatHistoryReq.encode(
      proto.ChatHistoryReq.create({
        channel: proto.ChatChannel.ChatChannelPrivate,
        targetUsername: username,
        limit: globalConfig.maxHistorySize,
      }),
    ).finish()
    socket.send(proto.MsgId.MsgChatHistoryReq, body)
  }

  function openPrivateChat(username: string) {
    if (!username || username === selfUser.value?.username) return
    mainTab.value = 'messages'
    if (!privatePeers.value.includes(username)) {
      privatePeers.value = [username, ...privatePeers.value]
    }
    active.value = { type: 'private', username }
    privateUnread.value[username] = 0
    fetchPrivateHistory(username)
  }

  function sendMessage(contentInput: string) {
    const content = contentInput.trim()
    if (!content) return
    if (content.length > globalConfig.maxMessageLen) {
      showToast(`消息长度不能超过 ${globalConfig.maxMessageLen} 个字符`)
      return
    }
    const conv = active.value
    if (conv.type === 'room') {
      const body = proto.ChatSendReq.encode(
        proto.ChatSendReq.create({
          channel: proto.ChatChannel.ChatChannelRoom,
          roomId: conv.roomId,
          content,
        }),
      ).finish()
      socket.send(proto.MsgId.MsgChatSendReq, body)
    } else {
      const peerId = activePrivatePeer.value?.playerId ?? 0
      const body = proto.ChatSendReq.encode(
        proto.ChatSendReq.create({
          channel: proto.ChatChannel.ChatChannelPrivate,
          targetPlayerId: peerId,
          targetUsername: conv.username,
          content,
        }),
      ).finish()
      socket.send(proto.MsgId.MsgChatSendReq, body)
    }
  }

  // ==================== 好友与分组操作 ====================
  function fetchFriendData() {
    if (!socket.isConnected()) return
    socket.send(proto.MsgId.MsgFriendDataReq, proto.FriendDataReq.encode(proto.FriendDataReq.create({})).finish())
  }

  function applyFriend(targetUsername: string, groupName = '', remark = '', targetPlayerId = 0) {
    const body = proto.FriendApplyReq.encode(
      proto.FriendApplyReq.create({
        targetPlayerId,
        targetUsername: targetUsername.trim(),
        groupName: groupName.trim(),
        remark: remark.trim(),
      }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendApplyReq, body)
  }

  function handleFriendApply(fromPlayerId: number, accept: boolean, groupName = '') {
    const body = proto.FriendHandleApplyReq.encode(
      proto.FriendHandleApplyReq.create({ fromPlayerId, accept, groupName: groupName.trim() }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendHandleApplyReq, body)
  }

  function deleteFriend(targetPlayerId: number) {
    const body = proto.FriendDeleteReq.encode(
      proto.FriendDeleteReq.create({ targetPlayerId }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendDeleteReq, body)
  }

  function createFriendGroup(groupName: string) {
    const body = proto.FriendGroupCreateReq.encode(
      proto.FriendGroupCreateReq.create({ groupName: groupName.trim() }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendGroupCreateReq, body)
  }

  function renameFriendGroup(oldName: string, newName: string) {
    const body = proto.FriendGroupRenameReq.encode(
      proto.FriendGroupRenameReq.create({ oldName: oldName.trim(), newName: newName.trim() }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendGroupRenameReq, body)
  }

  function deleteFriendGroup(groupName: string) {
    const body = proto.FriendGroupDeleteReq.encode(
      proto.FriendGroupDeleteReq.create({ groupName: groupName.trim() }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendGroupDeleteReq, body)
  }

  function moveFriendGroup(targetPlayerId: number, targetGroupName: string) {
    const body = proto.FriendMoveGroupReq.encode(
      proto.FriendMoveGroupReq.create({ targetPlayerId, targetGroupName }),
    ).finish()
    socket.send(proto.MsgId.MsgFriendMoveGroupReq, body)
  }

  // ==================== 朋友圈操作 ====================
  function fetchMomentFeed(limit = globalConfig.maxHistorySize) {
    if (!socket.isConnected()) return
    const body = proto.MomentFeedReq.encode(proto.MomentFeedReq.create({ limit })).finish()
    socket.send(proto.MsgId.MsgMomentFeedReq, body)
  }

  function publishMoment(content: string) {
    const text = content.trim()
    if (!text) return
    const body = proto.MomentPublishReq.encode(proto.MomentPublishReq.create({ content: text })).finish()
    socket.send(proto.MsgId.MsgMomentPublishReq, body)
  }

  function toggleLikeMoment(postId: number) {
    const body = proto.MomentLikeReq.encode(proto.MomentLikeReq.create({ postId })).finish()
    socket.send(proto.MsgId.MsgMomentLikeReq, body)
  }

  function commentMoment(postId: number, content: string) {
    const text = content.trim()
    if (!text) return
    const body = proto.MomentCommentReq.encode(
      proto.MomentCommentReq.create({ postId, content: text }),
    ).finish()
    socket.send(proto.MsgId.MsgMomentCommentReq, body)
  }

  function deleteMoment(postId: number) {
    const body = proto.MomentDeleteReq.encode(proto.MomentDeleteReq.create({ postId })).finish()
    socket.send(proto.MsgId.MsgMomentDeleteReq, body)
  }

  // ==================== Computed ====================
  const activeRoom = computed(() => {
    const conv = active.value
    if (conv.type !== 'room') return null
    return rooms.value.find((r) => r.roomId === conv.roomId) || null
  })

  const activePrivatePeer = computed(() => {
    const conv = active.value
    if (conv.type !== 'private') return null
    const name = conv.username
    const onlineObj = onlineUsers.value.find((u) => u.username === name)
    const friendObj = friends.value.find((f) => f.username === name)
    return {
      playerId: onlineObj?.playerId || friendObj?.playerId || 0,
      username: name,
      online: Boolean(onlineObj),
      gameId: onlineObj?.gameId || '',
      isFriend: Boolean(friendObj),
      groupName: friendObj?.groupName || '',
    }
  })

  const currentMessages = computed<MessageItem[]>(() => {
    const conv = active.value
    if (conv.type === 'room') {
      return roomMessages.value[conv.roomId] || []
    }
    return privateMessages.value[conv.username] || []
  })

  const activeRoomMembers = computed<RoomMemberItem[]>(() => {
    const conv = active.value
    if (conv.type !== 'room') return []
    return roomMembers.value[conv.roomId] || []
  })

  const myActiveRoomRole = computed<number>(() => {
    if (!selfUser.value || active.value.type !== 'room') return proto.RoomRole.RoomRoleMember
    const mine = activeRoomMembers.value.find((m) => m.player.playerId === selfUser.value?.playerId)
    if (mine) return mine.role
    if (activeRoom.value && !activeRoom.value.isLobby && activeRoom.value.creatorPlayerId === selfUser.value.playerId) {
      return proto.RoomRole.RoomRoleOwner
    }
    return proto.RoomRole.RoomRoleMember
  })

  const totalUnreadMessages = computed(() => {
    let sum = 0
    for (const v of Object.values(roomUnread.value)) sum += v
    for (const v of Object.values(privateUnread.value)) sum += v
    return sum
  })

  return {
    status,
    connectedGameId,
    connectedWsUrl,
    portalHealth,
    discoveredGames,
    bannerMessage,
    bannerType,
    toastMessage,
    mainTab,
    selfUser,
    rooms,
    onlineUsers,
    roomMessages,
    roomUnread,
    privatePeers,
    privateMessages,
    privateUnread,
    active,
    activeRoom,
    activePrivatePeer,
    currentMessages,
    activeRoomMembers,
    myActiveRoomRole,
    totalUnreadMessages,
    friendGroups,
    friends,
    incomingApplies,
    outgoingApplies,
    momentPosts,
    refreshPortalStatus,
    login,
    logout,
    setMainTab,
    selectRoom,
    createRoom,
    leaveRoom,
    fetchRoomMembers,
    setRoomRole,
    kickRoomMember,
    updateRoomNotice,
    openPrivateChat,
    sendMessage,
    fetchFriendData,
    applyFriend,
    handleFriendApply,
    deleteFriend,
    createFriendGroup,
    renameFriendGroup,
    deleteFriendGroup,
    moveFriendGroup,
    fetchMomentFeed,
    publishMoment,
    toggleLikeMoment,
    commentMoment,
    deleteMoment,
    clearBanner,
    showToast,
  }
})
