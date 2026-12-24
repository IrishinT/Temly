<script setup lang="ts">
import { ref } from 'vue'

const selected = ref('week')
const buttonSizes = [
  { label: 'Маленькая', value: 'small' },
  { label: 'Обычная', value: 'default' },
  { label: 'Большая', value: 'large' }
] as const
const buttonTypes = [
  { label: 'Primary', variant: 'flat', color: 'primary', class: 'ui-kit-primary-action' },
  { label: 'Secondary', variant: 'tonal', color: undefined, class: 'ui-kit-secondary-action ui-kit-secondary-neutral' },
  { label: 'Outlined', variant: 'outlined', color: undefined, class: 'ui-kit-outlined-action' },
  { label: 'Ghost', variant: 'text', color: undefined, class: 'ui-kit-ghost-action' }
] as const
const semanticVariants = [
  { name: 'Filled · Сбалансированный', variant: 'flat', class: 'ui-kit-semantic-filled ui-kit-semantic-filled-balanced' },
  { name: 'Outlined · Цветная граница', variant: 'outlined', class: 'ui-kit-semantic-outlined' },
  { name: 'Semantic Soft', variant: 'tonal', class: 'ui-kit-semantic-soft' }
] as const
</script>

<template>
  <div class="d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Состояния и варианты Vuetify</h2>
      <div class="d-flex flex-wrap align-center ga-3">
        <v-btn color="primary" variant="flat" class="text-none ui-kit-primary-action">Primary</v-btn>
        <v-btn disabled color="primary" variant="flat" class="text-none ui-kit-primary-action">Primary</v-btn>
        <v-btn variant="tonal" class="text-none ui-kit-secondary-action ui-kit-secondary-neutral">Secondary Neutral · Deep</v-btn>
        <v-btn disabled variant="tonal" class="text-none ui-kit-secondary-action ui-kit-secondary-neutral">Secondary Neutral · Deep</v-btn>
        <v-btn variant="outlined" class="text-none ui-kit-outlined-action">Outlined</v-btn>
        <v-btn disabled variant="outlined" class="text-none ui-kit-outlined-action">Outlined</v-btn>
        <v-btn variant="text" class="text-none ui-kit-ghost-action">Ghost</v-btn>
        <v-btn disabled variant="text" class="text-none ui-kit-ghost-action">Ghost</v-btn>
      </div>
      <h3 class="text-body-2 font-weight-medium mt-5 mb-2">Состояние загрузки</h3>
      <div class="d-flex flex-wrap align-center ga-3">
        <v-btn :loading="true" color="primary" variant="flat" class="text-none ui-kit-primary-action">Primary</v-btn>
        <v-btn :loading="true" variant="tonal" class="text-none ui-kit-secondary-action ui-kit-secondary-neutral">Secondary Neutral · Deep</v-btn>
        <v-btn :loading="true" variant="outlined" class="text-none ui-kit-outlined-action">Outlined</v-btn>
        <v-btn :loading="true" variant="text" class="text-none ui-kit-ghost-action">Ghost</v-btn>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Семантические действия</h2>
      <div class="ui-kit-semantic-grid">
        <section v-for="variant in semanticVariants" :key="variant.name" class="ui-kit-semantic-column">
          <h3 class="text-body-1 font-weight-medium mb-3">{{ variant.name }}</h3>
          <v-btn prepend-icon="mdi-play" :variant="variant.variant" class="text-none ui-kit-semantic-action" :class="[variant.class, 'ui-kit-semantic-success']">Запустить таймер</v-btn>
          <v-btn prepend-icon="mdi-stop" :variant="variant.variant" class="text-none ui-kit-semantic-action" :class="[variant.class, 'ui-kit-semantic-warning']">Остановить таймер</v-btn>
          <v-btn prepend-icon="mdi-trash-can-outline" :variant="variant.variant" class="text-none ui-kit-semantic-action" :class="[variant.class, 'ui-kit-semantic-danger']">Удалить проект</v-btn>
          <v-btn prepend-icon="mdi-alert-outline" :variant="variant.variant" class="text-none ui-kit-semantic-action" :class="[variant.class, 'ui-kit-semantic-warning']">Подтвердить действие</v-btn>
          <v-btn prepend-icon="mdi-play" :variant="variant.variant" :loading="true" class="text-none ui-kit-semantic-action" :class="[variant.class, 'ui-kit-semantic-success']">Запустить таймер</v-btn>
          <v-btn prepend-icon="mdi-stop" :variant="variant.variant" disabled class="text-none ui-kit-semantic-action" :class="variant.class">Остановить таймер</v-btn>
        </section>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Размеры вариантов</h2>
      <div class="d-flex flex-column ga-4">
        <div v-for="type in buttonTypes" :key="type.label" class="d-flex flex-wrap align-center ga-3">
          <span class="button-size-label text-body-2 text-medium-emphasis">{{ type.label }}</span>
          <v-btn
            v-for="size in buttonSizes"
            :key="size.value"
            :size="size.value"
            :variant="type.variant"
            :color="type.color"
            :class="['text-none', type.class]"
          >
            {{ type.label }} · {{ size.label.toLowerCase() }}
          </v-btn>
        </div>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-subtitle-1 font-weight-bold mb-4">Кнопки с иконками</h2>
      <div class="d-flex flex-wrap align-center ga-2">
        <v-btn icon="mdi-pencil-outline" size="small" variant="text" class="ui-kit-ghost-action" aria-label="Редактировать" title="Редактировать" />
        <v-btn icon="mdi-archive-arrow-down-outline" size="small" variant="text" class="ui-kit-ghost-action" aria-label="Архивировать" title="Архивировать" />
        <v-btn icon="mdi-trash-can-outline" size="small" variant="tonal" class="ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-danger" aria-label="Удалить" title="Удалить" />
        <v-btn icon="mdi-close" variant="text" density="compact" class="ui-kit-ghost-action" aria-label="Закрыть" title="Закрыть" />
        <v-btn prepend-icon="mdi-plus" color="primary" variant="flat" class="text-none ui-kit-primary-action">Добавить</v-btn>
        <v-btn prepend-icon="mdi-package-up" size="small" variant="tonal" class="text-none ui-kit-secondary-action ui-kit-secondary-neutral">Восстановить</v-btn>
        <v-btn prepend-icon="mdi-play" variant="flat" class="text-none ui-kit-semantic-action ui-kit-semantic-filled ui-kit-semantic-filled-balanced ui-kit-semantic-success">Старт</v-btn>
        <v-btn prepend-icon="mdi-stop" variant="tonal" class="text-none ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-warning">Стоп</v-btn>
        <v-btn prepend-icon="mdi-content-copy" variant="outlined" class="text-none ui-kit-outlined-action">Скопировать ссылку</v-btn>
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
        <v-btn variant="outlined" class="text-none ui-kit-outlined-action">Контурная навигация</v-btn>
        <v-btn variant="text" prepend-icon="mdi-filter-remove" class="text-none ui-kit-ghost-action">Сбросить фильтры</v-btn>
        <v-btn icon="mdi-account-outline" variant="text" class="ui-kit-ghost-action" title="Профиль" aria-label="Профиль" />
      </div>
    </v-card>
  </div>
</template>

<style scoped>
.button-size-label {
  width: 90px;
}
</style>

