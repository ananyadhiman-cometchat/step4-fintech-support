<template>
  <span class="priority" :class="`priority-${props.priority}`">{{ label }}</span>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { TicketPriority } from '@/types'

const props = defineProps<{ priority: TicketPriority }>()

const map: Record<TicketPriority, string> = {
  low: 'Low',
  medium: 'Medium',
  high: 'High',
  critical: 'Critical'
}

const label = computed(() => map[props.priority] ?? props.priority)
</script>

<style scoped>
.priority {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 20px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
}
.priority-low      { background: #f1f5f9; color: #475569; }
.priority-medium   { background: #dbeafe; color: #1d4ed8; }
.priority-high     { background: #ffedd5; color: #c2410c; }
.priority-critical { background: #fee2e2; color: #991b1b; }
</style>
