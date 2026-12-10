<script setup lang="ts">
import ChatLayout from './components/ChatLayout.vue'
import LoginView from './components/LoginView.vue'
import { useChatStore } from './stores/chatStore'

const store = useChatStore()
</script>

<template>
  <ChatLayout v-if="store.status === 'logged_in'" />
  <LoginView v-else />
</template>
