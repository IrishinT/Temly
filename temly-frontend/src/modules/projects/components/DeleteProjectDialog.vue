<script setup lang="ts">
import { ref, onUnmounted, watch } from 'vue'

const props = defineProps<{
  modelValue: boolean
  projectName?: string
  loading?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'confirm'): void
}>()

const HOLD_DURATION_MS = 1500 // 1.5 секунды на удержание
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
    <v-card class="bg-surface rounded-xl border pa-2 danger-dialog" elevation="6">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2">
        <v-icon icon="mdi-alert-octagon" size="24" color="error" />
        Удалить проект навсегда?
      </v-card-title>

      <v-card-text class="px-5 pt-2 pb-4 text-body-2 text-medium-emphasis d-flex flex-column ga-3">
        <p class="mb-0">
          Вы собираетесь безвозвратно уничтожить проект <b class="text-h">"{{ projectName }}"</b>.
        </p>
        <p class="mb-0 text-caption opacity-80">
          Это действие нельзя отменить. Записи времени, привязанные к этому проекту, потеряют связь с ним.
        </p>
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-1 d-flex ga-3">
        <!-- Кнопка безопасной отмены -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
          :disabled="loading"
          @click="emit('update:modelValue', false)"
        >
          Отмена
        </v-btn>

        <!-- Кнопка с эффектом удержания (Hold-to-confirm) -->
        <div
          class="hold-button-wrapper flex-1-1"
          :class="{ 'is-loading': loading }"
          @pointerdown="startHold"
          @pointerup="cancelHold"
          @pointerleave="cancelHold"
          @contextmenu.prevent
        >
          <!-- Фоновая шкала прогресса -->
          <div
            class="hold-progress-bar"
            :style="{ width: `${progress}%` }"
          ></div>

          <div class="hold-button-label">
            <template v-if="loading">
              <v-progress-circular indeterminate size="18" width="2" color="white" class="mr-2" />
              <span>Удаление...</span>
            </template>
            <template v-else-if="progress > 0">
              <v-icon icon="mdi-timer-sand" size="18" class="mr-1" />
              <span>Держите...</span>
            </template>
            <template v-else>
              <v-icon icon="mdi-trash-can-outline" size="18" class="mr-1" />
              <span>Удерживайте</span>
            </template>
          </div>
        </div>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--code-bg) !important;
}

.danger-dialog {
  border-color: rgba(239, 68, 68, 0.35) !important;
}

.text-h {
  color: var(--text-h);
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--text-h) !important;
}

/* Кнопка с удержанием */
.hold-button-wrapper {
  position: relative;
  height: 44px;
  background: rgba(239, 68, 68, 0.15);
  border: 1px solid rgba(239, 68, 68, 0.4);
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  user-select: none;
  touch-action: none;
  transition: transform 0.1s ease, border-color 0.2s ease;
}

.hold-button-wrapper:hover {
  border-color: #ef4444;
}

.hold-button-wrapper:active {
  transform: scale(0.98);
}

.hold-button-wrapper.is-loading {
  pointer-events: none;
  opacity: 0.7;
}

/* Анимация заливки красным слева направо */
.hold-progress-bar {
  position: absolute;
  top: 0;
  left: 0;
  height: 100%;
  background: #ef4444;
  transition: width 0.05s linear;
  pointer-events: none;
}

.hold-button-label {
  position: relative;
  z-index: 2;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.9rem;
  font-weight: 700;
  color: #ffffff;
  pointer-events: none;
}
</style>