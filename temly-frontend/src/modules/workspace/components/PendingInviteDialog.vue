<script setup lang="ts">
import { getApiErrorCode, getApiErrorMessage } from '@/common/api/errors'
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useAuthStore } from '@/modules/auth/stores/auth'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useTimerStore } from '@/modules/tracker/stores/timer'
import { useInviteStore, doesEmailMatchMask } from '@/modules/workspace/stores/invite'
import { useNotificationStore } from '@/common/stores/notification'
import type { InvitationPreviewResponse, InvitationTokenRequest } from '@/modules/workspace/types'
import WorkspaceInvitationPrompt from './WorkspaceInvitationPrompt.vue'

type DialogState = 'loading' | 'ready' | 'mismatch' | 'error'

const { t } = useI18n()
const route = useRoute()
const router = useRouter()
const queryClient = useQueryClient()
const auth = useAuthStore()
const workspaceStore = useWorkspaceStore()
const timerStore = useTimerStore()
const inviteStore = useInviteStore()
const notify = useNotificationStore()

const isOpen = ref(false)
const state = ref<DialogState>('loading')
const preview = ref<InvitationPreviewResponse | null>(null)
const errorMessage = ref('')
const actionError = ref('')
const isSubmitting = ref(false)

let loadedToken: string | null = null

const shouldShowForRoute = computed(() =>
  Boolean(route.meta.requiresAuth && auth.isAuthenticated && auth.user && inviteStore.pendingInvite?.token)
)

async function loadPreview(token: string) {
  isOpen.value = true
  state.value = 'loading'
  errorMessage.value = ''
  actionError.value = ''
  preview.value = null
  loadedToken = token

  try {
    const res = await api.get<InvitationPreviewResponse>('/invitations/preview', {
      params: { token }
    })
    preview.value = res.data

    // Сохраняем метаданные превью (понадобятся на LoginView, если пользователь нажмёт «Сменить аккаунт»)
    inviteStore.setPendingInvite({
      token,
      workspaceName: res.data.workspaceName,
      emailMasked: res.data.emailMasked
    })

    const userEmail = auth.user?.email || ''
    if (userEmail && !doesEmailMatchMask(userEmail, res.data.emailMasked)) {
      state.value = 'mismatch'
    } else {
      state.value = 'ready'
    }
  } catch (err: unknown) {
    const code = getApiErrorCode(err)
    // Для известных кодов показываем свой текст: серверный дублирует заголовок
    if (code === 'INVITATION_EXPIRED') {
      errorMessage.value = t('invite.expiredDesc')
    } else if (code === 'INVITATION_NOT_FOUND') {
      errorMessage.value = t('invite.notFoundDesc')
    } else {
      errorMessage.value = getApiErrorMessage(err) || t('common.errors.server')
    }
    state.value = 'error'
    // Сразу удаляем невалидный/истёкший токен, чтобы окно не открывалось повторно после закрытия
    inviteStore.clearPendingInvite()
  }
}

watch(
  [shouldShowForRoute, () => inviteStore.pendingInvite?.token],
  ([canShow, token]) => {
    if (canShow && token) {
      if (!isOpen.value || loadedToken !== token) {
        loadPreview(token)
      }
    } else if (!token && state.value !== 'error') {
      isOpen.value = false
      loadedToken = null
    }
  },
  { immediate: true }
)

async function handleAccept() {
  const token = inviteStore.pendingInvite?.token
  if (!token || isSubmitting.value) return

  isSubmitting.value = true
  actionError.value = ''

  try {
    const oldWorkspaceIds = new Set(workspaceStore.workspaces.map((w) => w.id))
    const payload: InvitationTokenRequest = { token }
    await api.post('/invitations/accept', payload)

    const targetName = preview.value?.workspaceName || ''
    inviteStore.clearPendingInvite()
    loadedToken = null
    isOpen.value = false

    await workspaceStore.fetchWorkspaces()
    const joined =
      workspaceStore.workspaces.find((w) => !oldWorkspaceIds.has(w.id)) ||
      workspaceStore.workspaces.find((w) => !w.isPersonal && w.name === targetName)

    if (joined && joined.id !== workspaceStore.activeWorkspaceId) {
      workspaceStore.setActiveWorkspace(joined.id)
      timerStore.resetLocalState()
      await queryClient.resetQueries()
      await timerStore.checkActiveTimer()
    } else {
      queryClient.invalidateQueries({ queryKey: ['members'] })
    }

    notify.success(t('invite.acceptedSuccess', { workspace: targetName || joined?.name || '' }))
    if (route.path !== '/') {
      await router.push('/')
    }
  } catch (err: unknown) {
    const code = getApiErrorCode(err)
    const msg = getApiErrorMessage(err)

    if (code === 'INVITATION_EMAIL_MISMATCH') {
      state.value = 'mismatch'
    } else if (code === 'INVITATION_EXPIRED' || code === 'INVITATION_NOT_FOUND') {
      errorMessage.value = code === 'INVITATION_EXPIRED' ? t('invite.expiredDesc') : t('invite.notFoundDesc')
      state.value = 'error'
      inviteStore.clearPendingInvite()
    } else if (code === 'MEMBER_LIMIT_REACHED') {
      actionError.value = msg || t('invite.memberLimitReached')
    } else {
      actionError.value = msg || t('common.errors.server')
    }
  } finally {
    isSubmitting.value = false
  }
}

async function handleDecline() {
  const token = inviteStore.pendingInvite?.token
  if (!token || isSubmitting.value) return

  isSubmitting.value = true
  actionError.value = ''

  try {
    const payload: InvitationTokenRequest = { token }
    await api.post('/invitations/decline', payload)
    inviteStore.clearPendingInvite()
    loadedToken = null
    isOpen.value = false
    notify.success(t('invite.declinedSuccess'))
  } catch (err: unknown) {
    const code = getApiErrorCode(err)
    const msg = getApiErrorMessage(err)

    if (code === 'INVITATION_EMAIL_MISMATCH') {
      state.value = 'mismatch'
    } else if (code === 'INVITATION_EXPIRED' || code === 'INVITATION_NOT_FOUND') {
      errorMessage.value = code === 'INVITATION_EXPIRED' ? t('invite.expiredDesc') : t('invite.notFoundDesc')
      state.value = 'error'
      inviteStore.clearPendingInvite()
    } else {
      actionError.value = msg || t('common.errors.server')
    }
  } finally {
    isSubmitting.value = false
  }
}

function handleSwitchAccount() {
  isOpen.value = false
  auth.logout({ keepPendingInvite: true })
}

function handleDismiss() {
  inviteStore.clearPendingInvite()
  loadedToken = null
  state.value = 'loading'
  isOpen.value = false
}
</script>

<template>
  <v-dialog v-model="isOpen" max-width="460" persistent>
    <WorkspaceInvitationPrompt
      :state="state"
      :workspace-name="preview?.workspaceName"
      :inviter-name="preview?.inviterName"
      :email-masked="preview?.emailMasked"
      :account-email="auth.user?.email"
      :error-message="errorMessage"
      :action-error="actionError"
      :loading="isSubmitting"
      @accept="handleAccept"
      @decline="handleDecline"
      @switch-account="handleSwitchAccount"
      @close="handleDismiss"
    />
  </v-dialog>
</template>
