import { apiClient } from './client'
import type { Category, CategoryInput, Expense, ExpenseInput, ExpensePage } from '../types'

export async function getCategories(): Promise<Category[]> {
  const { data } = await apiClient.get<Category[]>('/categories')
  return data
}

export async function createCategory(input: CategoryInput): Promise<Category> {
  const { data } = await apiClient.post<Category>('/categories', input)
  return data
}

export async function getExpenses(params: {
  page?: number
  size?: number
  categoryId?: number
  start?: string
  end?: string
}): Promise<ExpensePage> {
  const { data } = await apiClient.get<ExpensePage>('/expenses', { params })
  return data
}

export async function createExpense(input: ExpenseInput): Promise<Expense> {
  const { data } = await apiClient.post<Expense>('/expenses', input)
  return data
}

export async function updateExpense(id: number, input: ExpenseInput): Promise<Expense> {
  const { data } = await apiClient.put<Expense>(`/expenses/${id}`, input)
  return data
}

export async function deleteExpense(id: number): Promise<void> {
  await apiClient.delete(`/expenses/${id}`)
}

export async function recategorizeExpense(id: number): Promise<Expense> {
  const { data } = await apiClient.post<Expense>(`/expenses/${id}/categorize`)
  return data
}
