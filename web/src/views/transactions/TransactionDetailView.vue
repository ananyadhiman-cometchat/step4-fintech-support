<template>
  <div>
    <!-- Loading -->
    <div v-if="state.loading">
      <div class="card skeleton-block" style="margin-bottom:16px">
        <div class="skeleton" style="height:22px;width:55%;margin-bottom:14px;" />
        <div class="skeleton" style="height:14px;width:40%;margin-bottom:8px;" />
        <div class="skeleton" style="height:14px;width:30%;" />
      </div>
    </div>

    <ErrorState
      v-else-if="state.error"
      message="Couldn't load this transaction."
      :show-back="true"
    />

    <template v-else-if="txn">
      <div class="page-header">
        <div class="header-left">
          <button class="btn btn-ghost btn-sm" @click="$router.push('/transactions')">
            <ArrowLeft :size="14" />
            Transactions
          </button>
          <h1 class="page-title" style="font-size:18px">{{ txn.description }}</h1>
        </div>
        <div class="header-actions">
          <button
            v-if="auth.hasRole('admin', 'manager')"
            class="btn btn-danger btn-sm"
            @click="showArchive = true"
          >
            <Archive :size="14" />
            Archive
          </button>
        </div>
      </div>

      <div class="detail-grid">
        <div class="detail-main">
          <!-- Transaction Card -->
          <div class="card txn-card">
            <div v-if="txn.image_url" class="txn-image-wrap">
              <img
                :src="txn.image_url"
                :alt="txn.description"
                class="txn-image"
                @error="($event.target as HTMLImageElement).style.display='none'"
              />
            </div>
            <div class="txn-amount-block">
              <span class="big-amount" :class="txn.type === 'credit' ? 'positive' : ''">
                {{ txn.type === 'credit' ? '+' : '-' }}{{ txn.currency }} {{ txn.amount }}
              </span>
              <StatusBadge :status="txn.status" />
            </div>

            <div class="meta-grid">
              <div class="meta-item">
                <span class="meta-label">ID</span>
                <span class="font-mono">{{ txn.id }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Type</span>
                <span style="text-transform:capitalize">{{ txn.type }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Currency</span>
                <span>{{ txn.currency }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Reference</span>
                <span class="font-mono">{{ txn.reference_code }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Date</span>
                <span>{{ fmtDateTime(txn.created_at) }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Customer</span>
                <span class="font-mono">{{ txn.customer_id }}</span>
              </div>
            </div>
          </div>
        </div>

        <div class="detail-sidebar">
          <!-- Status Advance -->
          <div v-if="canAdvanceStatus && nextStatuses.length" class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Advance Status</h2>
            <button
              v-for="s in nextStatuses"
              :key="s.value"
              class="btn btn-secondary"
              style="width:100%;justify-content:center;margin-bottom:6px"
              :disabled="statusSaving"
              @click="doAdvanceStatus(s.value)"
            >
              {{ s.label }}
            </button>
          </div>

          <!-- Edit (admin only) -->
          <div v-if="auth.hasRole('admin')" class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Edit Transaction</h2>
            <div class="form-group" style="margin-bottom:8px">
              <label class="form-label">Amount</label>
              <input v-model="editForm.amount" type="text" class="form-input" />
            </div>
            <div class="form-group" style="margin-bottom:8px">
              <label class="form-label">Description</label>
              <input v-model="editForm.description" type="text" class="form-input" />
            </div>
            <div v-if="editError" class="alert alert-error">{{ editError }}</div>
            <button class="btn btn-primary btn-sm" style="width:100%" :disabled="editSaving" @click="saveEdit">
              {{ editSaving ? 'Saving...' : 'Save Changes' }}
            </button>
          </div>
        </div>
      </div>
    </template>

    <!-- Archive confirm -->
    <div v-if="showArchive" class="overlay" @click.self="showArchive = false">
      <div class="dialog">
        <h2 class="dialog-title">Archive Transaction</h2>
        <p class="dialog-body">Archive this transaction record? It will be hidden from default views.</p>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showArchive = false">Cancel</button>
          <button class="btn btn-danger" :disabled="archiveSaving" @click="doArchive">
            {{ archiveSaving ? 'Archiving...' : 'Archive' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Archive } from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import { getTransaction, updateTransaction, advanceTransactionStatus, archiveTransaction } from '@/api/transactions'
import { extractError } from '@/api/client'
import type { Transaction, TransactionStatus } from '@/types'
import StatusBadge from '@/components/ui/StatusBadge.vue'
import ErrorState from '@/components/ui/ErrorState.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const id = route.params.id as string

const state = reactive({ loading: true, error: false })
const txn = ref<Transaction | null>(null)
const editForm = reactive({ amount: '', description: '' })
const editSaving = ref(false)
const editError = ref('')
const statusSaving = ref(false)
const showArchive = ref(false)
const archiveSaving = ref(false)

const TX_TRANSITIONS: Record<string, { value: TransactionStatus; label: string }[]> = {
  pending:    [{ value: 'processing', label: '→ Processing' }, { value: 'failed', label: '→ Failed' }],
  processing: [{ value: 'completed', label: '→ Completed' }, { value: 'failed', label: '→ Failed' }],
  completed:  [{ value: 'refunded', label: '→ Refunded' }],
}

const canAdvanceStatus = computed(() => auth.hasRole('admin', 'manager'))

const nextStatuses = computed(() => {
  if (!txn.value) return []
  return TX_TRANSITIONS[txn.value.status] ?? []
})

function fmtDateTime(iso: string) {
  return new Date(iso).toLocaleString('en-US', {
    month: 'short', day: 'numeric', year: 'numeric',
    hour: '2-digit', minute: '2-digit'
  })
}

async function load() {
  state.loading = true; state.error = false
  try {
    const { data } = await getTransaction(id)
    txn.value = data
    editForm.amount = data.amount
    editForm.description = data.description
  } catch { state.error = true }
  finally { state.loading = false }
}

async function saveEdit() {
  editSaving.value = true; editError.value = ''
  try {
    const { data } = await updateTransaction(id, { amount: editForm.amount, description: editForm.description })
    txn.value = data
  } catch (err) { editError.value = extractError(err) }
  finally { editSaving.value = false }
}

async function doAdvanceStatus(status: TransactionStatus) {
  statusSaving.value = true
  try {
    const { data } = await advanceTransactionStatus(id, status)
    txn.value = data
  } catch (err) { alert(extractError(err)) }
  finally { statusSaving.value = false }
}

async function doArchive() {
  archiveSaving.value = true
  try {
    await archiveTransaction(id)
    router.push('/transactions')
  } catch (err) { alert(extractError(err)) }
  finally { archiveSaving.value = false; showArchive.value = false }
}

onMounted(load)
</script>

<style scoped>
.header-left { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.header-actions { display: flex; gap: 8px; }

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 280px;
  gap: 16px;
  align-items: start;
}

.txn-card { padding: 24px; }

.txn-image-wrap { margin-bottom: 16px; }

.txn-image {
  width: 80px;
  height: 80px;
  border-radius: 12px;
  object-fit: cover;
  border: 1px solid var(--color-border);
}

.txn-amount-block {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 20px;
}

.big-amount {
  font-size: 32px;
  font-weight: 700;
  font-family: 'SF Mono', Consolas, monospace;
  color: var(--color-danger);
}
.big-amount.positive { color: var(--color-success); }

.meta-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.meta-item { display: flex; flex-direction: column; gap: 4px; }
.meta-label {
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  color: var(--color-text-muted);
}

.section-heading {
  font-size: 13px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: .05em;
  color: var(--color-text-muted);
  margin-bottom: 12px;
}

.skeleton-block { padding: 24px; }

@media (max-width: 900px) {
  .detail-grid { grid-template-columns: 1fr; }
}
</style>
