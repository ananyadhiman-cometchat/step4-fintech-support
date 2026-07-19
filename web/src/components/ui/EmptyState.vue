<template>
  <div class="empty-state">
    <component :is="icon" :size="40" class="empty-icon" />
    <p class="empty-text">{{ text }}</p>
    <button v-if="ctaLabel" class="btn btn-primary" @click="$emit('cta')">
      {{ ctaLabel }}
    </button>
  </div>
</template>

<script setup lang="ts">
import type { Component } from 'vue'

defineProps<{
  icon: Component
  text: string
  ctaLabel?: string
}>()

defineEmits<{ cta: [] }>()
</script>

<style scoped>
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  gap: 16px;
  text-align: center;
}

.empty-icon {
  color: var(--color-text-light);
}

.empty-text {
  color: var(--color-text-muted);
  font-size: 14px;
  max-width: 300px;
  line-height: 1.5;
}
</style>
