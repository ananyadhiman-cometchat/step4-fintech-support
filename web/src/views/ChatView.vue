<template>
  <div>
    <div class="page-header">
      <h1 class="page-title">Chat</h1>
    </div>

    <div class="card chat-placeholder">
      <div class="placeholder-icon">
        <MessageSquare :size="48" />
      </div>
      <h2 class="placeholder-title">Chat Integration</h2>
      <p class="placeholder-text">
        Real-time messaging and voice/video calls are powered by CometChat.
        The integration is added in the next phase.
      </p>
      <div class="placeholder-info">
        <div class="info-row">
          <span class="info-label">Current user:</span>
          <span class="info-value">{{ auth.user?.name }} ({{ auth.user?.uid }})</span>
        </div>
        <div class="info-row">
          <span class="info-label">CometChat token:</span>
          <span class="info-value font-mono">{{ ccToken ? ccToken.substring(0, 20) + '...' : 'Pending integration' }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { MessageSquare } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const ccToken = computed(() => localStorage.getItem('fin_cc_token'))
</script>

<style scoped>
.chat-placeholder {
  max-width: 520px;
  margin: 0 auto;
  text-align: center;
  padding: 48px 32px;
}

.placeholder-icon {
  width: 80px;
  height: 80px;
  background: #dbeafe;
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 20px;
  color: #1d4ed8;
}

.placeholder-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 10px;
}

.placeholder-text {
  color: var(--color-text-muted);
  line-height: 1.6;
  margin-bottom: 24px;
}

.placeholder-info {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 14px;
  text-align: left;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-row {
  display: flex;
  gap: 8px;
  font-size: 13px;
}

.info-label {
  font-weight: 600;
  color: var(--color-text-muted);
  white-space: nowrap;
}

.info-value {
  color: var(--color-text);
  word-break: break-all;
}
</style>
