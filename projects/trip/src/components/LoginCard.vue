<!-- 로그인 카드: 구글 로그인 버튼 (서버 모드에서 출입증이 없을 때 여행 내용 자리에 보여요) -->
<!-- 버튼은 구글이 만들어 주는 것(Google Identity Services)을 그대로 써요. 직접 만들면 구글 정책 위반이에요. -->
<script setup>
import { onMounted, ref } from 'vue'
import { usePlannerStore } from '@/stores/planner.js'

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID

defineProps({
  title: { type: String, default: '로그인하고 시작하기' },
  desc: {
    type: String,
    default:
      '내 여행은 나만 보여요. 같이 가는 친구는 초대 링크로 보기 전용이나 편집 권한을 받을 수 있어요.',
  },
})

const store = usePlannerStore()
const btn = ref(null) // 구글 버튼이 들어갈 자리
const msg = ref('')
const busy = ref(false)

// 구글 로그인 스크립트를 한 번만 불러와요. (지도 스크립트를 부르는 방식과 같아요)
let loading = null
function loadGsi() {
  if (window.google?.accounts?.id) return Promise.resolve()
  loading ||= new Promise((resolve, reject) => {
    const s = document.createElement('script')
    s.src = 'https://accounts.google.com/gsi/client'
    s.async = true
    s.onload = resolve
    s.onerror = () => reject(new Error('구글 로그인 스크립트를 불러오지 못했어요.'))
    document.head.append(s)
  })
  return loading
}

// 구글이 "이 사람이 맞다"는 증명서(credential)를 주면 서버에 보내서 출입증으로 바꿔요.
async function onCredential({ credential }) {
  busy.value = true
  msg.value = ''
  try {
    await store.login(credential)
  } catch (e) {
    console.error(e)
    msg.value = e.status
      ? e.message
      : '서버에 연결할 수 없어요. trip-api가 켜져 있는지 확인해주세요.'
  } finally {
    busy.value = false
  }
}

onMounted(async () => {
  if (!CLIENT_ID) {
    msg.value = '.env.local에 VITE_GOOGLE_CLIENT_ID를 넣어주세요.'
    return
  }
  try {
    await loadGsi()
    window.google.accounts.id.initialize({ client_id: CLIENT_ID, callback: onCredential })
    const dark = window.matchMedia('(prefers-color-scheme: dark)').matches
    window.google.accounts.id.renderButton(btn.value, {
      theme: dark ? 'filled_black' : 'outline',
      size: 'large',
      shape: 'pill',
      text: 'continue_with',
      locale: 'ko',
      width: 280,
    })
  } catch (e) {
    msg.value = e.message
  }
})
</script>

<template>
  <section class="login">
    <h2>{{ title }}</h2>
    <p class="sample">{{ desc }}</p>
    <div ref="btn" class="gbtn" :aria-busy="busy"></div>
    <p v-if="busy" class="sample">로그인하는 중…</p>
    <p v-if="msg" class="lmsg" role="alert">{{ msg }}</p>
  </section>
</template>

<style scoped>
.login {
  text-align: center;
  padding: 36px 8px 24px;
}
.login h2 {
  font-size: 20px;
  margin: 0 0 8px;
}
.gbtn {
  display: flex;
  justify-content: center;
  min-height: 44px;
  margin: 20px 0 8px;
}
.lmsg {
  color: var(--plum);
  font-size: 14px;
}
</style>
