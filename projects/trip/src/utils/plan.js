// 일정 탭 계산: 하루치 일정 줄 만들기(항공편 + 일정 + 숙소 고정 일정), 동선 링크, 텍스트 복사
import { md, tripDays } from './date.js'
import { n0 } from './money.js'
import { round10, settle } from './settle.js'

export const PIN_LABEL = { out: '체크아웃', go: '숙소에서 출발', in: '체크인', back: '숙소로 복귀' }
export const PIN_EMPTY_TIME = { out: '시작', go: '시작', in: '도착 후', back: '마무리' }

// 투어 코스 "유후인 → 긴린코 → 벳푸" → ["유후인", "긴린코", "벳푸"]
export const stops = (it) =>
  String(it.course || '')
    .split(/→|->|\n|,/)
    .map((s) => s.trim())
    .filter(Boolean)

// 투어 정보 한 줄: "집결 하카타역 · ○○여행사 · 예약번호 1234"
export function tourMeta(it) {
  return [it.meet ? '집결 ' + it.meet : '', it.op || '', it.conf ? '예약번호 ' + it.conf : '']
    .filter(Boolean)
    .join(' · ')
}

export const byTime = (a, b) => (a.time || '99').localeCompare(b.time || '99')

/**
 * 하루치 일정 줄을 시간순으로 만들어요.
 * - 항공편: 그날 출발하는 편
 * - 일정: 시간 없는 일정은 '98:00'으로 정렬해서 뒤쪽에
 * - 숙소 고정 일정(pin): 체크아웃 00:00 / 숙소에서 출발 00:01 / 체크인(도착 편 도착 시각 뒤) / 숙소로 복귀 99:99
 */
export function buildDayRows(day, trip, flights, hotels, items) {
  const fls = flights.filter((f) => f.date === day)
  const arrF = fls
    .filter((f) => f.to === trip.airport || f.dir === '가는 편')
    .sort((a, b) => (b.dep || '').localeCompare(a.dep || ''))[0]

  const pins = []
  for (const ho of hotels) {
    if (!ho.in || !ho.out) continue
    if (day === ho.out) pins.push({ pin: ho, kind: 'out', time: '00:00', show: ho.coutT || '' })
    if (ho.in < day && day < ho.out) pins.push({ pin: ho, kind: 'go', time: '00:01', show: '' })
    if (day === ho.in)
      pins.push({
        pin: ho,
        kind: 'in',
        time: arrF ? (arrF.arr || arrF.dep || '') + '~' : ho.cinT || '15:00',
        show: ho.cinT || '',
      })
    if (ho.in <= day && day < ho.out) pins.push({ pin: ho, kind: 'back', time: '99:99', show: '' })
  }

  return [
    ...fls.map((f) => ({ key: 'fl-' + f.id, fl: f, time: f.dep })),
    ...items
      .filter((x) => x.date === day)
      .map((x) => ({ key: 'it-' + x.id, it: x, time: x.time || '98:00' })),
    ...pins.map((p) => ({ ...p, key: `pin-${p.pin.id}-${p.kind}` })),
  ].sort((a, b) => (a.time || '').localeCompare(b.time || ''))
}

/** 그날 장소를 순서대로 이은 구글맵 길찾기 링크 (2곳 이상일 때만, 최대 10곳) */
export function routeLink(rows, trip) {
  const dest = trip.dest || ''
  const P = []
  const add = (q) => {
    q = q.trim()
    if (q && P[P.length - 1] !== q) P.push(q)
  }
  for (const r of rows) {
    if (r.pin) add(r.pin.addr || `${r.pin.name || ''} ${dest}`)
    else if (r.fl)
      add((r.fl.to === trip.airport || r.fl.dir === '가는 편' ? r.fl.to : r.fl.from) + ' airport')
    else if (r.it && r.it.cat === '투어') {
      // 투어는 집결지 → 코스 → 다시 집결지(해산)
      if (r.it.meet) add(`${r.it.meet} ${dest}`)
      stops(r.it).forEach((s) => add(`${s} ${dest}`))
      if (r.it.meet) add(`${r.it.meet} ${dest}`)
    } else if (r.it && r.it.title) add(`${r.it.title} ${dest}`)
  }
  if (P.length < 2) return null

  const st = P.slice(0, 10)
  const o = st[0]
  const d = st[st.length - 1]
  const w = st.slice(1, -1)
  const url =
    'https://www.google.com/maps/dir/?api=1&origin=' +
    encodeURIComponent(o) +
    '&destination=' +
    encodeURIComponent(d) +
    (w.length ? '&waypoints=' + encodeURIComponent(w.join('|')) : '') +
    '&travelmode=transit'
  return { url, count: st.length, cut: P.length > 10 }
}

export const mapSearchUrl = (q) =>
  'https://www.google.com/maps/search/?api=1&query=' + encodeURIComponent(q)

/** 카톡에 붙여 넣을 일정 요약 텍스트 (정산 결과 포함) */
export function buildShareText(trip, flights, hotels, items, expenses = []) {
  const L = [`[${trip.title}] ${md(trip.start)} – ${md(trip.end)}`]
  for (const f of flights)
    L.push(`✈ ${f.dir} ${md(f.date)} ${f.from} ${f.dep} → ${f.to} ${f.arr} ${f.air} ${f.no}`)
  for (const h of hotels) L.push(`숙소 ${h.name} (${md(h.in)}–${md(h.out)})`)
  tripDays(trip.start, trip.end).forEach((d, i) => {
    L.push('', `Day ${i + 1} ${md(d)}`)
    items
      .filter((x) => x.date === d)
      .sort(byTime)
      .forEach((x) =>
        L.push(
          `- ${x.time || '--:--'}${x.endT ? '~' + x.endT : ''} ${x.title}` +
            (x.cat === '투어' && x.course ? ` [${stops(x).join(' → ')}]` : '') +
            (x.memo ? ` (${x.memo})` : ''),
        ),
      )
  })
  const { tr } = settle(trip, expenses)
  if (tr.length) {
    L.push('', '[정산]')
    tr.forEach(([a, b, x]) => L.push(`${a} → ${b} ${n0(round10(x))}원`))
  }
  return L.join('\n')
}
