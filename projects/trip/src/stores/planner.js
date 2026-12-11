// 플래너 데이터 저장소 (Pinia)
// 여행, 항공편, 숙소, 일정, 준비물, 지출을 한곳에 모아두고 화면들이 같이 써요.
// Spring으로 치면 화면들이 같이 쓰는 싱글톤 @Service 역할이에요.
//
// 저장 위치는 두 가지예요.
//  - VITE_API_URL 설정이 있으면: Spring Boot 서버(DB)에 저장 (api/planner.js)
//  - 없으면: 이 브라우저(localStorage)에 저장 (GitHub Pages 데모용)
// 화면은 어느 쪽인지 몰라도 돼요. 아래 함수들만 쓰면 돼요.
import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { todayStr } from '@/utils/date.js'
import * as api from '@/api/planner.js'
import { SAMPLE } from './sample.js'

const KEY = 'planner.v1' // 브라우저 저장 모드의 데이터
const LAST_KEY = 'planner.lastTrip' // 서버 모드에서 마지막으로 본 여행
const USE_API = !!api.API_URL

// 여행에 딸린 목록들 (각 항목은 trip 필드에 여행 id를 갖고 있어요. DB의 외래키와 같아요)
export const COLLECTIONS = ['flights', 'hotels', 'items', 'check', 'expenses']

export const BLANK_TRIP = {
  title: '새 여행',
  dest: '',
  airport: '',
  home: 'ICN',
  cur: 'JPY',
  start: '',
  end: '',
  rate: '',
  members: ['나'],
  shared: false,
}

export const uid = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 6)

const emptyData = () => ({
  lastTripId: null,
  trips: [],
  flights: [],
  hotels: [],
  items: [],
  check: [],
  expenses: [],
})

function loadLocal() {
  try {
    const saved = localStorage.getItem(KEY)
    if (saved) return { ...emptyData(), ...JSON.parse(saved) }
  } catch {
    // 저장소를 못 쓰는 환경(시크릿 모드 등)이면 예시로 시작
  }
  return structuredClone(SAMPLE)
}

function readLast() {
  try {
    return localStorage.getItem(LAST_KEY)
  } catch {
    return null
  }
}

export const usePlannerStore = defineStore('planner', () => {
  // 서버 모드에서는 화면에 보여줄 복사본(캐시)이에요. 원본은 DB에 있어요.
  const data = ref(USE_API ? { ...emptyData(), lastTripId: readLast() } : loadLocal())
  const mode = USE_API ? 'api' : 'local'
  const error = ref('') // 서버 저장 실패 같은 오류 문구 (화면 위에 띄워요)

  // 브라우저 저장 모드: data 안의 무엇이든 바뀌면 통째로 저장해요. (deep: 안쪽 값 변경까지 감시)
  watch(
    data,
    (value) => {
      try {
        if (USE_API) localStorage.setItem(LAST_KEY, value.lastTripId || '')
        else localStorage.setItem(KEY, JSON.stringify(value))
      } catch {
        // 저장 실패는 무시 (화면은 그대로 동작)
      }
    },
    { deep: true },
  )

  // 서버 호출을 감싸서 실패하면 오류 문구를 남겨요. (try-catch를 함수마다 쓰지 않으려고)
  async function call(job) {
    try {
      const result = await job()
      error.value = ''
      return result
    } catch (e) {
      console.error(e)
      // 서버가 이유를 알려줬으면(예: 403 "보기 전용 여행이에요.") 그 문구를, 응답이 없으면 연결 안내를
      error.value = e.status
        ? e.message
        : '서버에 저장하지 못했어요. 서버가 켜져 있는지 확인해주세요.'
      throw e
    }
  }

  // ===== 로그인 =====
  // 서버 모드에서만 로그인해요. (브라우저 저장 모드는 이 기기 혼자 쓰는 데모라 로그인 없음)
  const user = ref(null) // { id, email, name, picture }
  const needLogin = ref(USE_API && !api.hasToken())

  // 출입증이 만료되면(401) 캐시를 비우고 로그인 화면으로
  api.whenExpired(() => {
    reset()
    error.value = '로그인이 만료됐어요. 다시 로그인해주세요.'
  })

  // 구글 로그인 버튼이 준 증명서로 서버에 로그인 → 출입증 저장 → 내 여행 목록 받기
  async function login(credential) {
    const res = await api.loginWithGoogle(credential)
    api.setToken(res.token)
    user.value = res.user
    needLogin.value = false
    error.value = ''
    await init()
  }

  function logout() {
    api.setToken('')
    reset()
  }

  // ===== 인터넷 연결 =====
  // 오프라인이면 서비스 워커가 저장해 둔 마지막 내용을 보여주고, 고치는 버튼은 숨겨요.
  const online = ref(typeof navigator === 'undefined' ? true : navigator.onLine)
  if (typeof window !== 'undefined') {
    window.addEventListener('online', () => (online.value = true))
    window.addEventListener('offline', () => (online.value = false))
  }

  // 로그아웃 · 출입증 만료: 이 기기에 저장해 둔 여행 내용(서비스 워커 캐시)도 지워요.
  // (같은 기기에서 다른 사람이 로그인해도 이전 사람의 여행이 보이지 않게)
  function clearOfflineCopy() {
    if (typeof caches !== 'undefined') caches.delete('trip-api').catch(() => {})
  }

  function reset() {
    clearOfflineCopy()
    user.value = null
    needLogin.value = true
    connected.value = false
    loaded.clear()
    data.value = { ...emptyData(), lastTripId: data.value.lastTripId }
  }

  // ===== 처음 불러오기 =====
  // 서버 모드: 내 정보와 여행 목록만 먼저 받아요. 항목들은 여행을 열 때(loadTrip) 받아요.
  // 서버가 아직 켜지는 중이면 3초마다 다시 시도해요. 연결되면 connected가 true가 되고,
  // 화면(PlannerView)이 그걸 보고 여행을 열어요. (새로고침할 필요 없음)
  const connected = ref(!USE_API)
  const RETRY_MS = 3000
  async function init() {
    if (!USE_API || needLogin.value) return
    try {
      const [me, trips] = await Promise.all([api.fetchMe(), api.fetchTrips()])
      user.value = me
      data.value.trips = trips
      connected.value = true
      error.value = ''
    } catch (e) {
      console.error(e)
      if (e.status === 401) return // whenExpired가 로그인 화면으로 바꿔요.
      error.value = '서버에 연결하는 중이에요. trip-api가 켜지면 자동으로 불러와요.'
      setTimeout(init, RETRY_MS)
    }
  }

  // 여행 하나의 항목 5종류를 한 번에(병렬로) 받아서 캐시에 넣어요.
  const loaded = new Set()
  async function loadTrip(tripId) {
    if (!USE_API || !tripId || loaded.has(tripId)) return
    loaded.add(tripId)
    try {
      const lists = await Promise.all(COLLECTIONS.map((col) => api.fetchList(col, tripId)))
      COLLECTIONS.forEach((col, i) => {
        data.value[col] = [...data.value[col].filter((x) => x.trip !== tripId), ...lists[i]]
      })
    } catch (e) {
      loaded.delete(tripId) // 다음에 다시 시도
      console.error(e)
      error.value = '여행 내용을 불러오지 못했어요.'
    }
  }

  // ===== 조회 (캐시에서 바로 꺼내요) =====
  const getTrip = (id) => data.value.trips.find((t) => t.id === id) || null
  const listOf = (col, tripId) => data.value[col].filter((x) => x.trip === tripId)
  const getDoc = (col, id) => data.value[col].find((x) => x.id === id) || null

  // 처음 열 때 보여줄 여행: 마지막으로 본 여행 → 가장 가까운 다가오는 여행 → 가장 최근 여행
  function defaultTripId() {
    const list = data.value.trips
    if (!list.length) return null
    if (list.some((t) => t.id === data.value.lastTripId)) return data.value.lastTripId
    const ts = todayStr()
    const upcoming = list
      .filter((t) => (t.end || '') >= ts)
      .sort((a, b) => (a.start || '').localeCompare(b.start || ''))
    const latest = [...list].sort((a, b) => (b.start || '').localeCompare(a.start || ''))
    return (upcoming[0] || latest[0]).id
  }

  function rememberTrip(id) {
    data.value.lastTripId = id
  }

  // 캐시의 한 건을 서버가 돌려준 값으로 바꿔요.
  function replaceIn(col, doc) {
    const list = data.value[col]
    const i = list.findIndex((x) => x.id === doc.id)
    if (i >= 0) list[i] = doc
    else list.push(doc)
  }

  // ===== 여행 =====
  // 아래 함수들은 모두 async예요. 서버 모드에서는 저장이 끝난 뒤에 화면 데이터가 바뀌어요.
  async function updateTrip(id, fields) {
    if (!USE_API) return Object.assign(getTrip(id), fields)
    // PUT은 전체 값을 보내야 해서 지금 값에 바뀐 값만 덮어서 보내요.
    const saved = await call(() => api.updateTrip(id, { ...getTrip(id), ...fields }))
    replaceIn('trips', saved)
  }

  // 새 여행을 만들 때 지금 여행의 준비물 목록을 체크 해제해서 복사해요.
  async function createTrip(fields, copyCheckFrom) {
    if (USE_API) {
      const saved = await call(() => api.createTrip({ ...BLANK_TRIP, ...fields }, copyCheckFrom))
      data.value.trips.push(saved)
      return saved.id
    }
    const id = uid()
    data.value.trips.push({ ...BLANK_TRIP, ...fields, id, ts: Date.now() })
    if (copyCheckFrom) {
      listOf('check', copyCheckFrom).forEach((c, i) =>
        data.value.check.push({
          id: uid() + i,
          trip: id,
          text: c.text,
          done: false,
          ts: Date.now() + i,
        }),
      )
    }
    return id
  }

  // 여행을 지우면 딸린 항목도 모두 지워요. (서버는 DB의 ON DELETE CASCADE가 처리)
  async function deleteTrip(id) {
    if (USE_API) await call(() => api.deleteTrip(id))
    forget(id)
  }

  // 여행과 딸린 항목을 화면 캐시에서 지워요. (삭제 · 나가기)
  function forget(id) {
    data.value.trips = data.value.trips.filter((t) => t.id !== id)
    for (const col of COLLECTIONS) data.value[col] = data.value[col].filter((x) => x.trip !== id)
    if (data.value.lastTripId === id) data.value.lastTripId = null
    loaded.delete(id)
  }

  // ===== 권한 =====
  // 브라우저 저장 모드는 혼자 쓰니까 언제나 편집 · 주인이에요.
  // 서버 모드에서 오프라인이면 저장할 수 없으니 보기만 해요.
  const canEdit = (trip) => !USE_API || ((!trip || trip.role !== 'viewer') && online.value)
  const isOwner = (trip) => !USE_API || trip?.role === 'owner'

  // ===== 공유 (서버 모드) =====
  // 일행 목록 · 초대 링크는 공유 시트를 열 때마다 서버에서 새로 받아요. (캐시하지 않음)
  const listMembers = (tripId) => call(() => api.fetchMembers(tripId))
  const listInvites = (tripId) => call(() => api.fetchInvites(tripId))
  const makeInvite = (tripId, role) => call(() => api.createInvite(tripId, role))
  const cancelInvite = (tripId, code) => call(() => api.deleteInvite(tripId, code))

  async function setMemberRole(tripId, userId, role) {
    await call(() => api.changeMemberRole(tripId, userId, role))
  }

  async function kickMember(tripId, userId) {
    await call(() => api.removeMember(tripId, userId))
    await refreshTrip(tripId) // 함께 보는 인원 수가 바뀌어요.
  }

  // 내가 이 여행에서 나가기 (주인은 못 나가요)
  async function leaveTrip(tripId) {
    await call(() => api.removeMember(tripId, user.value.id))
    forget(tripId)
  }

  async function refreshTrip(tripId) {
    const fresh = await call(() => api.fetchTrip(tripId))
    data.value.trips = data.value.trips.map((t) => (t.id === tripId ? fresh : t))
  }

  // 초대 링크 (오류 문구는 초대 화면이 직접 보여줘요.)
  const previewInvite = (code) => api.previewInvite(code)

  // 초대 수락 → 내 여행 목록에 추가하고 그 여행 id를 돌려줘요.
  async function joinByInvite(code) {
    const trip = await api.acceptInvite(code)
    data.value.trips = [...data.value.trips.filter((t) => t.id !== trip.id), trip]
    loaded.delete(trip.id) // 권한이 바뀌었을 수 있으니 항목도 다시 받아요.
    return trip.id
  }

  // ===== 항공편 · 숙소 · 일정 · 준비물 · 지출 =====
  // id가 있으면 수정, 없으면 새로 추가 (JPA의 save와 비슷)
  async function saveDoc(col, tripId, id, fields) {
    if (USE_API) {
      const saved = await call(() =>
        id
          ? api.updateDoc(col, tripId, id, { ...getDoc(col, id), ...fields })
          : api.createDoc(col, tripId, fields),
      )
      replaceIn(col, saved)
      return saved.id
    }
    if (id) {
      Object.assign(getDoc(col, id), fields)
      return id
    }
    const nid = uid()
    data.value[col].push({ id: nid, trip: tripId, ts: Date.now(), ...fields })
    return nid
  }

  async function removeDoc(col, id) {
    if (USE_API) await call(() => api.deleteDoc(col, getDoc(col, id).trip, id))
    data.value[col] = data.value[col].filter((x) => x.id !== id)
  }

  return {
    data,
    mode,
    error,
    connected,
    online,
    user,
    needLogin,
    login,
    logout,
    canEdit,
    isOwner,
    listMembers,
    listInvites,
    makeInvite,
    cancelInvite,
    setMemberRole,
    kickMember,
    leaveTrip,
    refreshTrip,
    previewInvite,
    joinByInvite,
    init,
    loadTrip,
    getTrip,
    listOf,
    getDoc,
    defaultTripId,
    rememberTrip,
    updateTrip,
    createTrip,
    deleteTrip,
    saveDoc,
    removeDoc,
  }
})
