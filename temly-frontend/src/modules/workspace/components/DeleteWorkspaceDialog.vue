<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useMutation } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'

const props = defineProps<{
  modelValue: boolean
  workspaceName?: string
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const confirmName = ref('')
const isConfirmed = ref(false)

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      confirmName.value = ''
      isConfirmed.value = false
    }
  }
)

const isNameMatched = computed(() => {
  return confirmName.value.trim() === (props.workspaceName || '').trim()
})

const isDeleteAllowed = computed(() => isNameMatched.value && isConfirmed.value)

const deleteMutation = useMutation({
  mutationFn: () => api.delete(`/workspaces/${workspaceStore.activeWorkspaceId}`),
  onSuccess: async () => {
    notify.success('Пространство безвозвратно удалено')
    emit('update:modelValue', false)

    const personal = workspaceStore.workspaces.find((w) => w.isPersonal)
    if (personal) {
      workspaceStore.setActiveWorkspace(personal.id)
    }
    window.location.href = '/'
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось удалить пространство')
  }
})

function close() {
  emit('update:modelValue', false)
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="480" @update:model-value="emit('update:modelValue', $event)">
    <v-card class="bg-surface rounded-xl border pa-2 danger-dialog">
      <v-card-title class="pt-4 px-5 text-h6 font-weight-bold text-error d-flex align-center ga-2">
        <v-icon icon="mdi-alert-octagon" size="24" color="error" />
        Безвозвратное удаление
      </v-card-title>

      <v-card-text class="px-5 pt-2 pb-3 d-flex flex-column ga-4">
        <p class="text-body-2 text-medium-emphasis mb-0">
          Это действие <b>нельзя отменить</b>. Все проекты, таймеры и данные участников в этом пространстве будут уничтожены навсегда.
        </p>

        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            Для подтверждения введите: <b class="text-h">{{ workspaceName }}</b>
          </label>
          <input
            v-model="confirmName"
            type="text"
            class="custom-input w-100"
            placeholder="Введите точное название пространства"
            autofocus
          />
        </div>

        <!-- Аккуратный блок подтверждения последствий -->
        <div
          class="confirm-block d-flex align-center ga-3 pa-3 rounded-lg cursor-pointer"
          :class="{ 'is-checked': isConfirmed }"
          @click="isConfirmed = !isConfirmed"
        >
          <v-checkbox-btn
            v-model="isConfirmed"
            color="error"
            density="compact"
            class="flex-shrink-0"
            @click.stop
          />
          <span class="text-caption text-medium-emphasis user-select-none line-height-sm">
            Я осознаю последствия и подтверждаю полное удаление организации
          </span>
        </div>
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-2 d-flex ga-3">
        <!-- Безопасная, приоритетная кнопка Отмена -->
        <v-btn
          variant="tonal"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
          :disabled="deleteMutation.isPending.value"
          @click="close"
        >
          Отмена
        </v-btn>

        <!-- Опасная деструктивная кнопка -->
        <v-btn
          color="error"
          variant="flat"
          size="large"
          class="text-none font-weight-bold flex-1-1 rounded-lg"
          :loading="deleteMutation.isPending.value"
          :disabled="!isDeleteAllowed"
          @click="deleteMutation.mutate()"
        >
          Удалить
        </v-btn>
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

.custom-input {
  width: 100%;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--accent);
}

.confirm-block {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--border);
  transition: all 0.2s ease;
}

.confirm-block:hover {
  background: rgba(255, 255, 255, 0.05);
}

.confirm-block.is-checked {
  border-color: rgba(239, 68, 68, 0.5);
  background: rgba(239, 68, 68, 0.08);
}

.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--text-h) !important;
}

.user-select-none {
  user-select: none;
}

.line-height-sm {
  line-height: 1.35;
}

.cursor-pointer {
  cursor: pointer;
}
</style>