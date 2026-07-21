<template>
  <div class="chat-island" ref="containerEl" />
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { createRoot } from 'react-dom/client'
import type { Root } from 'react-dom/client'
import React from 'react'
import ReactChatApp from '@/cometchat/ReactChatApp'

const containerEl = ref<HTMLDivElement | null>(null)
let reactRoot: Root | null = null

onMounted(() => {
  const el = containerEl.value
  if (!el) return
  const ccToken = localStorage.getItem('fin_cc_token') ?? ''
  // Pass the CURRENT app user's uid so the island can detect (and correct) a CometChat SDK session
  // left behind by a different user after an account switch — otherwise the new user's chat shows the
  // previous user's conversations/contacts.
  let uid = ''
  try { uid = JSON.parse(localStorage.getItem('fin_user') ?? '{}').uid ?? '' } catch { uid = '' }
  reactRoot = createRoot(el)
  reactRoot.render(
    React.createElement(ReactChatApp, {
      appId: import.meta.env.VITE_COMETCHAT_APP_ID,
      region: import.meta.env.VITE_COMETCHAT_REGION,
      authKey: import.meta.env.VITE_COMETCHAT_AUTH_KEY,
      authToken: ccToken,
      uid,
    })
  )
})

onBeforeUnmount(() => {
  reactRoot?.unmount()
  reactRoot = null
})
</script>

<style scoped>
.chat-island {
  height: calc(100vh - var(--header-height) - 48px);
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
</style>
