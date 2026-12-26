<script setup lang="ts">
import { provide, ref } from 'vue'
import { entityColorPaletteKey } from '@/common/composables/useEntityColor'
import { ENTITY_PALETTE } from '@/common/ui/entityPalette'
import ButtonExamples from './ButtonExamples.vue'
import InputExamples from './InputExamples.vue'
import SelectionExamples from './SelectionExamples.vue'
import CompositeExamples from './CompositeExamples.vue'
import PopupExamples from './PopupExamples.vue'
import AnalyticsExamples from './AnalyticsExamples.vue'
import ManagementExamples from './ManagementExamples.vue'
import TrackerExamples from './TrackerExamples.vue'
import WorkspaceExamples from './WorkspaceExamples.vue'
import AuthExamples from './AuthExamples.vue'
import CategoricalPaletteExamples from './CategoricalPaletteExamples.vue'

const section = ref('basics')
provide(entityColorPaletteKey, ENTITY_PALETTE)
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
  <div class="d-flex flex-column ga-6">
    <header class="d-flex flex-wrap justify-space-between align-center ga-4">
      <div>
        <h1 class="text-h4 font-weight-bold">UI-кит Temly</h1>
        <p class="text-medium-emphasis mt-2">Компоненты приложения на демонстрационных данных.</p>
      </div>
    </header>

    <v-tabs v-model="section" color="primary" density="comfortable" aria-label="Разделы каталога UI-кита">
      <v-tab value="basics">Основы</v-tab>
      <v-tab value="fields">Поля и выбор</v-tab>
      <v-tab value="dialogs">Диалоги и состояния</v-tab>
      <v-tab value="working">Рабочие компоненты</v-tab>
      <v-tab value="analytics">Отчёты и аналитика</v-tab>
    </v-tabs>

    <template v-if="section === 'basics'">
      <ButtonExamples />
      <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
        <h2 class="text-h5 ui-type-heading mb-2">Типографика Temly</h2>
        <p class="text-body-1 text-medium-emphasis mb-6">Шкала текста на Manrope с лёгкой насыщенностью и комфортным межстрочным интервалом.</p>
        <div class="d-flex flex-column ga-4">
          <div v-for="style in typographyStyles" :key="style.name" class="ui-type-row">
            <div class="ui-type-meta"><strong>{{ style.name }}</strong><span>{{ style.spec }}</span></div>
            <component :is="style.tag" :class="style.class">{{ style.sample }}</component>
          </div>
        </div>
      </v-card>
      <CategoricalPaletteExamples />
    </template>

    <template v-else-if="section === 'fields'">
      <InputExamples />
      <SelectionExamples />
      <CompositeExamples />
    </template>

    <PopupExamples v-else-if="section === 'dialogs'" />

    <template v-else-if="section === 'working'">
      <TrackerExamples />
      <ManagementExamples />
      <WorkspaceExamples />
      <AuthExamples />
    </template>

    <AnalyticsExamples v-else-if="section === 'analytics'" />
  </div>
</template>

<style scoped>
.ui-type-row { display: grid; grid-template-columns: minmax(150px, 210px) minmax(0, 1fr); align-items: baseline; gap: var(--space-5); padding: var(--space-3) 0; border-bottom: 1px solid var(--border); }
.ui-type-meta { display: flex; flex-direction: column; gap: var(--space-1); }
.ui-type-meta strong { font-size: var(--type-secondary-size); font-weight: 600; }
.ui-type-meta span { color: var(--text-secondary); font-size: var(--type-metadata-size); }
@media (max-width: 600px) { .ui-type-row { grid-template-columns: 1fr; gap: 8px; } }
</style>
