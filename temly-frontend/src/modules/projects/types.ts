import type { PaletteColor } from '@/common/types/colors'

export interface ClientResponse {
  id: number
  name: string
  color: PaletteColor
  notes: string | null
  isArchived: boolean
  // null — ставка клиента не задана (используется ставка пространства) или у роли нет RATES_VIEW
  hourlyRate: number | null
  projects: ProjectResponse[]
}

// hourlyRate передаётся всегда: бэкенд при отсутствии поля записывает null и сбрасывает ставку
export interface CreateClientRequest {
  name: string
  color: PaletteColor
  notes?: string | null
  hourlyRate: number | null
}

export interface UpdateClientRequest {
  name: string
  color: PaletteColor
  notes?: string | null
  hourlyRate: number | null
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
