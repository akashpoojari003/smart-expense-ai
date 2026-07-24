import { useEffect, useState, useCallback, useMemo } from 'react'
import { useSearchParams, Link } from 'react-router-dom'
import { Layout } from '../components/Layout'
import { ExpenseForm } from '../components/ExpenseForm'
import { ExpenseRow } from '../components/ExpenseRow'
import * as expensesApi from '../api/expenses'
import * as dashboardApi from '../api/dashboard'
import type { Category, CategoryBreakdown, Expense, ExpenseInput } from '../types'
import { getCategoryColor } from '../lib/categoryColors'

export function ExpensesPage() {
  const [searchParams] = useSearchParams()
  const categoryId = searchParams.get('categoryId')
  const monthParam = searchParams.get('month') // "yyyy-MM"

  const [expenses, setExpenses] = useState<Expense[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [editing, setEditing] = useState<Expense | null>(null)
  const [showForm, setShowForm] = useState(false)
  const [loading, setLoading] = useState(true)
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [recategorizingId, setRecategorizingId] = useState<number | null>(null)
  const [filterInfo, setFilterInfo] = useState<CategoryBreakdown | null>(null)

  const { start, end } = useMemo(() => {
    if (!monthParam) return { start: undefined, end: undefined }
    const [year, month] = monthParam.split('-').map(Number)
    const startDate = new Date(year, month - 1, 1)
    const endDate = new Date(year, month, 0)
    const fmt = (d: Date) => {
      const year = d.getFullYear();
      const month = String(d.getMonth() + 1).padStart(2, "0");
      const day = String(d.getDate()).padStart(2, "0");
      return `${year}-${month}-${day}`;
    };
    return { start: fmt(startDate), end: fmt(endDate) }
  }, [monthParam])

  const loadExpenses = useCallback(
    async (targetPage: number) => {
      setLoading(true)
      try {
        const result = await expensesApi.getExpenses({
          page: targetPage,
          size: 15,
          categoryId: categoryId ? Number(categoryId) : undefined,
          start,
          end,
        })
        setExpenses(result.content)
        setTotalPages(result.totalPages)
      } finally {
        setLoading(false)
      }
    },
    [categoryId, start, end]
  )

  useEffect(() => {
    expensesApi.getCategories().then(setCategories)
  }, [])

  useEffect(() => {
    if (!categoryId || !monthParam) {
      setFilterInfo(null)
      return
    }
    dashboardApi.getDashboardSummary(monthParam).then((summary) => {
      const match = summary.categoryBreakdown.find((c) => c.categoryId === Number(categoryId))
      setFilterInfo(match ?? null)
    })
  }, [categoryId, monthParam])

  useEffect(() => {
    setPage(0)
  }, [categoryId, monthParam])

  useEffect(() => {
    loadExpenses(page)
  }, [page, loadExpenses])

  async function handleCreate(input: ExpenseInput) {
    await expensesApi.createExpense(input)
    await loadExpenses(page)
  }

  async function handleUpdate(input: ExpenseInput) {
    if (!editing) return
    await expensesApi.updateExpense(editing.id, input)
    setEditing(null)
    await loadExpenses(page)
  }

  async function handleDelete(id: number) {
    if (!confirm('remove this entry?')) return
    await expensesApi.deleteExpense(id)
    await loadExpenses(page)
  }

  async function handleRecategorize(id: number) {
    setRecategorizingId(id)
    try {
      await expensesApi.recategorizeExpense(id)
      await loadExpenses(page)
    } catch (err: any) {
      alert(err?.response?.data?.error ?? 'could not tag this one right now')
    } finally {
      setRecategorizingId(null)
    }
  }

  function handleCategoryCreated(category: Category) {
    setCategories((prev) => [...prev, category])
  }

  return (
    <Layout>
      <div className="flex flex-wrap items-center justify-between gap-3 mb-7">
        <div>
          <h2 className="font-display italic text-4xl text-ink">entries</h2>
          <p className="text-ink-soft text-sm mt-1">every rupee, accounted for</p>
        </div>
        <button onClick={() => setShowForm((s) => !s)} className="btn-elegant bg-ink text-canvas">
          {showForm ? 'close' : '+ new entry'}
        </button>
      </div>

      {filterInfo && (
        <div
          className="rounded-3xl p-5 mb-6 flex flex-wrap items-center justify-between gap-3 border border-white/60"
          style={{ backgroundColor: getCategoryColor(filterInfo.categoryName).bg }}
        >
          <div>
            <p className="font-display italic text-xl text-ink">
              {filterInfo.categoryIcon} {filterInfo.categoryName}
            </p>
            <p className="text-sm text-ink-soft mt-0.5">
              {new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(
                filterInfo.amount
              )}{' '}
              across {filterInfo.expenseCount} {filterInfo.expenseCount === 1 ? 'entry' : 'entries'}
            </p>
          </div>
          <Link to="/expenses" className="pill bg-white/70 text-ink lift">
            ✕ clear filter
          </Link>
        </div>
      )}

      {showForm && (
        <div className="glass-card p-7 mb-6">
          <ExpenseForm categories={categories} onSubmit={handleCreate} onCategoryCreated={handleCategoryCreated} />
        </div>
      )}

      {editing && (
        <div className="glass-card p-7 mb-6">
          <h3 className="font-display italic text-xl text-ink mb-4">edit entry</h3>
          <ExpenseForm
            categories={categories}
            initial={editing}
            onSubmit={handleUpdate}
            onCancel={() => setEditing(null)}
            onCategoryCreated={handleCategoryCreated}
          />
        </div>
      )}

      <div className="glass-card p-6">
        {loading ? (
          <p className="text-ink-soft text-sm py-6 text-center">loading entries…</p>
        ) : expenses.length === 0 ? (
          <div className="text-center py-12">
            <p className="font-display italic text-xl text-ink">nothing here</p>
            <p className="text-ink-soft text-sm mt-1.5">
              {filterInfo ? 'no entries in this category yet' : 'add your first one above'}
            </p>
          </div>
        ) : (
          expenses.map((expense) => (
            <ExpenseRow
              key={expense.id}
              expense={expense}
              onEdit={setEditing}
              onDelete={handleDelete}
              onRecategorize={handleRecategorize}
              recategorizing={recategorizingId === expense.id}
            />
          ))
        )}
      </div>

      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-4 mt-5">
          <button
            disabled={page === 0}
            onClick={() => setPage((p) => p - 1)}
            className="text-sm text-ink-soft disabled:opacity-30 hover:text-ink"
          >
            ← newer
          </button>
          <span className="text-xs text-ink-soft font-mono">
            page {page + 1} of {totalPages}
          </span>
          <button
            disabled={page >= totalPages - 1}
            onClick={() => setPage((p) => p + 1)}
            className="text-sm text-ink-soft disabled:opacity-30 hover:text-ink"
          >
            older →
          </button>
        </div>
      )}
    </Layout>
  )
}
