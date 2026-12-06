import { useEffect, useState } from 'react'
import CategoryChart from './components/CategoryChart.jsx'
import MonthNav from './components/MonthNav.jsx'
import Summary from './components/Summary.jsx'
import TransactionForm from './components/TransactionForm.jsx'
import TransactionList from './components/TransactionList.jsx'
import { today } from './utils/format.js'
import './App.css'

// 처음 화면에 보여줄 예시 데이터
const SAMPLE = [
  { id: 1, date: '2026-12-01', type: 'income', category: '급여', amount: 3000000, memo: '12월 급여' },
  { id: 2, date: '2026-12-02', type: 'expense', category: '식비', amount: 12000, memo: '점심' },
  { id: 3, date: '2026-12-03', type: 'expense', category: '교통', amount: 55000, memo: '교통카드 충전' },
]

// 브라우저 저장소(localStorage)에 저장할 때 쓰는 이름
const STORAGE_KEY = 'budget.transactions'

// 저장된 내역을 불러와요. 저장된 게 없으면 예시 데이터로 시작해요.
function loadTransactions() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return saved ? JSON.parse(saved) : SAMPLE
  } catch {
    // 시크릿 모드 등 저장소를 못 쓰는 환경이면 예시 데이터로 시작해요.
    return SAMPLE
  }
}

function App() {
  // 가계부 내역 목록(상태). 이 값이 바뀌면 React가 화면을 알아서 다시 그려요.
  // useState에 함수를 넘기면 처음 한 번만 실행돼요. (매번 저장소를 읽지 않도록)
  const [transactions, setTransactions] = useState(loadTransactions)

  // 지금 보고 있는 달 ("2026-12" 형태). 처음엔 이번 달로 시작해요.
  const [month, setMonth] = useState(() => today().slice(0, 7))

  // transactions가 바뀔 때마다 저장소에 저장해요.
  // 두 번째 인자 [transactions]가 "이 값이 바뀌면 실행해라"라는 뜻이에요.
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(transactions))
    } catch {
      // 저장소를 못 쓰는 환경이면 저장만 건너뛰어요.
    }
  }, [transactions])

  // 내역 추가: 기존 목록을 직접 고치지 않고, 새 배열을 만들어서 바꿔요.
  // 다른 달 날짜로 추가하면 그 달로 이동해서 바로 보이게 해요.
  function addTransaction(item) {
    setTransactions((prev) => [{ ...item, id: Date.now() }, ...prev])
    setMonth(item.date.slice(0, 7))
  }

  // 내역 삭제: 해당 id만 빼고 새 배열을 만들어요.
  function deleteTransaction(id) {
    setTransactions((prev) => prev.filter((t) => t.id !== id))
  }

  // 선택한 달의 내역만 골라내요. 따로 저장하지 않고 그릴 때마다 계산해요.
  const monthly = transactions.filter((t) => t.date.startsWith(month))

  // 이월 금액: 선택한 달 "이전"의 모든 수입 - 모든 지출
  // "2026-11" < "2026-12" 처럼 "연-월" 문자열은 크기 비교로 앞뒤를 알 수 있어요.
  const carryOver = transactions
    .filter((t) => t.date.slice(0, 7) < month)
    .reduce((sum, t) => sum + (t.type === 'income' ? t.amount : -t.amount), 0)

  return (
    <div className="app">
      <header className="app-header">
        <h1>가계부</h1>
        <p>수입과 지출을 기록해보세요.</p>
      </header>

      {/* 각 컴포넌트에 필요한 값과 함수를 props로 넘겨줘요. */}
      <MonthNav month={month} onChange={setMonth} />
      <Summary transactions={monthly} carryOver={carryOver} />
      {/* 넓은 화면에서는 왼쪽(입력·차트) / 오른쪽(목록) 2단, 좁은 화면에서는 1단으로 보여줘요. */}
      <div className="layout">
        <div className="layout-side">
          <TransactionForm onAdd={addTransaction} />
          <CategoryChart transactions={monthly} />
        </div>
        <div className="layout-main">
          <TransactionList transactions={monthly} onDelete={deleteTransaction} />
        </div>
      </div>
    </div>
  )
}

export default App
