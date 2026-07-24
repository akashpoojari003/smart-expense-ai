import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { PieChart, Pie, Cell, Tooltip, ResponsiveContainer } from 'recharts'
import { Layout } from '../components/Layout'
import { MoneyMoodCard } from '../components/MoneyMoodCard'
import { InsightCard } from '../components/InsightCard'
import * as dashboardApi from '../api/dashboard'
import type { DashboardSummary } from '../types'
import { getCategoryColor } from '../lib/categoryColors'

function formatCurrency(amount: number) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(amount)
}

export function DashboardPage() {
  const [summary, setSummary] = useState<DashboardSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()

  useEffect(() => {
    dashboardApi
      .getDashboardSummary()
      .then(setSummary)
      .finally(() => setLoading(false))
  }, [])

  const monthLabel = summary
    ? new Date(summary.periodStart + 'T00:00:00').toLocaleDateString('en-IN', {
        month: 'long',
        year: 'numeric',
      })
    : ''

  function goToCategory(categoryId: number | null) {
    if (!summary || categoryId === null) return
    const monthParam = summary.periodStart.slice(0, 7)
    navigate(`/expenses?categoryId=${categoryId}&month=${monthParam}`)
  }

  return (
    <Layout>
      <div className="mb-7">
        <h2 className="font-display italic text-4xl text-ink">your dashboard</h2>
        <p className="text-ink-soft text-sm mt-1">{monthLabel}</p>
      </div>

      {loading ? (
        <p className="text-ink-soft text-sm">loading your month…</p>
      ) : !summary || summary.totalExpenseCount === 0 ? (
        <div className="glass-card p-12 text-center">
          <p className="font-display italic text-2xl text-ink">nothing logged yet</p>
          <p className="text-ink-soft text-sm mt-2">
            head to entries and add your first expense to see it here
          </p>
        </div>
      ) : (
        <div className="grid md:grid-cols-[auto_1fr] gap-8 items-start">
          <div className="flex justify-center md:block pt-2">
            <MoneyMoodCard
              amount={summary.totalAmount}
              label={monthLabel}
              percentChange={summary.percentChangeVsPrevious}
            />
          </div>

          <div className="glass-card p-7">
            <h3 className="font-display italic text-2xl text-ink mb-1">where it went</h3>
            <p className="text-xs text-ink-soft mb-5">tap a category to see those entries</p>
            <div className="flex flex-col sm:flex-row gap-6 items-center">
              <div className="w-40 h-40 shrink-0">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie
                      data={summary.categoryBreakdown}
                      dataKey="amount"
                      nameKey="categoryName"
                      innerRadius={48}
                      outerRadius={70}
                      paddingAngle={4}
                      cornerRadius={6}
                      stroke="none"
                      onClick={(entry: any) => goToCategory(entry.categoryId)}
                      className="cursor-pointer"
                    >
                      {summary.categoryBreakdown.map((cat, i) => (
                        <Cell key={i} fill={getCategoryColor(cat.categoryName).dot} />
                      ))}
                    </Pie>
                    <Tooltip
                      formatter={(value: number) => formatCurrency(value)}
                      contentStyle={{
                        background: 'rgba(255,255,255,0.9)',
                        border: '1px solid rgba(255,255,255,0.8)',
                        borderRadius: 16,
                        fontFamily: 'Inter, sans-serif',
                        fontSize: 12,
                        backdropFilter: 'blur(10px)',
                      }}
                    />
                  </PieChart>
                </ResponsiveContainer>
              </div>

              <div className="flex-1 w-full space-y-1.5">
                {summary.categoryBreakdown.map((cat) => (
                  <button
                    key={cat.categoryId ?? 'uncategorized'}
                    onClick={() => goToCategory(cat.categoryId)}
                    disabled={cat.categoryId === null}
                    className="lift w-full flex items-center gap-3 rounded-2xl px-3 py-2 enabled:hover:bg-white/60 disabled:cursor-default text-left"
                  >
                    <span
                      className="w-2.5 h-2.5 rounded-full shrink-0"
                      style={{ backgroundColor: getCategoryColor(cat.categoryName).dot }}
                    />
                    <span className="text-sm text-ink flex-1 truncate">
                      {cat.categoryIcon} {cat.categoryName}
                    </span>
                    <span className="text-xs text-ink-soft font-mono">
                      {cat.percentageOfTotal.toFixed(0)}%
                    </span>
                    <span className="text-sm font-mono text-ink w-20 text-right">
                      {formatCurrency(cat.amount)}
                    </span>
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}

      {summary && summary.totalExpenseCount > 0 && (
        <div className="mt-8">
          <InsightCard month={summary.periodStart.slice(0, 7)} />
        </div>
      )}
    </Layout>
  )
}
