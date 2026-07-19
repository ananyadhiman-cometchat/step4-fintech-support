<template>
  <nav class="sidebar">
    <div class="sidebar-brand">
      <CreditCard :size="22" class="brand-icon" />
      <span class="brand-name">FinSupport</span>
    </div>

    <div class="nav-section">
      <RouterLink to="/" class="nav-item" :class="{ active: route.name === 'dashboard' }">
        <Home :size="18" />
        <span>Dashboard</span>
      </RouterLink>

      <RouterLink to="/tickets" class="nav-item" :class="{ active: route.path.startsWith('/tickets') }">
        <Ticket :size="18" />
        <span>Tickets</span>
      </RouterLink>

      <RouterLink to="/transactions" class="nav-item" :class="{ active: route.path.startsWith('/transactions') }">
        <Receipt :size="18" />
        <span>Transactions</span>
      </RouterLink>

      <RouterLink to="/chat" class="nav-item" :class="{ active: route.name === 'chat' }">
        <MessageSquare :size="18" />
        <span>Chat</span>
      </RouterLink>

      <RouterLink
        v-if="auth.canManageUsers()"
        to="/admin/users"
        class="nav-item"
        :class="{ active: route.path.startsWith('/admin') }"
      >
        <Users :size="18" />
        <span>Users</span>
      </RouterLink>
    </div>

    <div class="sidebar-footer">
      <div class="user-info">
        <img
          v-if="auth.user?.avatar_url"
          :src="auth.user.avatar_url"
          :alt="auth.user?.name"
          class="avatar"
          width="32"
          height="32"
        />
        <div class="user-meta">
          <span class="user-name">{{ auth.user?.name }}</span>
          <span class="user-role">{{ auth.user?.role }}</span>
        </div>
      </div>
    </div>
  </nav>
</template>

<script setup lang="ts">
import { RouterLink, useRoute } from 'vue-router'
import { Home, Ticket, Receipt, MessageSquare, Users, CreditCard } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
const route = useRoute()
</script>

<style scoped>
.sidebar {
  width: var(--sidebar-width);
  background: var(--color-primary);
  color: white;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  overflow-y: auto;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 16px;
  border-bottom: 1px solid rgba(255,255,255,.1);
}

.brand-icon {
  color: #93c5fd;
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: .02em;
}

.nav-section {
  flex: 1;
  padding: 12px 8px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 10px;
  border-radius: var(--radius-sm);
  color: rgba(255,255,255,.7);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  transition: background 0.15s, color 0.15s;
}

.nav-item:hover {
  background: rgba(255,255,255,.08);
  color: white;
}

.nav-item.active {
  background: rgba(255,255,255,.15);
  color: white;
}

.sidebar-footer {
  padding: 12px;
  border-top: 1px solid rgba(255,255,255,.1);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.user-name {
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-role {
  font-size: 11px;
  color: rgba(255,255,255,.5);
  text-transform: capitalize;
}

@media (max-width: 768px) {
  .sidebar {
    display: none;
  }
}
</style>
