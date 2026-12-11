<!-- 공유 시트: 함께 보는 사람(권한)과 초대 링크 -->
<!-- 주인: 초대 링크 만들기 · 권한 바꾸기 · 내보내기 / 다른 사람: 목록 보기 · 나가기 -->
<script setup>
import { computed, onMounted, ref } from 'vue'
import BottomSheet from './BottomSheet.vue'
import { usePlannerStore } from '@/stores/planner.js'
import { md } from '@/utils/date.js'

const props = defineProps({
  trip: { type: Object, required: true },
})
const emit = defineEmits(['close', 'left'])

const store = usePlannerStore()
const owner = computed(() => store.isOwner(props.trip))

const ROLE = { owner: '주인', editor: '편집', viewer: '보기 전용' }

const members = ref([])
const invites = ref([])
const loading = ref(true)
const copied = ref('') // 방금 복사한 링크 code (버튼 문구를 잠깐 "복사됨"으로)

async function load() {
  loading.value = true
  try {
    const [m, i] = await Promise.all([
      store.listMembers(props.trip.id),
      owner.value ? store.listInvites(props.trip.id) : [],
    ])
    members.value = m
    invites.value = i
  } catch {
    // 오류 문구는 store.error로 화면 위에 보여요.
  } finally {
    loading.value = false
  }
}
onMounted(load)

// 초대 링크 주소: 지금 화면 주소 + /invite/코드 (배포하면 GitHub Pages 주소가 돼요)
const linkOf = (code) => `${location.origin}${import.meta.env.BASE_URL}invite/${code}`
// 만료 시각 "12/18" (서버는 UTC 시각 문자열로 줘요 → 이 기기 날짜로)
const until = (iso) => {
  const d = new Date(iso)
  return md(
    `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`,
  )
}

async function addInvite(role) {
  try {
    const inv = await store.makeInvite(props.trip.id, role)
    invites.value = [inv, ...invites.value]
    await copy(inv.code)
  } catch {
    // store.error
  }
}

async function copy(code) {
  try {
    await navigator.clipboard.writeText(linkOf(code))
    copied.value = code
    setTimeout(() => copied.value === code && (copied.value = ''), 2000)
  } catch {
    window.prompt('아래 링크를 복사해주세요.', linkOf(code))
  }
}

// 휴대폰이면 카톡 등 공유 창을 띄워요. (지원하지 않는 브라우저는 버튼이 안 보여요)
const canShare = typeof navigator !== 'undefined' && !!navigator.share
function share(inv) {
  navigator
    .share({
      title: props.trip.title,
      text: `${props.trip.title} 여행에 초대해요 (${ROLE[inv.role]})`,
      url: linkOf(inv.code),
    })
    .catch(() => {})
}

async function cancel(code) {
  try {
    await store.cancelInvite(props.trip.id, code)
    invites.value = invites.value.filter((i) => i.code !== code)
  } catch {
    // store.error
  }
}

async function changeRole(m, role) {
  try {
    await store.setMemberRole(props.trip.id, m.userId, role)
    m.role = role
  } catch {
    // store.error
  }
}

async function kick(m) {
  if (!window.confirm(`${m.name}님을 이 여행에서 내보낼까요?`)) return
  try {
    await store.kickMember(props.trip.id, m.userId)
    members.value = members.value.filter((x) => x.userId !== m.userId)
  } catch {
    // store.error
  }
}

async function leave() {
  if (!window.confirm('이 여행에서 나갈까요? 다시 들어오려면 초대 링크가 필요해요.')) return
  try {
    await store.leaveTrip(props.trip.id)
    emit('left')
  } catch {
    // store.error
  }
}
</script>

<template>
  <BottomSheet title="공유 · 함께 보는 사람" @close="emit('close')">
    <p v-if="loading" class="sample">불러오는 중…</p>

    <template v-else>
      <ul class="mem">
        <li v-for="m in members" :key="m.userId">
          <img v-if="m.picture" :src="m.picture" alt="" referrerpolicy="no-referrer" />
          <span v-else class="av" aria-hidden="true">{{ m.name.slice(0, 1) }}</span>
          <span class="who">
            <b>{{ m.name }}<em v-if="m.me"> · 나</em></b>
            <small>{{ m.email }}</small>
          </span>
          <template v-if="owner && m.role !== 'owner'">
            <select
              :value="m.role"
              :aria-label="`${m.name} 권한`"
              @change="changeRole(m, $event.target.value)"
            >
              <option value="editor">편집</option>
              <option value="viewer">보기 전용</option>
            </select>
            <button type="button" class="x" :aria-label="`${m.name} 내보내기`" @click="kick(m)">
              ×
            </button>
          </template>
          <span v-else class="role">{{ ROLE[m.role] }}</span>
        </li>
      </ul>

      <!-- 주인: 초대 링크 -->
      <template v-if="owner">
        <div class="h2">초대 링크</div>
        <p class="sample">
          링크를 받은 사람이 구글로 로그인하면 이 여행에 들어와요. 링크 하나를 단톡방에 올려도 되고,
          7일 동안 쓸 수 있어요.
        </p>
        <div class="mk">
          <button type="button" @click="addInvite('viewer')">+ 보기 전용 링크</button>
          <button type="button" @click="addInvite('editor')">+ 편집 링크</button>
        </div>
        <ul v-if="invites.length" class="inv">
          <li v-for="i in invites" :key="i.code">
            <span class="who">
              <b>{{ ROLE[i.role] }}</b>
              <small>{{ until(i.expiresAt) }}까지</small>
            </span>
            <button type="button" @click="copy(i.code)">
              {{ copied === i.code ? '복사됨 ✓' : '링크 복사' }}
            </button>
            <button v-if="canShare" type="button" @click="share(i)">공유</button>
            <button type="button" class="x" aria-label="링크 취소" @click="cancel(i.code)">
              ×
            </button>
          </li>
        </ul>
      </template>

      <button v-else type="button" class="leave" @click="leave">이 여행에서 나가기</button>
    </template>
  </BottomSheet>
</template>

<style scoped>
.mem,
.inv {
  list-style: none;
  margin: 0;
  padding: 0;
}
.mem li,
.inv li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid var(--line);
}
.mem img,
.av {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  flex: none;
}
.av {
  display: grid;
  place-items: center;
  background: var(--plumbg);
  color: var(--plum);
  font-weight: 700;
}
.who {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.who em {
  font-style: normal;
  color: var(--plum);
}
.who small {
  color: var(--mut);
  overflow: hidden;
  text-overflow: ellipsis;
}
.role {
  font-size: 14px;
  color: var(--mut);
}
select,
.inv button,
.mk button,
.leave {
  border: 1px solid var(--line);
  background: none;
  color: var(--ink);
  border-radius: 999px;
  padding: 8px 12px;
  font: inherit;
  font-size: 14px;
}
.x {
  border: 0;
  background: none;
  color: var(--mut);
  font-size: 20px;
  padding: 4px 6px;
}
.inv .x {
  border: 0;
  padding: 4px 6px;
}
.mk {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin: 8px 0;
}
.mk button {
  color: var(--plum);
  font-weight: 700;
}
.leave {
  width: 100%;
  margin-top: 16px;
  color: var(--plum);
}
</style>
