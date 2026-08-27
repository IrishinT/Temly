export type WorkspaceRole = 'OWNER' | 'ADMIN' | 'MEMBER'

export interface AuthResponse {
  token: string
  userId: number
  email: string
  defaultWorkspaceId: number
}

export interface UserProfileResponse {
  id: number
  email: string
}

export interface ProjectResponse {
  id: number
  name: string
}

export interface UpdateProjectRequest {
  name: string
}

export interface TimeEntryResponse {
  id: number
  description: string | null
  startTime: string
  endTime: string | null
  duration: number | null
  projectId: number | null
  projectName: string | null
}

export interface StartTimerRequest {
  projectId?: number | null
  description?: string
}

export interface UpdateTimeEntryRequest {
  description?: string | null
  projectId?: number | null
  startTime?: string
  endTime?: string | null
}

export interface Page<T> {
  content: T[]
  totalPages: number
  totalElements: number
  size: number
  number: number
}

export interface CreateTimeEntryRequest {
  projectId?: number | null
  description?: string | null
  startTime: string
  endTime: string
}

export interface WorkspaceResponse {
  id: number
  name: string
  isPersonal: boolean
  role: 'OWNER' | 'ADMIN' | 'MEMBER'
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