export type WorkspaceRole = 'OWNER' | 'ADMIN' | 'MEMBER'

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