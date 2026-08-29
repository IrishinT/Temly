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