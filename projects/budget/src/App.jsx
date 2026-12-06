import { useEffect, useState } from 'react'
import Summary from './components/Summary.jsx'
import TransactionForm from './components/TransactionForm.jsx'
import TransactionList from './components/TransactionList.jsx'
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
  function addTransaction(item) {
    setTransactions((prev) => [{ ...item, id: Date.now() }, ...prev])
  }

  // 내역 삭제: 해당 id만 빼고 새 배열을 만들어요.
  function deleteTransaction(id) {
    setTransactions((prev) => prev.filter((t) => t.id !== id))
  }

  return (
    <div className="app">
      <header className="app-header">
        <h1>가계부</h1>
        <p>수입과 지출을 기록해보세요.</p>
      </header>

      {/* 각 컴포넌트에 필요한 값과 함수를 props로 넘겨줘요. */}
      <Summary transactions={transactions} />
      <TransactionForm onAdd={addTransaction} />
      <TransactionList transactions={transactions} onDelete={deleteTransaction} />
    </div>
  )
}

export default App
