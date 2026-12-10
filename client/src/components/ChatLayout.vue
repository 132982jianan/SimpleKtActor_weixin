<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { proto } from '../proto/chat_proto'
import { type RoomMemberItem, useChatStore } from '../stores/chatStore'
import AddFriendModal from './AddFriendModal.vue'
import ContactsPanel from './ContactsPanel.vue'
import CreateRoomModal from './CreateRoomModal.vue'
import MomentsPanel from './MomentsPanel.vue'

const store = useChatStore()
const draft = ref('')
const searchQuery = ref('')
const showCreateModal = ref(false)
const showAddFriendModal = ref(false)
const addFriendPrefill = ref('')
const showGroupDrawer = ref(true)
const editingNotice = ref(false)
const noticeDraft = ref('')
const messagesEndEl = ref<HTMLElement | null>(null)

const quickEmojis = ['😀', '😂', '😍', '👍', '🎉', '❤️', '🔥', '👌', '🤔', '🙏']

const canEditNotice = computed(() => {
  if (!store.activeRoom || store.activeRoom.isLobby) return false
  return (
    store.myActiveRoomRole === proto.RoomRole.RoomRoleOwner ||
    store.myActiveRoomRole === proto.RoomRole.RoomRoleAdmin
  )
})

const filteredRooms = computed(() => {
  const q = searchQuery.value.trim().toLowerCase()
  if (!q) return store.rooms
  return store.rooms.filter((r) => r.roomName.toLowerCase().includes(q))
})

const filteredPrivatePeers = computed(() => {
  const q = searchQuery.value.trim().toLowerCase()
  if (!q) return store.privatePeers
  return store.privatePeers.filter((p) => p.toLowerCase().includes(q))
})

const composerPlaceholder = computed(() => {
  if (store.active.type === 'room') {
    return `在「${store.activeRoom?.roomName || ''}」中发言...（Enter 发送，Shift+Enter 换行）`
  }
  if (!store.activePrivatePeer?.online) {
    return `${store.activePrivatePeer?.username || ''} 当前离线，可发送离线消息，对方上线后可查看...（Enter 发送，Shift+Enter 换行）`
  }
  return `向 ${store.activePrivatePeer.username} 发送私聊消息...（Enter 发送，Shift+Enter 换行）`
})

watch(
  () => [store.active, store.currentMessages.length, store.mainTab],
  () => {
    editingNotice.value = false
    nextTick(() => {
      messagesEndEl.value?.scrollIntoView({ behavior: 'smooth', block: 'end' })
    })
  },
  { deep: true },
)

function formatTime(ts: number): string {
  if (!ts) return ''
  const d = new Date(ts)
  const hh = String(d.getHours()).padStart(2, '0')
  const mm = String(d.getMinutes()).padStart(2, '0')
  return `${hh}:${mm}`
}

function handleKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    handleSend()
  }
}

function handleSend() {
  const text = draft.value.trim()
  if (!text) return
  store.sendMessage(text)
  draft.value = ''
}

function appendEmoji(emoji: string) {
  if (draft.value.length + emoji.length <= globalConfig.maxMessageLen) {
    draft.value += emoji
  }
}

function isPeerOnline(username: string): boolean {
  return store.onlineUsers.some((u) => u.username === username)
}

function isFriend(playerId: number): boolean {
  return store.friends.some((f) => f.playerId === playerId)
}

function lastRoomPreview(roomId: number, fallbackNotice: string): string {
  const list = store.roomMessages[roomId]
  if (list && list.length > 0) {
    const last = list[list.length - 1]
    return last.messageType === proto.ChatMessageType.ChatMessageSystem
      ? last.content
      : `${last.senderName}: ${last.content}`
  }
  return fallbackNotice || '点击进入群聊'
}

function lastPrivatePreview(peer: string): string {
  const list = store.privateMessages[peer]
  if (list && list.length > 0) {
    return list[list.length - 1].content
  }
  return isPeerOnline(peer) ? '在线 · 点击继续私聊' : '离线 · 可发送离线消息'
}

function roleLabel(role: number): string {
  if (role === proto.RoomRole.RoomRoleOwner) return '群主'
  if (role === proto.RoomRole.RoomRoleAdmin) return '管理员'
  return ''
}

function canSetAdmin(member: RoomMemberItem): boolean {
  if (!store.activeRoom || store.activeRoom.isLobby) return false
  if (store.myActiveRoomRole !== proto.RoomRole.RoomRoleOwner) return false
  return member.player.playerId !== store.selfUser?.playerId && member.role !== proto.RoomRole.RoomRoleOwner
}

function canKickMember(member: RoomMemberItem): boolean {
  if (!store.activeRoom || store.activeRoom.isLobby) return false
  if (member.player.playerId === store.selfUser?.playerId) return false
  return store.myActiveRoomRole > member.role && store.myActiveRoomRole >= proto.RoomRole.RoomRoleAdmin
}

function startEditNotice() {
  noticeDraft.value = store.activeRoom?.notice || ''
  editingNotice.value = true
}

function saveNotice() {
  if (!store.activeRoom) return
  store.updateRoomNotice(store.activeRoom.roomId, noticeDraft.value)
  editingNotice.value = false
}

function openAddFriend(username = '') {
  addFriendPrefill.value = username
  showAddFriendModal.value = true
}
</script>

<template>
  <div class="qq-shell">
    <!-- 最左侧 68px QQ 导航栏 -->
    <nav class="qq-rail">
      <div
        class="rail-avatar-box"
        :title="`${store.selfUser?.username || ''} (${store.connectedGameId || store.selfUser?.gameId || 'game'})`"
      >
        <div class="avatar self-avatar">{{ (store.selfUser?.username || '?').slice(0, 1).toUpperCase() }}</div>
        <span class="avatar-dot dot-online" />
      </div>

      <div class="rail-nav">
        <button
          type="button"
          class="rail-btn"
          :class="{ active: store.mainTab === 'messages' }"
          title="消息"
          @click="store.setMainTab('messages')"
        >
          <span class="rail-icon">💬</span>
          <span class="rail-label">消息</span>
          <span v-if="store.totalUnreadMessages > 0" class="rail-badge">
            {{ store.totalUnreadMessages > 99 ? '99+' : store.totalUnreadMessages }}
          </span>
        </button>

        <button
          type="button"
          class="rail-btn"
          :class="{ active: store.mainTab === 'contacts' }"
          title="联系人与群聊"
          @click="store.setMainTab('contacts')"
        >
          <span class="rail-icon">👥</span>
          <span class="rail-label">联系人</span>
          <span v-if="store.incomingApplies.length > 0" class="rail-badge">
            {{ store.incomingApplies.length }}
          </span>
        </button>

        <button
          type="button"
          class="rail-btn"
          :class="{ active: store.mainTab === 'moments' }"
          title="好友朋友圈"
          @click="store.setMainTab('moments')"
        >
          <span class="rail-icon">🌟</span>
          <span class="rail-label">朋友圈</span>
        </button>
      </div>

      <div class="rail-bottom">
        <div class="rail-node-pill" :title="`当前接入节点：${store.connectedGameId || store.selfUser?.gameId}`">
          {{ store.connectedGameId || store.selfUser?.gameId || 'game' }}
        </div>
        <button type="button" class="rail-logout-btn" title="退出登录" @click="store.logout()">
          退出
        </button>
      </div>
    </nav>

    <!-- 主内容区：按当前导航 Tab 切换 -->
    <div class="qq-content-area">
      <div v-if="store.toastMessage" class="toast-bar">{{ store.toastMessage }}</div>

      <!-- TAB 1：QQ 消息工作区（会话列表 + 聊天主窗 + 可折叠群信息/群成员栏） -->
      <div v-if="store.mainTab === 'messages'" class="messages-layout">
        <aside class="qq-list-pane">
          <div class="search-bar-row">
            <input
              v-model="searchQuery"
              type="text"
              class="search-input"
              placeholder="搜索群聊或私聊..."
            />
            <button
              type="button"
              class="icon-square-btn"
              title="创建群聊"
              @click="showCreateModal = true"
            >
              +群
            </button>
            <button
              type="button"
              class="icon-square-btn"
              title="添加好友"
              @click="openAddFriend()"
            >
              +友
            </button>
          </div>

          <div class="pane-scroll">
            <div class="list-section-label">群聊 ({{ filteredRooms.length }})</div>
            <button
              v-for="room in filteredRooms"
              :key="room.roomId"
              type="button"
              class="conv-item"
              :class="{
                active: store.active.type === 'room' && store.active.roomId === room.roomId,
              }"
              @click="store.selectRoom(room.roomId)"
            >
              <div class="avatar group-avatar" :class="{ lobby: room.isLobby }">
                {{ room.isLobby ? '厅' : room.roomName.slice(0, 1) }}
              </div>
              <div class="conv-meta">
                <div class="conv-top-row">
                  <span class="conv-title">{{ room.roomName }}</span>
                  <span v-if="!room.joined" class="join-tag">加入</span>
                  <span v-else-if="(store.roomUnread[room.roomId] || 0) > 0" class="unread-badge">
                    {{ store.roomUnread[room.roomId] }}
                  </span>
                  <span v-else class="conv-count">{{ room.memberCount }}人</span>
                </div>
                <div class="conv-preview">{{ lastRoomPreview(room.roomId, room.notice) }}</div>
              </div>
            </button>

            <div class="list-section-label">私聊 ({{ filteredPrivatePeers.length }})</div>
            <div v-if="filteredPrivatePeers.length === 0" class="nav-empty">
              点击群成员或联系人发起 1 对 1 私聊
            </div>
            <button
              v-for="peer in filteredPrivatePeers"
              :key="peer"
              type="button"
              class="conv-item"
              :class="{
                active: store.active.type === 'private' && store.active.username === peer,
              }"
              @click="store.openPrivateChat(peer)"
            >
              <div class="avatar-wrap">
                <div class="avatar">{{ peer.slice(0, 1).toUpperCase() }}</div>
                <span class="avatar-dot" :class="isPeerOnline(peer) ? 'dot-online' : 'dot-offline'" />
              </div>
              <div class="conv-meta">
                <div class="conv-top-row">
                  <span class="conv-title">{{ peer }}</span>
                  <span v-if="(store.privateUnread[peer] || 0) > 0" class="unread-badge">
                    {{ store.privateUnread[peer] }}
                  </span>
                </div>
                <div class="conv-preview">{{ lastPrivatePreview(peer) }}</div>
              </div>
            </button>
          </div>
        </aside>

        <!-- 中栏：QQ 聊天窗口 -->
        <main class="chat-main">
          <header class="chat-header">
            <template v-if="store.active.type === 'room' && store.activeRoom">
              <div class="chat-header-title">
                <h2>{{ store.activeRoom.roomName }}</h2>
                <span class="header-meta">({{ store.activeRoom.memberCount }})</span>
                <span v-if="store.activeRoom.isLobby" class="lobby-badge">常驻大厅</span>
              </div>
              <div class="chat-header-actions">
                <button
                  type="button"
                  class="secondary-btn compact-btn"
                  @click="showGroupDrawer = !showGroupDrawer"
                >
                  {{ showGroupDrawer ? '收起群信息' : '群信息/成员' }}
                </button>
                <button
                  v-if="!store.activeRoom.isLobby"
                  type="button"
                  class="danger-outline-btn"
                  @click="store.leaveRoom(store.activeRoom.roomId)"
                >
                  退出群聊
                </button>
              </div>
            </template>

            <template v-else-if="store.activePrivatePeer">
              <div class="chat-header-title">
                <span
                  class="status-dot"
                  :class="store.activePrivatePeer.online ? 'dot-online' : 'dot-offline'"
                />
                <h2>{{ store.activePrivatePeer.username }}</h2>
                <span class="header-meta">
                  {{
                    store.activePrivatePeer.online
                      ? `在线 · ${store.activePrivatePeer.gameId || 'game'}`
                      : '离线 · 支持离线消息'
                  }}
                </span>
                <span v-if="store.activePrivatePeer.isFriend" class="friend-group-tag">
                  {{ store.activePrivatePeer.groupName }}
                </span>
              </div>
              <div class="chat-header-actions">
                <button
                  v-if="!store.activePrivatePeer.isFriend"
                  type="button"
                  class="secondary-btn compact-btn"
                  @click="openAddFriend(store.activePrivatePeer.username)"
                >
                  + 加为好友
                </button>
              </div>
            </template>
          </header>

          <!-- 群公告置顶横幅 -->
          <div
            v-if="store.active.type === 'room' && store.activeRoom && (store.activeRoom.notice || canEditNotice)"
            class="notice-strip"
          >
            <span class="notice-badge">📢 群公告</span>
            <span class="notice-text">
              {{ store.activeRoom.notice || '暂无群公告，群主或管理员可点击右侧编辑发布' }}
            </span>
            <button
              v-if="canEditNotice"
              type="button"
              class="link-btn"
              @click="startEditNotice"
            >
              编辑公告
            </button>
          </div>

          <!-- 内联群公告编辑器 -->
          <div v-if="editingNotice" class="notice-editor-bar">
            <input
              v-model="noticeDraft"
              type="text"
              class="text-input compact-input"
              :maxlength="globalConfig.maxNoticeLen"
              placeholder="输入最新群公告内容（留空则清空公告）..."
              @keydown.enter.prevent="saveNotice"
            />
            <button type="button" class="primary-btn compact" @click="saveNotice">保存</button>
            <button type="button" class="secondary-btn compact-btn" @click="editingNotice = false">
              取消
            </button>
          </div>

          <!-- 消息流 -->
          <div class="message-stream">
            <div v-if="store.currentMessages.length === 0" class="empty-messages">
              暂无历史消息，发送第一条消息打个招呼吧 👋
            </div>

            <template v-for="msg in store.currentMessages" :key="msg.messageId">
              <div
                v-if="msg.messageType === proto.ChatMessageType.ChatMessageSystem"
                class="system-msg"
              >
                <span>{{ msg.content }}</span>
                <time>{{ formatTime(msg.timestamp) }}</time>
              </div>

              <div
                v-else
                class="msg-row"
                :class="{ 'msg-self': msg.senderName === store.selfUser?.username }"
              >
                <div
                  class="avatar msg-avatar"
                  :class="{ clickable: msg.senderName !== store.selfUser?.username }"
                  :title="msg.senderName !== store.selfUser?.username ? `点击与 ${msg.senderName} 私聊` : ''"
                  @click="
                    msg.senderName !== store.selfUser?.username && store.openPrivateChat(msg.senderName)
                  "
                >
                  {{ (msg.senderName || '?').slice(0, 1).toUpperCase() }}
                </div>
                <div class="msg-body">
                  <div class="msg-meta">
                    <span class="msg-sender">{{ msg.senderName }}</span>
                    <time class="msg-time">{{ formatTime(msg.timestamp) }}</time>
                  </div>
                  <div class="msg-bubble">{{ msg.content }}</div>
                </div>
              </div>
            </template>
            <div ref="messagesEndEl" />
          </div>

          <!-- QQ 底部工具栏与输入框 -->
          <footer class="composer">
            <div class="composer-toolbar">
              <div class="emoji-bar">
                <button
                  v-for="e in quickEmojis"
                  :key="e"
                  type="button"
                  class="emoji-btn"
                  @click="appendEmoji(e)"
                >
                  {{ e }}
                </button>
              </div>
              <span class="history-tip">历史消息持久化保留最近 {{ globalConfig.maxHistorySize }} 条</span>
            </div>
            <textarea
              v-model="draft"
              class="composer-input"
              rows="3"
              :maxlength="globalConfig.maxMessageLen"
              :placeholder="composerPlaceholder"
              @keydown="handleKeydown"
            />
            <div class="composer-footer">
              <span class="char-count">{{ draft.length }} / {{ globalConfig.maxMessageLen }}</span>
              <button
                type="button"
                class="primary-btn compact"
                :disabled="!draft.trim()"
                @click="handleSend"
              >
                发送 (Enter)
              </button>
            </div>
          </footer>
        </main>

        <!-- 右侧群信息与群成员抽屉（含群公告、群主/管理员徽章与权限管理） -->
        <aside
          v-if="store.active.type === 'room' && store.activeRoom && showGroupDrawer"
          class="qq-group-drawer"
        >
          <div class="drawer-section">
            <div class="drawer-section-head">
              <span>群公告</span>
              <button v-if="canEditNotice" type="button" class="link-btn" @click="startEditNotice">
                编辑
              </button>
            </div>
            <p class="drawer-notice-box">
              {{ store.activeRoom.notice || '暂无群公告' }}
            </p>
          </div>

          <div class="drawer-section members-section">
            <div class="drawer-section-head">
              <span>群成员 ({{ store.activeRoomMembers.length }})</span>
              <button
                type="button"
                class="link-btn"
                @click="store.fetchRoomMembers(store.activeRoom.roomId)"
              >
                刷新
              </button>
            </div>

            <div class="drawer-member-list">
              <div
                v-for="m in store.activeRoomMembers"
                :key="m.player.playerId"
                class="drawer-member-item"
                :class="{ 'is-self': m.player.playerId === store.selfUser?.playerId }"
              >
                <div class="drawer-member-top">
                  <div class="avatar-wrap small">
                    <div class="avatar small-avatar">
                      {{ (m.player.username || '?').slice(0, 1).toUpperCase() }}
                    </div>
                    <span
                      class="avatar-dot small-dot"
                      :class="m.player.online ? 'dot-online' : 'dot-offline'"
                    />
                  </div>
                  <span class="drawer-member-name">{{ m.player.username }}</span>
                  <span
                    v-if="roleLabel(m.role)"
                    class="role-badge"
                    :class="m.role === proto.RoomRole.RoomRoleOwner ? 'role-owner' : 'role-admin'"
                  >
                    {{ roleLabel(m.role) }}
                  </span>
                  <span v-else-if="m.player.playerId === store.selfUser?.playerId" class="self-tag">我</span>
                </div>

                <div v-if="m.player.playerId !== store.selfUser?.playerId" class="drawer-member-actions">
                  <button
                    type="button"
                    class="mini-action"
                    @click="store.openPrivateChat(m.player.username)"
                  >
                    私聊
                  </button>
                  <button
                    v-if="!isFriend(m.player.playerId)"
                    type="button"
                    class="mini-action"
                    @click="openAddFriend(m.player.username)"
                  >
                    +好友
                  </button>
                  <button
                    v-if="canSetAdmin(m)"
                    type="button"
                    class="mini-action accent"
                    @click="
                      store.setRoomRole(
                        store.activeRoom!.roomId,
                        m.player.playerId,
                        m.role === proto.RoomRole.RoomRoleAdmin
                          ? proto.RoomRole.RoomRoleMember
                          : proto.RoomRole.RoomRoleAdmin,
                      )
                    "
                  >
                    {{ m.role === proto.RoomRole.RoomRoleAdmin ? '撤管理' : '设管理' }}
                  </button>
                  <button
                    v-if="canKickMember(m)"
                    type="button"
                    class="mini-action danger"
                    @click="store.kickRoomMember(store.activeRoom!.roomId, m.player.playerId)"
                  >
                    移出
                  </button>
                </div>
              </div>
            </div>
          </div>
        </aside>
      </div>

      <!-- TAB 2：联系人、好友分组、好友申请与群聊目录 -->
      <ContactsPanel
        v-else-if="store.mainTab === 'contacts'"
        @open-create-room="showCreateModal = true"
        @open-add-friend="openAddFriend"
      />

      <!-- TAB 3：好友朋友圈（纯文字） -->
      <MomentsPanel v-else />
    </div>

    <CreateRoomModal v-if="showCreateModal" @close="showCreateModal = false" />
    <AddFriendModal
      v-if="showAddFriendModal"
      :initial-username="addFriendPrefill"
      @close="showAddFriendModal = false"
    />
  </div>
</template>
