<script setup lang="ts">
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitDialogActions from '@/common/components/UiKitDialogActions.vue'

defineProps<{
  state: 'loading' | 'ready' | 'mismatch' | 'error'
  workspaceName: string
  maskedInviteEmail: string
  accountEmail: string
  invitationText: string
}>()

const emit = defineEmits<{
  accept: []
  decline: []
  switchAccount: []
  close: []
}>()
</script>

<template>
  <v-card class="bg-surface border rounded-xl pa-2 mx-auto ui-kit-workspace-invitation-preview" elevation="0">
    <div v-if="state === 'loading'" class="pa-8 text-center">
      <v-progress-circular indeterminate color="primary" size="40" class="mb-4" />
      <p class="text-body-2 text-medium-emphasis mb-0">Загружаем приглашение…</p>
    </div>
    <template v-else-if="state === 'ready'">
      <v-card-text class="px-5 pt-5 pb-0">
        <div class="d-flex align-center ga-3 mb-4"><v-icon icon="mdi-account-plus-outline" color="primary" size="22" /><h3 class="text-h6 font-weight-bold mb-0">Приглашение в пространство</h3></div>
        <div class="text-caption text-medium-emphasis">Рабочее пространство</div>
        <div class="text-body-1 font-weight-medium mb-3">{{ workspaceName }}</div>
        <p class="text-body-2 text-medium-emphasis mb-0">{{ invitationText }}</p>
      </v-card-text>
      <v-card-actions class="px-5 pb-5 pt-5">
        <UiKitDialogActions layout="form">
          <template #cancel><UiKitButton kind="secondary" intent="cancel" @click="emit('decline')">Отклонить</UiKitButton></template>
          <template #confirm><UiKitButton kind="primary" intent="confirm" @click="emit('accept')">Принять приглашение</UiKitButton></template>
        </UiKitDialogActions>
      </v-card-actions>
    </template>
    <template v-else-if="state === 'mismatch'">
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-3"><v-icon icon="mdi-account-switch-outline" color="semantic-warning" size="22" />Приглашение для другого аккаунта</v-card-title>
      <v-card-text class="px-5 pt-3 pb-4 text-body-1 text-medium-emphasis">Приглашение предназначено для {{ maskedInviteEmail }}, а вы вошли как {{ accountEmail }}.</v-card-text>
      <v-card-actions class="px-5 pb-5 pt-1">
        <UiKitDialogActions layout="form">
          <template #cancel><UiKitButton kind="secondary" intent="cancel" @click="emit('close')">Не сейчас</UiKitButton></template>
          <template #confirm><UiKitButton kind="semantic-filled" semantic="warning" intent="confirm" @click="emit('switchAccount')">Сменить аккаунт</UiKitButton></template>
        </UiKitDialogActions>
      </v-card-actions>
    </template>
    <template v-else>
      <v-card-title class="pt-5 px-5 text-h6 font-weight-bold d-flex align-center ga-3"><v-icon icon="mdi-link-off" color="semantic-danger" size="22" />Ссылка недействительна</v-card-title>
      <v-card-text class="px-5 pt-3 pb-4 text-body-1 text-medium-emphasis">Приглашение истекло или больше не существует.</v-card-text>
      <v-card-actions class="px-5 pb-5 pt-1"><UiKitButton kind="secondary" block @click="emit('close')">Закрыть</UiKitButton></v-card-actions>
    </template>
  </v-card>
</template>
