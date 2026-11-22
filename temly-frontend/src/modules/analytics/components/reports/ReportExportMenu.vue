<script setup lang="ts">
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
  <v-btn
    v-if="!workspaceStore.canViewRates"
    variant="flat"
    class="text-none font-weight-bold export-btn"
    :loading="isExporting"
    @click="emit('export')"
  >
    <v-icon icon="mdi-microsoft-excel" size="19" class="mr-2" />
    <span>{{ t('reports.export.button') }}</span>
  </v-btn>

  <v-menu v-else location="bottom end">
    <template #activator="{ props: menuProps }">
      <v-btn
        v-bind="menuProps"
        variant="flat"
        class="text-none font-weight-bold export-btn"
        :loading="isExporting"
      >
        <v-icon icon="mdi-download-outline" size="19" class="mr-2" />
        <span>{{ t('reports.export.menuButton') }}</span>
        <v-icon icon="mdi-menu-down" size="19" class="ml-1" />
      </v-btn>
    </template>
    <v-list density="compact" class="export-menu">
      <v-list-item prepend-icon="mdi-microsoft-excel" :title="t('reports.export.reportItem')" @click="emit('export')" />
      <v-list-item prepend-icon="mdi-file-document-outline" :title="t('reports.export.invoiceItem')" @click="emit('export-invoice')" />
    </v-list>
  </v-menu>
</template>

<style scoped>
.export-btn {
  height: 38px !important;
  padding: 0 16px !important;
  border-radius: 8px !important;
  font-size: 0.88rem !important;
  letter-spacing: 0.015em;
  background: linear-gradient(135deg, #10b981 0%, #059669 100%) !important;
  color: #ffffff !important;
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: 0 2px 10px rgba(16, 185, 129, 0.25);
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

.export-btn:hover {
  background: linear-gradient(135deg, #22c55e 0%, #10b981 100%) !important;
  box-shadow: 0 4px 18px rgba(34, 197, 94, 0.45);
  transform: translateY(-1px);
}

.export-btn:active {
  transform: translateY(0);
  box-shadow: 0 2px 6px rgba(16, 185, 129, 0.25);
}
</style>
