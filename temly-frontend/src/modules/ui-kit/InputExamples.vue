<script setup lang="ts">
import { ref } from 'vue'
import ReportSearchInput from '@/modules/analytics/components/reports/ReportSearchInput.vue'

const directions = [
  { name: 'Темнее поверхности · #20252C', fill: 'var(--ui-kit-field-fill-dark)' },
  { name: 'Светлее поверхности · #2C323A', fill: 'var(--ui-kit-field-fill-light)' }
]

const clientName = ref('Дизайн-студия «Лаванда»')
const clientNotes = ref('')
const hourlyRate = ref('3 500')
const search = ref('')
const client = ref('Громова Анна')
const project = ref('Лендинг ЖК «Северный парк»')
const tag = ref<string | null>(null)
const clients = ['Громова Анна', 'Дизайн-студия «Лаванда»']
const projects = ['Лендинг ЖК «Северный парк»', 'Презентация для инвесторов', 'Подготовка макетов']
const tags = ['Дизайн', 'Разработка', 'Встреча']
const numericValues = ref({ days: 5, hours: 8, rate: 3500 })
const numericExamples = [
  { key: 'days', label: 'Количество дней', unit: 'дн.', step: 1, increment: 1, max: 365 },
  { key: 'hours', label: 'Количество часов', unit: 'ч', step: 0.25, increment: 0.25, max: 24 },
  { key: 'rate', label: 'Почасовая ставка', unit: '₽/ч', step: 0.01, increment: 50, max: 1_000_000 }
] as const

function adjustNumber(key: keyof typeof numericValues.value, amount: number) {
  const example = numericExamples.find(item => item.key === key)
  if (!example) return
  const current = Number(numericValues.value[key]) || 0
  numericValues.value[key] = Math.max(0, Math.min(example.max, Number((current + amount).toFixed(2))))
}

function clampNumber(key: keyof typeof numericValues.value) {
  const example = numericExamples.find(item => item.key === key)
  if (!example) return
  const value = Math.max(0, Math.min(example.max, Number(numericValues.value[key]) || 0))
  numericValues.value[key] = Number((Math.round(value / example.step) * example.step).toFixed(2))
}

function handleNumberKeydown(event: KeyboardEvent, key: keyof typeof numericValues.value) {
  if (event.ctrlKey || event.metaKey || event.altKey || event.key.length !== 1 || /\d/.test(event.key)) return
  if (key !== 'days' && (event.key === '.' || event.key === ',')) return
  event.preventDefault()
}

function handleNumberBeforeInput(event: InputEvent, key: keyof typeof numericValues.value) {
  if (!event.inputType.startsWith('insert') || !event.data) return
  if (/^\d+$/.test(event.data)) return
  const currentValue = (event.target as HTMLInputElement).value
  const isDecimalPoint = key !== 'days' && /^[.,]$/.test(event.data) && !/[.,]/.test(currentValue)
  if (!isDecimalPoint) event.preventDefault()
}

function handleNumberPaste(event: ClipboardEvent, key: keyof typeof numericValues.value) {
  const text = event.clipboardData?.getData('text').trim() ?? ''
  const pattern = key === 'days' ? /^\d+$/ : /^\d+(?:[.,]\d+)?$/
  if (!pattern.test(text)) event.preventDefault()
}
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
        :style="{ '--ui-kit-field-fill': direction.fill }"
        elevation="0"
      >
        <h2 class="text-subtitle-1 font-weight-medium mb-4">{{ direction.name }}</h2>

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
              <v-text-field v-model="clientName" class="ui-kit-report-field" density="compact" variant="outlined" placeholder="Введите название" hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Заметки</label>
              <v-textarea v-model="clientNotes" class="ui-kit-report-field" density="compact" variant="outlined" rows="2" auto-grow maxlength="200" counter="200" persistent-counter placeholder="Дополнительная информация" />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Почасовая ставка</label>
              <v-text-field v-model="hourlyRate" class="ui-kit-report-field" density="compact" variant="outlined" type="text" inputmode="decimal" suffix="₽/ч" hide-details />
            </div>
          </div>

          <div class="ui-kit-dialog-actions">
            <v-btn variant="tonal" class="text-none ui-kit-secondary-action ui-kit-secondary-neutral">Отмена</v-btn>
            <v-btn color="primary" variant="flat" class="text-none ui-kit-primary-action">Сохранить</v-btn>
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
                <v-text-field v-model.number="numericValues[example.key]" class="ui-kit-report-field" density="compact" variant="outlined" type="number" :min="0" :max="example.max" :step="example.step" :suffix="example.unit" hide-details @change="clampNumber(example.key)" @keydown="handleNumberKeydown($event, example.key)" @beforeinput="handleNumberBeforeInput($event, example.key)" @paste="handleNumberPaste($event, example.key)" @drop.prevent>
                  <template #append-inner>
                    <span class="ui-kit-stepper-arrows">
                      <v-btn type="button" icon="mdi-chevron-up" size="x-small" variant="text" class="ui-kit-ghost-action" :aria-label="`Увеличить: ${example.label}`" @click.stop="adjustNumber(example.key, example.increment)" />
                      <v-btn type="button" icon="mdi-chevron-down" size="x-small" variant="text" class="ui-kit-ghost-action" :aria-label="`Уменьшить: ${example.label}`" @click.stop="adjustNumber(example.key, -example.increment)" />
                    </span>
                  </template>
                </v-text-field>
              </div>
            </section>

            <section class="ui-kit-number-variant">
              <h4>Кнопки «−» и «+»</h4>
              <p class="ui-kit-number-usage">Для частого пошагового изменения значения</p>
              <div v-for="example in numericExamples" :key="`buttons-${example.key}`" class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">{{ example.label }}</label>
                <div class="ui-kit-stepper-buttons">
                  <v-btn type="button" variant="tonal" class="ui-kit-secondary-action ui-kit-secondary-neutral" aria-label="Уменьшить" @click="adjustNumber(example.key, -example.increment)">−</v-btn>
                  <v-text-field v-model.number="numericValues[example.key]" class="ui-kit-report-field" density="compact" variant="outlined" type="number" :min="0" :max="example.max" :step="example.step" hide-details @change="clampNumber(example.key)" @keydown="handleNumberKeydown($event, example.key)" @beforeinput="handleNumberBeforeInput($event, example.key)" @paste="handleNumberPaste($event, example.key)" @drop.prevent />
                  <v-btn type="button" variant="tonal" class="ui-kit-secondary-action ui-kit-secondary-neutral" aria-label="Увеличить" @click="adjustNumber(example.key, example.increment)">+</v-btn>
                </div>
              </div>
            </section>

            <section class="ui-kit-number-variant">
              <h4>Поле и единица измерения</h4>
              <p class="ui-kit-number-usage">Для денежных сумм и больших значений</p>
              <div v-for="example in numericExamples" :key="`plain-${example.key}`" class="ui-kit-fill-control">
                <label class="ui-kit-fill-label">{{ example.label }}</label>
                <v-text-field v-model.number="numericValues[example.key]" class="ui-kit-report-field ui-kit-number-plain" density="compact" variant="outlined" type="number" :min="0" :max="example.max" :step="example.step" :suffix="example.unit" hide-details @change="clampNumber(example.key)" @keydown="handleNumberKeydown($event, example.key)" @beforeinput="handleNumberBeforeInput($event, example.key)" @paste="handleNumberPaste($event, example.key)" @drop.prevent />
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
            <v-btn variant="text" class="text-none ui-kit-ghost-action" prepend-icon="mdi-filter-remove-outline">Сбросить</v-btn>
          </div>

          <div class="ui-kit-filter-fields">
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Период</label>
              <v-text-field class="ui-kit-report-field" density="compact" variant="outlined" model-value="15.12.2026 — 21.12.2026" prepend-inner-icon="mdi-calendar-range" readonly hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Клиент</label>
              <v-select v-model="client" :items="clients" class="ui-kit-report-field" density="compact" variant="outlined" prepend-inner-icon="mdi-domain" hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Проект</label>
              <v-select v-model="project" :items="projects" class="ui-kit-report-field" density="compact" variant="outlined" prepend-inner-icon="mdi-folder-outline" hide-details />
            </div>
            <div class="ui-kit-fill-control">
              <label class="ui-kit-fill-label">Теги</label>
              <v-select v-model="tag" :items="tags" class="ui-kit-report-field" density="compact" variant="outlined" placeholder="Все теги" prepend-inner-icon="mdi-tag-outline" hide-details />
            </div>
            <div class="ui-kit-fill-control ui-kit-filter-search">
              <label class="ui-kit-fill-label">Поиск проекта</label>
              <ReportSearchInput v-model="search" placeholder="Поиск по названию проекта" />
            </div>
          </div>
        </section>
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
.ui-kit-dialog-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 20px; }
.ui-kit-number-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; }
.ui-kit-number-variant { display: flex; min-width: 0; flex-direction: column; gap: 14px; }
.ui-kit-number-variant h4 { min-height: 38px; margin: 0; font-size: 14px; font-weight: 500; line-height: 1.4; }
.ui-kit-number-usage { margin: -10px 0 0; color: rgb(var(--v-theme-text-secondary)); font-size: 13px; line-height: 1.4; }
.ui-kit-stepper-arrows { display: flex; flex-direction: column; margin-block: -8px; }
.ui-kit-stepper-arrows .v-btn { width: 22px; height: 18px; min-width: 22px; padding: 0; }
.ui-kit-stepper-buttons { display: flex; align-items: center; gap: 6px; }
.ui-kit-stepper-buttons > .v-btn { height: 40px; min-height: 40px; min-width: 34px; padding-inline: 8px; }
.ui-kit-stepper-buttons > .v-text-field { width: 0; min-width: 0; flex: 1 1 0; }

@media (max-width: 600px) {
  .ui-kit-fill-grid { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-filter-fields { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-number-grid { grid-template-columns: minmax(0, 1fr); }
  .ui-kit-filter-search { grid-column: auto; }
}

</style>
