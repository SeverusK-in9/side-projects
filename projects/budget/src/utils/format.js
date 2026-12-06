// 숫자를 "12,000원" 형태로 바꿔요.
export function formatWon(amount) {
  return amount.toLocaleString('ko-KR') + '원'
}

// 오늘 날짜를 "2026-12-06" 형태로 돌려줘요. (내 PC 시간 기준)
export function today() {
  const d = new Date()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${month}-${day}`
}

// "2026-12"에서 diff개월 앞뒤로 이동한 달을 돌려줘요. (예: diff = -1 이면 "2026-11")
export function shiftMonth(month, diff) {
  const [year, mon] = month.split('-').map(Number)
  const d = new Date(year, mon - 1 + diff, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

// "2026-12"를 "2026년 12월"로 바꿔요.
export function formatMonth(month) {
  const [year, mon] = month.split('-')
  return `${year}년 ${Number(mon)}월`
}

// 구분(수입/지출)마다 고를 수 있는 분류
export const CATEGORIES = {
  expense: ['식비', '카페·간식', '교통', '쇼핑', '주거·통신', '의료', '문화·여가', '기타'],
  income: ['급여', '부수입', '용돈', '기타'],
}
