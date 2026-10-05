import type { PaletteColor } from '@/common/types/colors'

export interface ClientResponse {
  id: number
  name: string
  color: PaletteColor
  notes: string | null
  isArchived: boolean
  projects: ProjectResponse[]
}

export interface CreateClientRequest {
  name: string
  color: PaletteColor
  notes?: string | null
}

export interface UpdateClientRequest {
  name: string
  color: PaletteColor
  notes?: string | null
}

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