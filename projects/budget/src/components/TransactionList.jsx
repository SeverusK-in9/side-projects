import { formatWon } from '../utils/format.js'

// 내역 목록
export default function TransactionList({ transactions, onDelete }) {
  if (transactions.length === 0) {
    return <section className="card empty">아직 내역이 없어요. 위에서 첫 내역을 추가해보세요.</section>
  }

  // 최신 날짜가 위로 오게 정렬해요. 원본 배열은 건드리지 않으려고 복사본을 정렬해요.
  const sorted = [...transactions].sort((a, b) => b.date.localeCompare(a.date) || b.id - a.id)

  return (
    <section className="card">
      <h2 className="list-title">
        내역 <span>{transactions.length}건</span>
      </h2>
      <ul className="list">
        {/* 배열을 map으로 돌려서 <li>를 만들어요. key는 React가 항목을 구분하는 값이에요. */}
        {sorted.map((t) => (
          <li key={t.id} className="list-item">
            <div className="item-main">
              <span className="item-category">{t.category}</span>
              <span className="item-memo">{t.memo || '메모 없음'}</span>
            </div>
            <span className="item-date">{t.date}</span>
            <strong className={`item-amount ${t.type}`}>
              {t.type === 'income' ? '+' : '-'}
              {formatWon(t.amount)}
            </strong>
            <button
              type="button"
              className="item-delete"
              onClick={() => onDelete(t.id)}
              aria-label={`${t.category} 내역 삭제`}
            >
              ✕
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}
