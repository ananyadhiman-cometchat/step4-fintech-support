import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true }
    },
    {
      path: '/',
      component: () => import('@/components/layout/AppLayout.vue'),
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          name: 'dashboard',
          component: () => import('@/views/DashboardView.vue')
        },
        {
          path: 'tickets',
          name: 'ticket-list',
          component: () => import('@/views/tickets/TicketListView.vue')
        },
        {
          path: 'tickets/new',
          name: 'ticket-create',
          component: () => import('@/views/tickets/TicketCreateView.vue')
        },
        {
          path: 'tickets/:id',
          name: 'ticket-detail',
          component: () => import('@/views/tickets/TicketDetailView.vue')
        },
        {
          path: 'transactions',
          name: 'transaction-list',
          component: () => import('@/views/transactions/TransactionListView.vue')
        },
        {
          path: 'transactions/:id',
          name: 'transaction-detail',
          component: () => import('@/views/transactions/TransactionDetailView.vue')
        },
        {
          path: 'chat',
          name: 'chat',
          component: () => import('@/views/ChatView.vue')
        },
        {
          path: 'conversations',
          name: 'conversations',
          component: () => import('@/views/ChatView.vue')
        },
        {
          path: 'admin/users',
          name: 'user-list',
          component: () => import('@/views/admin/UserListView.vue'),
          meta: { requiresRole: ['admin'] }
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    if (auth.isAuthenticated && to.name === 'login') return { name: 'dashboard' }
    return true
  }

  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.meta.requiresRole) {
    const allowed = to.meta.requiresRole as string[]
    if (!auth.role || !allowed.includes(auth.role)) {
      return { name: 'dashboard' }
    }
  }

  return true
})

export default router
