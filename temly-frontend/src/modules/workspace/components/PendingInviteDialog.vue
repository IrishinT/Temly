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
    <v-card class="bg-surface rounded-xl border pa-2" elevation="8">
      <!-- 1. Загрузка превью -->
      <div v-if="state === 'loading'" class="pa-8 text-center">
        <v-progress-circular indeterminate color="primary" size="40" class="mb-4" />
        <p class="text-body-2 text-medium-emphasis mb-0">{{ t('invite.loading') }}</p>
      </div>

      <!-- 2. Готово к принятию / отклонению (строго 2 кнопки, без крестика) -->
      <template v-else-if="state === 'ready' && preview">
        <v-card-text class="px-6 pt-6 pb-0">
          <div class="d-flex align-center ga-3 mb-5">
            <div class="icon-badge">
              <v-icon icon="mdi-account-plus-outline" size="22" color="primary" />
            </div>
            <h2 class="text-h6 font-weight-bold text-h">{{ t('invite.modalTitle') }}</h2>
          </div>

          <div class="mb-5">
            <div class="text-caption text-medium-emphasis mb-1">{{ t('invite.workspaceLabel') }}</div>
            <div class="workspace-name">{{ preview.workspaceName }}</div>
          </div>

          <p class="text-body-1 text-medium-emphasis mb-0">
            <i18n-t keypath="invite.invitedByText" tag="span">
              <template #inviter>
                <strong class="text-h">{{ preview.inviterName }}</strong>
              </template>
            </i18n-t>
          </p>

          <v-alert v-if="actionError" type="error" variant="tonal" density="compact" class="text-caption mt-4">
            {{ actionError }}
          </v-alert>
        </v-card-text>

        <v-card-actions class="px-6 pb-6 pt-6 ga-3">
          <v-btn
            variant="outlined"
            size="large"
            class="text-none font-weight-bold rounded-lg flex-1-1"
            :disabled="isSubmitting"
            @click="handleDecline"
          >
            {{ t('invite.declineBtn') }}
          </v-btn>

          <v-btn
            color="primary"
            variant="flat"
            size="large"
            class="text-none font-weight-bold rounded-lg flex-1-1"
            :loading="isSubmitting"
            @click="handleAccept"
          >
            {{ t('invite.acceptBtn') }}
          </v-btn>
        </v-card-actions>
      </template>

      <!-- 3. Другой аккаунт -->
      <template v-else-if="state === 'mismatch' && preview">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-3">
          <div class="icon-badge warn">
            <v-icon icon="mdi-account-switch-outline" size="22" color="#f59e0b" />
          </div>
          <span>{{ t('invite.mismatchTitle') }}</span>
        </v-card-title>

        <v-card-text class="px-5 pt-3 pb-4">
          <p class="text-body-2 text-medium-emphasis mb-0">
            <i18n-t keypath="invite.mismatchDesc" tag="span">
              <template #currentEmail>
                <strong class="text-h">{{ auth.user?.email }}</strong>
              </template>
              <template #invitedEmail>
                <strong class="text-h">{{ preview.emailMasked }}</strong>
              </template>
            </i18n-t>
          </p>
        </v-card-text>

        <v-card-actions class="px-5 pb-5 pt-1 d-flex ga-3">
          <v-btn
            variant="tonal"
            size="large"
            class="text-none font-weight-bold flex-1-1 rounded-lg cancel-btn"
            @click="handleDismiss"
          >
            {{ t('invite.notNowBtn') }}
          </v-btn>
          <v-btn
            color="error"
            variant="flat"
            size="large"
            class="text-none font-weight-bold flex-1-1 rounded-lg"
            @click="handleSwitchAccount"
          >
            {{ t('invite.switchAccountBtn') }}
          </v-btn>
        </v-card-actions>
      </template>

      <!-- 4. Ссылка недействительна / истекла -->
      <template v-else>
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-3">
          <div class="icon-badge error">
            <v-icon icon="mdi-link-off" size="22" color="error" />
          </div>
          <span>{{ t('invite.invalidLinkTitle') }}</span>
        </v-card-title>

        <v-card-text class="px-5 pt-3 pb-4">
          <p class="text-body-2 text-medium-emphasis mb-0">{{ errorMessage }}</p>
        </v-card-text>

        <v-card-actions class="px-5 pb-5 pt-1">
          <v-btn
            color="primary"
            variant="flat"
            size="large"
            block
            class="text-none font-weight-bold rounded-lg"
            @click="handleDismiss"
          >
            {{ t('common.close') }}
          </v-btn>
        </v-card-actions>
      </template>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.bg-surface {
  background: var(--ui-kit-surface) !important;
}
.text-h {
  color: var(--ui-kit-text-primary);
}
.text-primary {
  color: var(--ui-kit-primary);
}
.workspace-name {
  font-size: 1.75rem;
  font-weight: 700;
  line-height: 1.2;
  color: var(--ui-kit-text-primary);
}
.icon-badge {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: rgba(170, 59, 255, 0.12);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.icon-badge.warn {
  background: rgba(245, 158, 11, 0.12);
}
.icon-badge.error {
  background: rgba(239, 68, 68, 0.12);
}
.cancel-btn {
  background: rgba(255, 255, 255, 0.08) !important;
  color: var(--ui-kit-text-primary) !important;
}
</style>
