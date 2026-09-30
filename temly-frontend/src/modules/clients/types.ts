import type { PaletteColor } from '@/common/types/colors'
import type { ProjectResponse } from '@/modules/projects/types'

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