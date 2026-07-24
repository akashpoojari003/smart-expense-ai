export interface AuthResponse {
  token: string
  userId: number
  name: string
  email: string
}

export interface Category {
  id: number
  name: string
  icon: string
  default: boolean
}

export interface Expense {
  id: number
  amount: number
  description: string
  categoryId: number | null
  categoryName: string | null
  categoryIcon: string | null
  aiConfidenceScore: number | null
  paymentMethod: string | null
  expenseDate: string // ISO date, e.g. "2026-07-15"
  createdAt: string
  updatedAt: string
}

export interface ExpensePage {
  content: Expense[]
  totalElements: number
  totalPages: number
  number: number // current page index
  size: number
}

export interface ExpenseInput {
  amount: number
  description: string
  categoryId: number | null
  paymentMethod: string
  expenseDate: string
}

export interface CategoryInput {
  name: string
  icon: string
}

export interface CategoryBreakdown {
  categoryId: number | null
  categoryName: string
  categoryIcon: string
  amount: number
  percentageOfTotal: number
  expenseCount: number
}

export interface DashboardSummary {
  periodStart: string
  periodEnd: string
  totalAmount: number
  totalExpenseCount: number
  previousPeriodAmount: number
  percentChangeVsPrevious: number | null
  categoryBreakdown: CategoryBreakdown[]
}

export interface Insight {
  periodStart: string
  periodEnd: string
  summary: string
  tips: string[]
  generatedAt: string
}

export interface ApiError {
  timestamp: string
  status: number
  error: string
  fieldErrors?: Record<string, string>
}
