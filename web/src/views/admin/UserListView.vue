<template>
  <div>
    <div class="page-header">
      <h1 class="page-title">Users</h1>
      <button class="btn btn-primary" @click="showCreate = true">
        <Plus :size="16" />
        Create User
      </button>
    </div>

    <!-- Search -->
    <div class="filters">
      <div class="search-wrap">
        <Search :size="16" class="search-icon" />
        <input
          v-model="searchQuery"
          type="search"
          class="form-input search-input"
          placeholder="Search by name or email..."
        />
      </div>
    </div>

    <div class="card" style="padding:0">
      <div v-if="state.loading" class="table-wrap">
        <table>
          <thead><tr>
            <th>User</th><th>Email</th><th>Role</th><th>UID</th><th></th>
          </tr></thead>
          <tbody>
            <SkeletonRow v-for="i in 3" :key="i" :cols="5" />
          </tbody>
        </table>
      </div>

      <ErrorState
        v-else-if="state.error"
        message="Couldn't load users."
        :show-retry="true"
        @retry="load"
      />

      <EmptyState
        v-else-if="!filtered.length"
        :icon="Users"
        text="No users found"
      />

      <div v-else class="table-wrap">
        <table>
          <thead><tr>
            <th>User</th>
            <th>Email</th>
            <th>Role</th>
            <th>UID</th>
            <th>Actions</th>
          </tr></thead>
          <tbody>
            <tr v-for="u in filtered" :key="u.uid">
              <td>
                <div class="user-cell">
                  <img
                    :src="u.avatar_url || `https://i.pravatar.cc/150?u=${u.uid}`"
                    :alt="u.name"
                    class="avatar"
                    width="32"
                    height="32"
                  />
                  <span class="user-name">{{ u.name }}</span>
                </div>
              </td>
              <td class="text-muted">{{ u.email }}</td>
              <td>
                <span class="role-badge" :class="`role-${u.role}`">{{ u.role }}</span>
              </td>
              <td class="font-mono text-muted">{{ u.uid }}</td>
              <td>
                <div class="actions-cell">
                  <button class="btn btn-ghost btn-sm" @click="startEdit(u)">
                    <Edit3 :size="12" />
                    Edit
                  </button>
                  <button class="btn btn-danger btn-sm" @click="startDisable(u)">
                    <UserX :size="12" />
                    Disable
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Create User Modal -->
    <div v-if="showCreate" class="overlay" @click.self="showCreate = false">
      <div class="dialog" style="max-width:480px">
        <h2 class="dialog-title">Create User</h2>
        <div v-if="createError" class="alert alert-error">{{ createError }}</div>
        <div class="form-stack">
          <div class="form-group">
            <label class="form-label">Full Name *</label>
            <input v-model="createForm.name" type="text" class="form-input" placeholder="Jane Smith" />
          </div>
          <div class="form-group">
            <label class="form-label">Email *</label>
            <input v-model="createForm.email" type="email" class="form-input" placeholder="jane@fin.io" />
          </div>
          <div class="form-group">
            <label class="form-label">Password *</label>
            <input v-model="createForm.password" type="password" class="form-input" />
          </div>
          <div class="form-group">
            <label class="form-label">Role *</label>
            <select v-model="createForm.role" class="form-select">
              <option value="">Select role</option>
              <option value="customer">Customer</option>
              <option value="agent">Agent</option>
              <option value="manager">Manager</option>
              <option value="admin">Admin</option>
              <option value="guest">Guest</option>
            </select>
          </div>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showCreate = false">Cancel</button>
          <button class="btn btn-primary" :disabled="createSaving" @click="submitCreate">
            {{ createSaving ? 'Creating...' : 'Create User' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Edit User Modal -->
    <div v-if="showEdit && editTarget" class="overlay" @click.self="showEdit = false">
      <div class="dialog" style="max-width:480px">
        <h2 class="dialog-title">Edit User</h2>
        <div v-if="editError" class="alert alert-error">{{ editError }}</div>
        <div class="form-stack">
          <div class="form-group">
            <label class="form-label">Full Name</label>
            <input v-model="editForm.name" type="text" class="form-input" />
          </div>
          <div class="form-group">
            <label class="form-label">Avatar URL</label>
            <input v-model="editForm.avatar_url" type="url" class="form-input" placeholder="https://..." />
          </div>
        </div>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showEdit = false">Cancel</button>
          <button class="btn btn-primary" :disabled="editSaving" @click="submitEdit">
            {{ editSaving ? 'Saving...' : 'Save Changes' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Disable confirm -->
    <div v-if="showDisable && disableTarget" class="overlay" @click.self="showDisable = false">
      <div class="dialog">
        <h2 class="dialog-title">Disable Account</h2>
        <p class="dialog-body">Disable <strong>{{ disableTarget.name }}</strong>? They will no longer be able to log in.</p>
        <div class="dialog-actions">
          <button class="btn btn-secondary" @click="showDisable = false">Cancel</button>
          <button class="btn btn-danger" :disabled="disableSaving" @click="confirmDisable">
            {{ disableSaving ? 'Disabling...' : 'Disable Account' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus, Search, Edit3, UserX, Users } from 'lucide-vue-next'
import { listUsers, createUser, updateUser, archiveUser } from '@/api/users'
import { extractError } from '@/api/client'
import type { User, Role } from '@/types'
import SkeletonRow from '@/components/ui/SkeletonRow.vue'
import EmptyState from '@/components/ui/EmptyState.vue'
import ErrorState from '@/components/ui/ErrorState.vue'

const state = reactive({ loading: true, error: false, items: [] as User[] })
const searchQuery = ref('')

const filtered = computed(() => {
  const q = searchQuery.value.toLowerCase()
  if (!q) return state.items
  return state.items.filter(u =>
    u.name.toLowerCase().includes(q) || u.email.toLowerCase().includes(q)
  )
})

const showCreate = ref(false)
const createSaving = ref(false)
const createError = ref('')
const createForm = reactive({ name: '', email: '', password: '', role: '' as Role | '' })

const showEdit = ref(false)
const editTarget = ref<User | null>(null)
const editSaving = ref(false)
const editError = ref('')
const editForm = reactive({ name: '', avatar_url: '' })

const showDisable = ref(false)
const disableTarget = ref<User | null>(null)
const disableSaving = ref(false)

async function load() {
  state.loading = true; state.error = false
  try {
    const { data } = await listUsers({ limit: 100 })
    state.items = data.data
  } catch { state.error = true }
  finally { state.loading = false }
}

async function submitCreate() {
  if (!createForm.name || !createForm.email || !createForm.password || !createForm.role) {
    createError.value = 'All fields are required.'
    return
  }
  createSaving.value = true; createError.value = ''
  try {
    const { data } = await createUser({
      name: createForm.name, email: createForm.email,
      password: createForm.password, role: createForm.role as Role
    })
    state.items.unshift(data)
    showCreate.value = false
    Object.assign(createForm, { name: '', email: '', password: '', role: '' })
  } catch (err) { createError.value = extractError(err) }
  finally { createSaving.value = false }
}

function startEdit(u: User) {
  editTarget.value = u
  editForm.name = u.name
  editForm.avatar_url = u.avatar_url ?? ''
  showEdit.value = true
}

async function submitEdit() {
  if (!editTarget.value) return
  editSaving.value = true; editError.value = ''
  try {
    const { data } = await updateUser(editTarget.value.uid, {
      name: editForm.name,
      avatar_url: editForm.avatar_url || undefined
    })
    const idx = state.items.findIndex(u => u.uid === data.uid)
    if (idx >= 0) state.items[idx] = data
    showEdit.value = false
  } catch (err) { editError.value = extractError(err) }
  finally { editSaving.value = false }
}

function startDisable(u: User) {
  disableTarget.value = u
  showDisable.value = true
}

async function confirmDisable() {
  if (!disableTarget.value) return
  disableSaving.value = true
  try {
    await archiveUser(disableTarget.value.uid)
    state.items = state.items.filter(u => u.uid !== disableTarget.value!.uid)
    showDisable.value = false
  } catch (err) { alert(extractError(err)) }
  finally { disableSaving.value = false }
}

onMounted(load)
</script>

<style scoped>
.search-wrap {
  position: relative;
  width: 300px;
}
.search-icon {
  position: absolute;
  left: 10px;
  top: 50%;
  transform: translateY(-50%);
  color: var(--color-text-muted);
  pointer-events: none;
}
.search-input { padding-left: 34px; }

.user-cell { display: flex; align-items: center; gap: 10px; }
.user-name { font-weight: 500; font-size: 13px; }

.role-badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
  text-transform: capitalize;
  background: #f1f5f9;
  color: #475569;
}
.role-badge.role-admin    { background: #fce7f3; color: #9d174d; }
.role-badge.role-manager  { background: #ede9fe; color: #6d28d9; }
.role-badge.role-agent    { background: #dbeafe; color: #1d4ed8; }
.role-badge.role-customer { background: #dcfce7; color: #166534; }

.actions-cell { display: flex; gap: 6px; }

.form-stack { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
</style>
