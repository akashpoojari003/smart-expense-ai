# splurge — Expense Tracker Frontend

React + TypeScript + Vite frontend for the expense tracker backend. Auth, expense entries, custom categories, category-filtered drill-down, and an AI-generated dashboard reflection.

## Design concept: soft glass money journal

A quieter, more editorial take aimed at a younger audience without leaning on loud color or heavy decoration — muted pastel tones, glassmorphic cards, and a delicate serif for the numbers that matter, instead of a bold neon or a busy sticker-book look.

- **Palette**: warm off-white canvas with a barely-there blurred "aura" gradient (rose, lavender, butter) behind everything; six muted pastel accents for categories (rose, lavender, sage, butter, dusty teal, clay), each paired with its own readable text color rather than defaulting to black
- **Fonts**: Instrument Serif italic (the elegant display face, used sparingly — just the hero total and a couple of headings), Inter (all UI text), IBM Plex Mono (amounts and dates, for quiet tabular precision)
- **Surfaces**: frosted-glass cards (`backdrop-filter: blur`, soft white border, diffused shadow) — no hard edges or drop shadows anywhere
- **Signature element**: the dashboard's "aura" card — a blurred gradient glow sitting behind a glass card, with the month's total set in large italic serif type and a short, understated mood line ("trending gently downward," "a little indulgent this month") reacting to the trend
- **Category colors**: every category (including custom ones) gets a consistent muted color via a hash function in `src/lib/categoryColors.ts`, so the same category always looks the same across chips, the donut chart, and breakdown rows

## Setup

```bash
npm install
cp .env.example .env   # points at http://localhost:8080/api by default
npm run dev
```

Runs on `http://localhost:5173`. Backend must be running on port 8080 first.

## What's built

- **Auth**: register/login, JWT in `localStorage`, auto-attached via an axios interceptor.
- **Entries page** (`/expenses`): paginated list, add/edit/delete, AI auto-tag button for uncategorized entries.
  - **Custom categories**: the entry form has a "+ make a new category" toggle — name it, pick an emoji, done.
- **Dashboard** (`/dashboard`): the aura total card, category breakdown (donut chart + list), and an AI-generated reflection card.
  - **Click any category — the donut segment or the list row — to drill into just that category's expenses** for the month, landing on `/expenses?categoryId=X&month=yyyy-MM` with a banner showing the total and entry count, plus a "clear filter" link back.

## What's intentionally deferred
- Editing the month shown on the dashboard (currently always the current month)
- Deleting/editing custom categories once created
- Toast notifications instead of `alert`/`confirm`

## Build

```bash
npm run build
```
Verified this builds clean with no TypeScript errors.
