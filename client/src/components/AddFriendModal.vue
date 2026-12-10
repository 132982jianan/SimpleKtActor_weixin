<script setup lang="ts">
import { ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { useChatStore } from '../stores/chatStore'

const props = defineProps<{
  initialUsername?: string
}>()

const emit = defineEmits<{
  (e: 'close'): void
}>()

const store = useChatStore()
const targetUsername = ref(props.initialUsername || '')
const selectedGroup = ref(store.friendGroups[0] || globalConfig.defaultFriendGroupName)
const remark = ref('')
const errorMsg = ref('')

function onSubmit() {
  const name = targetUsername.value.trim()
  if (!name) {
    errorMsg.value = '请输入对方用户名'
    return
  }
  store.applyFriend(name, selectedGroup.value, remark.value)
  emit('close')
}
</script>

<template>
  <div class="modal-backdrop" @click.self="emit('close')">
    <div class="modal-card">
      <div class="modal-header">
        <h3>添加好友</h3>
        <button type="button" class="banner-close" @click="emit('close')">×</button>
      </div>
      <form class="modal-form" @submit.prevent="onSubmit">
        <label class="field-label" for="add-friend-name">对方用户名</label>
        <input
          id="add-friend-name"
          v-model="targetUsername"
          class="text-input"
          type="text"
          :maxlength="globalConfig.maxUsernameLen"
          placeholder="输入要添加的好友用户名，如 Bob"
          autofocus
        />

        <label class="field-label" for="add-friend-group">放入分组</label>
        <select id="add-friend-group" v-model="selectedGroup" class="text-input">
          <option v-for="g in store.friendGroups" :key="g" :value="g">{{ g }}</option>
        </select>

        <label class="field-label" for="add-friend-remark">验证信息（选填）</label>
        <input
          id="add-friend-remark"
          v-model="remark"
          class="text-input"
          type="text"
          maxlength="100"
          placeholder="你好，加个好友一起聊天吧"
        />

        <p v-if="errorMsg" class="modal-error">{{ errorMsg }}</p>

        <div class="modal-actions">
          <button type="button" class="secondary-btn" @click="emit('close')">取消</button>
          <button type="submit" class="primary-btn compact" :disabled="!targetUsername.trim()">
            发送好友申请
          </button>
        </div>
      </form>
    </div>
  </div>
</template>
