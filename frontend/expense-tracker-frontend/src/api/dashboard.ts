import { apiClient } from './client'
import type { DashboardSummary } from '../types'

// month format: "yyyy-MM", e.g. "2026-07". Defaults to current month if omitted.
export async function getDashboardSummary(month?: string): Promise<DashboardSummary> {
  const { data } = await apiClient.get<DashboardSummary>('/dashboard/summary', {
    params: month ? { month } : {},
  })
  return data
}
