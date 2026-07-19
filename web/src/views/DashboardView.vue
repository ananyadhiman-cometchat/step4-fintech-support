<template>
  <div>
    <div class="page-header">
      <h1 class="page-title">Dashboard</h1>
      <span class="text-muted">Welcome back, {{ auth.user?.name }}</span>
    </div>

    <!-- Summary cards -->
    <div class="summary-grid">
      <div class="summary-card">
        <div class="summary-icon blue">
          <Ticket :size="20" />
        </div>
        <div class="summary-body">
          <div class="summary-value">
            <span v-if="ticketStats.loading" class="skeleton" style="display:inline-block;width:40px;height:24px;" />
            <span v-else>{{ ticketStats.open }}</span>
          </div>
          <div class="summary-label">Open Tickets</div>
        </div>
      </div>

      <div class="summary-card">
        <div class="summary-icon amber">
          <Clock :size="20" />
        </div>
        <div class="summary-body">
          <div class="summary-value">
            <span v-if="ticketStats.loading" class="skeleton" style="display:inline-block;width:40px;height:24px;" />
            <span v-else>{{ ticketStats.in_progress }}</span>
          </div>
          <div class="summary-label">In Progress</div>
        </div>
      </div>

      <div class="summary-card">
        <div class="summary-icon green">
          <CheckCircle2 :size="20" />
        </div>
        <div class="summary-body">
          <div class="summary-value">
            <span v-if="ticketStats.loading" class="skeleton" style="display:inline-block;width:40px;height:24px;" />
            <span v-else>{{ ticketStats.resolved }}</span>
          </div>
          <div class="summary-label">Resolved</div>
        </div>
      </div>

      <div class="summary-card">
        <div class="summary-icon red">
          <AlertTriangle :size="20" />
        </div>
        <div class="summary-body">
          <div class="summary-value">
            <span v-if="ticketStats.loading" class="skeleton" style="display:inline-block;width:40px;height:24px;" />
            <span v-else>{{ ticketStats.critical }}</span>
          </div>
          <div class="summary-label">Critical Priority</div>
        </div>
      </div>
    </div>

    <div class="dashboard-grid">
      <!-- Recent Tickets -->
      <div class="card">
        <div class="section-header">
          <h2 class="section-title">
            <Ticket :size="16" />
            Recent Tickets
          </h2>
          <RouterLink to="/tickets" class="btn btn-ghost btn-sm">View all</RouterLink>
        </div>

        <div v-if="tickets.loading" class="skeleton-list">
          <SkeletonCard v-for="i in 3" :key="i" />
        </div>

        <ErrorState
          v-else-if="tickets.error"
          message="Couldn't load tickets."
          :show-retry="true"
          @retry="loadTickets"
        />

        <EmptyState
          v-else-if="!tickets.items.length"
          :icon="Ticket"
          text="No tickets yet — tap + to submit one"
          cta-label="Submit a Ticket"
          @cta="$router.push('/tickets/new')"
        />

        <div v-else class="ticket-list">
          <RouterLink
            v-for="t in tickets.items"
            :key="t.id"
            :to="`/tickets/${t.id}`"
            class="ticket-item"
          >
            <div class="ticket-item-head">
              <span class="ticket-title">{{ t.title }}</span>
              <StatusBadge :status="t.status" />
            </div>
            <div class="ticket-item-meta">
              <PriorityBadge :priority="t.priority" />
              <span class="text-muted text-sm">{{ t.category.replace(/_/g, ' ') }}</span>
              <span class="text-muted text-sm">{{ fmtDate(t.created_at) }}</span>
            </div>
          </RouterLink>
        </div>
      </div>

      <!-- Recent Transactions -->
      <div class="card">
        <div class="section-header">
          <h2 class="section-title">
            <Receipt :size="16" />
            Recent Transactions
          </h2>
          <RouterLink to="/transactions" class="btn btn-ghost btn-sm">View all</RouterLink>
        </div>

        <div v-if="txns.loading" class="skeleton-list">
          <SkeletonCard v-for="i in 3" :key="i" />
        </div>

        <ErrorState
          v-else-if="txns.error"
          message="Couldn't load transactions."
          :show-retry="true"
          @retry="loadTransactions"
        />

        <EmptyState
          v-else-if="!txns.items.length"
          :icon="Receipt"
          text="No transactions found"
          cta-label="Contact Support"
          @cta="$router.push('/tickets/new')"
        />

        <div v-else class="txn-list">
          <RouterLink
            v-for="txn in txns.items"
            :key="txn.id"
            :to="`/transactions/${txn.id}`"
            class="txn-item"
          >
            <img
              v-if="txn.image_url"
              :src="txn.image_url"
              :alt="txn.description"
              class="txn-img"
              width="40"
              height="40"
              @error="($event.target as HTMLImageElement).style.display='none'"
            />
            <div class="txn-body">
              <span class="txn-desc">{{ txn.description }}</span>
              <span class="text-muted text-sm">{{ txn.reference_code }}</span>
            </div>
            <div class="txn-right">
              <span class="txn-amount" :class="txn.type === 'credit' ? 'positive' : ''">
                {{ txn.type === 'credit' ? '+' : '-' }}{{ txn.currency }} {{ txn.amount }}
              </span>
              <StatusBadge :status="txn.status" />
            </div>
          </RouterLink>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import { Ticket, Receipt, Clock, CheckCircle2, AlertTriangle } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { listTickets } from '@/api/tickets'
import { listTransactions } from '@/api/transactions'
import type { SupportTicket, Transaction } from '@/types'
import StatusBadge from '@/components/ui/StatusBadge.vue'
import PriorityBadge from '@/components/ui/PriorityBadge.vue'
import SkeletonCard from '@/components/ui/SkeletonCard.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import ErrorState from '@/components/ui/ErrorState.vue'

const auth = useAuthStore()

const ticketStats = ref({ loading: true, open: 0, in_progress: 0, resolved: 0, critical: 0 })
const tickets = ref<{ loading: boolean; error: boolean; items: SupportTicket[] }>({
  loading: true, error: false, items: []
})
const txns = ref<{ loading: boolean; error: boolean; items: Transaction[] }>({
  loading: true, error: false, items: []
})

function fmtDate(iso: string) {
  return new Date(iso).toLocaleDateString('en-US', { month: 'short', day: 'numeric' })
}

async function loadTickets() {
  tickets.value.loading = true
  tickets.value.error = false
  try {
    const { data } = await listTickets({ limit: 5 })
    tickets.value.items = data.data
    const all = data.data
    ticketStats.value.open = all.filter((t) => t.status === 'open').length
    ticketStats.value.in_progress = all.filter((t) => t.status === 'in_progress').length
    ticketStats.value.resolved = all.filter((t) => t.status === 'resolved').length
    ticketStats.value.critical = all.filter((t) => t.priority === 'critical').length
  } catch {
    tickets.value.error = true
  } finally {
    tickets.value.loading = false
    ticketStats.value.loading = false
  }
}

async function loadTransactions() {
  txns.value.loading = true
  txns.value.error = false
  try {
    const { data } = await listTransactions({ limit: 5 })
    txns.value.items = data.data
  } catch {
    txns.value.error = true
  } finally {
    txns.value.loading = false
  }
}

onMounted(() => {
  loadTickets()
  loadTransactions()
})
</script>

<style scoped>
.summary-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
  margin-bottom: 24px;
}

.summary-card {
  background: white;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  padding: 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  box-shadow: var(--shadow);
}

.summary-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.summary-icon.blue   { background: #dbeafe; color: #1d4ed8; }
.summary-icon.amber  { background: #fef3c7; color: #b45309; }
.summary-icon.green  { background: #dcfce7; color: #166534; }
.summary-icon.red    { background: #fee2e2; color: #991b1b; }

.summary-value {
  font-size: 26px;
  font-weight: 700;
  line-height: 1;
  margin-bottom: 4px;
}

.summary-label {
  font-size: 12px;
  color: var(--color-text-muted);
  font-weight: 500;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
}

.skeleton-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ticket-list {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.ticket-item {
  display: block;
  padding: 12px 0;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
  color: inherit;
  transition: background 0.1s;
}

.ticket-item:last-child {
  border-bottom: none;
}

.ticket-item:hover {
  background: var(--color-surface);
}

.ticket-item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.ticket-title {
  font-weight: 500;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ticket-item-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.txn-list {
  display: flex;
  flex-direction: column;
}

.txn-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid var(--color-border);
  text-decoration: none;
  color: inherit;
}

.txn-item:last-child {
  border-bottom: none;
}

.txn-img {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
  background: var(--color-surface);
}

.txn-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.txn-desc {
  font-size: 13px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.txn-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.txn-amount {
  font-weight: 600;
  font-size: 13px;
  color: var(--color-danger);
  font-family: 'SF Mono', Consolas, monospace;
}

.txn-amount.positive {
  color: var(--color-success);
}

@media (max-width: 900px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}
</style>
