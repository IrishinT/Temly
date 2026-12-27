export type WorkspaceRole = 'OWNER' | 'ADMIN' | 'MANAGER' | 'MEMBER'

export const ROLE_WEIGHT: Record<WorkspaceRole, number> = {
  OWNER: 1000,
  ADMIN: 10,
  MANAGER: 5,
  MEMBER: 1
}

export interface WorkspaceResponse {
  id: number
  name: string
  isPersonal: boolean
  role: WorkspaceRole
  permissions?: string[]
}

export type WorkspaceSwitcherOption = {
  id: number
  title: string
  personal: boolean
}

export interface CreateWorkspaceRequest {
  name: string
}

export interface UpdateWorkspaceRequest {
  name: string
}

// Настройки пространства: реквизиты компании, валюта и защита данных
export interface WorkspaceSettingsResponse {
  companyName: string | null
  companyCountry: string
  companyTaxId: string | null
  companyAddress: string | null
  currencyCode: string
  timeZone: string | null
  preventProjectDelete: boolean
  preventClientDelete: boolean
  // null — блокировка правок выключена, иначе запись старше N суток нельзя менять и удалять
  editLockDays: number | null
  // Ставка пространства. null для ролей без права RATES_VIEW (MEMBER)
  hourlyRate: number | null
}

// Полная замена настроек: пустые необязательные поля передаются как null, защита данных всегда целиком.
// hourlyRate обязателен в смысле «всегда передавать текущее значение»: иначе бэкенд запишет null и сотрёт ставку
export interface UpdateWorkspaceSettingsRequest {
  companyName: string | null
  companyCountry: string
  companyTaxId: string | null
  companyAddress: string | null
  currencyCode: string
  timeZone: string | null
  preventProjectDelete: boolean
  preventClientDelete: boolean
  editLockDays: number | null
  hourlyRate: number | null
}

export interface WorkspaceMemberResponse {
  userId: number
  email: string
  userName: string
  role: WorkspaceRole
  joinedAt: string
}

export interface UpdateMemberRoleRequest {
  role: WorkspaceRole
}

// Запрошенная смена роли участника, до подтверждения
export interface RoleChange {
  member: WorkspaceMemberResponse
  role: WorkspaceRole
}

export interface InvitationResponse {
  id: number
  email: string
  role: WorkspaceRole
  invitedByUserId: number
  invitedByUserName: string
  createdAt: string
  expiresAt: string
}

export interface CreateInvitationRequest {
  email: string
}

export interface CreateInvitationResponse {
  id: number
  email: string
  inviteUrl: string
  expiresAt: string
}

export interface ReissueInvitationResponse {
  inviteUrl: string
  expiresAt: string
}

export interface InvitationPreviewResponse {
  workspaceName: string
  inviterName: string
  emailMasked: string
}

export interface InvitationTokenRequest {
  token: string
}
