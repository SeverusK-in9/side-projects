// Spring Boot 서버(trip-api)와 주고받는 부분만 모아둔 파일
// 화면은 이 파일을 직접 쓰지 않고 stores/planner.js를 거쳐요. (Controller → Service → 여기가 DAO 역할)
//
// 서버와 화면의 값 모양이 조금 달라서 여기서 맞춰줘요.
//  - id: 서버는 숫자(1), 화면은 주소(/trips/1)와 비교하기 쉽게 문자열('1')
//  - 빈 값: 서버는 null, 화면 입력칸은 '' (빈 문자열)

export const API_URL = import.meta.env.VITE_API_URL // 없으면 브라우저 저장 모드

// ===== 값 모양 바꾸기 =====

// 서버 → 화면: id는 문자열로, null은 ''로
function fromServer(doc) {
  const out = {}
  for (const [k, v] of Object.entries(doc)) out[k] = v === null ? '' : v
  out.id = String(doc.id)
  if (doc.trip != null) out.trip = String(doc.trip)
  return out
}

// 화면 → 서버: ''는 null로, 화면에서만 쓰는 값(id, trip, ts)은 빼고 보내요.
function toServer(doc) {
  const out = {}
  for (const [k, v] of Object.entries(doc)) {
    if (k === 'id' || k === 'trip' || k === 'ts') continue
    out[k] = v === '' ? null : v
  }
  return out
}

// ===== 로그인 출입증(JWT) =====
// 로그인하면 서버가 준 출입증을 브라우저에 저장해두고, 모든 요청에 붙여 보내요.
// (세션 쿠키 대신 "Authorization: Bearer 출입증" 헤더. 서버 주소가 달라도 동작해요.)
const TOKEN_KEY = 'planner.token'

function readToken() {
  try {
    return localStorage.getItem(TOKEN_KEY) || ''
  } catch {
    return ''
  }
}

let token = readToken()
let onExpired = () => {}

export const hasToken = () => !!token

export function setToken(value) {
  token = value || ''
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token)
    else localStorage.removeItem(TOKEN_KEY)
  } catch {
    // 저장 못 해도 이번 화면에서는 로그인 상태로 동작해요.
  }
}

// 출입증이 만료됐거나 틀렸을 때(401) 부를 함수 (store가 로그인 화면으로 바꿔요)
export function whenExpired(fn) {
  onExpired = fn
}

// ===== fetch 공통 =====

// 모든 서버 호출이 여기를 지나가요. 출입증을 붙이고, 401이면 로그인 화면으로 보내요.
async function send(method, path, body) {
  const headers = {}
  if (token) headers.Authorization = `Bearer ${token}`
  // 보낼 값이 있을 때(POST · PUT)만 JSON 본문을 붙여요.
  const options = body
    ? {
        method,
        headers: { ...headers, 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      }
    : { method, headers }
  const res = await fetch(API_URL + path, options)
  if (res.status === 401 && token) {
    setToken('')
    onExpired()
  }
  return res
}

// 실패하면 서버가 보낸 message(예: "보기 전용 여행이에요.")를 담아서 던져요.
async function fail(res, fallback) {
  const data = await res.json().catch(() => ({}))
  const err = new Error(data.message || `${fallback} (${res.status})`)
  err.status = res.status
  throw err
}

async function request(method, path, body) {
  const res = await send(method, path, body)
  if (!res.ok) await fail(res, `${method} ${path}`)
  return res.status === 204 ? null : res.json()
}

// ===== 로그인 =====

// 구글 로그인 버튼이 준 증명서(credential) → { token, user }
export const loginWithGoogle = (credential) => request('POST', '/api/auth/google', { credential })

// 저장해둔 출입증이 아직 유효한지 확인하고 내 정보를 받아요.
export const fetchMe = () => request('GET', '/api/auth/me')

// ===== 여행 =====

export const fetchTrips = async () => (await request('GET', '/api/trips')).map(fromServer)

export const createTrip = async (fields, copyCheckFrom) =>
  fromServer(
    await request(
      'POST',
      '/api/trips' + (copyCheckFrom ? `?copyCheckFrom=${copyCheckFrom}` : ''),
      toServer(fields),
    ),
  )

export const updateTrip = async (id, fields) =>
  fromServer(await request('PUT', `/api/trips/${id}`, toServer(fields)))

export const deleteTrip = (id) => request('DELETE', `/api/trips/${id}`)

// ===== 여행에 딸린 목록 (col: flights · hotels · items · check · expenses) =====

export const fetchList = async (col, tripId) =>
  (await request('GET', `/api/trips/${tripId}/${col}`)).map(fromServer)

export const createDoc = async (col, tripId, fields) =>
  fromServer(await request('POST', `/api/trips/${tripId}/${col}`, toServer(fields)))

export const updateDoc = async (col, tripId, id, fields) =>
  fromServer(await request('PUT', `/api/trips/${tripId}/${col}/${id}`, toServer(fields)))

export const deleteDoc = (col, tripId, id) => request('DELETE', `/api/trips/${tripId}/${col}/${id}`)

// ===== 항공편 스케줄 조회 (편명 + 날짜) =====
// 서버가 외부 API(AeroDataBox)를 대신 불러줘요. 못 찾으면 null
export async function lookupFlight(no, date) {
  const res = await send(
    'GET',
    `/api/flight-lookup?no=${encodeURIComponent(no)}&date=${encodeURIComponent(date)}`,
  )
  if (res.status === 404) return null
  if (!res.ok) await fail(res, '조회 실패')
  return res.json()
}

// ===== 장소 검색 (숙소 등) =====
// 서버가 Google Places API를 대신 불러줘요. 결과: [{ placeId, name, addr, lat, lng }]
export async function searchPlaces(q, type) {
  const params = new URLSearchParams({ q })
  if (type) params.set('type', type)
  const res = await send('GET', `/api/place-search?${params}`)
  if (!res.ok) await fail(res, '검색 실패')
  return res.json()
}

// ===== 숙소 근처 장소 =====
// type: 'convenience_store' · 'restaurant' · 'cafe' → 가까운 순 [{ placeId, name, lat, lng, rating, reviews, meters }]
export async function nearbyPlaces(lat, lng, type, count = 3) {
  const params = new URLSearchParams({ lat, lng, type, count })
  const res = await send('GET', `/api/place-nearby?${params}`)
  if (!res.ok) await fail(res, '주변 검색 실패')
  return res.json()
}

// ===== 구간별 이동 경로 =====
// 순서대로 이을 지점 [{ lat, lng }] → 구간마다 { mode, minutes, meters, polyline }
export async function routeLegs(points) {
  const res = await send('POST', '/api/route-legs', {
    points: points.map(({ lat, lng }) => ({ lat, lng })),
  })
  if (!res.ok) await fail(res, '경로 조회 실패')
  return res.json()
}

// ===== 공유 (일행 · 초대 링크) =====
// role 값: 서버로 보낼 때는 'EDITOR' · 'VIEWER', 받을 때는 'owner' · 'editor' · 'viewer'

export const fetchTrip = async (id) => fromServer(await request('GET', `/api/trips/${id}`))

export const fetchMembers = (tripId) => request('GET', `/api/trips/${tripId}/members`)

export const changeMemberRole = (tripId, userId, role) =>
  request('PUT', `/api/trips/${tripId}/members/${userId}`, { role: role.toUpperCase() })

export const removeMember = (tripId, userId) =>
  request('DELETE', `/api/trips/${tripId}/members/${userId}`)

export const fetchInvites = (tripId) => request('GET', `/api/trips/${tripId}/invites`)

export const createInvite = (tripId, role) =>
  request('POST', `/api/trips/${tripId}/invites`, { role: role.toUpperCase() })

export const deleteInvite = (tripId, code) =>
  request('DELETE', `/api/trips/${tripId}/invites/${encodeURIComponent(code)}`)

// 초대 링크를 연 사람: 어떤 여행인지 미리보기 (로그인 전에도 돼요)
export const previewInvite = (code) => request('GET', `/api/invites/${encodeURIComponent(code)}`)

export const acceptInvite = async (code) =>
  fromServer(await request('POST', `/api/invites/${encodeURIComponent(code)}/accept`))
