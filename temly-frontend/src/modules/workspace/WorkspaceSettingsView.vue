<script setup lang="ts">
import { getApiErrorMessage } from '@/common/api/errors'
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useMutation, useQueryClient } from '@tanstack/vue-query'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'
import { useWorkspaceSettings } from '@/modules/workspace/composables/useWorkspaceSettings'
import { useNotificationStore } from '@/common/stores/notification'
import { refreshAfterApiError } from '@/common/api/apiErrors'
import { TAX_ID_RULES, isValidTaxId } from '@/modules/workspace/taxId'
import { COUNTRY_FLAGS, CURRENCY_OPTIONS, timeZoneTitle } from '@/modules/workspace/regionMeta'
import type {
  WorkspaceResponse,
  UpdateWorkspaceRequest,
  WorkspaceSettingsResponse,
  UpdateWorkspaceSettingsRequest
} from '@/modules/workspace/types'
import WorkspaceLimitsCard from './components/WorkspaceLimitsCard.vue'
import TransferOwnershipDialog from './components/TransferOwnershipDialog.vue'
import DeleteWorkspaceDialog from './components/DeleteWorkspaceDialog.vue'
import LeaveWorkspaceDialog from './components/LeaveWorkspaceDialog.vue'

const { t, locale } = useI18n()
const workspaceStore = useWorkspaceStore()
const notify = useNotificationStore()

const currentWorkspace = computed(() => workspaceStore.currentWorkspace)
const isPersonal = computed(() => workspaceStore.isCurrentPersonal)

// Используем новые RBAC геттеры
const canEditSettings = computed(() => workspaceStore.canManageWorkspaceSettings)

// Локальное имя для редактирования
const workspaceName = ref(currentWorkspace.value?.name || '')
const isLeaveDialogOpen = ref(false)
const isDeleteDialogOpen = ref(false)
const isTransferDialogOpen = ref(false)
const deleteConfirmName = ref('')

// Синхронизируем при загрузке или смене пространства
watch(
  () => currentWorkspace.value?.name,
  (name) => {
    if (name) workspaceName.value = name
  },
  { immediate: true }
)

const isNameChanged = computed(() => {
  return workspaceName.value.trim() !== (currentWorkspace.value?.name || '')
})

const displayWorkspaceName = computed(() => {
  const ws = currentWorkspace.value
  if (!ws) return ''
  return ws.isPersonal ? t('workspace.personal') : ws.name
})

// Мутация переименования
const renameMutation = useMutation({
  mutationFn: (payload: UpdateWorkspaceRequest) =>
    api.put<WorkspaceResponse>(`/workspaces/${workspaceStore.activeWorkspaceId}`, payload),
  onSuccess: async () => {
    notify.success(t('settings.saveSuccess'))
    await workspaceStore.fetchWorkspaces()
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('settings.saveFailed'))
    refreshAfterApiError(queryClient, err)
  }
})

// Пустая строка считается отсутствием значения
const nz = (v: string | null | undefined) => (v ?? '').trim() || null

// Реквизиты и валюта: OWNER и ADMIN редактируют, остальные только смотрят
const queryClient = useQueryClient()
const canEditRequisites = computed(() => workspaceStore.canEditRequisites)
// Валюты в списке: знак и код, например «₽ RUB»
const currencyItems = CURRENCY_OPTIONS.map((c) => ({ value: c.code, title: `${c.symbol} ${c.code}` }))
// Страны для v-select: value — код, title — название на языке интерфейса
const countryItems = computed(() => countryOptions.value.map((c) => ({ value: c.code, title: c.name })))

// Часовой пояс пространства: пусто означает часовой пояс пользователя. Зоны берём из браузера
const timeZoneItems = [
  { value: null as string | null, title: t('settings.timeZoneDefault') },
  ...Intl.supportedValuesOf('timeZone').map((z) => ({ value: z as string | null, title: timeZoneTitle(z) }))
]

// Поддерживаемые страны. Список должен совпадать с enum CompanyCountry на бэкенде
const COUNTRY_CODES = ['RU', 'BY', 'KZ', 'UA', 'US', 'DE', 'GB']

// Полные названия стран на языке интерфейса, в запрос уходит только код
const countryOptions = computed(() => {
  const names = new Intl.DisplayNames([locale.value], { type: 'region' })
  return COUNTRY_CODES.map((code) => ({ code, name: names.of(code) ?? code }))
    .sort((a, b) => a.name.localeCompare(b.name, locale.value))
})

const settingsQueryKey = computed(() => ['workspace-settings', workspaceStore.activeWorkspaceId])
const { data: settings, isError: settingsError } = useWorkspaceSettings()

const requisitesForm = ref({
  companyName: '',
  companyCountry: 'RU',
  companyTaxId: '',
  companyAddress: '',
  currencyCode: 'RUB',
  timeZone: null as string | null,
  // input type="number" отдаёт число или пустую строку, поэтому тип широкий
  hourlyRate: '' as number | string
})

// Подпись, подсказка и проверка налогового номера зависят от выбранной страны
const taxIdRule = computed(() => TAX_ID_RULES[requisitesForm.value.companyCountry])
const taxIdLabel = computed(() =>
  taxIdRule.value ? t(taxIdRule.value.labelKey) : t('settings.taxIdLabelGeneric')
)
const taxIdHint = computed(() => (taxIdRule.value ? t(taxIdRule.value.hintKey) : ''))
const taxIdValid = computed(() =>
  isValidTaxId(requisitesForm.value.companyCountry, requisitesForm.value.companyTaxId.trim())
)

// Ставка: пусто — не задана (null), иначе до 10 целых знаков и до 2 знаков после точки.
// Проверяем строку, а не число: арифметика с плавающей точкой даёт ложные ошибки на 12.34
const hourlyRateValue = computed(() => {
  const raw = String(requisitesForm.value.hourlyRate ?? '').trim()
  return raw === '' ? null : Number(raw)
})
const hourlyRateValid = computed(() => {
  const raw = String(requisitesForm.value.hourlyRate ?? '').trim()
  return raw === '' || /^\d{1,10}(\.\d{1,2})?$/.test(raw)
})

// Подставляем данные с сервера при загрузке и при смене пространства
watch(
  settings,
  (s) => {
    if (!s) return
    requisitesForm.value = {
      companyName: s.companyName ?? '',
      companyCountry: s.companyCountry,
      companyTaxId: s.companyTaxId ?? '',
      companyAddress: s.companyAddress ?? '',
      currencyCode: s.currencyCode,
      timeZone: s.timeZone,
      hourlyRate: s.hourlyRate?.toString() ?? ''
    }
  },
  { immediate: true }
)

// Поля карточки «Общая информация»: название компании, страна, ИНН (только для команды) и адрес
const generalSettingsChanged = computed(() => {
  const s = settings.value
  if (!s) return false
  const f = requisitesForm.value
  return (
    (!isPersonal.value && nz(f.companyName) !== nz(s.companyName)) ||
    f.companyCountry !== s.companyCountry ||
    (!isPersonal.value && nz(f.companyTaxId) !== nz(s.companyTaxId)) ||
    (!isPersonal.value && nz(f.companyAddress) !== nz(s.companyAddress)) ||
    (!isPersonal.value && f.timeZone !== s.timeZone)
  )
})

// Карточка «Счета»: валюта и почасовая ставка пространства
const requisitesChanged = computed(() => {
  const s = settings.value
  if (!s) return false
  return (
    requisitesForm.value.currencyCode !== s.currencyCode ||
    hourlyRateValue.value !== s.hourlyRate
  )
})

// Переименование пространства доступно OWNER и ADMIN, не в личном пространстве
const nameReady = computed(
  () => canEditSettings.value && isNameChanged.value && workspaceName.value.trim() !== ''
)
const generalCanSave = computed(
  () => (nameReady.value || generalSettingsChanged.value) && taxIdValid.value
)

const requisitesMutation = useMutation({
  mutationFn: (payload: UpdateWorkspaceSettingsRequest) =>
    api.put<WorkspaceSettingsResponse>(
      `/workspaces/${workspaceStore.activeWorkspaceId}/settings`,
      payload
    ),
  onSuccess: (res) => {
    queryClient.setQueryData(settingsQueryKey.value, res.data)
    notify.success(t('settings.saveSuccess'))
  },
  onError: (err: unknown) => {
    notify.error(getApiErrorMessage(err) || t('settings.saveFailed'))
    refreshAfterApiError(queryClient, err)
  }
})

// PUT заменяет все настройки целиком, поэтому поля других карточек берутся с сервера, а не из несохранённого ввода
function saveSettings(section: 'general' | 'requisites' | 'locks' | 'danger') {
  const s = settings.value
  if (!s) return
  const f = requisitesForm.value
  const general = section === 'general'
  const locks = section === 'locks'
  const danger = section === 'danger'
  requisitesMutation.mutate({
    companyName: isPersonal.value ? null : nz(general ? f.companyName : s.companyName),
    companyCountry: general ? f.companyCountry : s.companyCountry,
    // ИНН не существует в личном пространстве: бэкенд отвечает 400 на любое непустое значение
    companyTaxId: isPersonal.value ? null : nz(general ? f.companyTaxId : s.companyTaxId),
    companyAddress: isPersonal.value ? null : nz(general ? f.companyAddress : s.companyAddress),
    timeZone: general ? f.timeZone : s.timeZone,
    currencyCode: section === 'requisites' ? f.currencyCode : s.currencyCode,
    preventProjectDelete: locks ? locksForm.value.preventProjectDelete : s.preventProjectDelete,
    preventClientDelete: danger ? !s.preventClientDelete : s.preventClientDelete,
    editLockDays: locks ? editLockDaysValue.value : s.editLockDays,
    // PUT заменяет всё целиком: ставку передаём всегда, иначе она обнулится
    hourlyRate: section === 'requisites' ? hourlyRateValue.value : s.hourlyRate
  })
}

function handleSaveGeneral() {
  if (!canEditRequisites.value || !taxIdValid.value) return
  if (nameReady.value) renameMutation.mutate({ name: workspaceName.value.trim() })
  if (generalSettingsChanged.value) saveSettings('general')
}

function handleSaveRequisites() {
  if (!canEditRequisites.value || !requisitesChanged.value || !hourlyRateValid.value) return
  saveSettings('requisites')
}

// Карточка «Защита данных»: срок хранится строкой, пустая строка означает выключенную блокировку
const locksForm = ref({ preventProjectDelete: false, editLockDays: '' })

const editLockDaysValue = computed(() => {
  // v-model на input type="number" отдаёт число, поэтому приводим к строке
  const raw = String(locksForm.value.editLockDays ?? '').trim()
  return raw === '' ? null : Number(raw)
})
const editLockValid = computed(() => {
  const v = editLockDaysValue.value
  return v === null || (Number.isInteger(v) && v >= 1 && v <= 3650)
})

watch(
  settings,
  (s) => {
    if (!s) return
    locksForm.value = {
      preventProjectDelete: s.preventProjectDelete,
      editLockDays: s.editLockDays?.toString() ?? ''
    }

  },
  { immediate: true }
)

const locksChanged = computed(() => {
  const s = settings.value
  if (!s) return false
  const f = locksForm.value
  return (
    f.preventProjectDelete !== s.preventProjectDelete ||
    editLockDaysValue.value !== s.editLockDays
  )
})

function handleSaveLocks() {
  if (!canEditRequisites.value || !locksChanged.value || !editLockValid.value) return
  saveSettings('locks')
}

// Кнопка сразу сохраняет переключённое значение запрета удаления клиентов
function handleToggleClientDelete() {
  if (!canEditRequisites.value || !settings.value) return
  saveSettings('danger')
}

// Для пользователей без прав: те же сведения, что в форме, только для чтения
const readonlyRows = computed(() => {
  const f = requisitesForm.value
  const countryName = countryOptions.value.find((c) => c.code === f.companyCountry)?.name ?? f.companyCountry
  return [
    { key: 'name', label: t('settings.workspaceNameLabel'), value: currentWorkspace.value?.name || '—', flag: undefined },
    { key: 'company', label: t('settings.companyNameLabel'), value: f.companyName || '—', flag: undefined },
    { key: 'country', label: t('settings.countryLabel'), value: countryName, flag: COUNTRY_FLAGS[f.companyCountry] },
    { key: 'timeZone', label: t('settings.timeZoneLabel'), value: f.timeZone ? timeZoneTitle(f.timeZone) : t('settings.timeZoneDefault'), flag: undefined },
    { key: 'taxId', label: taxIdLabel.value, value: f.companyTaxId || '—', flag: undefined },
    { key: 'address', label: t('settings.companyAddressLabel'), value: f.companyAddress || '—', flag: undefined },
    // Ставку видят руководители (RATES_VIEW), для участников строки нет
    ...(workspaceStore.canViewRates
      ? [{ key: 'hourlyRate', label: t('settings.hourlyRateLabel'), value: f.hourlyRate === '' ? '—' : String(f.hourlyRate), flag: undefined }]
      : [])
  ]
})

</script>

<template>
  <div class="settings-view">
    <!-- Шапка с иконкой типа пространства -->
    <header class="mb-6">
      <h2 class="d-flex align-center ga-2 flex-wrap mb-0">
        <span>{{ t('settings.title') }}</span>
        <span class="d-inline-flex align-center ga-1 text-primary">
          <v-icon
            :icon="isPersonal ? 'mdi-account' : 'mdi-domain'"
            size="24"
            color="var(--ui-kit-primary)"
          />
          {{ displayWorkspaceName }}
        </span>
      </h2>
    </header>

    <v-row no-gutters>
      <v-col cols="12" :md="canEditRequisites ? 12 : 6" :class="canEditRequisites ? '' : 'pb-4 pe-md-2'">
    <!-- Карточка 1: Основная информация и переименование -->
    <v-card :class="['bg-surface rounded-xl border pa-6', canEditRequisites ? 'mb-6' : 'h-100']" elevation="0">
      <div class="d-flex align-center justify-space-between mb-4 flex-wrap ga-2">
        <h3 class="text-h6 font-weight-bold">{{ t('settings.generalInfo') }}</h3>
      </div>
      <p class="text-caption text-medium-emphasis mb-5">{{ t('settings.generalInfoDesc') }}</p>

      <v-divider class="mb-5"></v-divider>

      <!-- Форма: переименование, название компании и страна -->
      <form v-if="canEditRequisites" @submit.prevent="handleSaveGeneral" class="settings-form">
        <v-row dense>
        <v-col cols="12" md="6">
        <div class="input-group">
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ t('settings.workspaceNameLabel') }}
          </label>
          <input
            v-model="workspaceName"
            type="text"
            class="custom-input"
            :placeholder="t('settings.workspaceNamePlaceholder')"
            :disabled="!canEditSettings"
            required
          />
        </div>
        </v-col>

        <v-col cols="12" md="6" v-if="!isPersonal">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ t('settings.companyNameLabel') }}
          </label>
          <input
            v-model="requisitesForm.companyName"
            type="text"
            class="custom-input"
            maxlength="255"
            :disabled="!canEditRequisites"
          />
        </div>
        </v-col>

        <v-col cols="12" md="6">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ t('settings.countryLabel') }}
          </label>
          <v-select
            v-model="requisitesForm.companyCountry"
            :items="countryItems"
            item-title="title"
            item-value="value"
            :disabled="!canEditRequisites"
            class="custom-select-field"
            density="compact"
            variant="outlined"
            hide-details
          >
            <template #selection="{ item }">
              <span class="d-flex align-center ga-2">
                <img :src="COUNTRY_FLAGS[item.value]" class="flag" alt="" />
                <span>{{ item.title }}</span>
              </span>
            </template>
            <template #item="{ props: itemProps, item }">
              <v-list-item v-bind="itemProps">
                <template #prepend>
                  <img :src="COUNTRY_FLAGS[item.value]" class="flag me-3" alt="" />
                </template>
              </v-list-item>
            </template>
          </v-select>
        </div>
        </v-col>

        <v-col v-if="!isPersonal" cols="12" md="6">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ t('settings.timeZoneLabel') }}
          </label>
          <v-autocomplete
            v-model="requisitesForm.timeZone"
            :items="timeZoneItems"
            item-title="title"
            item-value="value"
            :disabled="!canEditRequisites"
            class="custom-select-field"
            density="compact"
            variant="outlined"
            hide-details
          />
        </div>
        </v-col>

        <v-col v-if="!isPersonal" cols="12" md="6">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ taxIdLabel }}
          </label>
          <input
            v-model="requisitesForm.companyTaxId"
            type="text"
            class="custom-input"
            maxlength="32"
            :disabled="!canEditRequisites"
          />
          <p v-if="!taxIdValid" class="text-caption text-error mt-1 mb-0">
            {{ t('settings.taxIdInvalid', { format: taxIdHint }) }}
          </p>
        </div>
        </v-col>

        <v-col v-if="!isPersonal" cols="12">
        <div>
          <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
            {{ t('settings.companyAddressLabel') }}
          </label>
          <textarea
            v-model="requisitesForm.companyAddress"
            class="custom-input custom-textarea"
            rows="2"
            maxlength="500"
            :disabled="!canEditRequisites"
          />
        </div>
        </v-col>
        </v-row>

        <div v-if="canEditRequisites" class="d-flex justify-end mt-4">
          <v-btn
            type="submit"
            color="primary"
            variant="flat"
            class="text-none font-weight-bold px-5 rounded-lg action-btn"
            :loading="renameMutation.isPending.value || requisitesMutation.isPending.value"
            :disabled="!generalCanSave || (nameReady && !workspaceName.trim())"
          >
            {{ t('settings.save') }}
          </v-btn>
        </div>

        <!-- Поясняющие подсказки -->
        <p v-if="isPersonal" class="text-caption text-medium-emphasis mb-0">
          <v-icon icon="mdi-information-outline" size="14" class="mr-1" />
          {{ t('settings.personalNotice') }}
        </p>
      </form>

      <!-- Пользователям без прав сведения показываем без полей ввода -->
      <div v-else class="d-flex flex-column ga-4">
        <div v-for="row in readonlyRows" :key="row.key">
          <div class="text-caption text-medium-emphasis mb-1">{{ row.label }}</div>
          <div class="d-flex align-center ga-2 text-body-1">
            <img v-if="row.flag" :src="row.flag" class="flag" alt="" />
            <span>{{ row.value }}</span>
          </div>
        </div>
      </div>
    </v-card>

      </v-col>
      <!-- Без прав лимиты стоят рядом с общей информацией -->
      <v-col v-if="!canEditRequisites" cols="12" md="6" class="pb-4 ps-md-2">
        <WorkspaceLimitsCard />
      </v-col>
    </v-row>

    <!-- Карточка 3: Лимиты пространства и расширенные настройки (реквизиты), на широких экранах рядом -->
    <v-row v-if="canEditRequisites" no-gutters>
      <v-col cols="12" md="6" class="pb-4 pe-md-2">
        <WorkspaceLimitsCard />
      </v-col>

      <v-col v-if="canEditRequisites" cols="12" md="6" class="pb-4 ps-md-2">
        <v-card class="bg-surface rounded-xl border pa-6 h-100 d-flex flex-column" elevation="0">
          <h3 class="text-h6 font-weight-bold mb-2">{{ t('settings.invoicesTitle') }}</h3>
          <p class="text-caption text-medium-emphasis mb-5">{{ t('settings.invoicesDesc') }}</p>
          <v-divider class="mb-5"></v-divider>

          <p v-if="settingsError" class="text-body-2 text-error mb-0">{{ t('settings.requisitesLoadError') }}</p>
          <form v-else-if="settings" @submit.prevent="handleSaveRequisites" class="d-flex flex-column ga-4 flex-grow-1">
            <div>
              <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
                {{ t('settings.currencyLabel') }}
              </label>
              <v-select
                v-model="requisitesForm.currencyCode"
                :items="currencyItems"
                item-title="title"
                item-value="value"
                :disabled="!canEditRequisites"
                class="custom-select-field"
                density="compact"
                variant="outlined"
                hide-details
              />
            </div>

            <div>
              <label class="d-block text-caption text-medium-emphasis mb-2 font-weight-medium">
                {{ t('settings.hourlyRateLabel') }}
              </label>
              <input
                v-model="requisitesForm.hourlyRate"
                type="number"
                min="0"
                step="0.01"
                class="custom-input"
                :placeholder="t('settings.hourlyRatePlaceholder')"
                :disabled="!workspaceStore.canManageRates"
              />
              <p v-if="!hourlyRateValid" class="text-caption text-error mt-1 mb-0">
                {{ t('settings.hourlyRateInvalid') }}
              </p>
              <p v-else class="text-caption text-medium-emphasis mt-1 mb-0">
                {{ t('settings.hourlyRateHint') }}
              </p>
            </div>

            <div v-if="canEditRequisites" class="d-flex justify-end mt-auto">
              <v-btn
                type="submit"
                color="primary"
                variant="flat"
                class="text-none font-weight-bold px-5 rounded-lg action-btn"
                :loading="requisitesMutation.isPending.value"
                :disabled="!requisitesChanged || !hourlyRateValid"
              >
                {{ t('settings.save') }}
              </v-btn>
            </div>
          </form>
          <v-progress-circular v-else indeterminate size="20" color="primary" />


        </v-card>
      </v-col>
    </v-row>

    <!-- Карточка: Защита данных. Только для OWNER и ADMIN, в Personal-пространстве не показываем -->
    <v-card v-if="!isPersonal && canEditRequisites" class="bg-surface rounded-xl border pa-6 mb-6" elevation="0">
      <h3 class="text-h6 font-weight-bold mb-2">{{ t('settings.locksTitle') }}</h3>
      <p class="text-caption text-medium-emphasis mb-5">{{ t('settings.locksDesc') }}</p>
      <v-divider class="mb-5"></v-divider>

      <form @submit.prevent="handleSaveLocks" class="d-flex flex-column ga-5">
        <div class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.preventProjectDeleteLabel') }}</div>
            <div class="text-caption text-medium-emphasis">{{ t('settings.preventProjectDeleteDesc') }}</div>
          </div>
          <v-switch
            v-model="locksForm.preventProjectDelete"
            :disabled="!canEditRequisites"
            color="primary"
            density="compact"
            hide-details
          />
        </div>

        <v-divider></v-divider>


        <div class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.editLockLabel') }}</div>
            <div class="text-caption text-medium-emphasis">{{ t('settings.editLockHint') }}</div>
          </div>
          <input
            v-model="locksForm.editLockDays"
            type="number"
            min="1"
            max="3650"
            step="1"
            class="custom-input lock-days-input"
            :placeholder="t('settings.editLockPlaceholder')"
            :disabled="!canEditRequisites"
          />
        </div>
        <p v-if="!editLockValid" class="text-caption text-error mt-n3 mb-0">
          {{ t('settings.editLockInvalid') }}
        </p>

        <div v-if="canEditRequisites" class="d-flex justify-end">
          <v-btn
            type="submit"
            color="primary"
            variant="flat"
            class="text-none font-weight-bold px-5 rounded-lg action-btn"
            :loading="requisitesMutation.isPending.value"
            :disabled="!locksChanged || !editLockValid"
          >
            {{ t('settings.save') }}
          </v-btn>
        </div>
      </form>


    </v-card>

    <!-- Карточка 3: Опасная зона (скрыта для Personal-пространства) -->
    <v-card v-if="!isPersonal" class="bg-surface rounded-xl border danger-zone-card pa-6" elevation="0">
      <h3 class="text-h6 font-weight-bold text-error mb-2 d-flex align-center ga-2">
        <v-icon icon="mdi-alert-octagon-outline" size="22" color="error" />
        {{ t('settings.dangerZone') }}
      </h3>
      <p class="text-caption text-medium-emphasis mb-4">
        {{ t('settings.dangerZoneDesc') }}
      </p>

      <v-divider class="mb-5"></v-divider>

      <div class="d-flex flex-column ga-5">
        <!-- 0. Запрет удаления клиентов (OWNER и ADMIN). По умолчанию включён, остальным не показываем -->
        <div v-if="canEditRequisites" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.preventClientDeleteLabel') }}</div>
            <div class="text-caption text-medium-emphasis">{{ t('settings.preventClientDeleteDesc') }}</div>

          </div>
          <div class="d-flex align-center ga-3">

            <v-btn
              v-if="canEditRequisites"
              color="error"
              :variant="settings?.preventClientDelete ? 'tonal' : 'flat'"
              class="text-none font-weight-bold px-4 rounded-lg"
              :loading="requisitesMutation.isPending.value"
              :disabled="!settings"
              @click="handleToggleClientDelete"
            >
              {{ settings?.preventClientDelete ? t('settings.dangerDisable') : t('settings.dangerEnable') }}
            </v-btn>
          </div>
        </div>

        <v-divider v-if="canEditRequisites"></v-divider>

        <!-- 1. Передача владения (Только для Owner) -->
        <div v-if="workspaceStore.canTransferOwnership" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.transferOwnership') }}</div>
            <div class="text-caption text-medium-emphasis">
              {{ t('settings.transferOwnershipDesc') }}
            </div>
          </div>

          <v-btn
            color="error"
            variant="tonal"
            class="text-none font-weight-bold px-4 rounded-lg"
            @click="isTransferDialogOpen = true"
          >
            {{ t('settings.transferBtn') }}
          </v-btn>
        </div>

        <v-divider v-if="workspaceStore.canTransferOwnership"></v-divider>

        <!-- 2. Удаление пространства (Только для Owner) -->
        <div v-if="workspaceStore.canDeleteWorkspace" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.deleteWorkspace') }}</div>
            <div class="text-caption text-medium-emphasis">
              {{ t('settings.deleteWorkspaceDesc') }}
            </div>
          </div>

          <v-btn
            color="error"
            variant="flat"
            class="text-none font-weight-bold px-4 rounded-lg"
            @click="isDeleteDialogOpen = true; deleteConfirmName = ''"
          >
            {{ t('settings.deleteBtn') }}
          </v-btn>
        </div>

        <!-- 3. Выход из пространства (Для всех кроме Owner) -->
        <div v-if="workspaceStore.canLeaveWorkspace" class="d-flex align-center justify-space-between flex-wrap ga-4">
          <div>
            <div class="font-weight-bold text-body-1">{{ t('settings.leaveWorkspace') }}</div>
            <div class="text-caption text-medium-emphasis">
              {{ t('settings.leaveWorkspaceDesc') }}
            </div>
          </div>

          <v-btn
            color="error"
            variant="tonal"
            class="text-none font-weight-bold px-4 rounded-lg"
            @click="isLeaveDialogOpen = true"
          >
            {{ t('settings.leaveBtn') }}
          </v-btn>
        </div>
      </div>
    </v-card>

    <!-- Диалог подтверждения выхода из пространства -->
    <LeaveWorkspaceDialog v-model="isLeaveDialogOpen" :workspace-name="currentWorkspace?.name" />

    <!-- Диалог подтверждения передачи прав -->
    <TransferOwnershipDialog v-model="isTransferDialogOpen" />

    <!-- Диалог подтверждения удаления пространства -->
    <DeleteWorkspaceDialog v-model="isDeleteDialogOpen" :workspace-name="currentWorkspace?.name" />
  </div>
</template>

<style scoped>
.settings-view {
  display: flex;
  flex-direction: column;
  flex: 1;
}

.text-primary {
  color: var(--ui-kit-primary);
}

.bg-surface {
  background: var(--ui-kit-surface) !important;
}

.custom-input {
  width: 100%;
  max-width: 420px;
  padding: 0.65rem 0.85rem;
  border-radius: 8px;
  border: 1px solid var(--ui-kit-border);
  background: var(--ui-kit-background);
  color: var(--ui-kit-text-primary);
  outline: none;
  transition: border-color 0.2s;
  font-size: 0.95rem;
}

.custom-input:focus {
  border-color: var(--ui-kit-primary);
}

.custom-input:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* Селекты в стиле текстовых полей формы: высота, скругление, фон и рамка как у custom-input */
.custom-select-field {
  max-width: 420px;
}

.custom-select-field :deep(.v-field) {
  --v-field-padding-start: 0.85rem;
  --v-field-padding-end: 0.85rem;
  border-radius: 8px;
  background: var(--ui-kit-background);
  font-size: 0.95rem;
}

.custom-select-field :deep(.v-field__outline) {
  color: var(--ui-kit-border);
}

.custom-select-field :deep(.v-field--focused .v-field__outline) {
  color: var(--ui-kit-primary);
}

.custom-select-field :deep(.v-field__input) {
  min-height: 44px;
  padding-inline: 0.85rem;
  color: var(--ui-kit-text-primary);
}

/* Стрелка прижата к отступу поля, как текст внутри текстовых полей */
.custom-select-field :deep(.v-field__append-inner) {
  padding-inline-start: 0;
  padding-inline-end: 0;
}

.flag {
  width: 20px;
  height: 15px;
  border-radius: 2px;
  object-fit: cover;
  flex-shrink: 0;
}

.lock-days-input {
  max-width: 140px;
}

.custom-textarea {
  max-width: 420px;
  height: 64px;
  resize: none;
  overflow-y: auto;
  font-family: inherit;
}

.action-btn {
  height: 42px !important;
}

.danger-zone-card {
  border-color: rgba(239, 68, 68, 0.3) !important;
}

</style>
