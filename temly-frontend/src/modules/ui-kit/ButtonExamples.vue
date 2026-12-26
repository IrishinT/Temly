<script setup lang="ts">
import { ref } from 'vue'
import BaseButton from '@/common/components/BaseButton.vue'

const selected = ref('week')
const buttonSizes = [
  { label: 'Маленькая', value: 'small' },
  { label: 'Обычная', value: 'default' },
  { label: 'Большая', value: 'large' }
] as const
const buttonTypes = [
  { label: 'Primary', kind: 'primary' },
  { label: 'Secondary', kind: 'secondary' },
  { label: 'Outlined', kind: 'outlined' },
  { label: 'Ghost', kind: 'ghost' }
] as const
const semanticVariants = [
  { name: 'Filled · Сбалансированный', kind: 'semantic-filled' },
  { name: 'Outlined · Цветная граница', kind: 'semantic-outlined' },
  { name: 'Semantic Soft', kind: 'semantic-soft' }
] as const
</script>

<template>
  <div class="d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Состояния и варианты Vuetify</h2>
      <div class="d-flex flex-wrap align-center ga-3">
        <BaseButton kind="primary">Primary</BaseButton>
        <BaseButton kind="primary" disabled>Primary</BaseButton>
        <BaseButton kind="secondary">Secondary Neutral · Deep</BaseButton>
        <BaseButton kind="secondary" disabled>Secondary Neutral · Deep</BaseButton>
        <BaseButton kind="outlined">Outlined</BaseButton>
        <BaseButton kind="outlined" disabled>Outlined</BaseButton>
        <BaseButton kind="ghost">Ghost</BaseButton>
        <BaseButton kind="ghost" disabled>Ghost</BaseButton>
      </div>
      <h3 class="text-body-2 font-weight-medium mt-5 mb-2">Состояние загрузки</h3>
      <div class="d-flex flex-wrap align-center ga-3">
        <BaseButton kind="primary" loading>Primary</BaseButton>
        <BaseButton kind="secondary" loading>Secondary Neutral · Deep</BaseButton>
        <BaseButton kind="outlined" loading>Outlined</BaseButton>
        <BaseButton kind="ghost" loading>Ghost</BaseButton>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Семантические действия</h2>
      <div class="ui-kit-semantic-grid">
        <section v-for="variant in semanticVariants" :key="variant.name" class="ui-kit-semantic-column">
          <h3 class="text-body-1 font-weight-medium mb-3">{{ variant.name }}</h3>
          <BaseButton prepend-icon="mdi-play" :kind="variant.kind" semantic="success">Запустить таймер</BaseButton>
          <BaseButton prepend-icon="mdi-stop" :kind="variant.kind" semantic="warning">Остановить таймер</BaseButton>
          <BaseButton prepend-icon="mdi-trash-can-outline" :kind="variant.kind" semantic="error">Удалить проект</BaseButton>
          <BaseButton prepend-icon="mdi-alert-outline" :kind="variant.kind" semantic="warning">Подтвердить действие</BaseButton>
          <BaseButton prepend-icon="mdi-play" :kind="variant.kind" semantic="success" loading>Запустить таймер</BaseButton>
          <BaseButton prepend-icon="mdi-stop" :kind="variant.kind" semantic="warning" disabled>Остановить таймер</BaseButton>
        </section>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Размеры вариантов</h2>
      <div class="d-flex flex-column ga-4">
        <div v-for="type in buttonTypes" :key="type.label" class="d-flex flex-wrap align-center ga-3">
          <span class="button-size-label text-body-2 text-medium-emphasis">{{ type.label }}</span>
          <BaseButton
            v-for="size in buttonSizes"
            :key="size.value"
            :size="size.value"
            :kind="type.kind"
          >
            {{ type.label }} · {{ size.label.toLowerCase() }}
          </BaseButton>
        </div>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Кнопки с иконками</h2>
      <div class="d-flex flex-wrap align-center ga-2">
        <BaseButton kind="ghost" icon="mdi-pencil-outline" size="small" aria-label="Редактировать" title="Редактировать" />
        <BaseButton kind="ghost" icon="mdi-archive-arrow-down-outline" size="small" aria-label="Архивировать" title="Архивировать" />
        <BaseButton kind="semantic-soft" semantic="error" icon="mdi-trash-can-outline" size="small" aria-label="Удалить" title="Удалить" />
        <BaseButton kind="ghost" icon="mdi-close" density="compact" aria-label="Закрыть" title="Закрыть" />
        <BaseButton kind="primary" prepend-icon="mdi-plus">Добавить</BaseButton>
        <BaseButton kind="secondary" prepend-icon="mdi-package-up" size="small">Восстановить</BaseButton>
        <BaseButton kind="semantic-filled" semantic="success" prepend-icon="mdi-play">Старт</BaseButton>
        <BaseButton kind="semantic-soft" semantic="warning" prepend-icon="mdi-stop">Стоп</BaseButton>
        <BaseButton kind="outlined" prepend-icon="mdi-content-copy">Скопировать ссылку</BaseButton>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Переключатели</h2>
      <div class="d-flex flex-wrap align-center ga-4">
        <v-btn-toggle v-model="selected" mandatory divided density="comfortable" color="primary" aria-label="Период">
          <v-btn value="week" class="text-none">Неделя</v-btn>
          <v-btn value="month" class="text-none">Месяц</v-btn>
        </v-btn-toggle>
        <v-btn-toggle divided density="comfortable" aria-label="Навигация по неделям">
          <v-btn icon="mdi-chevron-left" aria-label="Предыдущий период" />
          <v-btn class="text-none">21 дек. — 27 дек.</v-btn>
          <v-btn icon="mdi-chevron-right" aria-label="Следующий период" />
        </v-btn-toggle>
        <v-btn-toggle divided density="compact" aria-label="Статус данных">
          <v-btn class="text-none">Данные</v-btn>
          <v-btn class="text-none">Загрузка</v-btn>
          <v-btn class="text-none">Ошибка</v-btn>
        </v-btn-toggle>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Навигация</h2>
      <div class="d-flex flex-wrap align-center ga-3">
        <BaseButton kind="outlined">Контурная навигация</BaseButton>
        <BaseButton kind="ghost" prepend-icon="mdi-filter-remove">Сбросить фильтры</BaseButton>
        <BaseButton kind="ghost" icon="mdi-account-outline" title="Профиль" aria-label="Профиль" />
      </div>
    </v-card>
  </div>
</template>

<style scoped>
.button-size-label {
  width: 90px;
}
</style>

