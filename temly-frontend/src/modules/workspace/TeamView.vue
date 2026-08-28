<script setup lang="ts">
import { computed, ref } from 'vue'
import { useQuery, useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useAuthStore } from '@/modules/auth/stores/auth'
import dayjs from 'dayjs'
import { useNotificationStore } from '@/common/stores/notification'
import type { WorkspaceMemberResponse, AddMemberRequest, WorkspaceRole } from '@/modules/workspace/types'

const authStore = useAuthStore()
const workspaceStore = useWorkspaceStore()
const queryClient = useQueryClient()
const notify = useNotificationStore()

// Вычисляемые свойства для удобства в шаблоне
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)
const workspaceName = computed(() => workspaceStore.currentWorkspace?.name || '')

const isAddDialogOpen = ref(false)
const newMemberEmail = ref('')
const newMemberRole = ref<WorkspaceRole>('MEMBER')
const addError = ref('')

const transferTarget = ref<WorkspaceMemberResponse | null>(null)
const deleteTarget = ref<WorkspaceMemberResponse | null>(null)

const roleOptions = [
  { title: 'Участник', value: 'MEMBER' },
  { title: 'Администратор', value: 'ADMIN' }
]

const addMemberMutation = useMutation({
  mutationFn: (payload: AddMemberRequest) => api.post('/members', payload),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    notify.success('Участник успешно добавлен в команду')
    closeAddDialog()
  },
  onError: (err: any) => {
    addError.value = err.response?.data?.message || 'Не удалось добавить участника'
  }
})

function closeAddDialog() {
  isAddDialogOpen.value = false
  newMemberEmail.value = ''
  newMemberRole.value = 'MEMBER'
  addError.value = ''
}

function handleAddMember() {
  if (!newMemberEmail.value.trim()) return
  addError.value = ''
  addMemberMutation.mutate({
    email: newMemberEmail.value.trim(),
    role: newMemberRole.value
  })
}

const updateRoleMutation = useMutation({
  mutationFn: ({ userId, role }: { userId: number; role: WorkspaceRole }) =>
    api.patch(`/members/${userId}/role`, { role }),
  onSuccess: () => {
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
    notify.success('Роль участника обновлена')
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось изменить роль')
  }
})

const transferOwnershipMutation = useMutation({
  mutationFn: (userId: number) => api.post(`/members/${userId}/transfer-ownership`),
  onSuccess: async () => {
    transferTarget.value = null
    notify.success('Права владельца успешно переданы')
    await workspaceStore.fetchWorkspaces()
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Ошибка передачи прав')
  }
})

const removeMemberMutation = useMutation({
  mutationFn: (userId: number) => api.delete(`/members/${userId}`),
  onSuccess: () => {
    deleteTarget.value = null
    notify.success('Участник удален из пространства')
    queryClient.invalidateQueries({ queryKey: ['members', workspaceStore.activeWorkspaceId] })
  },
  onError: (err: any) => {
    notify.error(err.response?.data?.message || 'Не удалось удалить участника')
  }
})

function canManageMember(member: WorkspaceMemberResponse) {
  // Нельзя управлять собой и владельцем пространства
  if (member.userId === authStore.user?.id) return false
  if (member.role === 'OWNER') return false
  return workspaceStore.canManageWorkspace
}

function formatDate(iso: string) {
  return dayjs(iso).format('D MMMM YYYY')
}

function getRoleColor(role: string) {
  if (role === 'OWNER') return 'primary'
  if (role === 'ADMIN') return 'info'
  return 'default'
}

function getInitials(email: string) {
  return email.substring(0, 2).toUpperCase()
}

// Загрузка участников (только для не-персональных пространств)
const { data: members, isLoading, isError } = useQuery({
  queryKey: ['members', workspaceStore.activeWorkspaceId],
  queryFn: async () => {
    const res = await api.get<WorkspaceMemberResponse[]>('/members')
    return res.data
  },
  enabled: !isPersonal.value // В Personal-режиме API вернёт ошибку, поэтому отключаем запрос
})
</script>

<template>
  <div class="team-view">
    <header class="d-flex align-center justify-space-between mb-6 flex-wrap ga-3">
      <h2>Команда пространства: <span class="text-primary">{{ workspaceName }}</span></h2>

      <v-btn
        v-if="!isPersonal && workspaceStore.canManageWorkspace"
        color="primary"
        prepend-icon="mdi-account-plus-outline"
        variant="flat"
        class="text-none font-weight-bold rounded-lg px-4"
        @click="isAddDialogOpen = true"
      >
        Добавить участника
      </v-btn>
    </header>

    <!-- Заглушка для личного пространства -->
    <v-card 
      v-if="isPersonal" 
      class="pa-10 text-center rounded-xl team-placeholder-card" 
      elevation="0"
    >
      <v-icon icon="mdi-account-group-outline" size="64" class="text-medium-emphasis mb-4" />
      <h3 class="text-h5 font-weight-bold mb-2">Это ваше личное пространство</h3>
      <p class="text-medium-emphasis mb-0 max-w-md mx-auto" style="max-width: 400px;">
        В персональное пространство нельзя приглашать участников. Чтобы работать над проектами совместно с коллегами, создайте командное пространство в меню слева.
      </p>
    </v-card>

    <!-- Основной контент для командного пространства -->
    <div v-else>
      <div v-if="isLoading" class="d-flex align-center justify-center pa-10 text-medium-emphasis">
        <v-progress-circular indeterminate size="24" class="mr-3" color="primary"></v-progress-circular>
        <span>Загрузка участников...</span>
      </div>
      
      <v-alert
        v-else-if="isError"
        type="error"
        variant="tonal"
        class="rounded-lg"
      >
        Не удалось загрузить список участников.
      </v-alert>

    <div v-else class="members-content">
        <v-card variant="flat" class="border rounded-xl bg-surface overflow-hidden">
          <v-table class="bg-transparent members-table">
            <thead>
              <tr>
                <th class="text-left font-weight-bold">Пользователь</th>
                <th class="text-left font-weight-bold">Роль</th>
                <th class="text-left font-weight-bold">Дата подключения</th>
                <th class="text-right font-weight-bold"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="member in members" :key="member.userId">
                <td class="py-3">
                  <div class="d-flex align-center ga-3">
                    <v-avatar color="var(--accent-bg)" size="36">
                      <span class="text-primary font-weight-bold text-caption">{{ getInitials(member.email) }}</span>
                    </v-avatar>
                    <span class="font-weight-medium">{{ member.email }}</span>
                    <v-chip
                      v-if="member.userId === authStore.user?.id"
                      size="x-small"
                      color="primary"
                      variant="tonal"
                      class="ml-2 font-weight-bold"
                    >
                      Вы
                    </v-chip>
                  </div>
                </td>
                <td>
                  <v-chip
                    :color="getRoleColor(member.role)"
                    size="small"
                    variant="tonal"
                    class="font-weight-bold text-uppercase"
                  >
                    {{ member.role }}
                  </v-chip>
                </td>
                <td class="text-medium-emphasis">
                  {{ formatDate(member.joinedAt) }}
                </td>
                <td class="text-right">
                  <v-menu v-if="canManageMember(member) || (workspaceStore.isOwner && member.userId !== authStore.user?.id)" location="bottom end">
                    <template v-slot:activator="{ props }">
                      <v-btn
                        v-bind="props"
                        icon="mdi-dots-vertical"
                        variant="text"
                        size="small"
                        color="var(--text)"
                      />
                    </template>

                    <v-list density="compact" class="action-menu-card py-1">
                      <!-- Смена роли -->
                      <v-list-item
                        v-if="workspaceStore.canManageWorkspace && member.role !== 'OWNER'"
                        @click="updateRoleMutation.mutate({ 
                          userId: member.userId, 
                          role: member.role === 'ADMIN' ? 'MEMBER' : 'ADMIN' 
                        })"
                      >
                        <template v-slot:prepend>
                          <v-icon :icon="member.role === 'ADMIN' ? 'mdi-account-arrow-down-outline' : 'mdi-shield-crown-outline'" size="18" class="mr-2" />
                        </template>
                        <v-list-item-title>
                          {{ member.role === 'ADMIN' ? 'Сделать участником' : 'Сделать администратором' }}
                        </v-list-item-title>
                      </v-list-item>

                      <!-- Передача прав владельца (Только Owner) -->
                      <v-list-item
                        v-if="workspaceStore.isOwner"
                        class="text-warning"
                        @click="transferTarget = member"
                      >
                        <template v-slot:prepend>
                          <v-icon icon="mdi-crown-outline" size="18" class="mr-2" color="warning" />
                        </template>
                        <v-list-item-title>Передать владение</v-list-item-title>
                      </v-list-item>

                      <v-divider class="my-1"></v-divider>

                      <!-- Удаление из пространства -->
                      <v-list-item
                        class="text-error"
                        @click="deleteTarget = member"
                      >
                        <template v-slot:prepend>
                          <v-icon icon="mdi-account-remove-outline" size="18" class="mr-2" color="error" />
                        </template>
                        <v-list-item-title>Удалить из команды</v-list-item-title>
                      </v-list-item>
                    </v-list>
                  </v-menu>
                </td>
              </tr>
            </tbody>
          </v-table>
        </v-card>
      </div>
    </div>
    <!-- Диалог добавления участника -->
    <v-dialog v-model="isAddDialogOpen" max-width="440">
      <v-card class="bg-surface rounded-xl border">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          Пригласить участника
        </v-card-title>

        <v-card-text class="px-5 pt-3 pb-2 d-flex flex-column ga-3">
          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              Email пользователя
            </label>
            <input
              v-model="newMemberEmail"
              type="email"
              placeholder="colleague@example.com"
              class="custom-input"
              @input="addError = ''"
              @keyup.enter="handleAddMember"
              autofocus
            />
          </div>

          <div>
            <label class="d-block text-caption text-medium-emphasis mb-1 font-weight-medium">
              Роль в пространстве
            </label>
            <v-select
              v-model="newMemberRole"
              :items="roleOptions"
              item-title="title"
              item-value="value"
              density="compact"
              variant="outlined"
              hide-details
              class="role-select"
            ></v-select>
          </div>

          <div v-if="addError" class="text-error text-caption">
            {{ addError }}
          </div>
        </v-card-text>

        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer></v-spacer>
          <v-btn 
            variant="text" 
            class="text-none"
            @click="closeAddDialog" 
            :disabled="addMemberMutation.isPending.value"
          >
            Отмена
          </v-btn>
          <v-btn
            color="primary"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            :loading="addMemberMutation.isPending.value"
            :disabled="!newMemberEmail.trim()"
            @click="handleAddMember"
          >
            Добавить
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
    <!-- Диалог подтверждения передачи прав владельца -->
    <v-dialog :model-value="!!transferTarget" max-width="440" @update:model-value="transferTarget = null">
      <v-card class="bg-surface rounded-xl border pa-1">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          Передать права владения?
        </v-card-title>
        <v-card-text class="px-5 text-medium-emphasis">
          Вы передаете статус владельца пространства пользователю 
          <b class="text-h">{{ transferTarget?.email }}</b>. 
          Ваша роль будет изменена на <b>ADMIN</b>.
        </v-card-text>
        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer></v-spacer>
          <v-btn variant="text" class="text-none" @click="transferTarget = null">Отмена</v-btn>
          <v-btn
            color="warning"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            :loading="transferOwnershipMutation.isPending.value"
            @click="transferTarget && transferOwnershipMutation.mutate(transferTarget.userId)"
          >
            Передать
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <!-- Диалог подтверждения удаления участника -->
    <v-dialog :model-value="!!deleteTarget" max-width="420" @update:model-value="deleteTarget = null">
      <v-card class="bg-surface rounded-xl border pa-1">
        <v-card-title class="pt-5 px-5 text-h6 font-weight-bold">
          Удалить участника?
        </v-card-title>
        <v-card-text class="px-5 text-medium-emphasis">
          Пользователь <b class="text-h">{{ deleteTarget?.email }}</b> потеряет доступ к проектам и таймерам этой организации.
        </v-card-text>
        <v-card-actions class="px-5 pb-5 pt-3">
          <v-spacer></v-spacer>
          <v-btn variant="text" class="text-none" @click="deleteTarget = null">Отмена</v-btn>
          <v-btn
            color="error"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            :loading="removeMemberMutation.isPending.value"
            @click="deleteTarget && removeMemberMutation.mutate(deleteTarget.userId)"
          >
            Удалить
          </v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<style scoped>
.team-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.text-primary {
  color: var(--accent);
}

.team-placeholder-card {
  background: var(--code-bg) !important;
  border: 1px dashed var(--border) !important;
}

.bg-surface {
  background: var(--code-bg) !important;
}

.members-table th {
  color: var(--text) !important;
  font-size: 0.85rem !important;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  border-bottom: 1px solid var(--border) !important;
}

.members-table td {
  border-bottom: 1px solid var(--border) !important;
  color: var(--text-h);
}

.members-table tr:last-child td {
  border-bottom: none !important;
}

.custom-input {
  width: 100%;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  border: 1px solid var(--border);
  background: var(--bg);
  color: var(--text-h);
  outline: none;
  transition: border-color 0.2s;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--accent);
}

.role-select :deep(.v-field) {
  background-color: var(--bg) !important;
  border-radius: 8px;
  font-size: 0.9rem;
  color: var(--text-h);
}

.role-select :deep(.v-field__outline) {
  --v-field-border-opacity: 0.2;
}

.action-menu-card {
  background: var(--card-bg) !important;
  border: 1px solid var(--border);
  border-radius: 8px;
  min-width: 210px;
}

.text-h {
  color: var(--text-h);
}

</style>