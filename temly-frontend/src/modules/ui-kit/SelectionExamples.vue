<script setup lang="ts">
import { computed, ref } from 'vue'

const client = ref('Дизайн-студия «Лаванда»')
const selectedProjects = ref([
  'Лендинг жилого комплекса «Северный парк»',
  'Подготовка годового отчёта по рабочему времени команды'
])
const autocompleteProject = ref<string | null>(null)
const clientItems = ['Дизайн-студия «Лаванда»', 'Громова Анна', 'Гранитный берег']
const projectItems = [
  'Лендинг жилого комплекса «Северный парк»',
  'Презентация для инвесторов',
  'Подготовка макетов',
  'Подготовка годового отчёта по рабочему времени команды'
]
const projectFilterItems = ['Активные проекты', 'Архивные проекты']
const selectedProjectFilters = ref(['Активные проекты'])
const allProjectFiltersSelected = computed(() => selectedProjectFilters.value.length === projectFilterItems.length)
const projectFiltersIndeterminate = computed(() => selectedProjectFilters.value.length > 0 && !allProjectFiltersSelected.value)
const reportPeriod = ref('week')
const reportPeriods = [
  { value: 'day', label: 'День' },
  { value: 'week', label: 'Неделя' },
  { value: 'month', label: 'Месяц' },
  { value: 'custom', label: 'Пользовательский период' },
  { value: 'disabled', label: 'Недоступно для этой роли', disabled: true }
]
const notifyOnComplete = ref(false)
const trackBreaks = ref(true)

function setAllProjectFilters(value: boolean | null) {
  selectedProjectFilters.value = value ? [...projectFilterItems] : []
}

function setProjectFilter(filter: string, value: boolean | null) {
  const isSelected = selectedProjectFilters.value.includes(filter)
  if (value && !isSelected) selectedProjectFilters.value = [...selectedProjectFilters.value, filter]
  if (!value && isSelected) selectedProjectFilters.value = selectedProjectFilters.value.filter(item => item !== filter)
}
</script>

<template>
  <div class="ui-kit-selections d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-h6 font-weight-medium mb-2">Элементы выбора</h2>
      <p class="text-body-2 text-medium-emphasis mb-0">Проекты, клиенты и параметры отчётов. Наведи курсор или перейди к контролам клавишей Tab, чтобы увидеть Hover и Focus.</p>
    </v-card>

    <section class="ui-kit-selection-section">
      <h3 class="text-h6 font-weight-medium mb-4">Select и Autocomplete</h3>
      <div class="ui-kit-selection-grid">
        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Одиночный выбор</h4>
            <span>Клиент отчёта</span>
          </div>
          <label class="ui-kit-selection-label">Клиент</label>
          <v-select
            v-model="client"
            :items="clientItems"
            class="ui-kit-selection-field"
            density="compact"
            variant="outlined"
            aria-label="Клиент"
            prepend-inner-icon="mdi-domain"
            :menu-props="{ contentClass: 'ui-kit-selection-menu' }"
            hide-details
          />
          <p class="ui-kit-selection-hint">В списке доступны обычное и длинное название.</p>
        </v-card>

        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Множественный выбор</h4>
            <span>Проекты для отчёта</span>
          </div>
          <label class="ui-kit-selection-label">Проекты</label>
          <v-select
            v-model="selectedProjects"
            :items="projectItems"
            class="ui-kit-selection-field"
            density="compact"
            variant="outlined"
            aria-label="Проекты"
            placeholder="Выберите проекты"
            prepend-inner-icon="mdi-folder-multiple-outline"
            multiple
            chips
            closable-chips
            :menu-props="{ contentClass: 'ui-kit-selection-menu' }"
            hide-details
          />
          <p class="ui-kit-selection-hint">Выбранные проекты показаны чипами; названия можно удалить отдельно.</p>
        </v-card>

        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Autocomplete</h4>
            <span>Поиск проекта</span>
          </div>
          <label class="ui-kit-selection-label">Проект</label>
          <v-autocomplete
            v-model="autocompleteProject"
            :items="projectItems"
            class="ui-kit-selection-field"
            density="compact"
            variant="outlined"
            aria-label="Найти проект"
            placeholder="Введите название проекта"
            menu-icon=""
            prepend-inner-icon="mdi-magnify"
            no-data-text="Проекты не найдены"
            :menu-props="{ contentClass: 'ui-kit-selection-menu' }"
            hide-details
            clearable
          />
          <p class="ui-kit-selection-hint">Начни вводить название; длинные результаты переносятся в списке.</p>
        </v-card>

        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Нет результатов</h4>
            <span>Состояние поиска</span>
          </div>
          <label class="ui-kit-selection-label">Проект</label>
          <v-autocomplete
            :items="[]"
            class="ui-kit-selection-field"
            density="compact"
            variant="outlined"
            aria-label="Поиск проекта"
            placeholder="Например, Северный парк"
            menu-icon=""
            prepend-inner-icon="mdi-magnify"
            no-data-text="По запросу ничего не найдено"
            :menu-props="{ contentClass: 'ui-kit-selection-menu' }"
            hide-details
          />
          <p class="ui-kit-selection-hint">Введи любой запрос, чтобы увидеть пустой список.</p>
        </v-card>
      </div>
    </section>

    <section class="ui-kit-selection-section">
      <h3 class="text-h6 font-weight-medium mb-4">Checkbox, Radio и Switch</h3>
      <div class="ui-kit-selection-grid ui-kit-selection-grid-three">
        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Checkbox</h4>
            <span>Фильтры отчёта</span>
          </div>
          <div class="ui-kit-choice-control ui-kit-choice-card" @click="setAllProjectFilters(!allProjectFiltersSelected)">
            <v-checkbox
              :model-value="allProjectFiltersSelected"
              :indeterminate="projectFiltersIndeterminate"
              color="primary"
              label="Все проекты"
              hide-details
              @click.stop
              @update:model-value="setAllProjectFilters"
            />
          </div>
          <div v-for="filter in projectFilterItems" :key="filter" class="ui-kit-choice-control ui-kit-choice-card ui-kit-checkbox-child" @click="setProjectFilter(filter, !selectedProjectFilters.includes(filter))">
            <v-checkbox
              :model-value="selectedProjectFilters.includes(filter)"
              color="primary"
              :label="filter"
              hide-details
              @click.stop
              @update:model-value="setProjectFilter(filter, $event)"
            />
          </div>
          <div class="ui-kit-choice-control ui-kit-choice-card is-disabled">
            <v-checkbox :model-value="false" disabled label="Недоступно для этой роли" hide-details />
          </div>
        </v-card>

        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Radio</h4>
            <span>Период отчёта</span>
          </div>
          <v-radio-group v-model="reportPeriod" color="primary" hide-details class="ui-kit-radio-group">
            <div
              v-for="period in reportPeriods"
              :key="period.value"
              class="ui-kit-choice-control ui-kit-choice-card"
              :class="{ 'is-disabled': period.disabled }"
              @click="!period.disabled && (reportPeriod = period.value)"
            >
              <v-radio :value="period.value" :label="period.label" :disabled="period.disabled" hide-details @click.stop />
            </div>
          </v-radio-group>
        </v-card>

        <v-card class="ui-kit-selection-card bg-surface rounded-xl border pa-5" elevation="0">
          <div class="ui-kit-selection-heading">
            <h4>Switch</h4>
            <span>Настройки учёта времени</span>
          </div>
          <div class="ui-kit-choice-control ui-kit-choice-card" @click="notifyOnComplete = !notifyOnComplete">
            <v-switch v-model="notifyOnComplete" color="primary" label="Уведомлять о завершении таймера" hide-details @click.stop />
          </div>
          <div class="ui-kit-choice-control ui-kit-choice-card" @click="trackBreaks = !trackBreaks">
            <v-switch v-model="trackBreaks" color="primary" label="Учитывать перерывы" hide-details @click.stop />
          </div>
          <div class="ui-kit-choice-control ui-kit-choice-card is-disabled">
            <v-switch :model-value="false" label="Настройка недоступна" disabled hide-details />
          </div>
        </v-card>
      </div>
    </section>
  </div>
</template>



