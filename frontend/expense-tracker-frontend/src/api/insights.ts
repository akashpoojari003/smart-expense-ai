import { apiClient } from './client'
import type { Insight } from '../types'

export async function getLatestInsight(): Promise<Insight | null> {
  const { data, status } = await apiClient.get<Insight | ''>('/insights/latest', {
    validateStatus: (s) => s === 200 || s === 204,
  })
  return status === 204 ? null : (data as Insight)
}

// month format: "yyyy-MM". force=true bypasses the server-side cache window.
export async function generateInsight(month?: string, force = false): Promise<Insight> {
  const { data } = await apiClient.post<Insight>('/insights/generate', null, {
    params: { month, force },
  })
  return data
}
