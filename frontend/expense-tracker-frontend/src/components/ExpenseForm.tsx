import { useState, type FormEvent } from 'react'
import type { Category, Expense, ExpenseInput } from '../types'
import * as expensesApi from '../api/expenses'
import { getCategoryColor } from '../lib/categoryColors'

interface ExpenseFormProps {
  categories: Category[]
  initial?: Expense
  onSubmit: (input: ExpenseInput) => Promise<void>
  onCancel?: () => void
  onCategoryCreated?: (category: Category) => void
}

const PAYMENT_METHODS = ['UPI', 'Card', 'Cash', 'Net Banking', 'Other']
const EMOJI_SUGGESTIONS = ['🏷️', '🎮', '📱', '💊', '🐶', '🎨', '✈️', '🎓', '🎁']

export function ExpenseForm({ categories, initial, onSubmit, onCancel, onCategoryCreated }: ExpenseFormProps) {
  const [amount, setAmount] = useState(initial ? String(initial.amount) : '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [categoryId, setCategoryId] = useState<string>(
    initial?.categoryId ? String(initial.categoryId) : ''
  )
  const [paymentMethod, setPaymentMethod] = useState(initial?.paymentMethod ?? 'UPI')
  const [expenseDate, setExpenseDate] = useState(
    initial?.expenseDate ?? new Date().toISOString().slice(0, 10)
  )
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const [showNewCategory, setShowNewCategory] = useState(false)
  const [newCategoryName, setNewCategoryName] = useState('')
  const [newCategoryIcon, setNewCategoryIcon] = useState('🏷️')
  const [creatingCategory, setCreatingCategory] = useState(false)
  const [categoryError, setCategoryError] = useState<string | null>(null)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)

    const parsedAmount = parseFloat(amount)
    if (!parsedAmount || parsedAmount <= 0) {
      setError('enter an amount greater than zero')
      return
    }
    if (!description.trim()) {
      setError('add a short description so you remember what this was')
      return
    }

    setSubmitting(true)
    try {
      await onSubmit({
        amount: parsedAmount,
        description: description.trim(),
        categoryId: categoryId ? Number(categoryId) : null,
        paymentMethod,
        expenseDate,
      })
      if (!initial) {
        setAmount('')
        setDescription('')
        setCategoryId('')
      }
    } catch (err: any) {
      setError(err?.response?.data?.error ?? 'could not save this entry, try again')
    } finally {
      setSubmitting(false)
    }
  }

  async function handleCreateCategory() {
    setCategoryError(null)
    if (!newCategoryName.trim()) {
      setCategoryError('give it a name first')
      return
    }
    setCreatingCategory(true)
    try {
      const category = await expensesApi.createCategory({
        name: newCategoryName.trim(),
        icon: newCategoryIcon,
      })
      onCategoryCreated?.(category)
      setCategoryId(String(category.id))
      setShowNewCategory(false)
      setNewCategoryName('')
      setNewCategoryIcon('🏷️')
    } catch (err: any) {
      setCategoryError(err?.response?.data?.error ?? 'could not create that category')
    } finally {
      setCreatingCategory(false)
    }
  }

  const newCategoryColor = getCategoryColor(newCategoryName || 'new')

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      {error && (
        <p className="text-sm font-medium text-rose bg-rose/10 border border-rose/20 rounded-2xl px-4 py-2.5">
          {error}
        </p>
      )}

      <div className="grid grid-cols-2 gap-4">
        <div>
          <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
            Amount (₹)
          </label>
          <input
            type="number"
            step="0.01"
            min="0.01"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            className="input-elegant font-mono"
            placeholder="0.00"
          />
        </div>

        <div>
          <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
            Date
          </label>
          <input
            type="date"
            value={expenseDate}
            onChange={(e) => setExpenseDate(e.target.value)}
            className="input-elegant font-mono"
          />
        </div>
      </div>

      <div>
        <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
          Description
        </label>
        <input
          type="text"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          className="input-elegant"
          placeholder="e.g. Zomato order, Uber to airport"
        />
      </div>

      <div className="grid grid-cols-2 gap-4">
        <div>
          <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
            Category
          </label>
          <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)} className="input-elegant">
            <option value="">leave blank — tag later</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.icon} {c.name}
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={() => setShowNewCategory((s) => !s)}
            className="text-xs font-medium text-lavender mt-1.5 hover:text-ink transition-colors"
          >
            {showNewCategory ? 'cancel' : '+ make a new category'}
          </button>
        </div>

        <div>
          <label className="block text-xs font-medium uppercase tracking-wide text-ink-soft mb-1.5">
            Payment method
          </label>
          <select value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)} className="input-elegant">
            {PAYMENT_METHODS.map((m) => (
              <option key={m} value={m}>
                {m}
              </option>
            ))}
          </select>
        </div>
      </div>

      {showNewCategory && (
        <div
          className="rounded-2xl p-4 space-y-3 border border-white/60"
          style={{ backgroundColor: newCategoryColor.bg }}
        >
          {categoryError && (
            <p className="text-xs font-medium text-rose bg-white/70 rounded-xl px-3 py-1.5">{categoryError}</p>
          )}
          <div className="flex gap-2">
            <input
              type="text"
              value={newCategoryName}
              onChange={(e) => setNewCategoryName(e.target.value)}
              placeholder="category name, e.g. Pets"
              className="input-elegant flex-1 bg-white/70"
            />
            <select
              value={newCategoryIcon}
              onChange={(e) => setNewCategoryIcon(e.target.value)}
              className="input-elegant w-20 text-center bg-white/70"
            >
              {EMOJI_SUGGESTIONS.map((e) => (
                <option key={e} value={e}>
                  {e}
                </option>
              ))}
            </select>
          </div>
          <button
            type="button"
            onClick={handleCreateCategory}
            disabled={creatingCategory}
            className="btn-elegant bg-white/80 text-ink w-full disabled:opacity-50"
          >
            {creatingCategory ? 'creating…' : `create "${newCategoryName || '...'}"`}
          </button>
        </div>
      )}

      <div className="flex gap-3 pt-2">
        <button type="submit" disabled={submitting} className="btn-elegant bg-ink text-canvas disabled:opacity-50">
          {submitting ? 'saving…' : initial ? 'save changes' : 'add entry'}
        </button>
        {onCancel && (
          <button type="button" onClick={onCancel} className="btn-elegant bg-white/70 text-ink">
            cancel
          </button>
        )}
      </div>
    </form>
  )
}
