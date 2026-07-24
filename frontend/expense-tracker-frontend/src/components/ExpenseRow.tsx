import type { Expense } from '../types'
import { CategoryBadge } from './CategoryBadge'

interface ExpenseRowProps {
  expense: Expense
  onEdit: (expense: Expense) => void
  onDelete: (id: number) => void
  onRecategorize: (id: number) => void
  recategorizing?: boolean
}

export function ExpenseRow({ expense, onEdit, onDelete, onRecategorize, recategorizing }: ExpenseRowProps) {
  const formattedAmount = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
  }).format(expense.amount)

  const formattedDate = new Date(expense.expenseDate + 'T00:00:00').toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
  })

  return (
    <div className="flex flex-wrap items-center gap-3 py-3.5 border-b border-ink/[0.06] last:border-0 group">
      <span className="font-mono text-xs text-ink-soft w-12 shrink-0">{formattedDate}</span>

      <div className="flex-1 min-w-[120px]">
        <p className="text-sm font-medium text-ink truncate">{expense.description}</p>
        <p className="text-xs text-ink-soft">{expense.paymentMethod}</p>
      </div>

      <div className="shrink-0 flex items-center gap-2">
        {expense.categoryName ? (
          <>
            <CategoryBadge name={expense.categoryName} icon={expense.categoryIcon ?? '📦'} />
            {expense.aiConfidenceScore !== null && (
              <span
                className="text-[10px] text-ink-soft/70 font-mono"
                title={`AI-categorized, ${Math.round(expense.aiConfidenceScore * 100)}% confidence`}
              >
                ✨{Math.round(expense.aiConfidenceScore * 100)}%
              </span>
            )}
          </>
        ) : (
          <button
            onClick={() => onRecategorize(expense.id)}
            disabled={recategorizing}
            className="pill bg-white/70 text-ink-soft lift disabled:opacity-50"
          >
            {recategorizing ? 'tagging…' : '✨ auto-tag'}
          </button>
        )}
      </div>

      <span className="font-mono text-sm text-ink w-24 text-right shrink-0">{formattedAmount}</span>

      <div className="flex gap-2 shrink-0 opacity-0 group-hover:opacity-100 transition-opacity">
        <button onClick={() => onEdit(expense)} className="text-xs text-ink-soft hover:text-ink">
          edit
        </button>
        <button onClick={() => onDelete(expense.id)} className="text-xs text-rose hover:text-rose/70">
          delete
        </button>
      </div>
    </div>
  )
}
