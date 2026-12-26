<script setup lang="ts">
import { ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import JournalExamples from './JournalExamples.vue'
import WorkspaceSwitcherControl from './components/WorkspaceSwitcherControl.vue'
import WorkspaceSettingsFields from './components/WorkspaceSettingsFields.vue'
import WorkspaceLimitsContent from './components/WorkspaceLimitsContent.vue'
import WorkspaceInvitationPreview from './components/WorkspaceInvitationPreview.vue'
import {
  workspaceCreationDemoId,
  workspaceInvitationDemo,
  workspaceLimitDemoItems,
  workspaceLimitDemoOverallUsage,
  workspaceSettingsDemoTaxIdError,
  workspaceSettingsDemoValues,
  workspaceSwitcherDemoOptions
} from './workspaceUiKitDemoData'

const activeWorkspace = ref(2)
const switchingWorkspace = ref(false)
const settingsState = ref<'editing' | 'readonly' | 'saving' | 'error' | 'save-error'>('editing')
const limitsState = ref<'content' | 'loading' | 'error'>('content')
const inviteState = ref<'loading' | 'ready' | 'mismatch' | 'error'>('ready')
const workspaceName = ref(workspaceSettingsDemoValues.workspaceName)
const companyName = ref(workspaceSettingsDemoValues.companyName)
const taxId = ref(workspaceSettingsDemoValues.taxId)
const hourlyRate = ref<number | null>(workspaceSettingsDemoValues.hourlyRate)
const workspaceCurrency = ref(workspaceSettingsDemoValues.currency)

function switchWorkspace(id: number) {
  if (switchingWorkspace.value || id === activeWorkspace.value) return
  switchingWorkspace.value = true
  window.setTimeout(() => {
    activeWorkspace.value = id
    switchingWorkspace.value = false
  }, 700)
}

function saveSettings() {
  settingsState.value = 'saving'
  window.setTimeout(() => { settingsState.value = 'editing' }, 900)
}
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <v-card class="bg-sidebar rounded-xl border pa-5" elevation="0">
      <h2 class="text-h6 font-weight-bold mb-1">Переключение рабочего пространства</h2>
      <p class="text-body-2 text-medium-emphasis mb-4">Локальная версия меню Sidebar: выбор активного пространства не меняет сессию.</p>
      <WorkspaceSwitcherControl
        :workspaces="workspaceSwitcherDemoOptions"
        :active-id="activeWorkspace"
        :switching="switchingWorkspace"
        @select="switchWorkspace"
        @create="switchWorkspace(workspaceCreationDemoId)"
      />
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h2 class="text-h6 font-weight-bold">Настройки пространства</h2>
          <p class="text-body-2 text-medium-emphasis mb-0">Название, реквизиты, валюта и лимиты; данные сохраняются только в демонстрации.</p>
        </div>
        <v-btn-toggle v-model="settingsState" mandatory divided density="compact" class="flex-wrap h-auto">
          <v-btn value="editing" class="text-none">Редактирование</v-btn>
          <v-btn value="readonly" class="text-none">Только чтение</v-btn>
          <v-btn value="error" class="text-none">Ошибка поля</v-btn>
          <v-btn value="save-error" class="text-none">Ошибка сохранения</v-btn>
        </v-btn-toggle>
      </div>
      <v-row>
        <v-col cols="12" md="7">
          <WorkspaceSettingsFields
            v-model:workspace-name="workspaceName"
            v-model:company-name="companyName"
            v-model:tax-id="taxId"
            v-model:hourly-rate="hourlyRate"
            v-model:workspace-currency="workspaceCurrency"
            :read-only="settingsState === 'readonly'"
            :invalid-tax-id="settingsState === 'error'"
            :tax-id-error="workspaceSettingsDemoTaxIdError"
          />
          <v-alert v-if="settingsState === 'save-error'" type="error" variant="tonal" class="mt-3">Не удалось сохранить настройки. Повторите попытку.</v-alert>
          <div v-else-if="settingsState === 'saving'" class="d-flex align-center ga-2 text-medium-emphasis mt-3" role="status"><v-progress-circular indeterminate size="18" />Сохраняем настройки…</div>
          <div class="d-flex justify-end ga-2 mt-4">
            <UiKitButton kind="secondary" @click="settingsState = 'readonly'">Отмена</UiKitButton>
            <UiKitButton kind="primary" :loading="settingsState === 'saving'" :disabled="settingsState === 'readonly'" @click="saveSettings">Сохранить</UiKitButton>
          </div>
        </v-col>
        <v-col cols="12" md="5">
          <v-card class="bg-surface border rounded-lg pa-4" elevation="0">
            <div class="d-flex flex-wrap justify-space-between align-center ga-2 mb-1">
              <h3 class="text-subtitle-1 font-weight-bold mb-0">Лимиты пространства</h3>
              <v-btn-toggle v-model="limitsState" mandatory divided density="compact" class="flex-wrap h-auto">
                <v-btn value="content" size="small" class="text-none">Данные</v-btn>
                <v-btn value="loading" size="small" class="text-none">Загрузка</v-btn>
                <v-btn value="error" size="small" class="text-none">Ошибка</v-btn>
              </v-btn-toggle>
            </div>
            <p class="text-caption text-medium-emphasis mb-4">Использование сущностей и доступного тарифа.</p>
            <WorkspaceLimitsContent :state="limitsState" :items="workspaceLimitDemoItems" :overall-usage="workspaceLimitDemoOverallUsage" />
          </v-card>
        </v-col>
      </v-row>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <div class="d-flex flex-wrap justify-space-between align-center ga-3 mb-4">
        <div>
          <h2 class="text-h6 font-weight-bold">Приглашение в пространство</h2>
          <p class="text-body-2 text-medium-emphasis mb-0">Состояния PendingInviteDialog; действия меняют только демонстрационное состояние.</p>
        </div>
        <v-btn-toggle v-model="inviteState" mandatory divided density="compact" class="flex-wrap h-auto">
          <v-btn value="loading" class="text-none">Загрузка</v-btn>
          <v-btn value="ready" class="text-none">Готово</v-btn>
          <v-btn value="mismatch" class="text-none">Другой аккаунт</v-btn>
          <v-btn value="error" class="text-none">Ошибка</v-btn>
        </v-btn-toggle>
      </div>
      <WorkspaceInvitationPreview
        :state="inviteState"
        :workspace-name="workspaceInvitationDemo.workspaceName"
        :masked-invite-email="workspaceInvitationDemo.maskedInviteEmail"
        :account-email="workspaceInvitationDemo.accountEmail"
        :invitation-text="workspaceInvitationDemo.invitationText"
        @decline="inviteState = 'error'"
        @accept="inviteState = 'loading'"
        @close="inviteState = 'ready'"
        @switch-account="inviteState = 'ready'"
      />
    </v-card>

    <JournalExamples />
  </div>
</template>
