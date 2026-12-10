<script setup lang="ts">
import { reactive, ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { useChatStore } from '../stores/chatStore'

const store = useChatStore()
const newPostText = ref('')
const commentDrafts = reactive<Record<number, string>>({})

function formatDateTime(ts: number): string {
  if (!ts) return ''
  const d = new Date(ts)
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const dd = String(d.getDate()).padStart(2, '0')
  const hh = String(d.getHours()).padStart(2, '0')
  const mi = String(d.getMinutes()).padStart(2, '0')
  return `${mm}-${dd} ${hh}:${mi}`
}

function handlePublish() {
  const text = newPostText.value.trim()
  if (!text) return
  store.publishMoment(text)
  newPostText.value = ''
}

function hasLiked(likedUsernames: string[]): boolean {
  const myName = store.selfUser?.username || ''
  return Boolean(myName && likedUsernames.includes(myName))
}

function submitComment(postId: number) {
  const text = (commentDrafts[postId] || '').trim()
  if (!text) return
  store.commentMoment(postId, text)
  commentDrafts[postId] = ''
}
</script>

<template>
  <section class="moments-workspace">
    <header class="moments-header">
      <div>
        <h2>好友朋友圈</h2>
        <p class="moments-sub">纯文字动态 · 仅自己与好友相互可见，实时同步并持久化保存</p>
      </div>
      <button type="button" class="secondary-btn" @click="store.fetchMomentFeed()">刷新动态</button>
    </header>

    <div class="moments-scroll">
      <div class="moments-container">
        <!-- 发布纯文字朋友圈 -->
        <div class="moment-composer-card">
          <textarea
            v-model="newPostText"
            class="composer-input moment-textarea"
            rows="3"
            :maxlength="globalConfig.maxMessageLen"
            placeholder="分享此刻的想法（纯文字朋友圈）..."
          />
          <div class="moment-composer-footer">
            <span class="char-count">{{ newPostText.length }} / {{ globalConfig.maxMessageLen }}</span>
            <button
              type="button"
              class="primary-btn compact"
              :disabled="!newPostText.trim()"
              @click="handlePublish"
            >
              发布动态
            </button>
          </div>
        </div>

        <!-- 动态列表 -->
        <div v-if="store.momentPosts.length === 0" class="moments-empty">
          还没有朋友圈动态，发布第一条文字动态或添加好友一起互动吧 ✨
        </div>

        <article v-for="post in store.momentPosts" :key="post.postId" class="moment-card">
          <div class="moment-card-head">
            <div class="avatar moment-avatar">
              {{ (post.authorUsername || '?').slice(0, 1).toUpperCase() }}
            </div>
            <div class="moment-author-meta">
              <div class="moment-author-name">{{ post.authorUsername }}</div>
              <time class="moment-time">{{ formatDateTime(post.createdAt) }}</time>
            </div>
            <button
              v-if="post.authorPlayerId === store.selfUser?.playerId"
              type="button"
              class="text-danger-btn"
              @click="store.deleteMoment(post.postId)"
            >
              删除
            </button>
          </div>

          <div class="moment-content">{{ post.content }}</div>

          <div class="moment-actions">
            <button
              type="button"
              class="moment-action-btn"
              :class="{ liked: hasLiked(post.likedUsernames) }"
              @click="store.toggleLikeMoment(post.postId)"
            >
              {{ hasLiked(post.likedUsernames) ? '❤️ 已赞' : '🤍 赞' }}
              <span v-if="post.likedUsernames.length > 0">({{ post.likedUsernames.length }})</span>
            </button>
            <span class="moment-comment-count">💬 评论 ({{ post.comments.length }})</span>
          </div>

          <div v-if="post.likedUsernames.length > 0" class="moment-likes-bar">
            ❤️ {{ post.likedUsernames.join('、') }}
          </div>

          <div v-if="post.comments.length > 0" class="moment-comments-list">
            <div v-for="c in post.comments" :key="c.commentId" class="moment-comment-item">
              <span class="comment-author">{{ c.username }}</span>
              <span class="comment-sep">：</span>
              <span class="comment-text">{{ c.content }}</span>
              <time class="comment-time">{{ formatDateTime(c.createdAt) }}</time>
            </div>
          </div>

          <div class="moment-comment-input-row">
            <input
              v-model="commentDrafts[post.postId]"
              type="text"
              class="text-input compact-input"
              :maxlength="globalConfig.maxMessageLen"
              placeholder="写一条评论..."
              @keydown.enter.prevent="submitComment(post.postId)"
            />
            <button
              type="button"
              class="primary-btn compact"
              :disabled="!(commentDrafts[post.postId] || '').trim()"
              @click="submitComment(post.postId)"
            >
              评论
            </button>
          </div>
        </article>
      </div>
    </div>
  </section>
</template>
