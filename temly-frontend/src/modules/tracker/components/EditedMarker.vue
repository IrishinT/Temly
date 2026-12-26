<script setup lang="ts">
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import dayjs from 'dayjs'

// Признак «запись изменена другим человеком». Место всегда занято, чтобы строки не сдвигались
const props = defineProps<{ name?: string | null; at?: string | null }>()

const { t } = useI18n()

const tooltip = computed(() => {
  if (!props.name) return ''
  const date = props.at ? dayjs(props.at).format('D MMMM YYYY, HH:mm') : ''
  return t('tracker.editedBy', { name: props.name, date })
})
</script>

<template>
  <span class="edited-slot">
    <v-tooltip v-if="name" :text="tooltip" location="top" content-class="edited-tooltip">
      <template #activator="{ props: tooltipProps }">
        <!-- Приглушённый значок-информация: не похож на кнопку правки рядом с полями времени -->
        <v-icon
          v-bind="tooltipProps"
          icon="mdi-account-edit-outline"
          size="16"
          class="text-medium-emphasis edited-icon"
        />
      </template>
    </v-tooltip>
  </span>
</template>

<style scoped>
/* Фиксированный слот 22px: строка выглядит одинаково с признаком и без него */
.edited-slot {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  flex-shrink: 0;
  margin-right: 8px;
}
</style>

<!-- Подсказка уходит в оверлей Vuetify, поэтому стиль глобальный, но только для своего класса -->
<style>
.edited-tooltip {
  background: var(--ui-kit-surface) !important;
  color: var(--ui-kit-text-primary) !important;
  border: 1px solid var(--ui-kit-border);
  border-radius: 8px;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.45);
  font-size: 0.8rem;
}
</style>
