<script setup lang="ts">
import { ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import UiKitNumberField from '@/common/components/UiKitNumberField.vue'
import ReportSearchInput from '@/modules/analytics/components/reports/ReportSearchInput.vue'

const directions = [
  { name: 'Темнее поверхности · #20252C', fill: 'dark' },
  { name: 'Светлее поверхности · #2C323A', fill: 'light' }
]

const clientName = ref('Дизайн-студия «Лаванда»')
const clientNotes = ref('')
const hourlyRate = ref<number | null>(3500)
const search = ref('')
const client = ref('Громова Анна')
const project = ref('Лендинг ЖК «Северный парк»')
const tag = ref<string | null>(null)
const clients = ['Громова Анна', 'Дизайн-студия «Лаванда»']
const projects = ['Лендинг ЖК «Северный парк»', 'Презентация для инвесторов', 'Подготовка макетов']
const tags = ['Дизайн', 'Разработка', 'Встреча']
const numericValues = ref<{ days: number | null; hours: number | null; rate: number | null }>({ days: 5, hours: 8, rate: 3500 })
const numericExamples = [
  { key: 'days', label: 'Количество дней', unit: 'дн.', step: 1, increment: 1, max: 365 },
  { key: 'hours', label: 'Количество часов', unit: 'ч', step: 0.25, increment: 0.25, max: 24 },
  { key: 'rate', label: 'Почасовая ставка', unit: '₽/ч', step: 0.01, increment: 50, max: 1_000_000 }
] as const
</script>

<template>
  <div class="ui-kit-fill-comparison d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-h6 font-weight-medium mb-2">Поля в рабочих сценариях</h2>
      <p class="text-body-2 text-medium-emphasis mb-0">Два ранее выбранных оттенка на форме создания клиента и панели фильтров отчётов.</p>
    </v-card>

    <div class="ui-kit-fill-grid">
      <v-card
        v-for="direction in directions"
        :key="direction.name"
        class="bg-surface rounded-xl border pa-5 ui-kit-fill-demo"
        elevation="0"
      >
        <h2 class="text-subtitle-1 font-weight-medium mb-4">{{ direction.name }}</h2>

        <UiKitFormControls :fill="direction.fill">

        <section class="ui-kit-scenario">
          <div class="ui-kit-scenario-heading">
            <div>
              <h3 class="text-body-1 font-weight-medium">Создание клиента</h3>
              <p>Пример модального окна</p>
            </div>
            <v-icon icon="mdi-close" size="20" aria-label="Закрыть" />
          </div>

          <div class="ui-kit-client-fields">
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Название клиента</label>
              <v-text-field v-model="clientName" placeholder="Введите название" hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Заметки</label>
              <v-textarea v-model="clientNotes" rows="2" auto-grow maxlength="200" counter="200" persistent-counter placeholder="Дополнительная информация" />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Почасовая ставка</label>
              <UiKitNumberField v-model="hourlyRate" mode="plain" :fill="direction.fill" unit="₽/ч" aria-label="Почасовая ставка" placeholder="Как у пространства" :max="1_000_000" step="0.01" />
            </div>
          </div>

          <div class="ui-kit-example-dialog-actions">
            <UiKitButton kind="secondary">Отмена</UiKitButton>
            <UiKitButton kind="primary">Сохранить</UiKitButton>
          </div>
        </section>

        <v-divider class="my-5" />

        <section class="ui-kit-scenario ui-kit-number-demo">
          <div class="ui-kit-scenario-heading">
            <div>
              <h3 class="text-body-1 font-weight-medium">Числовые поля со счётчиком</h3>
              <p>Одинаковые значения в трёх вариантах управления</p>
            </div>
          </div>

          <div class="ui-kit-number-grid">
            <section class="ui-kit-number-variant">
              <h4>Стрелки в поле</h4>
              <p class="ui-kit-number-usage">Для компактных числовых настроек</p>
              <div v-for="example in numericExamples" :key="`arrows-${example.key}`" class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">{{ example.label }}</label>
                <UiKitNumberField v-model="numericValues[example.key]" mode="arrows" :aria-label="example.label" :max="example.max" :step="example.step" :increment="example.increment" :unit="example.unit" :allow-decimal="example.key !== 'days'" />
              </div>
            </section>

            <section class="ui-kit-number-variant">
              <h4>Кнопки «−» и «+»</h4>
              <p class="ui-kit-number-usage">Для частого пошагового изменения значения</p>
              <div v-for="example in numericExamples" :key="`buttons-${example.key}`" class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">{{ example.label }}</label>
                <UiKitNumberField v-model="numericValues[example.key]" mode="stepper" :aria-label="example.label" :max="example.max" :step="example.step" :increment="example.increment" :allow-decimal="example.key !== 'days'" />
              </div>
            </section>

            <section class="ui-kit-number-variant">
              <h4>Поле и единица измерения</h4>
              <p class="ui-kit-number-usage">Для денежных сумм и больших значений</p>
              <div v-for="example in numericExamples" :key="`plain-${example.key}`" class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">{{ example.label }}</label>
                <UiKitNumberField v-model="numericValues[example.key]" mode="plain" :aria-label="example.label" :max="example.max" :step="example.step" :unit="example.unit" :allow-decimal="example.key !== 'days'" />
              </div>
            </section>
          </div>
        </section>

        <v-divider class="my-5" />

        <section class="ui-kit-scenario">
          <div class="ui-kit-scenario-heading">
            <div>
              <h3 class="text-body-1 font-weight-medium">Фильтры и поиск</h3>
              <p>Пример панели отчётов</p>
            </div>
            <UiKitButton kind="ghost" prepend-icon="mdi-filter-remove-outline">Сбросить</UiKitButton>
          </div>

          <div class="ui-kit-filter-fields">
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Период</label>
              <v-text-field model-value="15.12.2026 — 21.12.2026" prepend-inner-icon="mdi-calendar-range" readonly hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Клиент</label>
              <v-select v-model="client" :items="clients" prepend-inner-icon="mdi-domain" hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Проект</label>
              <v-select v-model="project" :items="projects" prepend-inner-icon="mdi-folder-outline" hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Теги</label>
              <v-select v-model="tag" :items="tags" placeholder="Все теги" prepend-inner-icon="mdi-tag-outline" hide-details />
            </div>
            <div class="ui-kit-fill-control ui-kit-filter-search">
              <label class="ui-kit-fill-label">Поиск проекта</label>
              <ReportSearchInput v-model="search" placeholder="Поиск по названию проекта" />
            </div>
          </div>
        </section>
        </UiKitFormControls>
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
  padding: var(--ui-kit-space-scenario);
  border: 1px solid rgb(var(--v-theme-border));
  border-radius: var(--ui-kit-radius-subcard);
  background: rgb(var(--v-theme-surface));
}

.ui-kit-scenario-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.ui-kit-scenario-heading p {
  margin: 3px 0 0;
  color: rgb(var(--v-theme-text-secondary));
  font-size: 13px;
}

.ui-kit-client-fields,
.ui-kit-filter-fields {
  display: grid;
  gap: 15px;
}

.ui-kit-filter-fields {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 12px;
}

.ui-kit-fill-control { display: flex; min-width: 0; flex-direction: column; gap: 6px; }
.ui-kit-filter-search { grid-column: 1 / -1; }
.ui-kit-example-dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 20px; }
.ui-kit-number-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
.ui-kit-number-variant { display: flex; min-width: 0; flex-direction: column; gap: 14px; }
.ui-kit-number-variant h4 { min-height: 38px; margin: 0; font-size: 14px; font-weight: 500; line-height: 1.4; }
.ui-kit-number-usage { margin: -10px 0 0; color: rgb(var(--v-theme-text-secondary)); font-size: 13px; line-height: 1.4; }
@media (max-width: 600px) {
  .ui-kit-fill-grid { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-filter-fields { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-number-grid { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-filter-search { grid-column: auto; }
}

</style>
