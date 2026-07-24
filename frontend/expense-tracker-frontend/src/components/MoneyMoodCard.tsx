interface MoneyMoodCardProps {
  amount: number
  label: string
  percentChange: number | null
}

function getMoodLabel(percentChange: number | null): string {
  if (percentChange === null) return 'your first chapter'
  if (percentChange <= -20) return 'a lighter month, well done'
  if (percentChange <= -5) return 'trending gently downward'
  if (percentChange < 15) return 'steady as ever'
  if (percentChange < 40) return 'a little indulgent this month'
  return 'in your spending era'
}

export function MoneyMoodCard({ amount, label, percentChange }: MoneyMoodCardProps) {
  const formatted = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(amount)

  return (
    <div className="relative w-full sm:w-80">
      {/* Soft blurred color pools sitting behind the glass card - the "aura" */}
      <div
        className="absolute -inset-6 rounded-full opacity-70 -z-10"
        style={{
          background:
            'radial-gradient(circle at 30% 30%, rgba(217,165,174,0.5), transparent 55%), radial-gradient(circle at 70% 70%, rgba(185,169,214,0.45), transparent 55%)',
          filter: 'blur(30px)',
        }}
        aria-hidden
      />

      <div className="glass-card-solid px-8 py-9 flex flex-col items-center text-center gap-2">
        <span className="font-sans text-[11px] font-semibold uppercase tracking-[0.2em] text-ink-soft">
          {label}
        </span>
        <span className="font-display italic text-6xl leading-none text-ink mt-1">
          {formatted}
        </span>
        <span className="font-sans text-sm text-ink-soft mt-2">{getMoodLabel(percentChange)}</span>
        {percentChange !== null && (
          <span className="font-mono text-[11px] text-ink-soft/70 mt-1">
            {percentChange > 0 ? '+' : ''}
            {percentChange.toFixed(0)}% vs last month
          </span>
        )}
      </div>
    </div>
  )
}
