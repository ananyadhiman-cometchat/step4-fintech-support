<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <button class="btn btn-ghost btn-sm" @click="$router.back()">
          <ArrowLeft :size="14" />
          Back
        </button>
        <h1 class="page-title">New Ticket</h1>
      </div>
    </div>

    <div class="card form-card">
      <div v-if="error" class="alert alert-error">{{ error }}</div>

      <form @submit.prevent="handleSubmit">
        <div class="form-grid">
          <div class="form-group" style="grid-column:1/-1">
            <label class="form-label">Title <span class="required">*</span></label>
            <input
              v-model="form.title"
              type="text"
              class="form-input"
              placeholder="Brief summary of the issue"
              maxlength="120"
              required
            />
            <span class="char-count">{{ form.title.length }}/120</span>
          </div>

          <div class="form-group">
            <label class="form-label">Category <span class="required">*</span></label>
            <select v-model="form.category" class="form-select" required>
              <option value="">Select category</option>
              <option value="account_access">Account Access</option>
              <option value="transaction_dispute">Transaction Dispute</option>
              <option value="fraud_report">Fraud Report</option>
              <option value="product_inquiry">Product Inquiry</option>
              <option value="other">Other</option>
            </select>
          </div>

          <div class="form-group">
            <label class="form-label">Priority <span class="required">*</span></label>
            <select v-model="form.priority" class="form-select" required>
              <option value="">Select priority</option>
              <option value="low">Low</option>
              <option value="medium">Medium</option>
              <option value="high">High</option>
              <option value="critical">Critical</option>
            </select>
          </div>

          <div class="form-group" style="grid-column:1/-1">
            <label class="form-label">Description <span class="required">*</span></label>
            <textarea
              v-model="form.description"
              class="form-textarea"
              placeholder="Describe your issue in detail..."
              rows="5"
              required
            />
          </div>

          <div class="form-group">
            <label class="form-label">Linked Transaction ID (optional)</label>
            <input
              v-model="form.linked_transaction_id"
              type="text"
              class="form-input"
              placeholder="fin-txn-..."
            />
          </div>

          <div class="form-group">
            <label class="form-label">Attachment URL (optional)</label>
            <input
              v-model="form.attachment_url"
              type="url"
              class="form-input"
              placeholder="https://..."
            />
          </div>
        </div>

        <div class="form-actions">
          <button type="button" class="btn btn-secondary" @click="$router.back()">Cancel</button>
          <button type="submit" class="btn btn-primary" :disabled="loading">
            <span v-if="loading">Submitting...</span>
            <span v-else>Submit Ticket</span>
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft } from 'lucide-vue-next'
import { createTicket } from '@/api/tickets'
import { extractError } from '@/api/client'
import type { TicketCategory, TicketPriority } from '@/types'

const router = useRouter()
const loading = ref(false)
const error = ref('')

const form = reactive({
  title: '',
  description: '',
  category: '' as TicketCategory | '',
  priority: '' as TicketPriority | '',
  linked_transaction_id: '',
  attachment_url: '',
})

async function handleSubmit() {
  if (!form.category || !form.priority) {
    error.value = 'Please select a category and priority.'
    return
  }
  error.value = ''
  loading.value = true
  try {
    const { data } = await createTicket({
      title: form.title,
      description: form.description,
      category: form.category as TicketCategory,
      priority: form.priority as TicketPriority,
      linked_transaction_id: form.linked_transaction_id || undefined,
      attachment_url: form.attachment_url || undefined,
    })
    router.push(`/tickets/${data.id}`)
  } catch (err) {
    error.value = extractError(err)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.form-card {
  max-width: 760px;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 24px;
}

.char-count {
  font-size: 11px;
  color: var(--color-text-light);
  text-align: right;
}

.required {
  color: var(--color-danger);
}

.form-actions {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  padding-top: 8px;
  border-top: 1px solid var(--color-border);
}

@media (max-width: 600px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
