import type { ApiResponse } from '../types'

export class ApiError extends Error {
  readonly status: number
  readonly code: number

  constructor(message: string, status: number, code: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export async function request<T>(url: string, options: RequestInit = {}): Promise<T> {
  const response = await fetch(url, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
    ...options,
  })

  const json = (await response.json().catch(() => null)) as ApiResponse<T> | null
  if (!response.ok || !json || json.code !== 0) {
    const message = json?.message || `请求失败 (${response.status})`
    throw new ApiError(message, response.status, json?.code ?? response.status)
  }
  return json.data
}
