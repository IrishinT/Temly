<script setup lang="ts">
import { ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'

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
        <UiKitButton kind="primary">Primary</UiKitButton>
        <UiKitButton kind="primary" disabled>Primary</UiKitButton>
        <UiKitButton kind="secondary">Secondary Neutral · Deep</UiKitButton>
        <UiKitButton kind="secondary" disabled>Secondary Neutral · Deep</UiKitButton>
        <UiKitButton kind="outlined">Outlined</UiKitButton>
        <UiKitButton kind="outlined" disabled>Outlined</UiKitButton>
        <UiKitButton kind="ghost">Ghost</UiKitButton>
        <UiKitButton kind="ghost" disabled>Ghost</UiKitButton>
      </div>
      <h3 class="text-body-2 font-weight-medium mt-5 mb-2">Состояние загрузки</h3>
      <div class="d-flex flex-wrap align-center ga-3">
        <UiKitButton kind="primary" loading>Primary</UiKitButton>
        <UiKitButton kind="secondary" loading>Secondary Neutral · Deep</UiKitButton>
        <UiKitButton kind="outlined" loading>Outlined</UiKitButton>
        <UiKitButton kind="ghost" loading>Ghost</UiKitButton>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Семантические действия</h2>
      <div class="ui-kit-semantic-grid">
        <section v-for="variant in semanticVariants" :key="variant.name" class="ui-kit-semantic-column">
          <h3 class="text-body-1 font-weight-medium mb-3">{{ variant.name }}</h3>
          <UiKitButton prepend-icon="mdi-play" :kind="variant.kind" semantic="success">Запустить таймер</UiKitButton>
          <UiKitButton prepend-icon="mdi-stop" :kind="variant.kind" semantic="warning">Остановить таймер</UiKitButton>
          <UiKitButton prepend-icon="mdi-trash-can-outline" :kind="variant.kind" semantic="error">Удалить проект</UiKitButton>
          <UiKitButton prepend-icon="mdi-alert-outline" :kind="variant.kind" semantic="warning">Подтвердить действие</UiKitButton>
          <UiKitButton prepend-icon="mdi-play" :kind="variant.kind" semantic="success" loading>Запустить таймер</UiKitButton>
          <UiKitButton prepend-icon="mdi-stop" :kind="variant.kind" semantic="warning" disabled>Остановить таймер</UiKitButton>
        </section>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Размеры вариантов</h2>
      <div class="d-flex flex-column ga-4">
        <div v-for="type in buttonTypes" :key="type.label" class="d-flex flex-wrap align-center ga-3">
          <span class="button-size-label text-body-2 text-medium-emphasis">{{ type.label }}</span>
          <UiKitButton
            v-for="size in buttonSizes"
            :key="size.value"
            :size="size.value"
            :kind="type.kind"
          >
            {{ type.label }} · {{ size.label.toLowerCase() }}
          </UiKitButton>
        </div>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Кнопки с иконками</h2>
      <div class="d-flex flex-wrap align-center ga-2">
        <UiKitButton kind="ghost" icon="mdi-pencil-outline" size="small" aria-label="Редактировать" title="Редактировать" />
        <UiKitButton kind="ghost" icon="mdi-archive-arrow-down-outline" size="small" aria-label="Архивировать" title="Архивировать" />
        <UiKitButton kind="semantic-soft" semantic="error" icon="mdi-trash-can-outline" size="small" aria-label="Удалить" title="Удалить" />
        <UiKitButton kind="ghost" icon="mdi-close" density="compact" aria-label="Закрыть" title="Закрыть" />
        <UiKitButton kind="primary" prepend-icon="mdi-plus">Добавить</UiKitButton>
        <UiKitButton kind="secondary" prepend-icon="mdi-package-up" size="small">Восстановить</UiKitButton>
        <UiKitButton kind="semantic-filled" semantic="success" prepend-icon="mdi-play">Старт</UiKitButton>
        <UiKitButton kind="semantic-soft" semantic="warning" prepend-icon="mdi-stop">Стоп</UiKitButton>
        <UiKitButton kind="outlined" prepend-icon="mdi-content-copy">Скопировать ссылку</UiKitButton>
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
        <UiKitButton kind="outlined">Контурная навигация</UiKitButton>
        <UiKitButton kind="ghost" prepend-icon="mdi-filter-remove">Сбросить фильтры</UiKitButton>
        <UiKitButton kind="ghost" icon="mdi-account-outline" title="Профиль" aria-label="Профиль" />
      </div>
    </v-card>
  </div>
</template>

<style scoped>
.button-size-label {
  width: 90px;
}
</style>

