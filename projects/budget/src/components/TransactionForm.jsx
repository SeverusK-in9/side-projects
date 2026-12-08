import { useEffect, useRef, useState } from 'react'
import { today } from '../utils/format.js'

// 분류 선택칸에서 "직접 입력"을 뜻하는 값 (실제 분류 이름과 겹치지 않게 특이한 값으로)
const CUSTOM = '__custom__'

// 내역 입력 폼. editing(수정할 내역)이 있으면 "수정 모드"로 동작해요.
// App에서 key를 바꿔서 이 컴포넌트를 새로 만들기 때문에, 처음 값(useState)만 editing에서 가져오면 돼요.
// categories: { expense: [...], income: [...] } 기본 + 직접 만든 분류 목록
export default function TransactionForm({ editing, categories, onSubmit, onCancel }) {
  // 입력칸 하나하나가 상태예요. 입력하면 상태가 바뀌고, 상태가 입력칸에 다시 표시돼요.
  const [type, setType] = useState(editing?.type ?? 'expense')
  const [date, setDate] = useState(editing?.date ?? today())
  const [category, setCategory] = useState(editing?.category ?? categories.expense[0])
  const [customCategory, setCustomCategory] = useState('') // "직접 입력"을 골랐을 때 적는 새 분류
  const [amount, setAmount] = useState(editing ? String(editing.amount) : '')
  const [memo, setMemo] = useState(editing?.memo ?? '')

  const isCustom = category === CUSTOM

  // 저장 중에는 버튼을 잠깐 막아서 두 번 저장되지 않게 해요.
  const [saving, setSaving] = useState(false)

  // 수정 모드로 열리면 폼이 보이도록 스크롤해요. (휴대폰에서는 폼이 목록 위에 있어서)
  // ref는 jQuery의 $('#form')[0] 처럼 실제 DOM 요소를 직접 잡을 때 써요.
  const formRef = useRef(null)
  useEffect(() => {
    if (editing) formRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }, [editing])

  // 수입/지출을 바꾸면 분류 목록도 바뀌니까 첫 번째 분류로 맞춰줘요.
  function changeType(next) {
    setType(next)
    setCategory(categories[next][0])
    setCustomCategory('')
  }

  async function handleSubmit(e) {
    e.preventDefault() // 폼 제출 시 페이지가 새로고침되는 걸 막아요.
    const finalCategory = isCustom ? customCategory.trim() : category
    setSaving(true)
    const ok = await onSubmit({ type, date, category: finalCategory, amount: Number(amount), memo: memo.trim() })
    setSaving(false)
    // 추가에 성공했을 때만 입력칸을 비워요. (수정 성공 시에는 App이 폼을 새로 만들어요)
    if (ok && !editing) {
      setAmount('')
      setMemo('')
      // 직접 입력한 분류는 이제 목록에 생겼으니, 다음 입력도 그 분류로 이어서 할 수 있게 골라둬요.
      if (isCustom) {
        setCategory(finalCategory)
        setCustomCategory('')
      }
    }
  }

  const submitLabel = editing ? '수정 완료' : '추가'

  return (
    <form ref={formRef} className={`card form${editing ? ' form-editing' : ''}`} onSubmit={handleSubmit}>
      {editing && <p className="form-mode">내역 수정 중</p>}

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
            {categories[type].map((c) => (
              <option key={c}>{c}</option>
            ))}
            <option value={CUSTOM}>+ 직접 입력</option>
          </select>
          {isCustom && (
            <input
              type="text"
              placeholder="새 분류 이름"
              maxLength={30}
              value={customCategory}
              onChange={(e) => setCustomCategory(e.target.value)}
              pattern=".*\S.*"
              title="분류 이름을 입력해주세요."
              required
              autoFocus
            />
          )}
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

      <div className="form-actions">
        {editing && (
          <button type="button" className="btn-ghost" onClick={onCancel} disabled={saving}>
            취소
          </button>
        )}
        <button type="submit" className="btn-primary" disabled={saving}>
          {saving ? '저장 중...' : submitLabel}
        </button>
      </div>
    </form>
  )
}
