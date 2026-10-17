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
}

export interface CreateWorkspaceRequest {
  name: string
}

export interface UpdateWorkspaceRequest {
  name: string
}

export interface WorkspaceMemberResponse {
  userId: number
  email: string
  userName: string
  role: WorkspaceRole
  joinedAt: string
}

export interface AddMemberRequest {
  email: string
  role: WorkspaceRole
}

export interface UpdateMemberRoleRequest {
  role: WorkspaceRole
}

// Запрошенная смена роли участника, до подтверждения
export interface RoleChange {
  member: WorkspaceMemberResponse
  role: WorkspaceRole
}