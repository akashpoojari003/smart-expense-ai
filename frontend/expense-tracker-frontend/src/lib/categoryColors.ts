// Muted, soft-pastel accents used across category chips, the donut chart, and
// breakdown rows. Each has a paired text color for gentle contrast, since these
// are pale enough that black text everywhere would look harsh.
export const CATEGORY_PALETTE = [
  { bg: 'rgba(217, 165, 174, 0.28)', text: '#8A4A54', dot: '#D9A5AE' }, // rose
  { bg: 'rgba(185, 169, 214, 0.28)', text: '#5B4A80', dot: '#B9A9D6' }, // lavender
  { bg: 'rgba(156, 174, 147, 0.28)', text: '#425A38', dot: '#9CAE93' }, // sage
  { bg: 'rgba(227, 200, 138, 0.32)', text: '#7A5E1E', dot: '#E3C88A' }, // butter
  { bg: 'rgba(163, 196, 201, 0.30)', text: '#33636B', dot: '#A3C4C9' }, // dusty teal
  { bg: 'rgba(214, 178, 158, 0.30)', text: '#7A4E30', dot: '#D6B29E' }, // clay
] as const

export type CategoryColor = (typeof CATEGORY_PALETTE)[number]

/**
 * Deterministically maps any category name to a palette color - including custom
 * categories the user creates, which don't have a hardcoded assignment.
 */
export function getCategoryColor(name: string): CategoryColor {
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = (hash << 5) - hash + name.charCodeAt(i)
    hash |= 0
  }
  const index = Math.abs(hash) % CATEGORY_PALETTE.length
  return CATEGORY_PALETTE[index]
}
