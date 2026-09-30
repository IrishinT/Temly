import type { PaletteColor } from '@/common/types/colors'

export interface ProjectResponse {
  id: number
  name: string
  isArchived: boolean
  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null
}

export interface CreateProjectRequest {
  name: string
  clientId: number | null
}

export interface UpdateProjectRequest {
  name: string
  clientId: number | null
}