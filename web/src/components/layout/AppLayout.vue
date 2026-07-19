<template>
  <div class="app-shell">
    <AppSidebar />
    <div class="app-main">
      <header class="app-header">
        <button class="mobile-menu-btn" @click="sidebarOpen = !sidebarOpen">
          <Menu :size="20" />
        </button>
        <div class="header-spacer" />
        <div class="header-user">
          <img
            v-if="auth.user?.avatar_url"
            :src="auth.user.avatar_url"
            :alt="auth.user.name"
            class="avatar"
            width="32"
            height="32"
          />
          <span class="header-username">{{ auth.user?.name }}</span>
          <span class="role-chip">{{ auth.user?.role }}</span>
          <button class="btn btn-ghost btn-sm" @click="handleLogout">
            <LogOut :size="14" />
            Sign out
          </button>
        </div>
      </header>
      <main class="app-content">
        <RouterView />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, RouterView } from 'vue-router'
import { Menu, LogOut } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import AppSidebar from './AppSidebar.vue'

const auth = useAuthStore()
const router = useRouter()
const sidebarOpen = ref(false)

async function handleLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.app-shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

.app-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-width: 0;
}

.app-header {
  height: var(--header-height);
  background: white;
  border-bottom: 1px solid var(--color-border);
  display: flex;
  align-items: center;
  padding: 0 20px;
  gap: 12px;
  flex-shrink: 0;
}

.header-spacer {
  flex: 1;
}

.header-user {
  display: flex;
  align-items: center;
  gap: 8px;
}

.header-username {
  font-weight: 500;
  font-size: 13px;
}

.role-chip {
  background: #e0f2fe;
  color: #0369a1;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 20px;
  text-transform: capitalize;
}

.app-content {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

.mobile-menu-btn {
  display: none;
  background: none;
  border: none;
  color: var(--color-text-muted);
  padding: 4px;
  border-radius: var(--radius-sm);
}

@media (max-width: 768px) {
  .mobile-menu-btn {
    display: flex;
  }
}
</style>
