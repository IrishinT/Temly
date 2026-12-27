<script setup lang="ts">
import { ref, onUnmounted, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'

// Диалог общий для проектов и клиентов: i18nPrefix задаёт набор ключей (title, desc, warning)
const props = withDefaults(defineProps<{
  modelValue: boolean
  itemName?: string
  loading?: boolean
  i18nPrefix?: string
}>(), {
  i18nPrefix: 'projects.deleteDialog'
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'confirm'): void
}>()

const { t } = useI18n()
const HOLD_DURATION_MS = 1500
const progress = ref(0)
const isHolding = ref(false)

let holdStartTime = 0
let animationFrameId: number | null = null

function startHold() {
  if (props.loading) return
  isHolding.value = true
  holdStartTime = performance.now()

  function step(currentTime: number) {
    if (!isHolding.value) return
    const elapsed = currentTime - holdStartTime
    progress.value = Math.min(100, (elapsed / HOLD_DURATION_MS) * 100)

    if (progress.value >= 100) {
      isHolding.value = false
      progress.value = 100
      emit('confirm')
    } else {
      animationFrameId = requestAnimationFrame(step)
    }
  }

  animationFrameId = requestAnimationFrame(step)
}

function cancelHold() {
  if (progress.value >= 100) return
  isHolding.value = false
  progress.value = 0
  if (animationFrameId) {
    cancelAnimationFrame(animationFrameId)
    animationFrameId = null
  }
}

watch(() => props.modelValue, (isOpen) => {
  if (!isOpen) cancelHold()
})

onUnmounted(() => {
  if (animationFrameId) cancelAnimationFrame(animationFrameId)
})
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="440" @update:model-value="emit('update:modelValue', $event)">
    <DialogFrame
      variant="danger"
      class="bg-surface rounded-xl border pa-2 danger-dialog"
      elevation="6"
      header-class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2"
      content-class="px-5 pt-2 pb-4 text-body-2 text-medium-emphasis d-flex flex-column ga-3"
      actions-class="px-5 pb-4 pt-1"
    >
      <template #header>
        <v-icon icon="mdi-alert-octagon" size="24" color="error" />
        {{ t(`${i18nPrefix}.title`) }}
      </template>

      <template #content>
        <p class="mb-0">
          {{ t(`${i18nPrefix}.desc`, { name: itemName }) }}
        </p>
        <p class="mb-0 text-caption opacity-80">
          {{ t(`${i18nPrefix}.warning`) }}
        </p>
      </template>

      <template #actions>
        <DialogActions layout="confirmation">
          <BaseButton kind="secondary" intent="cancel" :disabled="loading" @click="emit('update:modelValue', false)">{{ t('common.cancel') }}</BaseButton>
          <div
            class="hold-button-wrapper flex-1-1 dialog-action--confirm ui-kit-hold-action button--semantic-filled button--semantic-filled-balanced button--danger"
            :class="{ 'is-loading': loading }"
            @pointerdown="startHold"
            @pointerup="cancelHold"
            @pointerleave="cancelHold"
            @contextmenu.prevent
          >
            <div class="hold-progress-fill" :style="{ width: `${progress}%` }"></div>
            <div class="hold-button-label">
              <template v-if="loading">
                <v-progress-circular indeterminate size="18" width="2" color="white" class="mr-2" />
                <span>{{ t('projects.deleteDialog.deleting') }}</span>
              </template>
              <template v-else-if="progress > 0">
                <v-icon icon="mdi-timer-sand" size="18" class="mr-1" />
                <span>{{ t('projects.deleteDialog.holding') }}</span>
              </template>
              <template v-else>
                <v-icon icon="mdi-trash-can-outline" size="18" class="mr-1" />
                <span>{{ t('projects.deleteDialog.holdToConfirm') }}</span>
              </template>
            </div>
          </div>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--surface) !important;
}

.hold-button-wrapper {
  position: relative;
  height: var(--primary-button-height);
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  user-select: none;
  touch-action: none;
  transition: transform var(--motion-standard) ease;
}

.hold-button-wrapper.is-loading {
  pointer-events: none;
  opacity: 0.7;
}

.hold-button-label {
  position: relative;
  z-index: 2;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--type-control-size);
  font-weight: 600;
  color: var(--primary-button-text);
  pointer-events: none;
}
</style>
