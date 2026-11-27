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

const DEFAULT_TIMEOUT_MS = 10000

export async function request<T>(url: string, options: RequestInit = {}): Promise<T> {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), DEFAULT_TIMEOUT_MS)

  let response: Response
  try {
    response = await fetch(url, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(options.headers || {}),
      },
      signal: controller.signal,
    })
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw new ApiError('请求超时，请检查网络后重试', 408, 408)
    }
    throw err
  } finally {
    clearTimeout(timer)
  }

  const json = (await response.json().catch(() => null)) as ApiResponse<T> | null
  if (!response.ok || !json || json.code !== 0) {
    const message = json?.message || `请求失败 (${response.status})`
    throw new ApiError(message, response.status, json?.code ?? response.status)
  }
  return json.data
}
