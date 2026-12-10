<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { useChatStore } from '../stores/chatStore'

const emit = defineEmits<{
  (e: 'close'): void
}>()

const store = useChatStore()
const roomName = ref('')
const errorMsg = ref('')
const submitting = ref(false)
const inputEl = ref<HTMLInputElement | null>(null)

onMounted(() => {
  nextTick(() => inputEl.value?.focus())
})

async function handleCreate() {
  errorMsg.value = ''
  const trimmed = roomName.value.trim()
  if (!trimmed) {
    errorMsg.value = '请输入房间名称'
    return
  }
  submitting.value = true
  try {
    await store.createRoom(trimmed)
    emit('close')
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '创建房间失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="modal-backdrop" @click.self="emit('close')">
    <div class="modal-card">
      <div class="modal-header">
        <h3>创建自定义房间</h3>
        <button type="button" class="icon-btn" @click="emit('close')">×</button>
      </div>
      <form @submit.prevent="handleCreate">
        <label class="field-label" for="room-name-input">
          房间名称 <span class="field-hint">（最多 {{ globalConfig.maxRoomNameLen }} 字符）</span>
        </label>
        <input
          id="room-name-input"
          ref="inputEl"
          v-model="roomName"
          class="text-input"
          type="text"
          :maxlength="globalConfig.maxRoomNameLen"
          placeholder="例如：架构交流、摸鱼茶馆"
        />
        <p v-if="errorMsg" class="field-error">{{ errorMsg }}</p>
        <div class="modal-actions">
          <button type="button" class="secondary-btn" @click="emit('close')">取消</button>
          <button type="submit" class="primary-btn compact" :disabled="submitting || !roomName.trim()">
            {{ submitting ? '创建中...' : '创建并进入' }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
