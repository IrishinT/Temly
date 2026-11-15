import { isAxiosError } from 'axios'

// Безопасное чтение полей ошибки API: в catch и onError тип ошибки заранее неизвестен
export function getApiErrorMessage(err: unknown): string | undefined {
  return isAxiosError<{ message?: string }>(err) ? err.response?.data?.message : undefined
}

export function getApiErrorCode(err: unknown): string | undefined {
  return isAxiosError<{ code?: string }>(err) ? err.response?.data?.code : undefined
}

export function getApiErrorStatus(err: unknown): number | undefined {
  return isAxiosError(err) ? err.response?.status : undefined
}

// Тело ответа с ошибкой целиком, когда нужны несколько полей сразу
export function getApiErrorData<T>(err: unknown): T | undefined {
  return isAxiosError<T>(err) ? err.response?.data : undefined
}
