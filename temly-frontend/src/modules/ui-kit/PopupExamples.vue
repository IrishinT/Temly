<script setup lang="ts">
import { computed, ref } from 'vue'
import { useNotificationStore } from '@/common/stores/notification'
import DateRangePicker from '@/common/components/DateRangePicker.vue'
import TimeRangeInput from '@/modules/tracker/components/TimeRangeInput.vue'
import DeleteProjectDialog from '@/modules/projects/components/DeleteProjectDialog.vue'
import EditedMarker from '@/modules/tracker/components/EditedMarker.vue'
import ReportPipelineBuilder from '@/modules/analytics/components/reports/ReportPipelineBuilder.vue'
import ReportExportMenu from '@/modules/analytics/components/reports/ReportExportMenu.vue'
import type { ReportDimension } from '@/modules/analytics/types'
import ChangeRoleDialog from '@/modules/workspace/components/ChangeRoleDialog.vue'
import LeaveWorkspaceDialog from '@/modules/workspace/components/LeaveWorkspaceDialog.vue'
import type { RoleChange } from '@/modules/workspace/types'

const notify = useNotificationStore()
const exportFormat = ref('')
const groupBy = ref<ReportDimension[]>(['CLIENT', 'PROJECT'])
const deleteDialogOpen = ref(false)
const leaveWorkspaceDialogOpen = ref(false)
const roleChangeTarget = ref<RoleChange | null>(null)
const demoRoleChange: RoleChange = {
  member: { userId: 7, email: 'anna@example.com', userName: 'Анна Смирнова', role: 'MEMBER', joinedAt: '2026-10-12T09:00:00.000Z' },
  role: 'MANAGER'
}
const dateRange = ref<[Date, Date]>([new Date(2026, 11, 21), new Date(2026, 11, 27)])
const timeStart = ref('2026-12-23T09:00:00.000Z')
const timeEnd = ref('2026-12-23T10:30:00.000Z')
const dateRangeLabel = computed(() => {
  const format = (date: Date) => new Intl.DateTimeFormat('ru-RU', { day: 'numeric', month: 'short', year: 'numeric' }).format(date).replace(' г.', '')
  return `${format(dateRange.value[0])} — ${format(dateRange.value[1])}`
})

function saveTimeRange(range: { startTime: string; endTime: string }) {
  timeStart.value = range.startTime
  timeEnd.value = range.endTime
}

function confirmDemoRoleChange() {
  roleChangeTarget.value = null
  notify.success('Роль участника изменена')
}

function confirmDemoLeaveWorkspace() {
  leaveWorkspaceDialogOpen.value = false
}

function showNotificationStack() {
  notify.show('Отчёт подготовлен к экспорту', 'info', 6000)
  notify.success('Изменения сохранены')
  notify.show('Таймер продолжает работу', 'warning', 4500)
  notify.error('Не удалось сохранить изменения')
  notify.success('Настройки пространства обновлены')
}
</script>

<template>
  <div class="ui-kit-popup-examples d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="ui-kit-popup-section-title mb-2">Меню действий и экспорт</h2>
      <p class="ui-kit-popup-description ui-kit-secondary-copy mb-5">
        Действия строки учёта и выбор формата экспорта отчёта.
      </p>
      <div class="ui-kit-popup-grid">
        <section class="ui-kit-popup-example">
          <h3 class="ui-kit-popup-card-title mb-3">Группировка отчёта</h3>
          <ReportPipelineBuilder v-model="groupBy" />
        </section>

        <section class="ui-kit-popup-example">
          <h3 class="ui-kit-popup-card-title mb-3">Экспорт</h3>
          <ReportExportMenu @export="exportFormat = 'Отчёт Excel'" @export-invoice="exportFormat = 'Оценка счёта'" />
        </section>

        <section class="ui-kit-popup-example">
          <h3 class="ui-kit-popup-card-title mb-3">Действия проекта</h3>
          <v-menu location="bottom start" offset="6">
            <template #activator="{ props: menuProps }">
              <v-btn v-bind="menuProps" variant="tonal" class="text-none ui-kit-secondary-action ui-kit-secondary-neutral">
                <v-icon icon="mdi-dots-horizontal" start />Действия
              </v-btn>
            </template>
            <v-list density="compact" class="ui-kit-action-menu">
              <v-list-item prepend-icon="mdi-pencil-outline" title="Редактировать проект" />
              <v-list-item prepend-icon="mdi-archive-outline" title="Архивировать проект" />
              <v-list-item class="ui-kit-menu-item-danger" prepend-icon="mdi-trash-can-outline" title="Удалить проект" />
            </v-list>
          </v-menu>
        </section>
      </div>
      <p v-if="exportFormat" class="ui-kit-popup-caption ui-kit-secondary-copy mt-4" aria-live="polite">
        Выбран формат: {{ exportFormat }}
      </p>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="ui-kit-popup-section-title mb-2">Подсказки</h2>
      <p class="ui-kit-popup-description ui-kit-secondary-copy mb-5">
        Подсказка к действию и отметка об изменении записи другим участником.
      </p>
      <EditedMarker name="Алексей Смирнов" at="2026-12-23T09:30:00.000Z" />
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="ui-kit-popup-section-title mb-2">Диапазон дат и время записи</h2>
      <p class="ui-kit-popup-description ui-kit-secondary-copy mb-5">
        Календарь используется в отчётах и журнале; время — при ручном создании и редактировании записи.
      </p>
      <div class="ui-kit-popup-grid ui-kit-date-time-grid">
        <section class="ui-kit-popup-example ui-kit-date-example">
          <h3 class="ui-kit-popup-card-title mb-3">Период отчёта</h3>
          <DateRangePicker v-model="dateRange" :display-value="dateRangeLabel" />
        </section>
        <section class="ui-kit-popup-example">
          <h3 class="ui-kit-popup-card-title mb-3">Время записи</h3>
          <TimeRangeInput :start-time="timeStart" :end-time="timeEnd" @save="saveTimeRange" />
        </section>
      </div>
    </v-card>

    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="ui-kit-popup-section-title mb-2">Подтверждение и уведомления</h2>
      <p class="ui-kit-popup-description ui-kit-secondary-copy mb-5">
        Диалог подтверждения удаления проекта и результат действия через системное уведомление Temly.
      </p>
      <div class="d-flex flex-wrap ga-3">
        <v-btn variant="outlined" class="text-none ui-kit-outlined-action" @click="roleChangeTarget = demoRoleChange">
          <v-icon icon="mdi-account-cog-outline" start />Изменить роль
        </v-btn>
        <v-btn variant="tonal" class="text-none ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-warning" @click="leaveWorkspaceDialogOpen = true">
          <v-icon icon="mdi-exit-to-app" start />Покинуть пространство
        </v-btn>
        <v-btn variant="tonal" class="text-none ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-danger" @click="deleteDialogOpen = true">
          <v-icon icon="mdi-trash-can-outline" start />Удалить проект
        </v-btn>
      </div>
      <div class="d-flex flex-wrap ga-3 mt-4">
        <v-btn variant="outlined" class="text-none ui-kit-outlined-action" @click="notify.show('Отчёт подготовлен к экспорту', 'info')">
          Информация
        </v-btn>
        <v-btn variant="tonal" class="text-none ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-success" @click="notify.success('Изменения сохранены')">
          Успех
        </v-btn>
        <v-btn variant="tonal" class="text-none ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-warning" @click="notify.show('Таймер продолжает работу', 'warning')">
          Предупреждение
        </v-btn>
        <v-btn variant="tonal" class="text-none ui-kit-semantic-action ui-kit-semantic-soft ui-kit-semantic-danger" @click="notify.error('Не удалось сохранить изменения')">
          Ошибка
        </v-btn>
        <v-btn variant="outlined" class="text-none ui-kit-outlined-action" @click="showNotificationStack">
          Проверить стек уведомлений
        </v-btn>
      </div>
      <ChangeRoleDialog :target="roleChangeTarget" :loading="false" cancel-variant="outlined" @close="roleChangeTarget = null" @confirm="confirmDemoRoleChange" />
      <LeaveWorkspaceDialog :model-value="leaveWorkspaceDialogOpen" workspace-name="Temly Demo" :leave-workspace="confirmDemoLeaveWorkspace" @update:model-value="leaveWorkspaceDialogOpen = $event" />
      <DeleteProjectDialog
        :model-value="deleteDialogOpen"
        item-name="Лендинг ЖК «Северный парк»"
        @update:model-value="deleteDialogOpen = $event"
        @confirm="deleteDialogOpen = false; notify.success('Демонстрационное подтверждение удаления')"
      />
    </v-card>
  </div>
</template>

<style scoped>
.ui-kit-popup-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr)); gap: var(--ui-kit-space-3); }
.ui-kit-date-time-grid { grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr)); }
.ui-kit-popup-example { min-width: 0; padding: var(--ui-kit-space-4); border: 1px solid var(--ui-kit-border); border-radius: var(--ui-kit-radius-control); }
.ui-kit-popup-section-title { margin-top: 0; font-size: var(--ui-kit-type-section-size); font-weight: 600; line-height: 1.35; }
.ui-kit-popup-card-title { margin-top: 0; font-size: var(--ui-kit-type-card-size); font-weight: 600; line-height: 1.4; }
.ui-kit-popup-description { font-size: var(--ui-kit-type-body-size); line-height: 1.5; }
.ui-kit-popup-caption { font-size: var(--ui-kit-type-secondary-size); line-height: 1.45; }
</style>
