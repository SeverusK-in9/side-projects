import { formatWon } from '../utils/format.js'

// 수입, 지출, 잔액 합계를 보여주는 영역
export default function Summary({ transactions }) {
  // 합계는 따로 저장하지 않고, 목록이 바뀔 때마다 새로 계산해요.
  const income = transactions
    .filter((t) => t.type === 'income')
    .reduce((sum, t) => sum + t.amount, 0)
  const expense = transactions
    .filter((t) => t.type === 'expense')
    .reduce((sum, t) => sum + t.amount, 0)
  const balance = income - expense

  return (
    <section className="summary">
      <div className="summary-item">
        <span>수입</span>
        <strong className="income">{formatWon(income)}</strong>
      </div>
      <div className="summary-item">
        <span>지출</span>
        <strong className="expense">{formatWon(expense)}</strong>
      </div>
      <div className="summary-item">
        <span>잔액</span>
        <strong>{formatWon(balance)}</strong>
      </div>
    </section>
  )
}
