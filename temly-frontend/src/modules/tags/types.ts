import type { PaletteColor } from '@/common/types/colors'

export interface TagResponse {
  id: number
  name: string
  color: PaletteColor
}

export interface CreateTagRequest {
  name: string
  color: PaletteColor
}

export interface UpdateTagRequest {
  name: string
  color: PaletteColor
}
