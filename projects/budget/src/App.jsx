import { useEffect, useState } from 'react'
import { transactionStore, usingApi } from './api/transactions.js'
import CategoryChart from './components/CategoryChart.jsx'
import MonthNav from './components/MonthNav.jsx'
import Summary from './components/Summary.jsx'
import TransactionForm from './components/TransactionForm.jsx'
import TransactionList from './components/TransactionList.jsx'
import { today } from './utils/format.js'
import './App.css'

function App() {
  // 가계부 내역 목록(상태). 이 값이 바뀌면 React가 화면을 알아서 다시 그려요.
  const [transactions, setTransactions] = useState([])

  // 불러오기 상태: 'loading'(불러오는 중) / 'ready'(완료) / 'error'(실패)
  const [status, setStatus] = useState('loading')

  // 화면 위쪽에 보여줄 오류 메시지
  const [error, setError] = useState('')

  // "다시 시도" 버튼을 누를 때마다 숫자를 올려서 불러오기를 다시 실행해요.
  const [reloadKey, setReloadKey] = useState(0)

  // 지금 보고 있는 달 ("2026-12" 형태). 처음엔 이번 달로 시작해요.
  const [month, setMonth] = useState(() => today().slice(0, 7))

  // 화면이 처음 뜰 때(그리고 다시 시도할 때) 내역을 불러와요.
  // jQuery의 $(document).ready(() => $.ajax(...)) 와 같은 자리예요.
  useEffect(() => {
    let ignore = false // 화면이 사라진 뒤 늦게 온 응답은 무시하려는 표시
    transactionStore
      .list()
      .then((list) => {
        if (ignore) return
        setTransactions(list)
        setStatus('ready')
      })
      .catch((e) => {
        if (ignore) return
        setError(e.message)
        setStatus('error')
      })
    return () => {
      ignore = true
    }
  }, [reloadKey])

  // 다시 시도: "불러오는 중"으로 바꾸고 불러오기를 다시 실행해요.
  function retry() {
    setStatus('loading')
    setReloadKey((k) => k + 1)
  }

  // 내역 추가: 저장에 성공하면 돌려받은 내역(id 포함)을 목록 맨 앞에 붙여요.
  // 성공 여부를 돌려줘서, 실패하면 입력 폼을 지우지 않게 해요.
  async function addTransaction(item) {
    try {
      const saved = await transactionStore.create(item)
      setTransactions((prev) => [saved, ...prev])
      setMonth(item.date.slice(0, 7)) // 다른 달 날짜로 추가하면 그 달로 이동
      setError('')
      return true
    } catch (e) {
      setError(`저장하지 못했어요. ${e.message}`)
      return false
    }
  }

  // 내역 삭제: 저장소에서 지운 다음 화면 목록에서도 빼요.
  async function deleteTransaction(id) {
    try {
      await transactionStore.remove(id)
      setTransactions((prev) => prev.filter((t) => t.id !== id))
      setError('')
    } catch (e) {
      setError(`삭제하지 못했어요. ${e.message}`)
    }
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
        <p>
          수입과 지출을 기록해보세요.
          <span className="storage-badge">{usingApi ? '서버(DB)에 저장' : '이 브라우저에 저장'}</span>
        </p>
      </header>

      {status === 'loading' && <section className="card notice">내역을 불러오는 중이에요...</section>}

      {status === 'error' && (
        <section className="card notice notice-error">
          <p>내역을 불러오지 못했어요. 서버가 켜져 있는지 확인해주세요.</p>
          <p className="notice-detail">{error}</p>
          <button type="button" className="btn-primary" onClick={retry}>
            다시 시도
          </button>
        </section>
      )}

      {status === 'ready' && (
        <>
          {error && <section className="card notice notice-error">{error}</section>}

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
        </>
      )}
    </div>
  )
}

export default App
