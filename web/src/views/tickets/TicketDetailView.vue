<template>
  <div>
    <!-- Loading -->
    <div v-if="state.loading">
      <div class="skeleton-header card" style="margin-bottom:16px">
        <div class="skeleton" style="height:22px;width:60%;margin-bottom:12px;" />
        <div class="skeleton" style="height:14px;width:40%;margin-bottom:8px;" />
        <div class="skeleton" style="height:14px;width:30%;" />
      </div>
      <div class="skeleton-body card">
        <div class="skeleton" style="height:14px;width:100%;margin-bottom:8px;" />
        <div class="skeleton" style="height:14px;width:95%;margin-bottom:8px;" />
        <div class="skeleton" style="height:14px;width:80%;" />
      </div>
    </div>

    <!-- Error -->
    <ErrorState
      v-else-if="state.error"
      message="Couldn't load this ticket."
      :show-back="true"
    />

    <template v-else-if="ticket">
      <!-- Header -->
      <div class="page-header">
        <div class="header-left">
          <button class="btn btn-ghost btn-sm" @click="$router.push('/tickets')">
            <ArrowLeft :size="14" />
            Tickets
          </button>
          <h1 class="page-title" style="font-size:18px;">{{ ticket.title }}</h1>
        </div>
        <div class="header-actions">
          <button
            v-if="canEdit"
            class="btn btn-secondary btn-sm"
            @click="editMode = true"
          >
            <Edit3 :size="14" />
            Edit
          </button>
          <button
            v-if="canCancel"
            class="btn btn-danger btn-sm"
            @click="showCancelDialog = true"
          >
            <XCircle :size="14" />
            Cancel Ticket
          </button>
          <button
            v-if="canDelete"
            class="btn btn-danger btn-sm"
            @click="showDeleteDialog = true"
          >
            <Trash2 :size="14" />
            Delete
          </button>
        </div>
      </div>

      <div class="detail-grid">
        <!-- Main content -->
        <div class="detail-main">
          <!-- Meta card -->
          <div class="card" style="margin-bottom:16px">
            <div class="meta-grid">
              <div class="meta-item">
                <span class="meta-label">Status</span>
                <StatusBadge :status="ticket.status" />
              </div>
              <div class="meta-item">
                <span class="meta-label">Priority</span>
                <PriorityBadge :priority="ticket.priority" />
              </div>
              <div class="meta-item">
                <span class="meta-label">Category</span>
                <span>{{ ticket.category.replace(/_/g, ' ') }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">ID</span>
                <span class="font-mono">{{ ticket.id }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Created</span>
                <span>{{ fmtDateTime(ticket.created_at) }}</span>
              </div>
              <div class="meta-item">
                <span class="meta-label">Updated</span>
                <span>{{ fmtDateTime(ticket.updated_at) }}</span>
              </div>
            </div>
          </div>

          <!-- Description -->
          <div class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Description</h2>
            <div v-if="!editMode" class="description-text">{{ ticket.description }}</div>
            <div v-else class="edit-form">
              <textarea v-model="editForm.description" class="form-textarea" rows="5" />
              <div v-if="editError" class="alert alert-error">{{ editError }}</div>
              <div class="edit-actions">
                <button class="btn btn-secondary btn-sm" @click="cancelEdit">Cancel</button>
                <button class="btn btn-primary btn-sm" :disabled="editSaving" @click="saveEdit">
                  {{ editSaving ? 'Saving...' : 'Save' }}
                </button>
              </div>
            </div>
          </div>

          <!-- Attachment -->
          <div v-if="ticket.attachment_url" class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Attachment</h2>
            <img
              :src="ticket.attachment_url"
              alt="Ticket attachment"
              class="attachment-img"
              @error="($event.target as HTMLImageElement).style.display='none'"
            />
          </div>

          <!-- Notes -->
          <div class="card">
            <h2 class="section-heading">Notes</h2>

            <div v-if="notesState.loading" class="text-muted text-sm">Loading notes...</div>
            <div v-else-if="!notes.length" class="text-muted text-sm" style="padding:8px 0">No notes yet.</div>
            <div v-else class="notes-list">
              <div
                v-for="note in notes"
                :key="note.id"
                class="note"
                :class="{ internal: note.is_internal }"
              >
                <div class="note-header">
                  <span class="note-author">{{ note.author?.name ?? note.author_id }}</span>
                  <span v-if="note.is_internal" class="internal-tag">Internal</span>
                  <span class="note-date text-sm text-muted">{{ fmtDateTime(note.created_at) }}</span>
                </div>
                <p class="note-content">{{ note.content }}</p>
              </div>
            </div>

            <!-- Add note -->
            <div v-if="canAddNote" class="add-note-form">
              <h3 style="font-size:13px;font-weight:600;margin-bottom:10px;">Add Note</h3>
              <textarea
                v-model="newNote.content"
                class="form-textarea"
                rows="3"
                placeholder="Write a note..."
              />
              <div class="note-options">
                <label class="checkbox-label">
                  <input v-model="newNote.is_internal" type="checkbox" />
                  Internal note (not visible to customer)
                </label>
                <button
                  class="btn btn-primary btn-sm"
                  :disabled="!newNote.content.trim() || noteSaving"
                  @click="submitNote"
                >
                  {{ noteSaving ? 'Adding...' : 'Add Note' }}
                </button>
              </div>
              <div v-if="noteError" class="alert alert-error" style="margin-top:8px">{{ noteError }}</div>
            </div>
          </div>
        </div>

        <!-- Sidebar -->
        <div class="detail-sidebar">
          <!-- Status Advance -->
          <div v-if="nextStatuses.length" class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Advance Status</h2>
            <div class="status-actions">
              <button
                v-for="s in nextStatuses"
                :key="s.value"
                class="btn btn-secondary"
                style="width:100%;justify-content:center;margin-bottom:6px"
                :disabled="statusSaving"
                @click="advanceStatus(s.value)"
              >
                {{ s.label }}
              </button>
            </div>
          </div>

          <!-- Linked Transaction -->
          <div v-if="ticket.linked_transaction_id" class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Linked Transaction</h2>
            <RouterLink :to="`/transactions/${ticket.linked_transaction_id}`" class="link-card">
              <Receipt :size="16" />
              <span>{{ ticket.linked_transaction_id }}</span>
              <ExternalLink :size="12" />
            </RouterLink>
          </div>

          <!-- Assigned Agent -->
          <div class="card" style="margin-bottom:16px">
            <h2 class="section-heading">Assigned Agent</h2>
            <div v-if="ticket.assigned_agent_id" class="agent-info">
              <User :size="16" />
              <span>{{ ticket.assigned_agent?.name ?? ticket.assigned_agent_id }}</span>
            </div>
            <span v-else class="text-muted text-sm">Unassigned</span>

            <div v-if="canAssign" class="assign-form" style="margin-top:12px">
              <input
                v-model="assignAgentId"
                type="text"
                class="form-input"
                placeholder="Agent UID (fin-usr-...)"
              />
              <button
                class="btn btn-secondary btn-sm"
                style="margin-top:6px;width:100%"
                :disabled="!assignAgentId.trim() || assignSaving"
                @click="assignAgent"
              >
                {{ assignSaving ? 'Assigning...' : 'Assign Agent' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- Cancel Confirm Dialog -->
    <div v-if="showCancelDialog" class="overlay" @click.self="showCancelDialog = false">
      <div class="dialog">
        <h2 class="dialog-title">Cancel Ticket</h2>
        <p class="dialog-body">Are you sure you want to cancel this ticket? This action cannot be undone.</p>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showCancelDialog = false">Keep Ticket</button>
          <button class="btn btn-danger" :disabled="statusSaving" @click="cancelTicket">
            {{ statusSaving ? 'Cancelling...' : 'Cancel Ticket' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Delete Dialog -->
    <div v-if="showDeleteDialog" class="overlay" @click.self="showDeleteDialog = false">
      <div class="dialog">
        <h2 class="dialog-title">Delete Ticket</h2>
        <p class="dialog-body">This will permanently delete the ticket. Continue?</p>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showDeleteDialog = false">Cancel</button>
          <button class="btn btn-danger" :disabled="deleteSaving" @click="deleteTicket">
            {{ deleteSaving ? 'Deleting...' : 'Delete' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import {
  ArrowLeft, Edit3, XCircle, Trash2, Receipt, ExternalLink, User
} from 'lucide-vue-next'
import { useAuthStore } from '@/stores/auth'
import {
  getTicket,
  advanceTicketStatus,
  updateTicket,
  deleteTicket as apiDeleteTicket,
  listNotes,
  addNote
} from '@/api/tickets'
import { extractError } from '@/api/client'
import type { SupportTicket, TicketNote, TicketStatus } from '@/types'
import StatusBadge from '@/components/ui/StatusBadge.vue'
import PriorityBadge from '@/components/ui/PriorityBadge.vue'
import ErrorState from '@/components/ui/ErrorState.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const id = route.params.id as string

const state = reactive({ loading: true, error: false })
const ticket = ref<SupportTicket | null>(null)
const notes = ref<TicketNote[]>([])
const notesState = reactive({ loading: false })

const editMode = ref(false)
const editForm = reactive({ description: '' })
const editSaving = ref(false)
const editError = ref('')

const showCancelDialog = ref(false)
const showDeleteDialog = ref(false)
const statusSaving = ref(false)
const deleteSaving = ref(false)

const assignAgentId = ref('')
const assignSaving = ref(false)

const newNote = reactive({ content: '', is_internal: false })
const noteSaving = ref(false)
const noteError = ref('')

function fmtDateTime(iso: string) {
  return new Date(iso).toLocaleString('en-US', {
    month: 'short', day: 'numeric', year: 'numeric',
    hour: '2-digit', minute: '2-digit'
  })
}

const canEdit = computed(() => {
  if (!ticket.value) return false
  const role = auth.role
  if (role === 'admin' || role === 'manager') return true
  if (role === 'agent') return true
  if (role === 'customer') return ['open', 'assigned'].includes(ticket.value.status)
  return false
})

const canCancel = computed(() => {
  if (!ticket.value) return false
  const cancelable = ['open', 'assigned', 'in_progress']
  if (auth.role === 'customer') return cancelable.includes(ticket.value.status)
  return false
})

const canDelete = computed(() =>
  auth.hasRole('admin', 'manager') && ticket.value?.status !== undefined
)

const canAddNote = computed(() => auth.hasRole('admin', 'manager', 'agent'))

const canAssign = computed(() => auth.hasRole('admin', 'manager'))

const STATUS_TRANSITIONS: Record<string, { value: TicketStatus; label: string }[]> = {
  open:           [{ value: 'assigned', label: '→ Assign' }],
  assigned:       [{ value: 'in_progress', label: '→ Start Progress' }],
  in_progress:    [{ value: 'pending_review', label: '→ Submit for Review' }],
  pending_review: [{ value: 'resolved', label: '→ Approve / Resolve' }, { value: 'in_progress', label: '→ Reject (back to In Progress)' }],
  resolved:       [{ value: 'closed', label: '→ Close' }],
}

const nextStatuses = computed(() => {
  if (!ticket.value) return []
  const role = auth.role
  if (!['admin', 'manager', 'agent'].includes(role ?? '')) return []
  return STATUS_TRANSITIONS[ticket.value.status] ?? []
})

async function load() {
  state.loading = true
  state.error = false
  try {
    const [tkRes] = await Promise.all([
      getTicket(id),
    ])
    ticket.value = tkRes.data
    editForm.description = tkRes.data.description
    assignAgentId.value = tkRes.data.assigned_agent_id ?? ''
    loadNotes()
  } catch {
    state.error = true
  } finally {
    state.loading = false
  }
}

async function loadNotes() {
  notesState.loading = true
  try {
    const { data } = await listNotes(id)
    // /api/tickets/{id}/notes returns a BARE array (both mobile clients decode it that way);
    // reading `data.data` yielded undefined, and the `!notes.length` guard below then threw
    // "Cannot read properties of undefined (reading 'length')", blanking the whole detail page.
    // Accept either shape so an enveloped response would not break it either.
    notes.value = Array.isArray(data) ? data : (data?.data ?? [])
  } finally {
    notesState.loading = false
  }
}

async function saveEdit() {
  editSaving.value = true
  editError.value = ''
  try {
    const { data } = await updateTicket(id, { description: editForm.description })
    ticket.value = data
    editMode.value = false
  } catch (err) {
    editError.value = extractError(err)
  } finally {
    editSaving.value = false
  }
}

function cancelEdit() {
  editMode.value = false
  editForm.description = ticket.value?.description ?? ''
}

async function advanceStatus(status: TicketStatus) {
  statusSaving.value = true
  try {
    const { data } = await advanceTicketStatus(id, status)
    ticket.value = data
  } catch (err) {
    alert(extractError(err))
  } finally {
    statusSaving.value = false
  }
}

async function cancelTicket() {
  statusSaving.value = true
  try {
    const { data } = await advanceTicketStatus(id, 'cancelled')
    ticket.value = data
    showCancelDialog.value = false
  } catch (err) {
    alert(extractError(err))
  } finally {
    statusSaving.value = false
  }
}

async function deleteTicket() {
  deleteSaving.value = true
  try {
    await apiDeleteTicket(id, auth.role === 'admin')
    router.push('/tickets')
  } catch (err) {
    alert(extractError(err))
  } finally {
    deleteSaving.value = false
    showDeleteDialog.value = false
  }
}

async function assignAgent() {
  assignSaving.value = true
  try {
    const { data } = await updateTicket(id, { assigned_agent_id: assignAgentId.value })
    ticket.value = data
  } catch (err) {
    alert(extractError(err))
  } finally {
    assignSaving.value = false
  }
}

async function submitNote() {
  noteSaving.value = true
  noteError.value = ''
  try {
    const { data } = await addNote(id, newNote.content, newNote.is_internal)
    notes.value.unshift(data)
    newNote.content = ''
    newNote.is_internal = false
  } catch (err) {
    noteError.value = extractError(err)
  } finally {
    noteSaving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.header-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1fr 280px;
  gap: 16px;
  align-items: start;
}

.section-heading {
  font-size: 13px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: .05em;
  color: var(--color-text-muted);
  margin-bottom: 12px;
}

.meta-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 14px;
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.meta-label {
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  color: var(--color-text-muted);
}

.description-text {
  white-space: pre-wrap;
  line-height: 1.6;
  color: var(--color-text);
}

.edit-form {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.edit-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.attachment-img {
  max-width: 100%;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
}

.notes-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
}

.note {
  padding: 12px;
  background: var(--color-surface);
  border-radius: var(--radius-sm);
  border-left: 3px solid var(--color-border);
}

.note.internal {
  background: #fefce8;
  border-left-color: var(--color-warning);
}

.note-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.note-author {
  font-weight: 600;
  font-size: 13px;
}

.internal-tag {
  font-size: 10px;
  font-weight: 600;
  background: #fef3c7;
  color: #92400e;
  padding: 1px 6px;
  border-radius: 10px;
}

.note-date {
  margin-left: auto;
}

.note-content {
  font-size: 13px;
  line-height: 1.5;
  white-space: pre-wrap;
}

.add-note-form {
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--color-border);
}

.note-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  cursor: pointer;
}

.status-actions {
  display: flex;
  flex-direction: column;
}

.link-card {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  text-decoration: none;
  color: var(--color-text);
  font-size: 13px;
  font-family: 'SF Mono', Consolas, monospace;
  transition: background 0.15s;
}

.link-card:hover {
  background: #dbeafe;
}

.agent-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}

.assign-form {
  display: flex;
  flex-direction: column;
}

.skeleton-header,
.skeleton-body {
  margin-bottom: 16px;
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .meta-grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>
