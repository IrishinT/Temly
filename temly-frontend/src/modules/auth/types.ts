export interface AuthResponse {
  token: string
  userId: number
  email: string
  defaultWorkspaceId: number
}

export interface UserProfileResponse {
  id: number
  email: string
  firstName: string
  lastName: string
  isVerified: boolean
}

export interface RegisterRequest {
  firstName: string
  lastName: string
  email: string
  password: string
}

export interface RegisterResponse {
  userId: number
  email: string
  message: string
}

export interface VerifyEmailRequest {
  token: string
}

export interface ResendVerificationRequest {
  email: string
}

export interface ResendVerificationResponse {
  retryAfterSeconds: number
}

export interface ForgotPasswordRequest {
  email: string
}

export interface ForgotPasswordResponse {
  retryAfterSeconds: number
}

export interface ResetPasswordRequest {
  token: string
  newPassword: string
}

export interface ChangePasswordRequest {
  currentPassword: string
  newPassword: string
}

export interface UpdateProfileRequest {
  firstName: string
  lastName: string
}

// Публичные настройки инстанса (GET /config), доступны без авторизации
export interface InstanceConfigResponse {
  registrationEnabled: boolean
  // Разрешённые домены почты в нижнем регистре, пустой список означает любой домен
  registrationAllowedDomains: string[]
}
