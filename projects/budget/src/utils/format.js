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

// 구분(수입/지출)마다 고를 수 있는 분류
export const CATEGORIES = {
  expense: ['식비', '카페·간식', '교통', '쇼핑', '주거·통신', '의료', '문화·여가', '기타'],
  income: ['급여', '부수입', '용돈', '기타'],
}
