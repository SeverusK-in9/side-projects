// Google 지도 (Maps JavaScript API) 불러오기 + 하루 일정 → 지도 핀 목록 만들기
//
// 지도는 브라우저에서 바로 그려야 해서 브라우저용 키를 따로 써요. (VITE_GOOGLE_MAPS_KEY, .env.local)
// 이 키는 화면 코드에 들어가니 Google Cloud에서 "웹사이트 주소 제한 + Maps JavaScript API만"으로 잠가둬요.
// (숙소 · 장소 검색에 쓰는 서버용 키와는 다른 키예요)

export const MAPS_KEY = import.meta.env.VITE_GOOGLE_MAPS_KEY
// 핀(AdvancedMarker)을 쓰려면 지도 ID가 필요해요. 없으면 Google이 제공하는 테스트용 ID를 써요.
export const MAP_ID = import.meta.env.VITE_GOOGLE_MAP_ID || 'DEMO_MAP_ID'

let loading = null

// 지도 스크립트는 한 번만 불러와요. (jQuery 시절 <script> 태그를 동적으로 넣는 것과 같아요)
export function loadMaps() {
  if (!MAPS_KEY)
    return Promise.reject(new Error('지도 키(VITE_GOOGLE_MAPS_KEY)가 설정되지 않았어요.'))
  if (window.google?.maps?.importLibrary) return Promise.resolve(window.google.maps)
  loading ??= new Promise((resolve, reject) => {
    const cb = '__tripMapsReady'
    window[cb] = () => resolve(window.google.maps)
    const s = document.createElement('script')
    s.src =
      'https://maps.googleapis.com/maps/api/js?' +
      new URLSearchParams({
        key: MAPS_KEY,
        v: 'weekly',
        language: 'ko',
        region: 'KR',
        loading: 'async',
        callback: cb,
      })
    s.async = true
    s.onerror = () => {
      loading = null // 다음에 다시 시도
      reject(new Error('지도를 불러오지 못했어요. 인터넷 연결이나 키 설정을 확인해주세요.'))
    }
    document.head.append(s)
  })
  return loading
}

// 이동 수단 아이콘 (Routes API의 travelMode)
export const MODE_ICON = { TRANSIT: '🚇', WALK: '🚶', DRIVE: '🚗' }

// 23 → "23분", 75 → "1시간 15분"
export const minText = (m) =>
  m >= 60 ? `${Math.floor(m / 60)}시간${m % 60 ? ` ${m % 60}분` : ''}` : `${m}분`

// 분류 태그와 같은 색 (main.css .tag.관광 등)
export const CAT_COLOR = {
  관광: '#2f7a52',
  식사: '#c2410c',
  쇼핑: '#7c3aed',
  이동: '#2563eb',
  투어: '#0e7490',
  숙소: '#d6336c',
  기타: '#646b80',
}

const hasPos = (x) => x && x.lat !== '' && x.lat != null && x.lng !== '' && x.lng != null

// 항공편이 있는 날 지도에 넣을 공항 코드: 도착하는 날은 도착 공항, 떠나는 날은 출발 공항 (여행지 쪽 공항)
export function flightAirport(f, trip) {
  if (f.to === trip.airport || f.dir === '가는 편') return f.to || null
  if (f.from === trip.airport || f.dir === '오는 편') return f.from || null
  return null
}

/**
 * 하루치 일정 줄(buildDayRows 결과) → 지도 핀과 동선
 * - 숙소: 'H' 분홍 핀 (출발 · 복귀처럼 같은 숙소가 여러 번 나와도 핀은 하나, 동선에는 처음과 끝 모두)
 * - 일정: 좌표가 있는 것만 1, 2, 3… 번호 핀 (분류 색)
 * - 공항: 항공편이 있는 날 '✈' 남색 핀 (좌표는 airportPos(코드)로 받아요. 모르면 빠져요)
 * 반환: { markers: [{ lat, lng, label, color, title, time }], path: [{ lat, lng, label }], missing: 좌표 없는 일정 수 }
 */
export function buildMapPoints(rows, trip = {}, airportPos = () => null) {
  const markers = []
  const path = []
  const seenHotel = new Set()
  let n = 0
  let missing = 0

  const seenAirport = new Set()
  for (const r of rows) {
    if (r.fl) {
      const code = flightAirport(r.fl, trip)
      const ap = code && airportPos(code)
      if (!ap) continue
      const pos = { lat: +ap.lat, lng: +ap.lng }
      if (!seenAirport.has(code)) {
        seenAirport.add(code)
        markers.push({ ...pos, label: '✈', color: '#1d2b5a', title: `${code} 공항`, time: '' })
      }
      path.push({ ...pos, label: '✈' })
    } else if (r.pin) {
      const ho = r.pin
      if (!hasPos(ho)) continue
      const pos = { lat: +ho.lat, lng: +ho.lng }
      if (!seenHotel.has(ho.id)) {
        seenHotel.add(ho.id)
        markers.push({ ...pos, label: 'H', color: CAT_COLOR.숙소, title: ho.name, time: '' })
      }
      path.push({ ...pos, label: 'H' })
    } else if (r.it) {
      if (!hasPos(r.it)) {
        missing++
        continue
      }
      const pos = { lat: +r.it.lat, lng: +r.it.lng }
      n++
      markers.push({
        ...pos,
        label: String(n),
        color: CAT_COLOR[r.it.cat] || CAT_COLOR.기타,
        title: r.it.title,
        time: r.it.time || '',
      })
      path.push({ ...pos, label: String(n) })
    }
  }
  // 같은 자리가 연달아 나오면(숙소 출발 → 숙소) 동선에서 하나로 줄여요.
  const dedup = path.filter(
    (p, i) => i === 0 || p.lat !== path[i - 1].lat || p.lng !== path[i - 1].lng,
  )
  return { markers, path: dedup, missing }
}
