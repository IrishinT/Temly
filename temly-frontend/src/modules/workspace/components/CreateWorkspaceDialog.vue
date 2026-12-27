<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import DialogFrame from '@/common/components/DialogFrame.vue'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import FormControls from '@/common/components/FormControls.vue'
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

const props = defineProps<{
  modelValue: boolean
  createWorkspace?: (name: string) => void
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'created', workspaceId: number): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()

const workspaceName = ref('')
const isCreating = ref(false)
const errorMessage = ref('')

watch(
  () => props.modelValue,
  (isOpen) => {
    if (isOpen) {
      workspaceName.value = ''
      errorMessage.value = ''
    }
  }
)

function closeDialog() {
  emit('update:modelValue', false)
}

async function handleCreate() {
  const name = workspaceName.value.trim()
  if (!name || isCreating.value) return

  isCreating.value = true
  errorMessage.value = ''

  try {
    if (props.createWorkspace) {
      props.createWorkspace(name)
      closeDialog()
      return
    }
    const newWs = await workspaceStore.createWorkspace(name)
    closeDialog()
    emit('created', newWs.id)
    window.location.reload()
  } catch (err: unknown) {
    errorMessage.value = getApiErrorMessage(err) || t('team.createError')
  } finally {
    isCreating.value = false
  }
}
</script>

<template>
  <v-dialog
    :model-value="modelValue"
    max-width="400"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <DialogFrame variant="form" class="bg-surface rounded-xl border" header-class="pt-5 px-5 text-h6 font-weight-bold" content-class="px-5 pt-3 pb-2" actions-class="px-5 pb-5 pt-2">
      <template #header>
        {{ t('team.newWorkspaceTitle') }}
      </template>

      <template #content>
        <label class="d-block mb-1 form-field-label">
          {{ t('team.workspaceNameLabel') }}
        </label>
        <FormControls fill="light" typography="control">
          <v-text-field v-model="workspaceName" hide-details :placeholder="t('team.workspaceNamePlaceholder')" autofocus @update:model-value="errorMessage = ''" @keydown.enter="handleCreate" />
        </FormControls>
        <div v-if="errorMessage" class="text-error text-caption mt-1">{{ errorMessage }}</div>
      </template>

      <template #actions>
        <DialogActions layout="form" class="w-100">
        <BaseButton
          kind="outlined"
          intent="cancel"
          :disabled="isCreating"
          @click="closeDialog"
        >
          {{ t('team.cancel') }}
        </BaseButton>
        <BaseButton
          kind="primary"
          intent="confirm"
          :loading="isCreating"
          :disabled="!workspaceName.trim() || isCreating"
          @click="handleCreate"
        >
          {{ t('team.create') }}
        </BaseButton>
        </DialogActions>
      </template>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--surface) !important;
}

</style>
