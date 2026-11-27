import type { ApiResponse } from '../types'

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
    throw new Error(message)
  }
  return json.data
}
