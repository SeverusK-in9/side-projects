// 일정 탭 계산: 하루치 일정 줄 만들기(항공편 + 일정 + 숙소 고정 일정), 동선 링크, 텍스트 복사
import { md, tripDays } from './date.js'
import { HOME_AIRPORTS } from './cities.js'
import { MODE_ICON } from './maps.js'
import { n0 } from './money.js'
import { round10, settle } from './settle.js'

export const PIN_LABEL = { out: '체크아웃', go: '숙소에서 출발', in: '체크인', back: '숙소로 복귀' }
export const PIN_EMPTY_TIME = { out: '시작', go: '시작', in: '도착 후', back: '마무리' }

// ===== 패키지 투어 코스 =====
// 두 가지로 적을 수 있어요.
//  1) 한 줄로: "유후인 → 긴린코 → 벳푸"
//  2) 예약 페이지 일정을 붙여 넣기: 줄마다 앞에 시각 (끝 시각은 있어도 되고 없어도 돼요)
//       07:40 하카타역 집결
//       10:20~10:50 벳푸 가마도 지옥
//       05:30 pm 중앙우체국 하차     ← am/pm도 알아들어요.
// → [{ time: '07:40', end: '', text: '하카타역 집결' }, ...]  (시각이 없으면 time: '')
const TIME = String.raw`(\d{1,2}):(\d{2})\s*(am|pm|AM|PM)?`
const STEP = new RegExp(String.raw`^${TIME}(?:\s*[~\-–]\s*${TIME})?\s*(.*)$`)

function hhmm(h, m, ap) {
  let hour = +h
  if (ap && /pm/i.test(ap) && hour < 12) hour += 12
  if (ap && /am/i.test(ap) && hour === 12) hour = 0
  return `${String(hour).padStart(2, '0')}:${m}`
}

export function courseSteps(it) {
  const raw = String(it.course || '').trim()
  if (!raw) return []
  // 줄바꿈이 있으면 줄마다, 없으면 → 나 쉼표로 나눠요.
  const parts = raw.includes('\n') ? raw.split('\n') : raw.split(/→|->|,/)
  return parts
    .map((line) => line.trim())
    .filter(Boolean)
    .map((line) => {
      const m = line.match(STEP)
      if (!m) return { time: '', end: '', text: line }
      const [, h1, m1, a1, h2, m2, a2, rest] = m
      return {
        time: hhmm(h1, m1, a1),
        end: h2 ? hhmm(h2, m2, a2 || a1) : '',
        text: rest.replace(/^[·:\-–\s]+/, '') || line,
      }
    })
}

// 코스의 장소 이름만 ["유후인", "긴린코", "벳푸"] (텍스트 복사 · 한눈에 탭 요약용)
// 일정표에 "10:20~10:50"처럼 머무는 시간이 적힌 줄이 있으면 그 줄(관광지)만 골라요.
// (집결 · 하차 줄은 빼고 짧게)
export function stops(it) {
  const steps = courseSteps(it)
  const sights = steps.filter((s) => s.end)
  return (sights.length ? sights : steps).map((s) => s.text)
}

// 투어 정보 한 줄: "집결 하카타역 · ○○여행사 · 예약번호 1234"
export function tourMeta(it) {
  return [it.meet ? '집결 ' + it.meet : '', it.op || '', it.conf ? '예약번호 ' + it.conf : '']
    .filter(Boolean)
    .join(' · ')
}

// 일정 링크: http(s)로 시작할 때만 링크로 써요. (javascript: 같은 주소는 무시 · 서버도 막아요)
export function safeLink(url) {
  const u = String(url || '').trim()
  return /^https?:\/\/\S+$/i.test(u) ? u : ''
}

export const byTime = (a, b) => (a.time || '99').localeCompare(b.time || '99')

// ===== 출국 날 시각 계산 =====
// 공항에는 국제선 2시간 · 국내선 1시간 전에 도착해요.
// 숙소에서 공항까지는 실제 이동 시간(Routes API, stores/transfer.js)을 10분 단위로 올려서 쓰고,
// 아직 모르면(숙소 좌표 없음 · 조회 전 · 브라우저 저장 모드) 1시간으로 잡아요.
export const TO_AIRPORT_MIN = 60
const DOMESTIC = new Set(HOME_AIRPORTS.map((a) => a.code))
export const airportLeadMin = (f) => (DOMESTIC.has(f.from) && DOMESTIC.has(f.to) ? 60 : 120)

// "10:00" ↔ 600(분). 자정을 넘겨 음수가 되면 계산하지 않아요. (null)
const toMin = (t) => (/^\d{2}:\d{2}$/.test(t || '') ? +t.slice(0, 2) * 60 + +t.slice(3) : null)
const fromMin = (m) =>
  m == null || m < 0
    ? null
    : `${String(Math.floor(m / 60)).padStart(2, '0')}:${String(m % 60).padStart(2, '0')}`

/**
 * 하루치 일정 줄을 시간순으로 만들어요.
 * - 항공편: 그날 출발하는 편
 * - 일정: 시간 없는 일정은 '98:00'으로 정렬해서 뒤쪽에
 * - 숙소 고정 일정(pin): 체크아웃 00:00 / 숙소에서 출발 00:01 / 체크인(도착 편 도착 시각 뒤) / 숙소로 복귀 99:99
 */
// 그날 출국(여행지에서 떠나는) 편 중 가장 이른 것 → 공항 도착 시각을 계산해요.
function departureOf(day, trip, flights) {
  return flights
    .filter((f) => f.date === day && f.dep && (f.from === trip.airport || f.dir === '오는 편'))
    .sort((a, b) => a.dep.localeCompare(b.dep))[0]
}

/**
 * 이동 시간을 알아야 하는 [숙소, 공항 코드] 목록: 체크아웃 날에 출국편이 있는 숙소
 * (화면이 미리 stores/transfer.js의 ensureTransfer로 조회해 둬요.)
 */
export function checkoutTransfers(trip, flights, hotels) {
  return hotels
    .filter((ho) => ho.out)
    .map((ho) => [ho, departureOf(ho.out, trip, flights)?.from])
    .filter(([, code]) => code)
}

/**
 * transferOf(숙소, 공항 코드) → { mode, minutes } 또는 null : 숙소→공항 실제 이동 시간 (없으면 1시간)
 */
export function buildDayRows(day, trip, flights, hotels, items, transferOf = () => null) {
  const fls = flights.filter((f) => f.date === day)
  const arrF = fls
    .filter((f) => f.to === trip.airport || f.dir === '가는 편')
    .sort((a, b) => (b.dep || '').localeCompare(a.dep || ''))[0]

  const depF = departureOf(day, trip, flights)
  const atAirport = depF ? toMin(depF.dep) - airportLeadMin(depF) : null
  const airportRow =
    depF && atAirport >= 0
      ? {
          key: 'ap-' + depF.id,
          ap: depF,
          time: fromMin(atAirport),
          show: fromMin(atAirport),
          note: `${depF.from} · 출발 ${airportLeadMin(depF) / 60}시간 전`,
        }
      : null

  const pins = []
  for (const ho of hotels) {
    if (!ho.in || !ho.out) continue
    if (day === ho.out) pins.push(checkoutPin(ho, atAirport, depF && transferOf(ho, depF.from)))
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
    ...(airportRow ? [airportRow] : []),
    ...fls.map((f) => ({ key: 'fl-' + f.id, fl: f, time: f.dep })),
    ...items
      .filter((x) => x.date === day)
      .map((x) => ({ key: 'it-' + x.id, it: x, time: x.time || '98:00' })),
    ...pins.map((p) => ({ ...p, key: `pin-${p.pin.id}-${p.kind}` })),
  ].sort((a, b) => (a.time || '').localeCompare(b.time || ''))
}

/**
 * 체크아웃 줄
 * - 출국편이 없거나 시간이 넉넉하면: 체크아웃 마감 시각을 맨 위에 보여줘요.
 * - 마감 시각까지 있으면 비행기를 놓치는 날: "공항 도착 - 이동 시간"으로 당겨서 보여주고 이유를 같이 적어요.
 *   이동 시간은 실제 값(10분 단위로 올림)이 있으면 그걸, 없으면 1시간
 */
function checkoutPin(ho, atAirport, transfer) {
  const pin = { pin: ho, kind: 'out', time: '00:00', show: ho.coutT || '' }
  const move = transfer?.minutes ? Math.ceil(transfer.minutes / 10) * 10 : TO_AIRPORT_MIN
  const leaveBy = atAirport == null ? null : atAirport - move
  if (leaveBy == null || leaveBy < 0) return pin
  const deadline = toMin(ho.coutT)
  if (deadline != null && deadline <= leaveBy) return pin // 마감 전에 나가도 충분해요.
  const t = fromMin(leaveBy)
  const why = transfer?.minutes
    ? `공항까지 ${MODE_ICON[transfer.mode] || ''} 약 ${move}분`.replace('  ', ' ')
    : '출국 시각 기준'
  return {
    ...pin,
    time: t,
    show: t,
    note: ho.coutT ? `체크아웃 마감 ${ho.coutT} · ${why}` : why,
  }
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
      // 투어는 집결지까지만 내가 가요. (코스는 버스가 데려다줘요) 해산도 보통 집결지 근처
      const meet = r.it.addr || (r.it.meet && `${r.it.meet} ${dest}`)
      if (meet) add(meet)
    } else if (r.it && (r.it.addr || r.it.title)) add(r.it.addr || `${r.it.title} ${dest}`)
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

// 구글맵 검색 링크. 장소 ID가 있으면 검색 목록 대신 그 장소를 바로 열어요.
export const mapSearchUrl = (q, placeId) =>
  'https://www.google.com/maps/search/?api=1&query=' +
  encodeURIComponent(q) +
  (placeId ? '&query_place_id=' + encodeURIComponent(placeId) : '')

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
