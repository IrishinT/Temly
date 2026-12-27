<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { api } from '@/common/api/client'
import { getApiErrorMessage } from '@/common/api/errors'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import BaseButton from '@/common/components/BaseButton.vue'
import DialogActions from '@/common/components/DialogActions.vue'
import DialogFrame from '@/common/components/DialogFrame.vue'
import FormControls from '@/common/components/FormControls.vue'
import type { WorkspaceMemberResponse, WorkspaceResponse } from '@/modules/workspace/types'

const props = defineProps<{
  modelValue: boolean
  scenario?: { owners: WorkspaceResponse[]; members: Record<number, WorkspaceMemberResponse[]>; deadline: string }
}>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
const { t, d } = useI18n()
const router = useRouter()
const auth = useAuthStore()
const workspaces = useWorkspaceStore()
const notify = useNotificationStore()
const owners = computed(() => props.scenario?.owners ?? workspaces.workspaces.filter(w => !w.isPersonal && w.role === 'OWNER'))
const actions = ref<Record<number, 'DELETE' | 'TRANSFER' | null>>({})
const successors = ref<Record<number, number | null>>({})
const members = ref<Record<number, WorkspaceMemberResponse[]>>({})
const loading = ref(false)
const submitting = ref(false)
const error = ref('')
const deadline = ref<string | null>(null)
const confirmed = ref(false)
const isHolding = ref(false)
const holdProgress = ref(0)
const HOLD_DURATION_MS = 3000

let holdStartTime = 0
let progressTimer: ReturnType<typeof setInterval> | null = null

watch(() => props.modelValue, async open => {
  if (!open) {
    cancelHold()
    return
  }

  deadline.value = null
  confirmed.value = false
  error.value = ''
  actions.value = Object.fromEntries(owners.value.map(w => [w.id, null]))
  successors.value = {}
  loading.value = true

  try {
    if (props.scenario) {
      members.value = props.scenario.members
      return
    }
    const result = await Promise.all(owners.value.map(async w => {
      const response = await api.get<WorkspaceMemberResponse[]>('/members', {
        headers: { 'X-Workspace-Id': String(w.id) }
      })
      return [w.id, response.data.filter(m => m.userId !== auth.user?.id)] as const
    }))
    members.value = Object.fromEntries(result)
  } catch (e) {
    error.value = getApiErrorMessage(e) || t('accountClosure.membersError')
  } finally {
    loading.value = false
  }
})

const canSubmit = computed(() => !loading.value && !submitting.value && confirmed.value && !error.value && owners.value.every(w =>
  actions.value[w.id] === 'DELETE' || (actions.value[w.id] === 'TRANSFER' && successors.value[w.id] != null)
))

async function submit() {
  if (!canSubmit.value) return
  submitting.value = true
  error.value = ''
  try {
    if (props.scenario) {
      deadline.value = props.scenario.deadline
      return
    }
    const response = await api.post<{ deletionDeadline: string }>('/users/me/closure', {
      workspaces: owners.value.map(w => actions.value[w.id] === 'DELETE'
        ? { workspaceId: w.id, action: 'DELETE' }
        : { workspaceId: w.id, action: 'TRANSFER', successorUserId: successors.value[w.id] })
    })
    deadline.value = response.data.deletionDeadline
  } catch (e) {
    error.value = getApiErrorMessage(e) || t('accountClosure.requestError')
  } finally {
    submitting.value = false
  }
}

function startHold() {
  if (!canSubmit.value || isHolding.value) return
  isHolding.value = true
  holdStartTime = performance.now()

  function updateProgress() {
    if (!isHolding.value) return
    holdProgress.value = Math.min(100, ((performance.now() - holdStartTime) / HOLD_DURATION_MS) * 100)
    if (holdProgress.value >= 100) {
      completeHold()
    }
  }

  progressTimer = setInterval(updateProgress, 16)
}

function startPointerHold(event: PointerEvent) {
  if (event.currentTarget instanceof HTMLElement) {
    try {
      event.currentTarget.setPointerCapture(event.pointerId)
    } catch {
      // Если браузер не поддерживает pointer capture, удержание работает в пределах кнопки.
    }
  }
  startHold()
}

function finishHold() {
  if (!isHolding.value) return
  if (performance.now() - holdStartTime >= HOLD_DURATION_MS) {
    completeHold()
  } else {
    cancelHold()
  }
}

function completeHold() {
  if (!isHolding.value) return
  isHolding.value = false
  holdProgress.value = 100
  if (progressTimer !== null) clearInterval(progressTimer)
  progressTimer = null
  void submit()
}

function cancelHold() {
  if (progressTimer !== null) clearInterval(progressTimer)
  progressTimer = null
  isHolding.value = false
  holdProgress.value = 0
}

watch(confirmed, value => {
  if (!value) cancelHold()
})

onUnmounted(cancelHold)

function finish() {
  deadline.value = null
  if (props.scenario) {
    emit('update:modelValue', false)
    return
  }
  auth.clearSession()
  workspaces.clear()
  emit('update:modelValue', false)
  router.replace('/login')
  notify.success(t('accountClosure.requestSent'))
}

function handleDialogUpdate(open: boolean) {
  if (!open && deadline.value) {
    finish()
    return
  }
  emit('update:modelValue', open)
}
</script>

<template>
  <v-dialog :model-value="modelValue" max-width="680" @update:model-value="handleDialogUpdate">
    <DialogFrame :variant="deadline ? 'warning' : 'danger'" :class="['bg-surface rounded-xl border pa-2', { 'danger-dialog account-closure-danger': !deadline, 'account-closure-dialog': !deadline }]" elevation="6">
      <v-card-title :class="['pt-4 px-5 text-h6 font-weight-bold d-flex align-center ga-2', deadline ? 'text-warning' : 'text-error']">
        <v-icon :icon="deadline ? 'mdi-clock-alert-outline' : 'mdi-alert-octagon'" size="24" :color="deadline ? 'warning' : 'error'" />
        <span>{{ t(deadline ? 'accountClosure.sentTitle' : 'accountClosure.dialogTitle') }}</span>
        <v-spacer />
        <v-tooltip :text="t('accountClosure.closeDialog')"><template #activator="{ props: tooltipProps }"><v-btn v-bind="tooltipProps" icon="mdi-close" variant="text" density="compact" class="button--ghost" :aria-label="t('accountClosure.closeDialog')" @click="handleDialogUpdate(false)" /></template></v-tooltip>
      </v-card-title>

      <v-card-text :class="['px-5 pt-2 pb-3 d-flex flex-column', deadline ? 'ga-2' : 'ga-3', { 'account-closure-dialog-content': !deadline }]">
        <template v-if="deadline">
          <i18n-t keypath="accountClosure.sentDesc" tag="p" class="text-body-2 mb-0">
            <template #date><strong class="font-weight-bold">{{ d(new Date(deadline), { dateStyle: 'long', timeStyle: 'short' }) }}</strong></template>
          </i18n-t>
          <p class="text-medium-emphasis mb-0">{{ t('accountClosure.emailCancelHint') }}</p>
        </template>

        <template v-else>
          <div class="deletion-summary">
            <div class="d-flex align-start ga-2 mb-2">
              <v-icon icon="mdi-alert-octagon-outline" color="error" size="20" class="mt-1" />
              <div class="font-weight-bold text-error">{{ t('accountClosure.finalWarning') }}</div>
            </div>
            <ul class="pl-8 text-body-2">
              <li>{{ t('accountClosure.finality') }}</li>
              <li>{{ t('accountClosure.personalDataConsequences') }}</li>
              <li>{{ t('accountClosure.deletedSpaceConsequences') }}</li>
              <li>{{ t('accountClosure.transferredDataHint') }}</li>
              <li>{{ t('accountClosure.waitingPeriod') }}</li>
            </ul>
          </div>
          <p class="text-body-2 text-medium-emphasis mb-0">{{ t('accountClosure.dialogDesc') }}</p>
          <v-progress-linear v-if="loading" indeterminate />
          <v-alert v-if="error" type="error" variant="tonal" class="mb-0">{{ error }}</v-alert>

          <div v-for="workspace in owners" :key="workspace.id" class="workspace-choice border rounded-lg pa-4">
            <div class="font-weight-bold mb-3">{{ workspace.name }}</div>
            <v-radio-group v-model="actions[workspace.id]" inline hide-details class="account-closure-radio-group mb-2">
              <v-radio :label="t('accountClosure.transfer')" value="TRANSFER" color="primary" class="account-closure-radio--transfer" :disabled="!members[workspace.id]?.length" />
              <v-radio :label="t('accountClosure.deleteWorkspace')" value="DELETE" color="error" class="account-closure-radio--delete" />
            </v-radio-group>
            <div v-if="actions[workspace.id] === 'TRANSFER'">
              <label :for="`successor-${workspace.id}`" class="form-field-label d-block mb-1">{{ t('accountClosure.successor') }}</label>
              <FormControls fill="dark">
                <v-select :id="`successor-${workspace.id}`" v-model="successors[workspace.id]" :items="members[workspace.id] || []" item-title="userName" item-value="userId" :disabled="loading" hide-details />
              </FormControls>
            </div>
            <div v-if="!loading && !members[workspace.id]?.length" class="text-caption text-medium-emphasis mt-2">
              {{ t('accountClosure.inviteSuccessorHint') }}
            </div>
          </div>

          <v-checkbox v-model="confirmed" color="error" hide-details class="confirm-block account-closure-confirm-checkbox px-3 py-1 rounded-lg">
            <template #label>
              <span>{{ t('accountClosure.confirmPrefix') }} <strong class="text-error">{{ t('accountClosure.confirmIrreversible') }}</strong></span>
            </template>
          </v-checkbox>
        </template>
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-2">
        <template v-if="deadline">
          <BaseButton kind="secondary" block @click="finish">{{ t('accountClosure.close') }}</BaseButton>
        </template>
        <DialogActions v-else layout="form">
          <template #cancel>
            <BaseButton kind="outlined" intent="cancel" :disabled="submitting" @click="handleDialogUpdate(false)">
            {{ t('accountClosure.cancelDialog') }}
            </BaseButton>
          </template>
          <BaseButton kind="semantic-filled" semantic="error" intent="confirm" class="delete-btn hold-action"
            :disabled="!canSubmit || submitting" :loading="submitting"
            @pointerdown="startPointerHold" @pointerup="finishHold" @pointercancel="cancelHold"
            @keydown.space.prevent="startHold" @keyup.space.prevent="finishHold">
            <span v-if="isHolding" class="hold-progress-fill" :style="{ width: `${holdProgress}%` }" />
            <span class="hold-button-label" :aria-live="isHolding ? 'polite' : undefined">
              {{ isHolding ? t('accountClosure.holdProgress') : t('accountClosure.submit') }}
            </span>
          </BaseButton>
        </DialogActions>
      </v-card-actions>
    </DialogFrame>
  </v-dialog>
</template>

<style scoped>
.deletion-summary {
  padding: var(--space-1) 0;
}

.deletion-summary ul {
  margin: 0;
}

.deletion-summary li + li {
  margin-top: var(--space-1);
}

.workspace-choice {
  border-color: var(--border) !important;
}

.confirm-block {
  border: 1px solid var(--border);
}

.delete-btn {
  position: relative;
  overflow: hidden;
  touch-action: none;
  user-select: none;
}

.hold-button-label {
  position: relative;
  z-index: 1;
}
</style>
