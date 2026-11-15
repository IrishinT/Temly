import type { PaletteColor } from '@/common/types/colors'

export interface TagResponse {
  id: number
  name: string
  color: PaletteColor
}

// Тег, известный по id: в оптимистичном обновлении до ответа сервера имя и цвет могут быть ещё не известны
export type TagStub = Pick<TagResponse, 'id'> & Partial<Omit<TagResponse, 'id'>>

export interface CreateTagRequest {
  name: string
  color: PaletteColor
}

export interface UpdateTagRequest {
  name: string
  color: PaletteColor
}
