<script setup lang="ts">
import { ref } from 'vue'
import FormControls from '@/common/components/FormControls.vue'
import NumberField from '@/common/components/NumberField.vue'

const fills = [
  { name: 'Тёмная заливка · #20252C', fill: 'dark' },
  { name: 'Светлая заливка · #2C323A', fill: 'light' }
] as const

const name = ref('Дизайн-студия «Лаванда»')
const notes = ref('')
const hours = ref<number | null>(8)
const numericModes = [
  { mode: 'arrows', name: 'Стрелки в поле', description: 'Компактное изменение значения' },
  { mode: 'stepper', name: 'Кнопки «−» и «+»', description: 'Изменение отдельными кнопками' },
  { mode: 'plain', name: 'Единица измерения', description: 'Ручной ввод с подписью единицы' }
] as const
</script>

<template>
  <div class="ui-kit-fill-comparison d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-h6 font-weight-medium mb-2">Текстовые и числовые поля</h2>
      <p class="text-body-2 text-medium-emphasis mb-0">Согласованные заливки текстовых полей и режимы числового поля.</p>
    </v-card>

    <div class="ui-kit-fill-grid">
      <v-card
        v-for="fill in fills"
        :key="fill.name"
        class="bg-surface rounded-xl border pa-5 ui-kit-fill-demo"
        elevation="0"
      >
        <h2 class="text-subtitle-1 font-weight-medium mb-4">{{ fill.name }}</h2>

        <FormControls :fill="fill.fill">
          <section class="ui-kit-scenario">
            <h3 class="text-body-1 font-weight-medium mb-4">Текстовые поля</h3>
            <div class="ui-kit-client-fields">
              <div class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">Название</label>
                <v-text-field v-model="name" placeholder="Введите название" hide-details />
              </div>
              <div class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">Описание</label>
                <v-textarea v-model="notes" rows="2" auto-grow maxlength="200" counter="200" persistent-counter placeholder="Дополнительная информация" />
              </div>
            </div>
          </section>

          <v-divider class="my-5" />

          <section class="ui-kit-scenario number-demo">
            <h3 class="text-body-1 font-weight-medium mb-4">Числовое поле</h3>
            <div class="ui-kit-number-grid">
              <section v-for="item in numericModes" :key="item.mode" class="ui-kit-number-variant">
                <div>
                  <h4>{{ item.name }}</h4>
                  <p class="ui-kit-number-usage">{{ item.description }}</p>
                </div>
                <div class="ui-kit-fill-control">
                  <label class="ui-kit-fill-label">Время</label>
                  <NumberField v-model="hours" :mode="item.mode" aria-label="Время" unit="ч" :step="0.25" :increment="0.25" :allow-decimal="true" />
                </div>
              </section>
            </div>
          </section>
        </FormControls>
      </v-card>
    </div>
  </div>
</template>

<style scoped>
.ui-kit-fill-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 420px), 1fr));
  align-items: start;
  gap: 16px;
}

.ui-kit-scenario {
  padding: var(--space-scenario);
  border: 1px solid rgb(var(--v-theme-border));
  border-radius: var(--radius-subcard);
  background: rgb(var(--v-theme-surface));
}

.ui-kit-client-fields { display: grid; gap: 15px; }
.ui-kit-fill-control { display: flex; min-width: 0; flex-direction: column; gap: 6px; }
.ui-kit-number-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
.ui-kit-number-variant { display: flex; min-width: 0; flex-direction: column; gap: 14px; }
.ui-kit-number-variant h4 { min-height: 38px; margin: 0; font-size: 14px; font-weight: 500; line-height: 1.4; }
.ui-kit-number-usage { margin: 3px 0 0; color: rgb(var(--v-theme-text-secondary)); font-size: 13px; line-height: 1.4; }
@media (max-width: 600px) {
  .ui-kit-fill-grid { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-number-grid { grid-template-columns: minmax(0, 1fr); }
}
</style>
