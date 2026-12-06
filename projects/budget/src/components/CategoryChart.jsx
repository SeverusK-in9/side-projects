import { formatWon } from '../utils/format.js'

// 카테고리별 지출을 큰 순서대로 가로 막대로 보여줘요.
export default function CategoryChart({ transactions }) {
  const expenses = transactions.filter((t) => t.type === 'expense')
  const total = expenses.reduce((sum, t) => sum + t.amount, 0)

  if (total === 0) {
    return (
      <section className="card">
        <h2 className="list-title">카테고리별 지출</h2>
        <p className="empty-text">이 달에는 지출 내역이 없어요.</p>
      </section>
    )
  }

  // { 식비: 12000, 교통: 55000 } 형태로 카테고리별 합계를 모아요.
  const totals = {}
  for (const t of expenses) {
    totals[t.category] = (totals[t.category] || 0) + t.amount
  }

  // 배열로 바꾸고 금액이 큰 순서대로 정렬해요.
  const rows = Object.entries(totals)
    .map(([category, amount]) => ({ category, amount, percent: Math.round((amount / total) * 100) }))
    .sort((a, b) => b.amount - a.amount)

  // 가장 큰 항목이 막대를 꽉 채우도록 기준을 잡아요.
  const max = rows[0].amount

  return (
    <section className="card">
      <h2 className="list-title">
        카테고리별 지출 <span>총 {formatWon(total)}</span>
      </h2>
      <ul className="chart">
        {rows.map((r) => (
          <li key={r.category} className="chart-row" title={`${r.category}: ${formatWon(r.amount)} (${r.percent}%)`}>
            <span className="chart-label">{r.category}</span>
            <div className="chart-track">
              <div className="chart-bar" style={{ width: `${(r.amount / max) * 100}%` }} />
            </div>
            <span className="chart-value">
              {formatWon(r.amount)} <small>{r.percent}%</small>
            </span>
          </li>
        ))}
      </ul>
    </section>
  )
}
