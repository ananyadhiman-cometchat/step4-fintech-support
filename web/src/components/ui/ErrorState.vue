<template>
  <div class="error-state">
    <AlertCircle :size="36" class="error-icon" />
    <p class="error-text">{{ message }}</p>
    <button v-if="showRetry" class="btn btn-secondary" @click="$emit('retry')">
      <RefreshCw :size="14" />
      Retry
    </button>
    <button v-if="showBack" class="btn btn-secondary" @click="router.back()">
      <ArrowLeft :size="14" />
      Back
    </button>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { AlertCircle, RefreshCw, ArrowLeft } from 'lucide-vue-next'

const router = useRouter()

withDefaults(defineProps<{
  message?: string
  showRetry?: boolean
  showBack?: boolean
}>(), {
  message: 'Something went wrong.',
  showRetry: false,
  showBack: false
})

defineEmits<{ retry: [] }>()
</script>

<style scoped>
.error-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  gap: 14px;
  text-align: center;
}

.error-icon {
  color: var(--color-danger);
}

.error-text {
  color: var(--color-text-muted);
  font-size: 14px;
}
</style>
