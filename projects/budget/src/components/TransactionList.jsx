import { formatWon } from '../utils/format.js'

// 내역 목록 (+ 검색칸)
export default function TransactionList({ transactions, query, onQueryChange, editingId, onEdit, onDelete }) {
  const searching = query.trim() !== ''

  // 최신 날짜가 위로 오게 정렬해요. 원본 배열은 건드리지 않으려고 복사본을 정렬해요.
  const sorted = [...transactions].sort((a, b) => b.date.localeCompare(a.date) || b.id - a.id)

  // 검색 결과의 수입 · 지출 합계
  const income = transactions.filter((t) => t.type === 'income').reduce((s, t) => s + t.amount, 0)
  const expense = transactions.filter((t) => t.type === 'expense').reduce((s, t) => s + t.amount, 0)

  return (
    <section className="card">
      <div className="list-head">
        <h2 className="list-title">
          {searching ? '검색 결과' : '내역'} <span>{transactions.length}건</span>
        </h2>
        <div className="search">
          <input
            type="search"
            placeholder="분류 · 메모 검색 (전체 기간)"
            value={query}
            onChange={(e) => onQueryChange(e.target.value)}
            aria-label="내역 검색"
          />
          {searching && (
            <button type="button" className="search-clear" onClick={() => onQueryChange('')} aria-label="검색어 지우기">
              ✕
            </button>
          )}
        </div>
      </div>

      {searching && transactions.length > 0 && (
        <p className="search-sum">
          수입 <strong className="income">+{formatWon(income)}</strong> · 지출{' '}
          <strong className="expense">-{formatWon(expense)}</strong>
        </p>
      )}

      {transactions.length === 0 ? (
        <p className="empty">
          {searching ? `"${query.trim()}"에 맞는 내역이 없어요.` : '이 달에는 내역이 없어요. 입력 폼에서 추가해보세요.'}
        </p>
      ) : (
        <ul className="list">
          {/* 배열을 map으로 돌려서 <li>를 만들어요. key는 React가 항목을 구분하는 값이에요. */}
          {sorted.map((t) => (
            <li key={t.id} className={`list-item${t.id === editingId ? ' is-editing' : ''}`}>
              <div className="item-main">
                <span className="item-category">{t.category}</span>
                <span className="item-memo">{t.memo || '메모 없음'}</span>
              </div>
              <span className="item-date">{t.date}</span>
              <strong className={`item-amount ${t.type}`}>
                {t.type === 'income' ? '+' : '-'}
                {formatWon(t.amount)}
              </strong>
              <div className="item-actions">
                <button
                  type="button"
                  className="item-btn item-edit"
                  onClick={() => onEdit(t)}
                  aria-label={`${t.category} 내역 수정`}
                  title="수정"
                >
                  ✎
                </button>
                <button
                  type="button"
                  className="item-btn item-delete"
                  onClick={() => onDelete(t.id)}
                  aria-label={`${t.category} 내역 삭제`}
                  title="삭제"
                >
                  ✕
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
