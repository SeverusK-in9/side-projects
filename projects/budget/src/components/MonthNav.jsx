import { formatMonth, shiftMonth, today } from '../utils/format.js'

// 이전 달 / 다음 달로 이동하는 영역
export default function MonthNav({ month, onChange }) {
  const thisMonth = today().slice(0, 7)

  return (
    <nav className="month-nav" aria-label="달 선택">
      <button type="button" onClick={() => onChange(shiftMonth(month, -1))} aria-label="이전 달">
        ◀
      </button>
      <h2>{formatMonth(month)}</h2>
      <button type="button" onClick={() => onChange(shiftMonth(month, 1))} aria-label="다음 달">
        ▶
      </button>
      {/* 다른 달을 보고 있을 때만 "이번 달" 버튼을 보여줘요. */}
      {month !== thisMonth && (
        <button type="button" className="month-today" onClick={() => onChange(thisMonth)}>
          이번 달
        </button>
      )}
    </nav>
  )
}
