// 공항 좌표 · 숙소→공항 이동 시간 (Pinia)
// 출국 날 체크아웃 시각을 "공항까지 실제로 걸리는 시간"으로 계산하려고 만든 작은 캐시예요.
// 한 번 찾은 값은 이 브라우저(localStorage)에 기억해서 같은 경로를 다시 조회하지 않아요. (구글 API 사용량 절약)
// 서버(trip-api)가 없는 브라우저 저장 모드에서는 아무것도 하지 않고, 계산은 기본 60분을 써요.
import { ref } from 'vue'
import { defineStore } from 'pinia'
import { API_URL, nearbyPlaces, routeLegs, searchPlaces } from '@/api/planner.js'
import { airportName } from '@/utils/cities.js'

const AIRPORT_KEY = 'planner.airports' // { FUK: { lat, lng } }
const TRANSFER_KEY = 'planner.transfers' // { "33.59,130.41>FUK": { mode, minutes } }
const NEARBY_KEY = 'planner.nearby' // { "33.59,130.41|restaurant": { at, list: [...] } }
const NEARBY_DAYS = 30 // 가게는 바뀌기도 하니 30일 지나면 다시 조회해요.

function read(key) {
  try {
    return JSON.parse(localStorage.getItem(key) || '{}')
  } catch {
    return {}
  }
}
function write(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value))
  } catch {
    // 저장 못 해도 이번 화면에서는 동작해요.
  }
}

// 숙소 좌표를 소수 넷째 자리(약 10m)로 줄여서 키로 써요. 이름이 바뀌어도 같은 곳이면 같은 값
const spot = (ho) => `${(+ho.lat).toFixed(4)},${(+ho.lng).toFixed(4)}`
const hasPos = (x) => x && x.lat !== '' && x.lat != null && x.lng !== '' && x.lng != null

export const useTransferStore = defineStore('transfer', () => {
  const airports = ref(read(AIRPORT_KEY))
  const transfers = ref(read(TRANSFER_KEY))
  const nearby = ref(read(NEARBY_KEY))
  const busy = new Set() // 지금 조회 중인 키 (같은 것을 동시에 두 번 부르지 않게)

  // 공항 좌표: 처음 한 번만 장소 검색으로 찾아요.
  async function findAirport(code) {
    if (!API_URL || !code || airports.value[code] || busy.has(code)) return airports.value[code]
    busy.add(code)
    try {
      const name = airportName(code)
      const [hit] = await searchPlaces(name ? `${name} 공항 ${code}` : `${code} airport`, 'airport')
      if (hit?.lat != null) {
        airports.value = { ...airports.value, [code]: { lat: hit.lat, lng: hit.lng } }
        write(AIRPORT_KEY, airports.value)
      }
    } catch {
      // 못 찾으면 공항 핀이 빠지고, 체크아웃은 기본 60분으로 계산해요.
    } finally {
      busy.delete(code)
    }
    return airports.value[code]
  }

  // 숙소 → 공항 이동 { mode, minutes } (아직 모르면 null)
  const transferOf = (ho, code) =>
    hasPos(ho) && code ? transfers.value[`${spot(ho)}>${code}`] || null : null

  // 숙소 → 공항 이동 시간을 아직 모르면 조회해 둬요. (화면은 transferOf가 바뀌면 다시 계산돼요)
  async function ensureTransfer(ho, code) {
    if (!API_URL || !hasPos(ho) || !code) return
    const key = `${spot(ho)}>${code}`
    if (transfers.value[key] || busy.has(key)) return
    const ap = airports.value[code] || (await findAirport(code))
    if (!ap) return
    busy.add(key)
    try {
      const [leg] = await routeLegs([{ lat: +ho.lat, lng: +ho.lng }, ap])
      if (leg?.minutes) {
        transfers.value = { ...transfers.value, [key]: { mode: leg.mode, minutes: leg.minutes } }
        write(TRANSFER_KEY, transfers.value)
      }
    } catch {
      // 조회 실패면 기본 60분으로 계산해요.
    } finally {
      busy.delete(key)
    }
  }

  // 숙소 근처 장소 (편의점 · 식당) — 아직 모르면 null
  const nearbyOf = (ho, type) =>
    hasPos(ho) ? nearby.value[`${spot(ho)}|${type}`]?.list || null : null

  // 숙소마다 한 번만 서버에 물어보고 기억해요. (평점까지 받는 조회는 요금이 조금 더 비싸요)
  async function ensureNearby(ho, type, count) {
    if (!API_URL || !hasPos(ho)) return
    const key = `${spot(ho)}|${type}`
    const old = nearby.value[key]
    if ((old && Date.now() - old.at < NEARBY_DAYS * 864e5) || busy.has(key)) return
    busy.add(key)
    try {
      const list = await nearbyPlaces(+ho.lat, +ho.lng, type, count)
      nearby.value = { ...nearby.value, [key]: { at: Date.now(), list } }
      write(NEARBY_KEY, nearby.value)
    } catch {
      // 못 불러오면 그 칸만 비워 둬요. (다음에 다시 시도)
    } finally {
      busy.delete(key)
    }
  }

  return { airports, findAirport, transferOf, ensureTransfer, nearbyOf, ensureNearby }
})
