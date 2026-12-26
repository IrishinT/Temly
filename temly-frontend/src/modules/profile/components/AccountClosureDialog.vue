<script setup lang="ts">
import { computed, onUnmounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { api } from '@/common/api/client'
import { getApiErrorMessage } from '@/common/api/errors'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useNotificationStore } from '@/common/stores/notification'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitDialogFrame from '@/common/components/UiKitDialogFrame.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import type { WorkspaceMemberResponse, WorkspaceResponse } from '@/modules/workspace/types'

const props = defineProps<{
  modelValue: boolean
  scenario?: { owners: WorkspaceResponse[]; members: Record<number, WorkspaceMemberResponse[]>; deadline: string }
  uiKitDemo?: boolean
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
const isDemoScheduled = computed(() => props.uiKitDemo && Boolean(deadline.value))
const confirmed = ref(false)
const isHolding = ref(false)
const holdProgress = ref(0)
const HOLD_DURATION_MS = 3000

let holdStartTime = 0
let animationFrameId: number | null = null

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

  function updateProgress(now: number) {
    if (!isHolding.value) return
    holdProgress.value = Math.min(100, ((now - holdStartTime) / HOLD_DURATION_MS) * 100)
    if (holdProgress.value >= 100) {
      completeHold()
      return
    }
    animationFrameId = requestAnimationFrame(updateProgress)
  }

  animationFrameId = requestAnimationFrame(updateProgress)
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
  if (animationFrameId !== null) cancelAnimationFrame(animationFrameId)
  animationFrameId = null
  void submit()
}

function cancelHold() {
  if (animationFrameId !== null) cancelAnimationFrame(animationFrameId)
  animationFrameId = null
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
    <UiKitDialogFrame :ui-kit="props.uiKitDemo" :variant="isDemoScheduled ? 'warning' : 'danger'" :class="['bg-surface rounded-xl border pa-2 ui-kit-confirmation-dialog', { 'danger-dialog ui-kit-confirmation-danger': !isDemoScheduled, 'ui-kit-closure-demo': props.uiKitDemo }]" elevation="6">
      <v-card-title :class="['pt-4 px-5 text-h6 font-weight-bold d-flex align-center ga-2 ui-kit-confirmation-title', isDemoScheduled ? 'text-warning' : 'text-error']">
        <v-icon :icon="isDemoScheduled ? 'mdi-clock-alert-outline' : 'mdi-alert-octagon'" size="24" :color="isDemoScheduled ? 'warning' : 'error'" />
        <span>{{ t(deadline ? 'accountClosure.sentTitle' : 'accountClosure.dialogTitle') }}</span>
        <v-spacer />
        <v-btn icon="mdi-close" variant="text" density="compact" class="ui-kit-ghost-action" :aria-label="t('accountClosure.closeDialog')" @click="handleDialogUpdate(false)" />
      </v-card-title>

      <v-card-text :class="['px-5 pt-2 pb-3 d-flex flex-column', uiKitDemo ? (deadline ? 'ga-2' : 'ga-3') : 'ga-4', { 'ui-kit-closure-demo-content': uiKitDemo }]">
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
            <v-radio-group v-model="actions[workspace.id]" inline hide-details class="ui-kit-closure-radio-group mb-2">
              <v-radio :label="t('accountClosure.transfer')" value="TRANSFER" :color="uiKitDemo ? 'primary' : undefined" class="ui-kit-closure-radio--transfer" :disabled="!members[workspace.id]?.length" />
              <v-radio :label="t('accountClosure.deleteWorkspace')" value="DELETE" color="error" class="text-error ui-kit-closure-radio--delete" />
            </v-radio-group>
            <div v-if="actions[workspace.id] === 'TRANSFER'">
              <label v-if="uiKitDemo" class="ui-kit-fill-label d-block mb-1">{{ t('accountClosure.successor') }}</label>
              <UiKitFormControls v-if="uiKitDemo" fill="dark">
                <v-select v-model="successors[workspace.id]" :items="members[workspace.id] || []" item-title="userName" item-value="userId" :disabled="loading" hide-details />
              </UiKitFormControls>
              <v-select v-else v-model="successors[workspace.id]" :items="members[workspace.id] || []" item-title="userName" item-value="userId" :label="t('accountClosure.successor')" :disabled="loading" density="compact" hide-details />
            </div>
            <div v-if="!loading && !members[workspace.id]?.length" class="text-caption text-medium-emphasis mt-2">
              {{ t('accountClosure.inviteSuccessorHint') }}
            </div>
          </div>

          <v-checkbox v-model="confirmed" color="error" hide-details class="confirm-block ui-kit-closure-confirm-checkbox px-3 py-1 rounded-lg">
            <template #label>
              <span>{{ t('accountClosure.confirmPrefix') }} <strong class="text-error">{{ t('accountClosure.confirmIrreversible') }}</strong></span>
            </template>
          </v-checkbox>
        </template>
      </v-card-text>

      <v-card-actions class="px-5 pb-4 pt-2 d-flex ga-3">
        <template v-if="deadline">
          <UiKitButton v-if="uiKitDemo" kind="secondary" block @click="finish">{{ t('accountClosure.close') }}</UiKitButton>
          <template v-else>
            <v-spacer />
            <v-btn color="error" variant="flat" size="large" class="text-none font-weight-bold rounded-lg delete-btn ui-kit-confirm-result ui-kit-secondary-action ui-kit-secondary-neutral" @click="finish">
              {{ t('accountClosure.close') }}
            </v-btn>
          </template>
        </template>
        <template v-else>
          <v-btn variant="tonal" size="large" :class="['text-none font-weight-bold rounded-lg cancel-btn ui-kit-confirm-cancel ui-kit-secondary-action ui-kit-secondary-neutral', { 'flex-1-1': uiKitDemo }]"
            :disabled="submitting" @click="handleDialogUpdate(false)">
            {{ t('accountClosure.cancelDialog') }}
          </v-btn>
          <v-btn color="error" variant="flat" size="large" :class="['text-none font-weight-bold rounded-lg delete-btn ui-kit-confirm-action ui-kit-hold-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-danger', { 'flex-1-1': uiKitDemo }]"
            :disabled="!canSubmit || submitting" :loading="submitting"
            @pointerdown="startPointerHold" @pointerup="finishHold" @pointercancel="cancelHold"
            @keydown.space.prevent="startHold" @keyup.space.prevent="finishHold">
            <span v-if="isHolding" class="hold-progress-fill" :style="{ width: `${holdProgress}%` }" />
            <span class="hold-button-label" :aria-live="isHolding ? 'polite' : undefined">
              {{ isHolding ? t('accountClosure.holdProgress') : t('accountClosure.submit') }}
            </span>
          </v-btn>
        </template>
      </v-card-actions>
    </UiKitDialogFrame>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.danger-dialog {
  border-color: rgba(239, 68, 68, 0.35) !important;
}

.deletion-summary {
  padding: 0.25rem 0;
}

.deletion-summary ul {
  margin: 0;
}

.deletion-summary li + li {
  margin-top: 0.3rem;
}

.workspace-choice {
  border-color: var(--ui-kit-border) !important;
}

.confirm-block {
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid var(--ui-kit-border);
}

.cancel-btn {
  flex: 1.4 1 0 !important;
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
}

.delete-btn {
  flex: 1 1 0 !important;
  position: relative;
  overflow: hidden;
  touch-action: none;
  user-select: none;
}

.hold-progress-fill {
  position: absolute;
  inset: 0 auto 0 0;
  background: rgba(255, 255, 255, 0.22);
  pointer-events: none;
  transition: width 0.04s linear;
}

.hold-button-label {
  position: relative;
  z-index: 1;
}
</style>
