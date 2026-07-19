<template>
  <div>
    <div class="page-header">
      <h1 class="page-title">Transactions</h1>
      <button
        v-if="auth.canCreateTransactions()"
        class="btn btn-primary"
        @click="showCreate = true"
      >
        <Plus :size="16" />
        New Transaction
      </button>
    </div>

    <!-- Filters -->
    <div class="filters">
      <select v-model="filters.status" class="form-select" style="width:160px" @change="load">
        <option value="">All Statuses</option>
        <option value="pending">Pending</option>
        <option value="processing">Processing</option>
        <option value="completed">Completed</option>
        <option value="refunded">Refunded</option>
        <option value="failed">Failed</option>
      </select>
      <select v-model="filters.type" class="form-select" style="width:140px" @change="load">
        <option value="">All Types</option>
        <option value="debit">Debit</option>
        <option value="credit">Credit</option>
        <option value="refund">Refund</option>
        <option value="transfer">Transfer</option>
      </select>
    </div>

    <div class="card" style="padding:0">
      <div v-if="state.loading" class="table-wrap">
        <table>
          <thead><tr>
            <th>ID</th><th>Description</th><th>Amount</th><th>Type</th><th>Status</th><th>Date</th>
          </tr></thead>
          <tbody>
            <SkeletonRow v-for="i in 3" :key="i" :cols="6" />
          </tbody>
        </table>
      </div>

      <ErrorState
        v-else-if="state.error"
        message="Couldn't load transactions."
        :show-retry="true"
        @retry="load"
      />

      <EmptyState
        v-else-if="!state.items.length"
        :icon="CreditCard"
        text="No transactions found"
        cta-label="Contact Support"
        @cta="$router.push('/tickets/new')"
      />

      <div v-else class="table-wrap">
        <table>
          <thead><tr>
            <th>ID</th>
            <th>Description</th>
            <th>Amount</th>
            <th>Type</th>
            <th>Status</th>
            <th>Date</th>
            <th></th>
          </tr></thead>
          <tbody>
            <tr
              v-for="txn in state.items"
              :key="txn.id"
              class="clickable-row"
              @click="$router.push(`/transactions/${txn.id}`)"
            >
              <td class="font-mono text-muted">{{ txn.id }}</td>
              <td style="max-width:220px">
                <div class="txn-cell">
                  <img
                    v-if="txn.image_url"
                    :src="txn.image_url"
                    :alt="txn.description"
                    width="28"
                    height="28"
                    style="border-radius:6px;object-fit:cover;flex-shrink:0"
                    @error="($event.target as HTMLImageElement).style.display='none'"
                  />
                  <span class="truncate">{{ txn.description }}</span>
                </div>
              </td>
              <td>
                <span class="amount" :class="txn.type === 'credit' ? 'positive' : ''">
                  {{ txn.type === 'credit' ? '+' : '-' }}{{ txn.currency }} {{ txn.amount }}
                </span>
              </td>
              <td class="text-muted" style="text-transform:capitalize">{{ txn.type }}</td>
              <td><StatusBadge :status="txn.status" /></td>
              <td class="text-muted text-sm">{{ fmtDate(txn.created_at) }}</td>
              <td><ChevronRight :size="16" class="text-muted" /></td>
            </tr>
          </tbody>
        </table>
      </div>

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

    <!-- Create Transaction Modal -->
    <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
      <div class="dialog" style="max-width:560px">
        <h2 class="dialog-title">New Transaction</h2>
        <div v-if="createError" class="alert alert-error">{{ createError }}</div>
        <div class="form-grid">
          <div class="form-group">
            <label class="form-label">Customer UID *</label>
            <input v-model="createForm.customer_id" type="text" class="form-input" placeholder="fin-usr-..." />
          </div>
          <div class="form-group">
            <label class="form-label">Type *</label>
            <select v-model="createForm.type" class="form-select">
              <option value="">Select</option>
              <option value="debit">Debit</option>
              <option value="credit">Credit</option>
              <option value="refund">Refund</option>
              <option value="transfer">Transfer</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">Amount *</label>
            <input v-model="createForm.amount" type="text" class="form-input" placeholder="0.00" />
          </div>
          <div class="form-group">
            <label class="form-label">Currency *</label>
            <input v-model="createForm.currency" type="text" class="form-input" placeholder="USD" maxlength="3" />
          </div>
          <div class="form-group" style="grid-column:1/-1">
            <label class="form-label">Description *</label>
            <input v-model="createForm.description" type="text" class="form-input" placeholder="Purpose / merchant" />
          </div>
          <div class="form-group" style="grid-column:1/-1">
            <label class="form-label">Reference Code *</label>
            <input v-model="createForm.reference_code" type="text" class="form-input" placeholder="REF-..." />
          </div>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showCreate = false">Cancel</button>
          <button class="btn btn-primary" :disabled="createSaving" @click="submitCreate">
            {{ createSaving ? 'Creating...' : 'Create' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Plus, ChevronRight, ChevronLeft, CreditCard } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { listTransactions, createTransaction } from '@/api/transactions'
import { extractError } from '@/api/client'
import type { Transaction, TransactionType } from '@/types'
import StatusBadge from '@/components/ui/StatusBadge.vue'
import SkeletonRow from '@/components/ui/SkeletonRow.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import ErrorState from '@/components/ui/ErrorState.vue'

const auth = useAuthStore()

const filters = reactive({ status: '', type: '' })
const state = reactive({
  loading: true, error: false,
  items: [] as Transaction[],
  page: 1, limit: 20, total: 0
})

const showCreate = ref(false)
const createSaving = ref(false)
const createError = ref('')
const createForm = reactive({
  customer_id: '', amount: '', currency: 'USD',
  type: '' as TransactionType | '', description: '', reference_code: ''
})

function fmtDate(iso: string) {
  return new Date(iso).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
}

async function load() {
  state.loading = true; state.error = false
  try {
    const { data } = await listTransactions({
      status: filters.status || undefined,
      type: filters.type || undefined,
      page: state.page, limit: state.limit
    })
    state.items = data.data
    state.total = data.pagination.total
  } catch { state.error = true }
  finally { state.loading = false }
}

function changePage(d: number) { state.page += d; load() }

async function submitCreate() {
  if (!createForm.customer_id || !createForm.type || !createForm.amount || !createForm.description) {
    createError.value = 'Please fill all required fields.'
    return
  }
  createSaving.value = true; createError.value = ''
  try {
    await createTransaction({
      customer_id: createForm.customer_id,
      amount: createForm.amount,
      currency: createForm.currency,
      type: createForm.type as TransactionType,
      description: createForm.description,
      reference_code: createForm.reference_code
    })
    showCreate.value = false
    load()
  } catch (err) { createError.value = extractError(err) }
  finally { createSaving.value = false }
}

onMounted(load)
</script>

<style scoped>
.clickable-row { cursor: pointer; }

.txn-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.amount {
  font-family: 'SF Mono', Consolas, monospace;
  font-weight: 600;
  font-size: 13px;
  color: var(--color-danger);
}
.amount.positive { color: var(--color-success); }

.pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 14px;
  border-top: 1px solid var(--color-border);
}
.page-info { font-size: 13px; color: var(--color-text-muted); }

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 16px;
}
</style>
