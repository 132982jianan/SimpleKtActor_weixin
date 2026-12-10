<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { type FriendItem, useChatStore } from '../stores/chatStore'

const emit = defineEmits<{
  (e: 'open-create-room'): void
  (e: 'open-add-friend', username?: string): void
}>()

const store = useChatStore()
const subTab = ref<'friends' | 'groups' | 'online'>('friends')
const selectedFriendId = ref<number | null>(null)
const showAppliesPane = ref(false)
const collapsedGroups = reactive<Record<string, boolean>>({})

// 分组创建与重命名内联表单
const showNewGroupInput = ref(false)
const newGroupName = ref('')
const renamingGroup = ref<string | null>(null)
const renameDraft = ref('')

const selectedFriend = computed<FriendItem | null>(() => {
  if (selectedFriendId.value === null) return null
  return store.friends.find((f) => f.playerId === selectedFriendId.value) || null
})

function friendsInGroup(groupName: string): FriendItem[] {
  return store.friends
    .filter((f) => f.groupName === groupName)
    .sort((a, b) => Number(b.online) - Number(a.online) || a.username.localeCompare(b.username))
}

function onlineCountInGroup(groupName: string): number {
  return friendsInGroup(groupName).filter((f) => f.online).length
}

function toggleGroup(groupName: string) {
  collapsedGroups[groupName] = !collapsedGroups[groupName]
}

function isFriend(playerId: number): boolean {
  return store.friends.some((f) => f.playerId === playerId)
}

function submitNewGroup() {
  const name = newGroupName.value.trim()
  if (!name) return
  store.createFriendGroup(name)
  newGroupName.value = ''
  showNewGroupInput.value = false
}

function startRename(groupName: string) {
  renamingGroup.value = groupName
  renameDraft.value = groupName
}

function confirmRename(oldName: string) {
  const next = renameDraft.value.trim()
  if (next && next !== oldName) {
    store.renameFriendGroup(oldName, next)
  }
  renamingGroup.value = null
}

function onMoveGroup(friend: FriendItem, event: Event) {
  const target = (event.target as HTMLSelectElement).value
  if (target && target !== friend.groupName) {
    store.moveFriendGroup(friend.playerId, target)
  }
}
</script>

<template>
  <div class="contacts-layout">
    <!-- 中栏：联系人/群聊/全服在线 -->
    <aside class="qq-list-pane">
      <div class="pane-top-actions">
        <button type="button" class="qq-action-btn" @click="emit('open-add-friend')">+ 加好友</button>
        <button type="button" class="qq-action-btn" @click="emit('open-create-room')">+ 创建群聊</button>
      </div>

      <div class="contacts-subtabs">
        <button
          type="button"
          class="subtab-btn"
          :class="{ active: subTab === 'friends' }"
          @click="subTab = 'friends'"
        >
          好友 ({{ store.friends.length }})
        </button>
        <button
          type="button"
          class="subtab-btn"
          :class="{ active: subTab === 'groups' }"
          @click="subTab = 'groups'"
        >
          群聊 ({{ store.rooms.length }})
        </button>
        <button
          type="button"
          class="subtab-btn"
          :class="{ active: subTab === 'online' }"
          @click="subTab = 'online'"
        >
          在线 ({{ store.onlineUsers.length }})
        </button>
      </div>

      <div class="pane-scroll">
        <!-- 好友分组树 -->
        <template v-if="subTab === 'friends'">
          <button
            type="button"
            class="apply-entry-btn"
            :class="{ active: showAppliesPane }"
            @click="showAppliesPane = true; selectedFriendId = null"
          >
            <span>🔔 新的好友申请</span>
            <span v-if="store.incomingApplies.length > 0" class="unread-badge">
              {{ store.incomingApplies.length }}
            </span>
          </button>

          <div class="group-toolbar">
            <span class="group-toolbar-title">好友分组</span>
            <button
              type="button"
              class="link-btn"
              @click="showNewGroupInput = !showNewGroupInput"
            >
              + 新建分组
            </button>
          </div>

          <div v-if="showNewGroupInput" class="inline-form-row">
            <input
              v-model="newGroupName"
              class="text-input compact-input"
              type="text"
              :maxlength="globalConfig.maxFriendGroupNameLen"
              placeholder="输入分组名，如 同学"
              @keydown.enter.prevent="submitNewGroup"
            />
            <button type="button" class="primary-btn compact" @click="submitNewGroup">确定</button>
          </div>

          <div v-for="group in store.friendGroups" :key="group" class="friend-group-block">
            <div class="friend-group-header">
              <button type="button" class="friend-group-toggle" @click="toggleGroup(group)">
                <span class="caret">{{ collapsedGroups[group] ? '▸' : '▾' }}</span>
                <template v-if="renamingGroup === group">
                  <input
                    v-model="renameDraft"
                    class="rename-input"
                    type="text"
                    :maxlength="globalConfig.maxFriendGroupNameLen"
                    @click.stop
                    @keydown.enter.prevent="confirmRename(group)"
                    @blur="confirmRename(group)"
                  />
                </template>
                <span v-else class="friend-group-name">{{ group }}</span>
                <span class="group-count">
                  {{ onlineCountInGroup(group) }}/{{ friendsInGroup(group).length }}
                </span>
              </button>
              <div v-if="group !== globalConfig.defaultFriendGroupName" class="group-ops">
                <button
                  type="button"
                  class="mini-icon-btn"
                  title="重命名分组"
                  @click.stop="startRename(group)"
                >
                  ✎
                </button>
                <button
                  type="button"
                  class="mini-icon-btn danger"
                  title="删除分组（好友将移回默认分组）"
                  @click.stop="store.deleteFriendGroup(group)"
                >
                  ×
                </button>
              </div>
            </div>

            <div v-if="!collapsedGroups[group]" class="friend-group-items">
              <div v-if="friendsInGroup(group).length === 0" class="group-empty-hint">暂无好友</div>
              <button
                v-for="f in friendsInGroup(group)"
                :key="f.playerId"
                type="button"
                class="contact-row"
                :class="{ active: !showAppliesPane && selectedFriendId === f.playerId }"
                @click="showAppliesPane = false; selectedFriendId = f.playerId"
              >
                <div class="avatar-wrap">
                  <div class="avatar">{{ f.username.slice(0, 1).toUpperCase() }}</div>
                  <span class="avatar-dot" :class="f.online ? 'dot-online' : 'dot-offline'" />
                </div>
                <div class="contact-meta">
                  <div class="contact-name">{{ f.username }}</div>
                  <div class="contact-sub">
                    {{ f.online ? `在线 · ${f.gameId || 'game'}` : '离线' }}
                  </div>
                </div>
              </button>
            </div>
          </div>
        </template>

        <!-- 群聊目录 -->
        <template v-else-if="subTab === 'groups'">
          <button
            v-for="room in store.rooms"
            :key="room.roomId"
            type="button"
            class="contact-row"
            @click="store.selectRoom(room.roomId)"
          >
            <div class="avatar group-avatar">{{ room.isLobby ? '厅' : room.roomName.slice(0, 1) }}</div>
            <div class="contact-meta">
              <div class="contact-name">{{ room.roomName }}</div>
              <div class="contact-sub">
                {{ room.memberCount }} 人 · {{ room.joined ? '已加入' : '点击加入群聊' }}
              </div>
            </div>
            <span v-if="!room.joined" class="join-tag">加入</span>
          </button>
        </template>

        <!-- 全服在线用户 -->
        <template v-else>
          <div v-for="u in store.onlineUsers" :key="u.playerId" class="online-contact-row">
            <div class="avatar-wrap">
              <div class="avatar">{{ u.username.slice(0, 1).toUpperCase() }}</div>
              <span class="avatar-dot dot-online" />
            </div>
            <div class="contact-meta">
              <div class="contact-name">
                {{ u.username }}
                <span v-if="u.playerId === store.selfUser?.playerId" class="self-tag">我</span>
              </div>
              <div class="contact-sub">{{ u.gameId || 'game' }}</div>
            </div>
            <div v-if="u.playerId !== store.selfUser?.playerId" class="online-row-actions">
              <button
                v-if="!isFriend(u.playerId)"
                type="button"
                class="mini-pill-btn"
                @click="emit('open-add-friend', u.username)"
              >
                +好友
              </button>
              <button type="button" class="mini-pill-btn primary" @click="store.openPrivateChat(u.username)">
                私聊
              </button>
            </div>
          </div>
        </template>
      </div>
    </aside>

    <!-- 右栏：好友申请 / 好友名片详情 -->
    <main class="contacts-detail">
      <div v-if="showAppliesPane" class="detail-card wide">
        <h3>新的好友申请</h3>
        <div v-if="store.incomingApplies.length === 0" class="detail-empty">暂无待处理的好友申请</div>
        <div v-for="a in store.incomingApplies" :key="a.fromPlayerId" class="apply-card">
          <div class="avatar">{{ a.fromUsername.slice(0, 1).toUpperCase() }}</div>
          <div class="apply-info">
            <div class="apply-name">{{ a.fromUsername }}</div>
            <div class="apply-remark">{{ a.remark || '请求添加你为好友' }}</div>
          </div>
          <div class="apply-actions">
            <button
              type="button"
              class="primary-btn compact"
              @click="store.handleFriendApply(a.fromPlayerId, true, globalConfig.defaultFriendGroupName)"
            >
              同意
            </button>
            <button
              type="button"
              class="secondary-btn"
              @click="store.handleFriendApply(a.fromPlayerId, false)"
            >
              拒绝
            </button>
          </div>
        </div>

        <template v-if="store.outgoingApplies.length > 0">
          <h4 class="sub-heading">我发出的申请</h4>
          <div v-for="o in store.outgoingApplies" :key="o.toPlayerId" class="apply-card muted">
            <div class="avatar">{{ o.toUsername.slice(0, 1).toUpperCase() }}</div>
            <div class="apply-info">
              <div class="apply-name">{{ o.toUsername }}</div>
              <div class="apply-remark">等待对方验证 · {{ o.remark }}</div>
            </div>
          </div>
        </template>
      </div>

      <div v-else-if="selectedFriend" class="detail-card">
        <div class="profile-hero">
          <div class="avatar large-avatar">{{ selectedFriend.username.slice(0, 1).toUpperCase() }}</div>
          <div>
            <h2>{{ selectedFriend.username }}</h2>
            <p class="profile-status">
              <span class="status-dot" :class="selectedFriend.online ? 'dot-online' : 'dot-offline'" />
              <span>{{ selectedFriend.online ? `在线 · ${selectedFriend.gameId || 'game'}` : '离线' }}</span>
            </p>
          </div>
        </div>

        <div class="profile-field-row">
          <span class="profile-label">所属分组</span>
          <select
            class="text-input compact-select"
            :value="selectedFriend.groupName"
            @change="onMoveGroup(selectedFriend, $event)"
          >
            <option v-for="g in store.friendGroups" :key="g" :value="g">{{ g }}</option>
          </select>
        </div>

        <div class="profile-actions">
          <button
            type="button"
            class="primary-btn"
            @click="store.openPrivateChat(selectedFriend.username)"
          >
            发消息
          </button>
          <button
            type="button"
            class="danger-outline-btn"
            @click="store.deleteFriend(selectedFriend.playerId); selectedFriendId = null"
          >
            删除好友
          </button>
        </div>
      </div>

      <div v-else class="detail-placeholder">
        <div class="placeholder-icon">👥</div>
        <h3>通讯录与群组</h3>
        <p>选择左侧好友查看资料与调整分组，或进入群聊、添加新好友</p>
      </div>
    </main>
  </div>
</template>
