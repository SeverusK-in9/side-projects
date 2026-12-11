<!-- 초대 화면 ( /invite/:code ) — 친구가 초대 링크를 열면 여기로 와요. -->
<!-- 1. 어떤 여행인지 보딩패스로 미리 보여주고  2. 로그인 전이면 구글 로그인  3. [참여하기] → 그 여행으로 -->
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { BLANK_TRIP, usePlannerStore } from '@/stores/planner.js'
import TripHeader from '@/components/TripHeader.vue'
import LoginCard from '@/components/LoginCard.vue'

const props = defineProps({
  code: { type: String, required: true }, // 주소의 :code
})

const store = usePlannerStore()
const router = useRouter()

const invite = ref(null) // { title, dest, home, airport, start, end, role, ownerName, expiresAt }
const msg = ref('')
const busy = ref(false)

const ROLE_TEXT = {
  editor: '일정 · 항공 · 숙소 · 정산 · 준비물을 같이 고칠 수 있어요.',
  viewer: '보기 전용이에요. 일정을 보기만 하고 고칠 수는 없어요.',
}

// 헤더(보딩패스)에 초대받은 여행을 그대로 보여줘요.
const shown = computed(() =>
  invite.value ? { ...BLANK_TRIP, ...invite.value } : { ...BLANK_TRIP, title: '여행 초대' },
)
const inviter = computed(() => invite.value?.ownerName || '친구')

onMounted(async () => {
  if (store.mode !== 'api') {
    msg.value = '이 화면은 서버 모드에서만 쓸 수 있어요.'
    return
  }
  try {
    invite.value = await store.previewInvite(props.code).catch((e) => {
      // 저장된 출입증이 만료됐으면 지우고(로그인 화면으로 바뀜) 한 번 더 받아요.
      if (e.status === 401) return store.previewInvite(props.code)
      throw e
    })
  } catch (e) {
    msg.value = e.status ? e.message : '서버에 연결할 수 없어요. 잠시 뒤 다시 열어주세요.'
  }
})

async function join() {
  busy.value = true
  msg.value = ''
  try {
    const id = await store.joinByInvite(props.code)
    router.replace({ name: 'trip', params: { id } })
  } catch (e) {
    msg.value = e.status ? e.message : '참여하지 못했어요. 잠시 뒤 다시 시도해주세요.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <TripHeader :trip="shown" :has-trip="false" />

  <main class="wrap">
    <template v-if="msg && !invite">
      <p class="err" role="alert">{{ msg }}</p>
      <button type="button" class="add" @click="router.replace('/')">내 여행으로 가기</button>
    </template>

    <p v-else-if="!invite" class="sample">초대장을 여는 중…</p>

    <!-- 로그인 전: 누가 초대했는지 보여주고 로그인 버튼 -->
    <LoginCard
      v-else-if="store.needLogin"
      :title="`${inviter}님이 여행에 초대했어요`"
      :desc="`구글로 로그인하면 바로 참여할 수 있어요. ${ROLE_TEXT[invite.role]}`"
    />

    <!-- 로그인 후: 참여하기 -->
    <section v-else class="join">
      <h2>{{ inviter }}님이 여행에 초대했어요</h2>
      <p class="sample">{{ ROLE_TEXT[invite.role] }}</p>
      <button type="button" class="add" :disabled="busy" @click="join">
        {{ busy ? '참여하는 중…' : `${invite.title} 참여하기` }}
      </button>
      <p v-if="msg" class="err" role="alert">{{ msg }}</p>
      <p class="sample">{{ store.user?.email }} 계정으로 참여해요.</p>
    </section>
  </main>
</template>

<style scoped>
.join {
  text-align: center;
  padding: 28px 8px;
}
.join h2 {
  font-size: 20px;
  margin: 0 0 8px;
}
.err {
  margin: 16px 0 0;
  padding: 10px 14px;
  border-radius: 12px;
  background: var(--plumbg);
  color: var(--plum);
  font-size: 14px;
}
</style>
