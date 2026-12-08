// 가계부 내역 저장소
// - VITE_API_URL 설정이 있으면: Spring Boot 서버(DB)에 저장
// - 없으면: 이 브라우저(localStorage)에 저장 (GitHub Pages 공개 사이트)
// 화면(App.jsx)은 어느 쪽인지 몰라도 list / create / update / remove 만 부르면 돼요.

const API_URL = import.meta.env.VITE_API_URL

export const usingApi = Boolean(API_URL)

// ===== 1. 서버 API 방식 =====

// fetch는 브라우저에 내장된 요청 함수예요. ($.ajax, axios와 같은 역할)
async function request(path = '', options = {}) {
  const response = await fetch(`${API_URL}/api/transactions${path}`, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  })
  if (!response.ok) {
    throw new Error(`서버 요청이 실패했어요. (${response.status})`)
  }
  // 삭제(204 No Content)는 돌려받는 내용이 없어요.
  return response.status === 204 ? null : response.json()
}

const apiStore = {
  list: () => request(),
  create: (item) => request('', { method: 'POST', body: JSON.stringify(item) }),
  update: (id, item) => request(`/${id}`, { method: 'PUT', body: JSON.stringify(item) }),
  remove: (id) => request(`/${id}`, { method: 'DELETE' }),
}

// ===== 2. 브라우저 저장(localStorage) 방식 =====

const STORAGE_KEY = 'budget.transactions'

// 처음 화면에 보여줄 예시 데이터
const SAMPLE = [
  { id: 1, date: '2026-12-01', type: 'income', category: '급여', amount: 3000000, memo: '12월 급여' },
  { id: 2, date: '2026-12-02', type: 'expense', category: '식비', amount: 12000, memo: '점심' },
  { id: 3, date: '2026-12-03', type: 'expense', category: '교통', amount: 55000, memo: '교통카드 충전' },
]

function readLocal() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    return saved ? JSON.parse(saved) : SAMPLE
  } catch {
    return SAMPLE // 시크릿 모드 등 저장소를 못 쓰는 환경
  }
}

function writeLocal(list) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(list))
  } catch {
    // 저장소를 못 쓰는 환경이면 저장만 건너뛰어요.
  }
}

// 서버 방식과 똑같이 쓸 수 있게 async 함수로 맞춰요.
const localStore = {
  async list() {
    return readLocal()
  },
  async create(item) {
    const saved = { ...item, id: Date.now() }
    writeLocal([saved, ...readLocal()])
    return saved
  },
  async update(id, item) {
    const saved = { ...item, id }
    writeLocal(readLocal().map((t) => (t.id === id ? saved : t)))
    return saved
  },
  async remove(id) {
    writeLocal(readLocal().filter((t) => t.id !== id))
  },
}

// 설정에 따라 둘 중 하나를 내보내요.
export const transactionStore = usingApi ? apiStore : localStore
