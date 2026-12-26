<script setup lang="ts">
import { ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitDialogActions from '@/common/components/UiKitDialogActions.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import UsageChips from '@/modules/limits/components/UsageChips.vue'
import JournalExamples from './JournalExamples.vue'

const activeWorkspace = ref(2)
const switchingWorkspace = ref(false)
const workspaces = [
  { id: 1, title: 'Личное пространство', personal: true },
  { id: 2, title: 'Дизайн-студия «Лаванда»', personal: false },
  { id: 3, title: 'Команда разработки', personal: false }
]
const settingsState = ref<'editing' | 'readonly' | 'saving' | 'error'>('editing')
const limitsState = ref<'content' | 'loading' | 'error'>('content')
const inviteState = ref<'loading' | 'ready' | 'mismatch' | 'error'>('ready')
const workspaceName = ref('Дизайн-студия «Лаванда»')
const companyName = ref('ООО «Лаванда»')
const taxId = ref('7701234567')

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
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-h6 font-weight-bold mb-1">Переключение рабочего пространства</h2>
      <p class="text-body-2 text-medium-emphasis mb-4">Локальная версия меню Sidebar: выбор активного пространства не меняет сессию.</p>
      <v-menu>
        <template #activator="{ props }">
          <UiKitButton v-bind="props" kind="secondary" :loading="switchingWorkspace" :disabled="switchingWorkspace" prepend-icon="mdi-domain" append-icon="mdi-chevron-down">
            {{ workspaces.find(item => item.id === activeWorkspace)?.title }}
          </UiKitButton>
        </template>
        <v-card class="bg-surface-elevated border rounded-lg mt-1" min-width="280" elevation="8">
          <v-list density="compact" bg-color="transparent">
            <v-list-subheader>Ваши пространства</v-list-subheader>
            <v-list-item v-for="workspace in workspaces" :key="workspace.id" :disabled="switchingWorkspace" :active="workspace.id === activeWorkspace" :title="workspace.title" :prepend-icon="workspace.personal ? 'mdi-account-outline' : 'mdi-domain'" @click="switchWorkspace(workspace.id)">
              <template #append><v-icon v-if="workspace.id === activeWorkspace" icon="mdi-check" color="primary" size="18" /></template>
            </v-list-item>
            <v-divider class="my-1" />
            <v-list-item title="Создать пространство" prepend-icon="mdi-plus" @click="switchWorkspace(3)" />
          </v-list>
        </v-card>
      </v-menu>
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
          <v-btn value="error" class="text-none">Ошибка</v-btn>
        </v-btn-toggle>
      </div>
      <v-row>
        <v-col cols="12" md="7">
          <div class="ui-kit-fill-demo d-flex flex-column ga-3">
            <div class="ui-kit-fill-label">Основные настройки</div>
            <UiKitFormControls fill="dark">
            <v-text-field v-model="workspaceName" label="Название пространства" :readonly="settingsState === 'readonly'" />
            <v-select :model-value="'RUB'" label="Валюта" :items="['RUB — Российский рубль', 'KZT — Казахстанский тенге']" :readonly="settingsState === 'readonly'" />
            <v-divider />
            <div class="ui-kit-fill-label">Реквизиты компании</div>
            <v-text-field v-model="companyName" label="Название компании" :readonly="settingsState === 'readonly'" />
            <v-text-field v-model="taxId" label="ИНН" :readonly="settingsState === 'readonly'" :error="settingsState === 'error'" :error-messages="settingsState === 'error' ? ['Проверьте ИНН для выбранной страны'] : []" />
            <v-text-field label="Почасовая ставка" model-value="3 500 ₽/ч" :readonly="settingsState === 'readonly'" />
            </UiKitFormControls>
          </div>
          <v-alert v-if="settingsState === 'error'" type="error" variant="tonal" class="mt-3">Не удалось сохранить настройки. Проверьте поля и повторите попытку.</v-alert>
          <div v-else-if="settingsState === 'saving'" class="d-flex align-center ga-2 text-medium-emphasis mt-3" role="status"><v-progress-circular indeterminate size="18" />Сохраняем настройки…</div>
          <div class="d-flex ga-2 mt-4">
            <UiKitButton kind="primary" :loading="settingsState === 'saving'" :disabled="settingsState === 'readonly'" @click="saveSettings">Сохранить</UiKitButton>
            <UiKitButton kind="secondary" @click="settingsState = 'readonly'">Отмена</UiKitButton>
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
            <UsageChips v-if="limitsState === 'content'" :items="[
              { label: 'Клиенты', item: { used: 8, limit: 10 } },
              { label: 'Проекты', item: { used: 24, limit: 30 } },
              { label: 'Теги', item: { used: 7, limit: 10 } },
              { label: 'Участники', item: { used: 2, limit: -1 } }
            ]" />
            <v-progress-linear v-if="limitsState === 'content'" class="mt-4" :model-value="80" color="primary" bg-color="primary" bg-opacity="0.15" rounded height="6" />
            <v-skeleton-loader v-else-if="limitsState === 'loading'" type="list-item-two-line@3" class="bg-surface" />
            <v-alert v-else type="warning" variant="tonal" class="mt-3">Не удалось загрузить лимиты пространства.</v-alert>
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
      <v-card class="bg-surface border rounded-xl pa-2 mx-auto" max-width="460" elevation="0">
        <div v-if="inviteState === 'loading'" class="pa-8 text-center">
          <v-progress-circular indeterminate color="primary" size="40" class="mb-4" />
          <p class="text-body-2 text-medium-emphasis mb-0">Загружаем приглашение…</p>
        </div>
        <template v-else-if="inviteState === 'ready'">
          <v-card-text class="px-5 pt-5 pb-0">
            <div class="d-flex align-center ga-3 mb-4"><v-icon icon="mdi-account-plus-outline" color="primary" size="22" /><h3 class="text-h6 font-weight-bold mb-0">Приглашение в пространство</h3></div>
            <div class="text-caption text-medium-emphasis">Рабочее пространство</div>
            <div class="text-body-1 font-weight-medium mb-3">Дизайн-студия «Лаванда»</div>
            <p class="text-body-2 text-medium-emphasis mb-0">Анна Орлова приглашает вас присоединиться к команде. Приглашение отправлено на alex@example.invalid.</p>
          </v-card-text>
          <v-card-actions class="px-5 pb-5 pt-5">
            <UiKitDialogActions layout="form">
              <template #cancel><UiKitButton kind="secondary" intent="cancel" @click="inviteState = 'error'">Отклонить</UiKitButton></template>
              <template #confirm><UiKitButton kind="primary" intent="confirm" @click="inviteState = 'loading'">Принять приглашение</UiKitButton></template>
            </UiKitDialogActions>
          </v-card-actions>
        </template>
        <template v-else-if="inviteState === 'mismatch'">
          <v-card-title class="d-flex align-center ga-3"><v-icon icon="mdi-account-switch-outline" color="warning" />Приглашение для другого аккаунта</v-card-title>
          <v-card-text class="text-body-2 text-medium-emphasis">Приглашение предназначено для m•••@example.invalid, а вы вошли как alex@example.invalid.</v-card-text>
          <v-card-actions class="px-5 pb-5"><UiKitDialogActions layout="form"><template #cancel><UiKitButton kind="secondary" intent="cancel" @click="inviteState = 'ready'">Не сейчас</UiKitButton></template><template #confirm><UiKitButton kind="semantic-soft" semantic="warning" intent="confirm" @click="inviteState = 'ready'">Сменить аккаунт</UiKitButton></template></UiKitDialogActions></v-card-actions>
        </template>
        <template v-else>
          <v-card-title class="d-flex align-center ga-3"><v-icon icon="mdi-link-off" color="error" />Ссылка недействительна</v-card-title>
          <v-card-text class="text-body-2 text-medium-emphasis">Приглашение истекло или больше не существует.</v-card-text>
          <v-card-actions class="px-5 pb-5"><UiKitButton kind="primary" class="flex-1-1" @click="inviteState = 'ready'">Закрыть</UiKitButton></v-card-actions>
        </template>
      </v-card>
    </v-card>

    <JournalExamples />
  </div>
</template>
