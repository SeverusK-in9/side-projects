import { useState } from 'react'
import { CATEGORIES, today } from '../utils/format.js'

// 새 내역을 입력하는 폼
export default function TransactionForm({ onAdd }) {
  // 입력칸 하나하나가 상태예요. 입력하면 상태가 바뀌고, 상태가 입력칸에 다시 표시돼요.
  const [type, setType] = useState('expense')
  const [date, setDate] = useState(today())
  const [category, setCategory] = useState(CATEGORIES.expense[0])
  const [amount, setAmount] = useState('')
  const [memo, setMemo] = useState('')

  // 수입/지출을 바꾸면 분류 목록도 바뀌니까 첫 번째 분류로 맞춰줘요.
  function changeType(next) {
    setType(next)
    setCategory(CATEGORIES[next][0])
  }

  // 저장 중에는 추가 버튼을 잠깐 막아서 두 번 저장되지 않게 해요.
  const [saving, setSaving] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault() // 폼 제출 시 페이지가 새로고침되는 걸 막아요.
    setSaving(true)
    const ok = await onAdd({ type, date, category, amount: Number(amount), memo: memo.trim() })
    setSaving(false)
    // 저장에 성공했을 때만 입력칸을 비워요. (실패하면 다시 시도할 수 있게 남겨둬요)
    if (ok) {
      setAmount('')
      setMemo('')
    }
  }

  return (
    <form className="card form" onSubmit={handleSubmit}>
      <div className="type-toggle" role="group" aria-label="구분">
        <button
          type="button"
          className={type === 'expense' ? 'active expense' : ''}
          onClick={() => changeType('expense')}
        >
          지출
        </button>
        <button
          type="button"
          className={type === 'income' ? 'active income' : ''}
          onClick={() => changeType('income')}
        >
          수입
        </button>
      </div>

      <div className="form-grid">
        <label>
          날짜
          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} required />
        </label>
        <label>
          분류
          <select value={category} onChange={(e) => setCategory(e.target.value)}>
            {CATEGORIES[type].map((c) => (
              <option key={c}>{c}</option>
            ))}
          </select>
        </label>
        <label>
          금액
          <input
            type="number"
            inputMode="numeric"
            min="1"
            placeholder="0"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            required
          />
        </label>
        <label>
          메모
          <input
            type="text"
            placeholder="예: 점심"
            value={memo}
            onChange={(e) => setMemo(e.target.value)}
          />
        </label>
      </div>

      <button type="submit" className="btn-primary" disabled={saving}>
        {saving ? '저장 중...' : '추가'}
      </button>
    </form>
  )
}
