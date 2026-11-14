import type { PaletteColor } from '@/common/types/colors'

export interface ProjectBreakdownDto {
  projectId: number | null
  projectName: string | null
  clientId: number | null
  clientName: string | null
  clientColor: PaletteColor | null
  seconds: number
}

export interface TimelinePointDto {
  date: string
  totalSeconds: number
  projectBreakdown: ProjectBreakdownDto[]
}

export type TimelineDayDto = TimelinePointDto

export interface ClientShareProjectDto {
  projectId: number | null
  projectName: string | null
  totalSeconds: number
  percentage: number
}

export interface ClientShareDto {
  clientId: number | null
  clientName: string | null
  color: PaletteColor | null
  totalSeconds: number
  percentage: number
  projects: ClientShareProjectDto[]
}

export interface UserShareDto {
  userId: number
  userEmail: string
  userName: string
  totalSeconds: number
  percentage: number
}

export interface UserDurationDto {
  userId: number
  userEmail: string
  userName: string
  seconds: number
}

export interface UserTimelineDayDto {
  date: string
  totalSeconds: number
  userBreakdown: UserDurationDto[]
}

export interface AveragePulseDto {
  hour: number
  averageSeconds: number
}
