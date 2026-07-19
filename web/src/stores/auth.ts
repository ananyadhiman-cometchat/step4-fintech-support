import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as apiLogin } from '@/api/auth'
import type { User, Role } from '@/types'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('fin_token'))
  const user = ref<User | null>(
    (() => {
      const raw = localStorage.getItem('fin_user')
      return raw ? (JSON.parse(raw) as User) : null
    })()
  )

  const isAuthenticated = computed(() => !!token.value && !!user.value)
  const role = computed<Role | null>(() => user.value?.role ?? null)

  function hasRole(...roles: Role[]) {
    return !!role.value && roles.includes(role.value)
  }

  function canManageTickets() {
    return hasRole('admin', 'manager')
  }

  function canManageUsers() {
    return hasRole('admin')
  }

  function canCreateTransactions() {
    return hasRole('admin', 'manager')
  }

  async function login(email: string, password: string) {
    const { data } = await apiLogin(email, password)
    token.value = data.token
    user.value = data.user
    localStorage.setItem('fin_token', data.token)
    localStorage.setItem('fin_user', JSON.stringify(data.user))
    if (data.cometchat_auth_token) {
      localStorage.setItem('fin_cc_token', data.cometchat_auth_token)
    }
    return data
  }

  function logout() {
    token.value = null
    user.value = null
    localStorage.removeItem('fin_token')
    localStorage.removeItem('fin_user')
    localStorage.removeItem('fin_cc_token')
  }

  return {
    token,
    user,
    isAuthenticated,
    role,
    hasRole,
    canManageTickets,
    canManageUsers,
    canCreateTransactions,
    login,
    logout
  }
})
