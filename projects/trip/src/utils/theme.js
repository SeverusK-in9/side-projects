// 화면 모드 (자동 / 라이트 / 다크)
// - 자동: 기기 · 브라우저 설정을 따라가요. (기본값)
// - 라이트 · 다크: <html data-theme="light|dark">로 고정 → main.css가 color-scheme을 바꿔서
//   light-dark() 색이 모두 그쪽으로 바뀌어요.
// 고른 값은 이 브라우저(localStorage)에 기억하고, index.html의 작은 스크립트가
// 앱이 뜨기 전에 먼저 적용해요. (새로고침할 때 반짝 다크→라이트로 바뀌는 깜빡임 방지)
import { computed, ref } from 'vue'

const KEY = 'planner.theme'
export const THEMES = [
  { value: 'auto', label: '자동' },
  { value: 'light', label: '라이트' },
  { value: 'dark', label: '다크' },
]

function saved() {
  try {
    const v = localStorage.getItem(KEY)
    return v === 'light' || v === 'dark' ? v : 'auto'
  } catch {
    return 'auto'
  }
}

export const theme = ref(saved())

// 기기 설정이 다크인지 (자동일 때 쓰고, 기기 설정이 바뀌면 따라 바뀌어요)
const media = window.matchMedia('(prefers-color-scheme: dark)')
const systemDark = ref(media.matches)
media.addEventListener('change', (e) => (systemDark.value = e.matches))

// 지금 실제로 다크로 보이는지 (구글 지도 · 로그인 버튼처럼 CSS 밖에서 색을 정하는 곳에서 써요)
export const isDark = computed(() =>
  theme.value === 'auto' ? systemDark.value : theme.value === 'dark',
)

export function setTheme(value) {
  theme.value = value
  const root = document.documentElement
  if (value === 'auto') delete root.dataset.theme
  else root.dataset.theme = value
  try {
    if (value === 'auto') localStorage.removeItem(KEY)
    else localStorage.setItem(KEY, value)
  } catch {
    // 저장 못 해도 이번 화면에서는 바뀌어요.
  }
}
