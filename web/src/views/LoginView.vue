<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-brand">
        <CreditCard :size="32" class="brand-icon" />
        <h1 class="brand-title">FinSupport</h1>
        <p class="brand-sub">Customer Support Portal</p>
      </div>

      <form class="login-form" @submit.prevent="handleLogin">
        <div v-if="error" class="alert alert-error">{{ error }}</div>

        <div class="form-group">
          <label class="form-label" for="email">Email</label>
          <input
            id="email"
            v-model="email"
            type="email"
            class="form-input"
            placeholder="you@example.com"
            autocomplete="email"
            required
            data-testid="email-input"
          />
        </div>

        <div class="form-group">
          <label class="form-label" for="password">Password</label>
          <input
            id="password"
            v-model="password"
            type="password"
            class="form-input"
            placeholder="••••••••"
            autocomplete="current-password"
            required
            data-testid="password-input"
          />
        </div>

        <button
          type="submit"
          class="btn btn-primary login-btn"
          :disabled="loading"
          data-testid="login-submit"
        >
          <span v-if="loading">Signing in...</span>
          <span v-else>Sign In</span>
        </button>
      </form>

      <div v-if="demoEnabled" class="demo-section">
        <div class="demo-divider"><span>Demo accounts</span></div>
        <div class="demo-grid">
          <button
            v-for="acc in demoAccounts"
            :key="acc.role"
            class="demo-btn"
            :data-testid="`demo-fill-${acc.role}`"
            @click="fillDemo(acc)"
          >
            {{ acc.label }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { CreditCard } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { extractError } from '@/api/client'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()

const email = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

const demoEnabled = import.meta.env.VITE_ENABLE_DEMO_LOGINS !== 'false'

const SEED_PASSWORD = 'Fin@seed2026!'

const demoAccounts = [
  { role: 'customer', label: 'Customer', email: 'alice@fin.io' },
  { role: 'agent',    label: 'Agent',    email: 'bob.agent@fin.io' },
  { role: 'manager',  label: 'Manager',  email: 'carol.mgr@fin.io' },
  { role: 'admin',    label: 'Admin',    email: 'admin@fin.io' },
  { role: 'guest',    label: 'Guest',    email: 'eve.guest@fin.io' },
]

function fillDemo(acc: { email: string }) {
  email.value = acc.email
  password.value = SEED_PASSWORD
  error.value = ''
}

async function handleLogin() {
  error.value = ''
  loading.value = true
  try {
    await auth.login(email.value, password.value)
    const redirect = route.query.redirect as string | undefined
    router.push(redirect || '/')
  } catch (err) {
    error.value = extractError(err)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1e3a5f 0%, #2d5a94 100%);
  padding: 24px;
}

.login-card {
  background: white;
  border-radius: 12px;
  padding: 36px 32px;
  width: 100%;
  max-width: 420px;
  box-shadow: 0 20px 60px rgba(0,0,0,.25);
}

.login-brand {
  text-align: center;
  margin-bottom: 28px;
}

.brand-icon {
  color: var(--color-primary);
  margin-bottom: 8px;
}

.brand-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--color-text);
  margin-bottom: 4px;
}

.brand-sub {
  font-size: 13px;
  color: var(--color-text-muted);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.login-btn {
  width: 100%;
  justify-content: center;
  padding: 10px;
  font-size: 15px;
}

.demo-section {
  margin-top: 24px;
}

.demo-divider {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.demo-divider::before,
.demo-divider::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--color-border);
}

.demo-divider span {
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: .08em;
  color: var(--color-text-muted);
  white-space: nowrap;
}

.demo-grid {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.demo-btn {
  flex: 1;
  min-width: 70px;
  padding: 6px 10px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  font-size: 12px;
  font-weight: 500;
  color: var(--color-text);
  transition: background 0.15s, border-color 0.15s;
  white-space: nowrap;
}

.demo-btn:hover {
  background: #e0f2fe;
  border-color: #7dd3fc;
  color: var(--color-primary);
}
</style>
