<script setup lang="ts">
import { computed, ref } from 'vue'
import UiKitButton from '@/common/components/UiKitButton.vue'
import { useI18n } from 'vue-i18n'
import EmptyState from '@/common/components/EmptyState.vue'
import { useNotificationStore } from '@/common/stores/notification'
import { pickColorForName } from '@/common/utils/colors'
import UsageChips from '@/modules/limits/components/UsageChips.vue'
import ActiveTab from '@/modules/projects/components/ActiveTab.vue'
import ArchiveTab from '@/modules/projects/components/ArchiveTab.vue'
import ClientDialog from '@/modules/projects/components/ClientDialog.vue'
import DeleteProjectDialog from '@/modules/projects/components/DeleteProjectDialog.vue'
import ProjectDialog from '@/modules/projects/components/ProjectDialog.vue'
import TagsTab from '@/modules/projects/components/TagsTab.vue'
import type { ClientResponse, CreateClientRequest, ProjectResponse, UpdateProjectRequest } from '@/modules/projects/types'
import TagDialog from '@/modules/tags/components/TagDialog.vue'
import type { CreateTagRequest, TagResponse } from '@/modules/tags/types'
import ChangeRoleDialog from '@/modules/workspace/components/ChangeRoleDialog.vue'
import CreateWorkspaceDialog from '@/modules/workspace/components/CreateWorkspaceDialog.vue'
import DeleteWorkspaceDialog from '@/modules/workspace/components/DeleteWorkspaceDialog.vue'
import InviteMemberDialog from '@/modules/workspace/components/InviteMemberDialog.vue'
import LeaveWorkspaceDialog from '@/modules/workspace/components/LeaveWorkspaceDialog.vue'
import ReissueInvitationDialog from '@/modules/workspace/components/ReissueInvitationDialog.vue'
import RemoveMemberDialog from '@/modules/workspace/components/RemoveMemberDialog.vue'
import RevokeInvitationDialog from '@/modules/workspace/components/RevokeInvitationDialog.vue'
import TeamMemberRow from '@/modules/workspace/components/TeamMemberRow.vue'
import TransferOwnershipDialog from '@/modules/workspace/components/TransferOwnershipDialog.vue'
import type { CreateInvitationResponse, InvitationResponse, RoleChange, WorkspaceMemberResponse } from '@/modules/workspace/types'
import { demoClients, demoMembers, demoProjects, demoTags, today } from './demoData'

const notify = useNotificationStore()
const { t, locale } = useI18n()
const clients = ref(demoClients.map(client => ({ ...client })))
const projects = ref(demoProjects.map(project => ({ ...project })))
const tags = ref(demoTags.map(tag => ({ ...tag })))
const members = ref(demoMembers.map(member => ({ ...member })))
const memberState = ref<'content' | 'loading' | 'empty' | 'error'>('content')
let nextProjectId = demoProjects.length + 1
let nextClientId = demoClients.length + 1
let nextTagId = demoTags.length + 1
const view = ref('active')
const activeClients = computed(() => clients.value.filter(client => !client.isArchived).map(client => ({
  ...client, projects: projects.value.filter(project => !project.isArchived && project.clientId === client.id)
})))
const archivedClients = computed(() => clients.value.filter(client => client.isArchived))
const archivedProjects = computed(() => projects.value.filter(project => project.isArchived))
const selectedProject = ref<ProjectResponse | null>(null)
const selectedClient = ref<ClientResponse | null>(null)
const createClientDialogOpen = ref(false)
const selectedTag = ref<TagResponse | null>(null)
const deleteTarget = ref<{ kind: 'project' | 'client'; id: number; name: string } | null>(null)
const removeTarget = ref<WorkspaceMemberResponse | null>(null)
const roleTarget = ref<RoleChange | null>(null)
const tagDialogOpen = ref(false)
const inviteOpen = ref(false)
const reissueOpen = ref(false)
const revokeOpen = ref(false)
const workspaceDialog = ref<'create' | 'leave' | 'transfer' | 'delete' | null>(null)
const workspaceName = ref('Демонстрационное пространство')
const issued = ref<CreateInvitationResponse | null>(null)
const reissued = ref(false)
const invitation: InvitationResponse = {
  id: 1, email: 'maria@example.invalid', role: 'MEMBER', invitedByUserId: 2, invitedByUserName: 'Анна Орлова',
  createdAt: today.toISOString(), expiresAt: today.add(7, 'day').toISOString()
}
const invitations = [invitation]
const selectedInvitation = ref(invitation)
const invitationGroups = computed(() => [{ key: 'pending', title: t('team.pendingInvitationsTitle'), icon: 'mdi-email-fast-outline', items: invitations }])
const demoLink = { inviteUrl: 'https://example.invalid/invite', expiresAt: invitation.expiresAt }

function formatInvitationDate(value: string, withTime = false) {
  return new Intl.DateTimeFormat(locale.value, {
    day: 'numeric', month: 'long', year: 'numeric',
    ...(withTime ? { hour: '2-digit', minute: '2-digit' } : {})
  }).format(new Date(value))
}

function openReissue(inv: InvitationResponse) {
  selectedInvitation.value = inv
  reissued.value = false
  reissueOpen.value = true
}

function openRevoke(inv: InvitationResponse) {
  selectedInvitation.value = inv
  revokeOpen.value = true
}

function addProject(clientId: number, name: string) {
  const client = clients.value.find(item => item.id === clientId)
  if (!client) return
  projects.value.push({ id: nextProjectId++, name, clientId, clientName: client.name, clientColor: client.color, isArchived: false })
}

function saveProject(payload: UpdateProjectRequest) {
  const project = projects.value.find(item => item.id === selectedProject.value?.id)
  if (project) project.name = payload.name
  selectedProject.value = null
}

function saveClient(payload: CreateClientRequest) {
  const client = clients.value.find(item => item.id === selectedClient.value?.id)
  if (!client) return
  Object.assign(client, payload, { notes: payload.notes ?? null })
  projects.value.filter(project => project.clientId === client.id).forEach(project => {
    project.clientName = client.name
    project.clientColor = client.color
  })
  selectedClient.value = null
}

function createClient(payload: CreateClientRequest) {
  clients.value.push({
    id: nextClientId++,
    ...payload,
    notes: payload.notes ?? null,
    isArchived: false,
    projects: []
  })
  createClientDialogOpen.value = false
}

function setArchived(kind: 'project' | 'client', id: number, isArchived: boolean) {
  const entity = (kind === 'project' ? projects.value : clients.value).find(item => item.id === id)
  if (entity) entity.isArchived = isArchived
}

function removeEntity() {
  const target = deleteTarget.value
  if (!target) return
  if (target.kind === 'project') projects.value = projects.value.filter(project => project.id !== target.id)
  else {
    clients.value = clients.value.filter(client => client.id !== target.id)
    projects.value = projects.value.filter(project => project.clientId !== target.id)
  }
  deleteTarget.value = null
}

function saveTag(payload: CreateTagRequest) {
  const tag = tags.value.find(item => item.id === selectedTag.value?.id)
  if (tag) Object.assign(tag, payload)
  else tags.value.push({ ...payload, id: nextTagId++ })
  tagDialogOpen.value = false
}

function saveRole(change: RoleChange) {
  change.member.role = change.role
  roleTarget.value = null
}

function finishWorkspaceAction() {
  workspaceDialog.value = null
}
</script>

<template>
  <div class="d-flex flex-column ga-4">
    <UsageChips :items="[{ label: 'Проекты', item: { used: projects.length, limit: 10 } }, { label: 'Теги', item: { used: tags.length, limit: 10 } }]" />
    <v-tabs v-model="view" color="primary" density="comfortable">
      <v-tab value="active">Активные</v-tab>
      <v-tab value="tags">Теги</v-tab>
      <v-tab value="archive">Архив</v-tab>
    </v-tabs>
    <template v-if="view === 'active'">
      <div class="d-flex justify-end">
        <UiKitButton kind="primary" @click="createClientDialogOpen = true">Создать клиента</UiKitButton>
      </div>
      <ActiveTab
        :clients="activeClients"
        can-manage
        ui-kit-demo
        inline-project-creation
        @edit-client="selectedClient = $event"
        @edit-project="selectedProject = $event"
        @archive-client="setArchived('client', $event, true)"
        @archive-project="setArchived('project', $event, true)"
        @add-project="addProject"
      />
    </template>
    <TagsTab
      v-else-if="view === 'tags'"
      :tags="tags"
      can-manage
      ui-kit-demo
      inline-tag-creation
      @edit-tag="selectedTag = $event; tagDialogOpen = true"
      @delete-tag="tags = tags.filter(tag => tag.id !== $event)"
      @add-tag="selectedTag = null; saveTag({ name: $event, color: pickColorForName($event) })"
    />
    <ArchiveTab
      v-else
      :archived-projects="archivedProjects"
      :archived-clients="archivedClients"
      can-manage
      ui-kit-demo
      @restore-project="setArchived('project', $event, false)"
      @restore-client="setArchived('client', $event, false)"
      @delete-project="deleteTarget = { kind: 'project', id: $event.id, name: $event.name }"
      @delete-client="deleteTarget = { kind: 'client', id: $event.id, name: $event.name }"
    />

    <div class="d-flex flex-wrap justify-space-between align-center ga-3">
      <h3 class="text-subtitle-1 font-weight-bold mb-0">Команда и приглашения</h3>
      <v-btn-toggle v-model="memberState" mandatory divided density="compact" class="flex-wrap h-auto">
        <v-btn value="content" class="text-none">Участники</v-btn>
        <v-btn value="loading" class="text-none">Загрузка</v-btn>
        <v-btn value="empty" class="text-none">Пусто</v-btn>
        <v-btn value="error" class="text-none">Ошибка</v-btn>
      </v-btn-toggle>
    </div>
    <v-table v-if="memberState === 'loading'" class="ui-kit-members-table ui-kit-team-skeleton ui-type-table">
      <thead><tr><th scope="col">Участник</th><th scope="col">Email</th><th scope="col">Роль</th><th scope="col">Дата вступления</th><th scope="col"></th></tr></thead>
      <tbody>
        <tr v-for="row in members.length" :key="row">
          <td><div class="ui-kit-team-member-skeleton"><v-skeleton-loader type="avatar" class="ui-kit-team-skeleton-bone ui-kit-team-skeleton-avatar" /><v-skeleton-loader type="text" class="ui-kit-team-skeleton-bone ui-kit-team-skeleton-name" /></div></td>
          <td><v-skeleton-loader type="text" class="ui-kit-team-skeleton-bone ui-kit-team-skeleton-email" /></td>
          <td><v-skeleton-loader type="button" class="ui-kit-team-skeleton-bone ui-kit-team-skeleton-role" /></td>
          <td><v-skeleton-loader type="text" class="ui-kit-team-skeleton-bone ui-kit-team-skeleton-date" /></td>
          <td class="text-right"><v-skeleton-loader type="avatar" class="ui-kit-team-skeleton-bone ui-kit-team-skeleton-action" /></td>
        </tr>
      </tbody>
    </v-table>
    <EmptyState v-else-if="memberState === 'empty'" class="ui-kit-empty-state" title="В пространстве пока нет участников" subtitle="Отправьте приглашение, чтобы добавить коллегу." icon="mdi-account-group-outline" />
    <v-alert v-else-if="memberState === 'error'" type="warning" variant="tonal">Не удалось загрузить список участников. Попробуйте обновить данные.</v-alert>
    <v-table v-else class="ui-kit-members-table ui-type-table">
      <thead><tr><th scope="col">Участник</th><th scope="col">Email</th><th scope="col">Роль</th><th scope="col">Дата вступления</th><th scope="col"></th></tr></thead>
      <tbody>
        <TeamMemberRow v-for="member in members" :key="member.userId" :member="member" can-manage-members ui-kit-demo @change-role="roleTarget = $event" @remove="removeTarget = $event" />
      </tbody>
    </v-table>
    <div class="d-flex flex-wrap ga-3">
      <UiKitButton kind="primary" @click="inviteOpen = true">Пригласить участника</UiKitButton>
      <UiKitButton kind="outlined" @click="openReissue(invitation)">Перевыпустить ссылку</UiKitButton>
      <UiKitButton kind="semantic-soft" semantic="error" @click="openRevoke(invitation)">Отозвать приглашение</UiKitButton>
    </div>
    <div class="ui-kit-invitation-groups">
      <section v-for="group in invitationGroups" :key="group.key" class="ui-kit-invitation-group">
        <div class="ui-kit-invitation-group-heading">
          <v-icon :icon="group.icon" size="20" />
          <h4>{{ group.title }}</h4>
          <span class="ui-kit-invitation-count">{{ group.items.length }}</span>
        </div>
        <v-table class="ui-kit-invitation-table ui-type-table">
          <thead>
            <tr>
              <th>{{ t('team.tableEmail') }}</th>
              <th>{{ t('team.tableInvitedBy') }}</th>
              <th>{{ t('team.tableSentAt') }}</th>
              <th>{{ t('team.tableExpiresAt') }}</th>
              <th><span class="d-sr-only">{{ t('team.tableActions') }}</span></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in group.items" :key="item.id">
              <td class="ui-kit-invitation-email" :title="item.email">{{ item.email }}</td>
              <td class="ui-kit-invitation-muted">{{ item.invitedByUserName }}</td>
              <td class="ui-kit-invitation-muted">{{ formatInvitationDate(item.createdAt) }}</td>
              <td class="ui-kit-invitation-muted">
                {{ formatInvitationDate(item.expiresAt, true) }}
              </td>
              <td>
                <div class="ui-kit-invitation-actions">
                  <v-tooltip :text="t('team.reissueLink')" content-class="ui-kit-invitation-tooltip">
                    <template #activator="{ props: tooltipProps }">
                      <UiKitButton v-bind="tooltipProps" kind="ghost" icon="mdi-link-variant-plus" size="small" class="ui-kit-entity-action ui-kit-invitation-action-reissue" :aria-label="t('team.reissueLink')" @click="openReissue(item)" />
                    </template>
                  </v-tooltip>
                  <v-tooltip :text="t('team.revokeInvite')" content-class="ui-kit-invitation-tooltip">
                    <template #activator="{ props: tooltipProps }">
                      <UiKitButton v-bind="tooltipProps" kind="ghost" icon="mdi-close-circle-outline" size="small" class="ui-kit-entity-action ui-kit-entity-action-delete" :aria-label="t('team.revokeInvite')" @click="openRevoke(item)" />
                    </template>
                  </v-tooltip>
                </div>
              </td>
            </tr>
          </tbody>
        </v-table>
      </section>
    </div>
    <h3 class="text-subtitle-1 font-weight-bold">{{ workspaceName }}</h3>
    <div class="d-flex flex-wrap ga-3">
      <UiKitButton kind="primary" @click="workspaceDialog = 'create'">Создать пространство</UiKitButton>
      <UiKitButton kind="semantic-soft" semantic="warning" @click="workspaceDialog = 'leave'">Покинуть пространство</UiKitButton>
      <UiKitButton kind="semantic-soft" semantic="warning" @click="workspaceDialog = 'transfer'">Передать права владельца</UiKitButton>
      <UiKitButton kind="semantic-soft" semantic="error" @click="workspaceDialog = 'delete'">Удалить пространство</UiKitButton>
    </div>
    <CreateWorkspaceDialog :model-value="workspaceDialog === 'create'" :create-workspace="name => workspaceName = name" ui-kit-demo @update:model-value="finishWorkspaceAction" />
    <LeaveWorkspaceDialog :model-value="workspaceDialog === 'leave'" :workspace-name="workspaceName" :leave-workspace="finishWorkspaceAction" ui-kit-demo @update:model-value="finishWorkspaceAction" />
    <TransferOwnershipDialog :model-value="workspaceDialog === 'transfer'" :members="members" :transfer-ownership="finishWorkspaceAction" ui-kit-demo @update:model-value="finishWorkspaceAction" />
    <DeleteWorkspaceDialog :model-value="workspaceDialog === 'delete'" :workspace-name="workspaceName" :delete-workspace="finishWorkspaceAction" ui-kit-demo @update:model-value="finishWorkspaceAction" />

    <ClientDialog :model-value="!!selectedClient" :client="selectedClient" ui-kit-demo @update:model-value="selectedClient = null" @save="saveClient" />
    <ClientDialog :model-value="createClientDialogOpen" ui-kit-demo @update:model-value="createClientDialogOpen = $event" @save="createClient" />
    <ProjectDialog :model-value="!!selectedProject" :project="selectedProject" ui-kit-demo @update:model-value="selectedProject = null" @save="saveProject" />
    <TagDialog v-model="tagDialogOpen" :tag="selectedTag" ui-kit-demo @save="saveTag" />
    <DeleteProjectDialog
      v-if="deleteTarget"
      :model-value="true"
      :item-name="deleteTarget.name"
      :i18n-prefix="deleteTarget.kind === 'client' ? 'projects.deleteClientDialog' : 'projects.deleteDialog'"
      ui-kit-demo
      @update:model-value="deleteTarget = null"
      @confirm="removeEntity"
    />
    <RemoveMemberDialog :target="removeTarget" :loading="false" ui-kit-demo @close="removeTarget = null" @confirm="members = members.filter(member => member.userId !== $event); removeTarget = null" />
    <ChangeRoleDialog :target="roleTarget" :loading="false" cancel-variant="outlined" ui-kit-demo @close="roleTarget = null" @confirm="saveRole" />
    <InviteMemberDialog
      v-model="inviteOpen"
      :loading="false"
      :created-invitation="issued"
      ui-kit-demo
      @reset="issued = null"
      @submit="issued = { ...demoLink, id: invitation.id, email: $event.email }"
    />
    <ReissueInvitationDialog :target="reissueOpen ? selectedInvitation : null" :loading="false" :result="reissued ? demoLink : null" ui-kit-demo @close="reissueOpen = false" @confirm="reissued = true" />
    <RevokeInvitationDialog :target="revokeOpen ? selectedInvitation : null" :loading="false" ui-kit-demo @close="revokeOpen = false" @confirm="revokeOpen = false; notify.success('Демонстрационное приглашение отозвано')" />
  </div>
</template>
