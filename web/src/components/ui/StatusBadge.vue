<template>
  <span class="badge" :class="`badge-${color}`">{{ label }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { TicketStatus, TransactionStatus } from '@/types'

const props = defineProps<{
  status: TicketStatus | TransactionStatus
  type?: 'ticket' | 'transaction'
}>()

const statusMap: Record<string, { label: string; color: string }> = {
  open:           { label: 'Open',           color: 'blue' },
  assigned:       { label: 'Assigned',       color: 'indigo' },
  in_progress:    { label: 'In Progress',    color: 'amber' },
  pending_review: { label: 'Pending Review', color: 'orange' },
  resolved:       { label: 'Resolved',       color: 'green' },
  closed:         { label: 'Closed',         color: 'gray' },
  cancelled:      { label: 'Cancelled',      color: 'red' },
  pending:        { label: 'Pending',        color: 'amber' },
  processing:     { label: 'Processing',     color: 'blue' },
  completed:      { label: 'Completed',      color: 'green' },
  refunded:       { label: 'Refunded',       color: 'purple' },
  failed:         { label: 'Failed',         color: 'red' },
}

const label = computed(() => statusMap[props.status]?.label ?? props.status)
const color = computed(() => statusMap[props.status]?.color ?? 'gray')
</script>

<style scoped>
.badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
  text-transform: capitalize;
}
.badge-blue     { background: #dbeafe; color: #1d4ed8; }
.badge-indigo   { background: #e0e7ff; color: #4338ca; }
.badge-amber    { background: #fef3c7; color: #b45309; }
.badge-orange   { background: #ffedd5; color: #c2410c; }
.badge-green    { background: #dcfce7; color: #166534; }
.badge-gray     { background: #f1f5f9; color: #475569; }
.badge-red      { background: #fee2e2; color: #991b1b; }
.badge-purple   { background: #f3e8ff; color: #7e22ce; }
</style>
