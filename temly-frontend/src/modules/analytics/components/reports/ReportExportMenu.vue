<script setup lang="ts">
import BaseButton from '@/common/components/BaseButton.vue'
import { useI18n } from 'vue-i18n'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

defineProps<{ isExporting?: boolean }>()

const emit = defineEmits<{
  (e: 'export'): void
  (e: 'export-invoice'): void
}>()

const { t } = useI18n()
const workspaceStore = useWorkspaceStore()
</script>

<template>
  <!-- Общая для обеих вкладок: экспорт строится по тем же фильтрам -->
  <!-- Без права RATES_VIEW только выгрузка отчёта, с правом — меню с выбором файла -->
  <BaseButton
    v-if="!workspaceStore.canViewRates"
    kind="primary"
    :loading="isExporting"
    @click="emit('export')"
  >
    <v-icon icon="mdi-microsoft-excel" size="19" class="mr-2" />
    <span>{{ t('reports.export.button') }}</span>
  </BaseButton>

  <v-menu v-else location="bottom end" content-class="selection-menu ui-type-menu">
    <template #activator="{ props: menuProps }">
      <BaseButton
        v-bind="menuProps"
        kind="primary"
        :loading="isExporting"
      >
        <v-icon icon="mdi-download-outline" size="19" class="mr-2" />
        <span>{{ t('reports.export.menuButton') }}</span>
        <v-icon icon="mdi-menu-down" size="19" class="ml-1" />
      </BaseButton>
    </template>
    <v-list density="compact" class="export-menu">
      <v-list-item prepend-icon="mdi-microsoft-excel" :title="t('reports.export.reportItem')" @click="emit('export')" />
      <v-list-item prepend-icon="mdi-file-document-outline" :title="t('reports.export.invoiceItem')" @click="emit('export-invoice')" />
    </v-list>
  </v-menu>
</template>
