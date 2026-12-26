<script setup lang="ts">
import { provide, ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import EmptyState from '@/common/components/EmptyState.vue'
import PasswordInput from '@/common/components/PasswordInput.vue'
import { useNotificationStore } from '@/common/stores/notification'
import { entityColorPaletteKey } from '@/common/composables/useEntityColor'
import type { PaletteColor } from '@/common/types/colors'
import PasswordMeterCompact from '@/modules/auth/components/PasswordMeterCompact.vue'
import { usePasswordStrength } from '@/modules/auth/composables/usePasswordStrength'
import AccountClosureDialog from '@/modules/profile/components/AccountClosureDialog.vue'
import ButtonExamples from './ButtonExamples.vue'
import InputExamples from './InputExamples.vue'
import SelectionExamples from './SelectionExamples.vue'
import CompositeExamples from './CompositeExamples.vue'
import PopupExamples from './PopupExamples.vue'
import ChangePasswordDialog from '@/modules/profile/components/ChangePasswordDialog.vue'
import AnalyticsExamples from './AnalyticsExamples.vue'
import ManagementExamples from './ManagementExamples.vue'
import TrackerExamples from './TrackerExamples.vue'
import WorkspaceExamples from './WorkspaceExamples.vue'
import AuthExamples from './AuthExamples.vue'
import CategoricalPaletteExamples from './CategoricalPaletteExamples.vue'
import { UI_KIT_ENTITY_PALETTE } from './uiKitEntityPalette'
import { demoMembers, today } from './demoData'

const section = ref('buttons')
provide(entityColorPaletteKey, UI_KIT_ENTITY_PALETTE)
const color = ref<PaletteColor>('COLOR_01')
const password = ref('')
const passwordDialog = ref(false)
const closureDialog = ref(false)
const { strength, diversityScore } = usePasswordStrength(password)
const notify = useNotificationStore()
const uiKitDefaults = { VBtn: { class: 'ui-kit-default-button' } }
const typographyStyles = [
  { name: 'Display', spec: '40 px · 600 · 1.15', tag: 'div', class: 'ui-type-display', sample: 'Время для важного' },
  { name: 'Заголовок страницы', spec: '28 px · 600 · 1.25', tag: 'div', class: 'ui-type-page-title', sample: 'Рабочее пространство' },
  { name: 'Заголовок раздела', spec: '20 px · 600 · 1.35', tag: 'div', class: 'ui-type-section-heading', sample: 'Сводка за неделю' },
  { name: 'Заголовок карточки', spec: '16 px · 600 · 1.4', tag: 'div', class: 'ui-type-card-title', sample: 'Последние записи' },
  { name: 'Рабочий текст', spec: '14 px · 400 · 1.5', tag: 'p', class: 'ui-type-work-body', sample: 'Сосредоточьтесь на задачах и отслеживайте рабочее время.' },
  { name: 'Описание и длинный текст', spec: '16 px · 400 · 1.6', tag: 'p', class: 'ui-type-long-body', sample: 'Организуйте задачи и проекты, чтобы понимать, на что уходит время команды в течение рабочего дня.' },
  { name: 'Вторичный текст', spec: '13 px · 400 · 1.45', tag: 'p', class: 'ui-type-secondary', sample: 'Обновлено несколько минут назад · Видно только вам' },
  { name: 'Подпись и метка', spec: '13 px · 500 · 1.4', tag: 'span', class: 'ui-type-caption', sample: 'Продолжительность' },
  { name: 'Кнопки и навигация', spec: '14 px · 500 · 1.4', tag: 'span', class: 'ui-type-control', sample: 'Обзор · Сохранить' },
  { name: 'Числовой показатель', spec: '24 px · 600 · tabular-nums', tag: 'div', class: 'ui-type-kpi', sample: '1 284,50 ч' },
  { name: 'Данные таблицы', spec: '14 px · 400 · tabular-nums', tag: 'div', class: 'ui-type-table-number', sample: '21 дек. 2026     08:42:17' },
  { name: 'Таймер', spec: '32 px · 500 · tabular-nums', tag: 'div', class: 'ui-type-timer', sample: '08:42:17' }
]
</script>

<template>
  <v-defaults-provider :defaults="uiKitDefaults">
    <div class="d-flex flex-column ga-6">
    <header class="d-flex flex-wrap justify-space-between align-center ga-4">
      <div>
        <h1 class="text-h4 font-weight-bold">UI-кит Temly</h1>
        <p class="text-medium-emphasis mt-2">Компоненты приложения на демонстрационных данных.</p>
      </div>
    </header>
    <v-tabs v-model="section" color="primary" density="comfortable" aria-label="Разделы витрины">
      <v-tab value="buttons">Кнопки</v-tab>
      <v-tab value="typography">Типографика</v-tab>
      <v-tab value="inputs">Поля</v-tab>
      <v-tab value="selections">Элементы выбора</v-tab>
      <v-tab value="categorical-palette">Цветовая палитра сущностей</v-tab>
      <v-tab value="composites">Составные компоненты</v-tab>
      <v-tab value="popups">Всплывающие элементы</v-tab>
      <v-tab value="tracker">Трекер</v-tab>
      <v-tab value="management">Проекты и команда</v-tab>
      <v-tab value="analytics">Отчёты и обзор</v-tab>
      <v-tab value="workspace">Настройки и журнал</v-tab>
      <v-tab value="auth">Авторизация</v-tab>
      <v-tab value="shared">Общие элементы</v-tab>
    </v-tabs>
    <ButtonExamples v-if="section === 'buttons'" />
    <InputExamples v-else-if="section === 'inputs'" />
    <SelectionExamples v-else-if="section === 'selections'" />
    <CategoricalPaletteExamples v-else-if="section === 'categorical-palette'" />
    <CompositeExamples v-else-if="section === 'composites'" />
    <PopupExamples v-else-if="section === 'popups'" />
    <v-card v-else-if="section === 'typography'" class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-h5 ui-type-heading mb-2">Типографика Temly</h2>
      <p class="text-body-1 text-medium-emphasis mb-6">Шкала текста на Manrope с лёгкой насыщенностью и комфортным межстрочным интервалом.</p>
      <div class="d-flex flex-column ga-4">
        <div v-for="style in typographyStyles" :key="style.name" class="ui-type-row">
          <div class="ui-type-meta"><strong>{{ style.name }}</strong><span>{{ style.spec }}</span></div>
          <component :is="style.tag" :class="style.class">{{ style.sample }}</component>
        </div>
      </div>
      <v-divider class="my-6" />
      <h3 class="text-h6 ui-type-heading mb-4">Примеры применения</h3>
      <div class="ui-type-examples">
        <section class="ui-type-example">
          <h4 class="ui-type-section-title">Рабочее пространство</h4>
          <p class="ui-type-work-body">Быстрые действия и основная информация для ежедневной работы.</p>
          <nav class="d-flex flex-wrap ga-4 my-4" aria-label="Пример навигации">
            <span class="ui-type-nav-active">Обзор</span><span class="ui-type-nav">Отчёты</span><span class="ui-type-nav">Настройки</span>
          </nav>
          <v-text-field label="Поиск проекта" variant="outlined" density="compact" hide-details />
          <div class="d-flex flex-wrap ga-2 mt-4">
            <UiKitButton kind="primary">Сохранить</UiKitButton>
            <UiKitButton kind="secondary">Отмена</UiKitButton>
          </div>
        </section>
        <section class="ui-type-example">
          <h4 class="ui-type-section-title">Учёт времени</h4>
          <p class="ui-type-long-body">Сегодня вы уже поработали над несколькими задачами. Здесь собраны записи времени и итоги за выбранный период.</p>
          <div class="ui-type-timer">01:24:38</div>
          <div class="ui-type-number-row"><span>За неделю</span><strong>32:48:06</strong></div>
          <div class="ui-type-number-row"><span>Записей</span><strong>1 284,50 ч</strong></div>
          <v-table class="ui-type-table border rounded-lg mt-4">
            <thead><tr><th>Задача</th><th>Время</th></tr></thead>
            <tbody><tr><td>Подготовка макетов</td><td>02:45:18</td></tr><tr><td>Обсуждение</td><td>00:32:40</td></tr></tbody>
          </v-table>
        </section>
      </div>
    </v-card>
    <TrackerExamples v-else-if="section === 'tracker'" />
    <ManagementExamples v-else-if="section === 'management'" />
    <AnalyticsExamples v-else-if="section === 'analytics'" />
    <WorkspaceExamples v-else-if="section === 'workspace'" />
    <AuthExamples v-else-if="section === 'auth'" />
    <div v-else class="d-flex flex-column ga-4">
      <v-card class="bg-surface rounded-xl border pa-4" elevation="0">
        <h2 class="text-subtitle-1 font-weight-bold mb-3">Пароль</h2>
        <label for="ui-kit-password" class="d-block text-caption mb-1">Демонстрационный пароль</label>
        <PasswordInput id="ui-kit-password" v-model="password" autocomplete="off" />
        <PasswordMeterCompact :strength="strength" :score="diversityScore" />
        <UiKitButton kind="outlined" class="mt-4" @click="passwordDialog = true">Открыть форму смены пароля</UiKitButton>
        <ChangePasswordDialog v-model="passwordDialog" :change-password="() => { passwordDialog = false }" ui-kit-demo />
        <UiKitButton kind="semantic-soft" semantic="error" class="mt-4 ms-3" @click="closureDialog = true">Закрытие аккаунта</UiKitButton>
        <AccountClosureDialog
          v-model="closureDialog"
          ui-kit-demo
          :scenario="{
            owners: [{ id: 1, name: 'Демонстрационное пространство', isPersonal: false, role: 'OWNER' }],
            members: { 1: demoMembers },
            deadline: today.add(7, 'day').toISOString()
          }"
        />
      </v-card>
      <v-card class="bg-surface rounded-xl border pa-4" elevation="0">
        <h2 class="text-subtitle-1 font-weight-bold mb-3">Палитра цветов</h2>
        <ColorPickerPalette v-model="color" />
      </v-card>
      <EmptyState title="Нет данных за этот период" subtitle="Попробуйте изменить период или фильтры." />
      <div class="d-flex flex-wrap ga-3">
        <UiKitButton kind="semantic-soft" semantic="success" @click="notify.success('Изменения сохранены')">Уведомление об успехе</UiKitButton>
        <UiKitButton kind="semantic-soft" semantic="error" @click="notify.error('Не удалось сохранить изменения')">Уведомление об ошибке</UiKitButton>
      </div>
    </div>
    </div>
  </v-defaults-provider>
</template>

<style scoped>
.ui-type-row { display: grid; grid-template-columns: minmax(150px, 210px) minmax(0, 1fr); align-items: baseline; gap: var(--ui-kit-space-5); padding: var(--ui-kit-space-3) 0; border-bottom: 1px solid var(--ui-kit-border); }
.ui-type-meta { display: flex; flex-direction: column; gap: var(--ui-kit-space-1); }
.ui-type-meta strong { font-size: var(--ui-kit-type-secondary-size); font-weight: 600; }
.ui-type-meta span { color: var(--ui-kit-text-secondary); font-size: var(--ui-kit-type-metadata-size); }
.ui-type-examples { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr)); gap: var(--ui-kit-space-4); }
@media (max-width: 600px) { .ui-type-row { grid-template-columns: 1fr; gap: 8px; } }
</style>
