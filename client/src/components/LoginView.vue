<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { useChatStore } from '../stores/chatStore'

const store = useChatStore()

const username = ref('')
const connectMode = ref<'portal' | 'direct'>('portal')
const directWsUrl = ref('ws://127.0.0.1:8081/ws')
const submitting = ref(false)

onMounted(() => {
  store.refreshPortalStatus()
})

function selectGameShortcut(wsUrl: string) {
  connectMode.value = 'direct'
  directWsUrl.value = wsUrl
}

async function onSubmit() {
  if (submitting.value || !username.value.trim()) return
  submitting.value = true
  try {
    await store.login(username.value, connectMode.value, directWsUrl.value)
  } catch {
    // banner already populated in store
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <div class="brand-logo">N</div>
        <div>
          <h1 class="brand-title">NexusChat</h1>
          <p class="brand-subtitle">Portal + 3 Game + Center + 3 Chat 分布式聊天室</p>
        </div>
      </div>

      <div
        v-if="store.bannerMessage"
        class="banner"
        :class="`banner-${store.bannerType}`"
        role="alert"
      >
        <span class="banner-icon">{{ store.bannerType === 'info' ? 'ℹ' : '⚠' }}</span>
        <span class="banner-text">{{ store.bannerMessage }}</span>
        <button class="banner-close" type="button" @click="store.clearBanner()">×</button>
      </div>

      <div class="cluster-status">
        <div class="cluster-status-left">
          <span
            class="status-dot"
            :class="store.portalHealth?.status === 'ok' ? 'dot-online' : 'dot-offline'"
          />
          <span v-if="store.portalHealth?.status === 'ok'">
            Portal 就绪 · Center {{ store.portalHealth.centerCount }} · Chat {{ store.portalHealth.chatCount }} · Game {{ store.portalHealth.gameCount }}
          </span>
          <span v-else>正在检测 Portal 集群状态...</span>
        </div>
        <button class="link-btn" type="button" @click="store.refreshPortalStatus()">刷新</button>
      </div>

      <form class="login-form" @submit.prevent="onSubmit">
        <label class="field-label" for="username-input">
          用户名 <span class="field-hint">（1~{{ globalConfig.maxUsernameLen }} 字符，免密登录）</span>
        </label>
        <input
          id="username-input"
          v-model="username"
          class="text-input"
          type="text"
          :maxlength="globalConfig.maxUsernameLen"
          placeholder="输入你的昵称，如 Alice / Bob"
          autocomplete="off"
          autofocus
        />

        <div class="mode-section">
          <span class="field-label">接入方式</span>
          <div class="mode-tabs">
            <button
              type="button"
              class="mode-tab"
              :class="{ active: connectMode === 'portal' }"
              @click="connectMode = 'portal'"
            >
              Portal 自动分配
            </button>
            <button
              type="button"
              class="mode-tab"
              :class="{ active: connectMode === 'direct' }"
              @click="connectMode = 'direct'"
            >
              指定 Game 节点
            </button>
          </div>
        </div>

        <div v-if="connectMode === 'direct'" class="direct-box">
          <div class="shortcut-row">
            <button
              v-for="g in store.discoveredGames"
              :key="g.processName"
              type="button"
              class="shortcut-pill"
              :class="{ selected: directWsUrl === g.wsUrl }"
              @click="selectGameShortcut(g.wsUrl)"
            >
              {{ g.processName }} (:{{ g.port }})
            </button>
            <template v-if="store.discoveredGames.length === 0">
              <button
                type="button"
                class="shortcut-pill"
                :class="{ selected: directWsUrl === 'ws://127.0.0.1:8081/ws' }"
                @click="selectGameShortcut('ws://127.0.0.1:8081/ws')"
              >
                game1 (:8081)
              </button>
              <button
                type="button"
                class="shortcut-pill"
                :class="{ selected: directWsUrl === 'ws://127.0.0.1:8082/ws' }"
                @click="selectGameShortcut('ws://127.0.0.1:8082/ws')"
              >
                game2 (:8082)
              </button>
              <button
                type="button"
                class="shortcut-pill"
                :class="{ selected: directWsUrl === 'ws://127.0.0.1:8083/ws' }"
                @click="selectGameShortcut('ws://127.0.0.1:8083/ws')"
              >
                game3 (:8083)
              </button>
            </template>
          </div>
          <input
            v-model="directWsUrl"
            class="text-input mono-input"
            type="text"
            placeholder="ws://127.0.0.1:8081/ws"
          />
        </div>

        <button
          class="primary-btn"
          type="submit"
          :disabled="submitting || !username.trim()"
        >
          {{ submitting ? '正在加密握手并登录...' : '进入聊天室' }}
        </button>
      </form>

      <p class="login-footnote">
        全程 RSA-1024 + AES-128 加密通信 · 同名在线触发顶号双踢安全保护
      </p>
    </div>
  </div>
</template>
