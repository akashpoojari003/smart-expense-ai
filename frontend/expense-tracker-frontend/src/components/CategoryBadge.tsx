import { getCategoryColor } from '../lib/categoryColors'

export function CategoryBadge({ name, icon }: { name: string; icon: string }) {
  const color = getCategoryColor(name)
  return (
    <span className="pill" style={{ backgroundColor: color.bg, color: color.text }}>
      <span aria-hidden>{icon}</span>
      {name}
    </span>
  )
}
