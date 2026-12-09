// 플래너 데이터 저장소 (Pinia)
// 여행, 항공편, 숙소, 일정, 준비물, 지출을 한곳에 모아두고 화면들이 같이 써요.
// Spring으로 치면 화면들이 같이 쓰는 싱글톤 @Service + 저장소 역할이에요.
// 지금은 이 브라우저(localStorage)에 저장하고, 나중에 이 파일 안쪽만 Spring API 호출로 바꿔요.
import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { todayStr } from '@/utils/date.js'
import { SAMPLE } from './sample.js'

const KEY = 'planner.v1'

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

function load() {
  const empty = {
    lastTripId: null,
    trips: [],
    flights: [],
    hotels: [],
    items: [],
    check: [],
    expenses: [],
  }
  try {
    const saved = localStorage.getItem(KEY)
    if (saved) return { ...empty, ...JSON.parse(saved) }
  } catch {
    // 저장소를 못 쓰는 환경(시크릿 모드 등)이면 예시로 시작
  }
  return structuredClone(SAMPLE)
}

export const usePlannerStore = defineStore('planner', () => {
  const data = ref(load())

  // data 안의 무엇이든 바뀌면 통째로 저장해요. (deep: 안쪽 값 변경까지 감시)
  watch(
    data,
    (value) => {
      try {
        localStorage.setItem(KEY, JSON.stringify(value))
      } catch {
        // 저장 실패는 무시 (화면은 그대로 동작)
      }
    },
    { deep: true },
  )

  // ===== 조회 =====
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

  // ===== 여행 =====
  function updateTrip(id, fields) {
    Object.assign(getTrip(id), fields)
  }

  // 새 여행을 만들 때 지금 여행의 준비물 목록을 체크 해제해서 복사해요.
  function createTrip(fields, copyCheckFrom) {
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

  // 여행을 지우면 딸린 항목도 모두 지워요. (DB의 ON DELETE CASCADE)
  function deleteTrip(id) {
    data.value.trips = data.value.trips.filter((t) => t.id !== id)
    for (const col of COLLECTIONS) data.value[col] = data.value[col].filter((x) => x.trip !== id)
    if (data.value.lastTripId === id) data.value.lastTripId = null
  }

  // ===== 항공편 · 숙소 · 일정 · 준비물 · 지출 =====
  // id가 있으면 수정, 없으면 새로 추가 (JPA의 save와 비슷)
  function saveDoc(col, tripId, id, fields) {
    if (id) {
      Object.assign(getDoc(col, id), fields)
      return id
    }
    const nid = uid()
    data.value[col].push({ id: nid, trip: tripId, ts: Date.now(), ...fields })
    return nid
  }

  function removeDoc(col, id) {
    data.value[col] = data.value[col].filter((x) => x.id !== id)
  }

  return {
    data,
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
