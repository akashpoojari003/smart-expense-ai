import { useEffect, useState } from 'react'
import * as insightsApi from '../api/insights'
import type { Insight } from '../types'

export function InsightCard({ month }: { month?: string }) {
  const [insight, setInsight] = useState<Insight | null>(null)
  const [loading, setLoading] = useState(true)
  const [generating, setGenerating] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    insightsApi
      .getLatestInsight()
      .then(setInsight)
      .finally(() => setLoading(false))
  }, [])

  async function handleGenerate(force: boolean) {
    setGenerating(true)
    setError(null)
    try {
      const result = await insightsApi.generateInsight(month, force)
      setInsight(result)
    } catch (err: any) {
      setError(err?.response?.data?.error ?? 'could not get advice right now, try again shortly')
    } finally {
      setGenerating(false)
    }
  }

  return (
    <div className="glass-card p-7">
      <div className="flex items-center justify-between mb-4">
        <h3 className="font-display italic text-2xl text-ink">a little perspective</h3>
        {insight && (
          <button
            onClick={() => handleGenerate(true)}
            disabled={generating}
            className="pill bg-white/70 text-ink-soft lift disabled:opacity-50"
          >
            {generating ? 'thinking…' : '✨ refresh'}
          </button>
        )}
      </div>

      {error && (
        <p className="text-sm font-medium text-rose bg-rose/10 border border-rose/20 rounded-2xl px-4 py-2.5 mb-4">
          {error}
        </p>
      )}

      {loading ? (
        <p className="text-sm text-ink-soft">checking in on your month…</p>
      ) : !insight ? (
        <div className="text-center py-4">
          <p className="text-sm text-ink-soft mb-4">no reflections yet — want a read on your spending?</p>
          <button
            onClick={() => handleGenerate(false)}
            disabled={generating}
            className="btn-elegant bg-ink text-canvas mx-auto disabled:opacity-50"
          >
            {generating ? 'thinking…' : '✨ get insights'}
          </button>
        </div>
      ) : (
        <div className="space-y-3">
          <p className="font-display italic text-xl text-ink leading-snug">"{insight.summary}"</p>
          <ul className="space-y-2 pt-1">
            {insight.tips.map((tip, i) => (
              <li key={i} className="bg-white/60 rounded-2xl px-4 py-2.5 text-sm text-ink/90">
                {tip}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
