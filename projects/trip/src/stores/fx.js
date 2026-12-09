// 자동 환율 저장소 (Pinia)
// 앱을 열 때 여행 통화의 원화 환율을 하루 한 번 조회해서, 날짜별로 이 브라우저에 기록해요.
//  - Frankfurter: 유럽중앙은행(ECB) 기준 환율. 키 없이 무료, 지난 기록도 한 번에 받을 수 있어요.
//  - ExchangeRate-API(open): Frankfurter에 없는 통화(대만달러, 베트남동)만 여기서 받아요.
// 저장 값은 "현지 통화 단위당 원화" (엔·동은 100단위, 나머지는 1단위) — 프로토타입의 fx 기록과 같아요.
import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { fmt, todayStr } from '@/utils/date.js'
import { curOf } from '@/utils/money.js'

const KEY = 'planner.fx'
const KEEP = 90 // 통화마다 최근 90개 기록만 남겨요.
const FIRST_DAYS = 45 // 처음 조회할 때 받아둘 지난 기록 기간
const FRANKFURTER = new Set(['JPY', 'USD', 'EUR', 'CNY', 'HKD', 'SGD', 'THB', 'PHP', 'GBP', 'AUD'])

export const FX_SOURCE = {
  ecb: { name: '유럽중앙은행(ECB) 기준 환율', url: 'https://frankfurter.dev' },
  erapi: { name: 'ExchangeRate-API', url: 'https://www.exchangerate-api.com' },
}

const round2 = (x) => Math.round(x * 100) / 100

function load() {
  try {
    return JSON.parse(localStorage.getItem(KEY)) || {}
  } catch {
    return {}
  }
}

// Frankfurter: 기간 조회 → [{ date, rate }]
async function fromFrankfurter(code, since) {
  const url = `https://api.frankfurter.dev/v1/${since}..${todayStr()}?base=${code}&symbols=KRW`
  const res = await fetch(url)
  if (!res.ok) throw new Error(`환율 조회 실패 (${res.status})`)
  const json = await res.json()
  return Object.entries(json.rates || {}).map(([date, r]) => ({
    date,
    rate: round2(r.KRW * curOf(code).unit),
  }))
}

// ExchangeRate-API: 최신 값 하나 → [{ date, rate }]
async function fromErApi(code) {
  const res = await fetch(`https://open.er-api.com/v6/latest/${code}`)
  if (!res.ok) throw new Error(`환율 조회 실패 (${res.status})`)
  const json = await res.json()
  if (json.result !== 'success') throw new Error('환율 조회 실패')
  return [
    {
      date: fmt(new Date(json.time_last_update_unix * 1000)),
      rate: round2(json.rates.KRW * curOf(code).unit),
    },
  ]
}

export const useFxStore = defineStore('fx', () => {
  // { JPY: { records: [{date, rate}] (최신순), checked: '2026-12-09', source: 'ecb' }, ... }
  const data = ref(load())
  const status = ref({}) // { JPY: 'loading' | 'error' }

  watch(
    data,
    (v) => {
      try {
        localStorage.setItem(KEY, JSON.stringify(v))
      } catch {
        // 저장 실패는 무시
      }
    },
    { deep: true },
  )

  const recordsOf = (code) => data.value[code]?.records || []
  const latestOf = (code) => recordsOf(code)[0] || null
  const sourceOf = (code) => FX_SOURCE[data.value[code]?.source] || null

  // 오늘 아직 조회하지 않았으면 조회해요. (같은 날 여러 번 열어도 한 번만)
  async function refresh(code) {
    if (!code || status.value[code] === 'loading') return
    const entry = data.value[code] || { records: [], checked: null, source: '' }
    if (entry.checked === todayStr()) return

    status.value[code] = 'loading'
    try {
      let fetched
      let source
      if (FRANKFURTER.has(code)) {
        // 기록이 있으면 마지막 기록 날짜부터, 없으면 45일 전부터 받아요.
        const since = entry.records[0]?.date || fmt(new Date(Date.now() - FIRST_DAYS * 864e5))
        fetched = await fromFrankfurter(code, since)
        source = 'ecb'
      } else {
        fetched = await fromErApi(code)
        source = 'erapi'
      }
      // 날짜가 같은 기록은 새 값으로 덮어쓰고, 최신순으로 정렬해요.
      const byDate = new Map(entry.records.map((r) => [r.date, r]))
      for (const r of fetched) byDate.set(r.date, r)
      const records = [...byDate.values()]
        .sort((a, b) => b.date.localeCompare(a.date))
        .slice(0, KEEP)
      data.value[code] = { records, checked: todayStr(), source }
      delete status.value[code]
    } catch {
      status.value[code] = 'error'
    }
  }

  return { data, status, recordsOf, latestOf, sourceOf, refresh }
})
