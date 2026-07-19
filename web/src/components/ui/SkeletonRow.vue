<template>
  <tr class="skeleton-row">
    <td v-for="i in cols" :key="i">
      <div class="skeleton" :style="{ width: widths[i - 1] || '80%', height: '16px' }" />
    </td>
  </tr>
</template>

<script setup lang="ts">
withDefaults(defineProps<{
  cols?: number
  widths?: string[]
}>(), {
  cols: 5,
  widths: () => []
})
</script>

<style scoped>
.skeleton-row td {
  padding: 14px;
  border-bottom: 1px solid var(--color-border);
}
</style>
