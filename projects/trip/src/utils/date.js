// 날짜 도우미. 날짜는 "2027-01-22", 시각은 "09:30" 같은 문자열로 다뤄요.

const WD = '일월화수목금토'

// "2027-01-22" → 그 날 0시 Date (내 PC 시간 기준). 비어 있으면 null
// new Date("2027-01-22")는 UTC 기준이라 한국에서는 오전 9시가 돼서 직접 나눠서 만들어요.
export function pd(s) {
  const [y, m, d] = String(s || '')
    .split('-')
    .map(Number)
  return y ? new Date(y, m - 1, d) : null
}

// Date → "2027-01-22"
export function fmt(d) {
  return (
    d.getFullYear() +
    '-' +
    String(d.getMonth() + 1).padStart(2, '0') +
    '-' +
    String(d.getDate()).padStart(2, '0')
  )
}

export const todayStr = () => fmt(new Date())

// "2027-01-22" → "1/22(금)"
export function md(s) {
  const d = pd(s)
  return d ? `${d.getMonth() + 1}/${d.getDate()}(${WD[d.getDay()]})` : ''
}

// 여행 기간의 날짜 목록 (최대 30일)
export function tripDays(start, end) {
  const a = pd(start)
  const b = pd(end)
  const out = []
  if (!a || !b || b < a) return out
  for (const d = new Date(a); d <= b && out.length < 30; d.setDate(d.getDate() + 1)) {
    out.push(fmt(d))
  }
  return out
}

// 두 날짜 사이의 박 수
export function nights(from, to) {
  const a = pd(from)
  const b = pd(to)
  return a && b ? Math.max(0, Math.round((b - a) / 864e5)) : 0
}

// 헤더 오른쪽 큰 글씨: D-12 / 2일차 / 완료
export function dday(start, end) {
  const t = new Date()
  t.setHours(0, 0, 0, 0)
  const a = pd(start)
  const b = pd(end)
  if (!a) return { big: 'D-?', label: '출발일 미정' }
  const n = Math.round((a - t) / 864e5)
  if (n > 0) return { big: 'D-' + n, label: '출발까지' }
  if (b && t <= b) return { big: 1 - n + '일차', label: '여행 중' }
  return { big: '완료', label: '다녀온 여행' }
}
