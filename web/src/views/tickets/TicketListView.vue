<template>
  <div>
    <div class="page-header">
      <h1 class="page-title">Tickets</h1>
      <button
        v-if="auth.hasRole('customer', 'manager', 'admin')"
        class="btn btn-primary"
        @click="$router.push('/tickets/new')"
      >
        <Plus :size="16" />
        New Ticket
      </button>
    </div>

    <!-- Filters -->
    <div class="filters">
      <select v-model="filters.status" class="form-select" style="width:160px" @change="load">
        <option value="">All Statuses</option>
        <option v-for="s in STATUSES" :key="s.value" :value="s.value">{{ s.label }}</option>
      </select>
      <select v-model="filters.priority" class="form-select" style="width:150px" @change="load">
        <option value="">All Priorities</option>
        <option v-for="p in PRIORITIES" :key="p.value" :value="p.value">{{ p.label }}</option>
      </select>
    </div>

    <div class="card" style="padding:0">
      <!-- Loading -->
      <div v-if="state.loading" class="table-wrap">
        <table>
          <thead><tr>
            <th>ID</th><th>Title</th><th>Status</th><th>Priority</th><th>Category</th><th>Created</th>
          </tr></thead>
          <tbody>
            <SkeletonRow v-for="i in 3" :key="i" :cols="6" />
          </tbody>
        </table>
      </div>

      <!-- Error -->
      <ErrorState
        v-else-if="state.error"
        message="Couldn't load tickets."
        :show-retry="true"
        @retry="load"
      />

      <!-- Empty -->
      <EmptyState
        v-else-if="!state.items.length"
        :icon="Inbox"
        text="No tickets yet — tap + to submit one"
        cta-label="Submit a Ticket"
        @cta="$router.push('/tickets/new')"
      />

      <!-- Table -->
      <div v-else class="table-wrap">
        <table>
          <thead><tr>
            <th>ID</th>
            <th>Title</th>
            <th>Status</th>
            <th>Priority</th>
            <th>Category</th>
            <th>Created</th>
            <th></th>
          </tr></thead>
          <tbody>
            <tr
              v-for="t in state.items"
              :key="t.id"
              class="clickable-row"
              @click="$router.push(`/tickets/${t.id}`)"
            >
              <td class="font-mono text-muted">{{ t.id }}</td>
              <td style="max-width:280px">
                <span class="truncate" style="display:block">{{ t.title }}</span>
              </td>
              <td><StatusBadge :status="t.status" /></td>
              <td><PriorityBadge :priority="t.priority" /></td>
              <td class="text-muted">{{ t.category.replace(/_/g, ' ') }}</td>
              <td class="text-muted text-sm">{{ fmtDate(t.created_at) }}</td>
              <td>
                <ChevronRight :size="16" class="text-muted" />
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Pagination -->
      <div v-if="state.total > state.limit" class="pagination">
        <button class="btn btn-ghost btn-sm" :disabled="state.page <= 1" @click="changePage(-1)">
          <ChevronLeft :size="14" /> Prev
        </button>
        <span class="page-info">Page {{ state.page }} of {{ Math.ceil(state.total / state.limit) }}</span>
        <button class="btn btn-ghost btn-sm" :disabled="state.page * state.limit >= state.total" @click="changePage(1)">
          Next <ChevronRight :size="14" />
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Plus, ChevronRight, ChevronLeft, Inbox } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { listTickets } from '@/api/tickets'
import type { SupportTicket } from '@/types'
import StatusBadge from '@/components/ui/StatusBadge.vue'
import PriorityBadge from '@/components/ui/PriorityBadge.vue'
import SkeletonRow from '@/components/ui/SkeletonRow.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import ErrorState from '@/components/ui/ErrorState.vue'

const auth = useAuthStore()

const STATUSES = [
  { value: 'open', label: 'Open' },
  { value: 'assigned', label: 'Assigned' },
  { value: 'in_progress', label: 'In Progress' },
  { value: 'pending_review', label: 'Pending Review' },
  { value: 'resolved', label: 'Resolved' },
  { value: 'closed', label: 'Closed' },
  { value: 'cancelled', label: 'Cancelled' },
]

const PRIORITIES = [
  { value: 'low', label: 'Low' },
  { value: 'medium', label: 'Medium' },
  { value: 'high', label: 'High' },
  { value: 'critical', label: 'Critical' },
]

const filters = reactive({ status: '', priority: '' })
const state = reactive({
  loading: true,
  error: false,
  items: [] as SupportTicket[],
  page: 1,
  limit: 20,
  total: 0,
})

function fmtDate(iso: string) {
  return new Date(iso).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
}

async function load() {
  state.loading = true
  state.error = false
  try {
    const { data } = await listTickets({
      status: filters.status || undefined,
      priority: filters.priority || undefined,
      page: state.page,
      limit: state.limit,
    })
    state.items = data.data
    state.total = data.pagination.total
  } catch {
    state.error = true
  } finally {
    state.loading = false
  }
}

function changePage(delta: number) {
  state.page += delta
  load()
}

onMounted(load)
</script>

<style scoped>
.clickable-row {
  cursor: pointer;
}

.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 14px;
  border-top: 1px solid var(--color-border);
}

.page-info {
  font-size: 13px;
  color: var(--color-text-muted);
}
</style>
