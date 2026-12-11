<!-- 플래너 화면 ( /trips/:id/:tab ) — 헤더, 탭, 탭 내용, 입력 시트를 묶는 부모 화면 -->
<!-- 데이터를 바꾸는 일은 모두 여기서 저장소(store)에 맡기고, 자식 컴포넌트는 보여주고 이벤트만 올려요. -->
<!-- Spring으로 치면 이 화면이 Controller, 자식 컴포넌트가 화면 조각(JSP include), store가 Service예요. -->
<script setup>
import { computed, provide, ref, watch, watchEffect } from 'vue'
import { useRouter } from 'vue-router'
import { BLANK_TRIP, usePlannerStore } from '@/stores/planner.js'
import { useFxStore } from '@/stores/fx.js'
import { buildShareText, checkoutTransfers } from '@/utils/plan.js'
import { useTransferStore } from '@/stores/transfer.js'
import TripHeader from '@/components/TripHeader.vue'
import TabBar from '@/components/TabBar.vue'
import OverviewTab from '@/components/OverviewTab.vue'
import PlanTab from '@/components/PlanTab.vue'
import BookTab from '@/components/BookTab.vue'
import CheckTab from '@/components/CheckTab.vue'
import MoneyTab from '@/components/MoneyTab.vue'
import { curOf } from '@/utils/money.js'
import { todayStr, tripDays } from '@/utils/date.js'
import EditSheet from '@/components/EditSheet.vue'
import TripListSheet from '@/components/TripListSheet.vue'
import LoginCard from '@/components/LoginCard.vue'
import ShareSheet from '@/components/ShareSheet.vue'

const props = defineProps({
  id: { type: String, default: null }, // 주소의 :id (시작 화면에서는 없음)
  tab: { type: String, default: '' }, // 주소의 :tab (없으면 한눈에)
})

const store = usePlannerStore()
const router = useRouter()

const trip = computed(() => (props.id ? store.getTrip(props.id) : null))
// 여행이 없을 때 헤더에 보여줄 빈 여행
const shownTrip = computed(
  () =>
    trip.value || {
      ...BLANK_TRIP,
      title: store.needLogin
        ? '나의 여행 플래너'
        : store.connected
          ? '첫 여행을 만들어보세요'
          : '불러오는 중…',
    },
)

// 보기 전용 여행이면 탭들이 고치는 버튼을 숨기게 알려줘요.
// provide/inject: 자식 · 손자 컴포넌트 어디서든 꺼내 쓸 수 있는 값 (props를 줄줄이 넘기지 않으려고)
const canEdit = computed(() => store.canEdit(trip.value))
provide('canEdit', canEdit)
const shareOpen = ref(false)

// 여행에 딸린 목록들
const listOf = (col) => computed(() => (trip.value ? store.listOf(col, trip.value.id) : []))
const flights = listOf('flights')
const hotels = listOf('hotels')
const items = listOf('items')
const checks = listOf('check')
const expenses = listOf('expenses')

// 출국 날 체크아웃 시각을 실제 이동 시간으로 계산하려고, 숙소→공항 시간을 미리 조회해 둬요.
// (한 번 조회하면 브라우저에 기억해서 다시 부르지 않아요. 숙소 좌표가 없으면 기본 1시간)
const transfer = useTransferStore()
watchEffect(() => {
  if (!trip.value) return
  for (const [ho, code] of checkoutTransfers(trip.value, flights.value, hotels.value))
    transfer.ensureTransfer(ho, code)
})

// ===== 환율 =====
// 여행 정보에 환율을 넣었으면 그 고정 환율, 비워두면 자동으로 받아온 최신 환율을 써요.
const fxStore = useFxStore()
watch(
  () => trip.value?.cur,
  (cur) => cur && fxStore.refresh(cur),
  { immediate: true },
)
const rate = computed(() => {
  if (!trip.value) return 0
  return +trip.value.rate || fxStore.latestOf(trip.value.cur)?.rate || 0
})
// 계산용 여행 정보: rate 자리에 "실제로 계산에 쓸 환율"을 넣은 복사본 (원본은 그대로)
const calcTrip = computed(() => trip.value && { ...trip.value, rate: rate.value })
const fx = computed(() => {
  const cur = trip.value?.cur
  return {
    records: fxStore.recordsOf(cur),
    source: fxStore.sourceOf(cur),
    status: fxStore.status[cur] || '',
    fixed: +trip.value?.rate || 0,
  }
})

// 없는 여행 주소로 들어오면(삭제된 여행 등) 첫 화면으로 보내요.
// (서버에 연결되기 전에는 목록이 비어 있을 뿐이라 기다려요.)
watchEffect(() => {
  if (store.connected && props.id && !trip.value) router.replace('/')
})
// 연결이 늦게 됐는데 시작 화면에 있으면, 원래 보던 여행으로 보내요.
watch(
  () => store.connected,
  (ok) => {
    if (ok && !props.id && store.defaultTripId()) router.replace('/')
  },
)

// 지금 보고 있는 날짜(Day 칩). 여행을 바꾸면 처음으로 돌아가요.
const day = ref(null)
watch(
  () => props.id,
  (id) => {
    day.value = null
    if (trip.value) store.rememberTrip(id)
  },
  { immediate: true },
)
// 서버 모드: 이 여행의 항공편 · 일정 등을 받아와요. (이미 받았으면 건너뜀, 연결되면 다시 시도)
watch(
  () => [props.id, store.connected],
  ([id, ok]) => ok && store.loadTrip(id),
  { immediate: true },
)

// 탭은 주소에 담아요. 그래서 새로고침해도 보던 탭이 유지돼요.
const currentTab = computed({
  get: () => props.tab || 'overview',
  set: (tab) => router.replace({ name: 'trip', params: { id: props.id, tab } }),
})

// 한눈에 탭에서 Day의 '편집'을 누르면 그 날짜로 일정 탭을 열어요.
function openDay(date) {
  day.value = date
  currentTab.value = 'plan'
}

// ===== 시트 열기 / 저장 / 삭제 =====
const sheet = ref(null) // { kind, id, doc, defaults } — null이면 닫힘
const listOpen = ref(false)

function openNew(kind, opt = {}) {
  const t = trip.value
  let defaults = {}
  if (kind === 'items') {
    defaults = { date: opt.day || t.start || '', cat: opt.tour ? '투어' : '관광' }
    if (opt.tour) Object.assign(defaults, { time: '08:00', endT: '18:00' })
  }
  if (kind === 'flights') {
    const back = flights.value.some((x) => x.dir === '가는 편')
    defaults = {
      dir: back ? '오는 편' : '가는 편',
      from: (back ? t.airport : t.home) || '',
      to: (back ? t.home : t.airport) || '',
      date: (back ? t.end : t.start) || '',
    }
  }
  if (kind === 'hotels') defaults = { in: t.start, out: t.end, cinT: '15:00', coutT: '11:00' }
  if (kind === 'expenses') {
    // 날짜: 여행 중이면 오늘, 아니면 보고 있던 날(없으면 오늘)
    const today = todayStr()
    defaults = {
      date: tripDays(t.start, t.end).includes(today) ? today : day.value || today,
      cur: curOf(t.cur).sym,
      payer: t.members?.[0] || '',
      split: [...(t.members || [])],
    }
  }
  if (kind === 'newtrip') {
    listOpen.value = false
    defaults = { ...BLANK_TRIP, title: '', cur: t?.cur || 'JPY', home: t?.home || 'ICN' }
  }
  sheet.value = { kind, id: null, doc: null, defaults }
}

function openEdit(kind, id) {
  const doc = kind === 'trip' ? trip.value : store.getDoc(kind, id)
  sheet.value = { kind, id, doc, defaults: {} }
}

// 저장 · 삭제는 서버 응답을 기다려요(async/await). 실패하면 시트를 닫지 않아서 입력한 내용이 남아 있어요.
async function onSave(fields) {
  const { kind, id } = sheet.value
  try {
    await save(kind, id, fields)
    sheet.value = null
  } catch {
    // 오류 문구는 store.error로 화면 위에 보여줘요.
  }
}

async function save(kind, id, fields) {
  if (kind === 'trip') {
    await store.updateTrip(trip.value.id, fields)
  } else if (kind === 'newtrip') {
    const nid = await store.createTrip(
      { ...fields, title: fields.title || `${fields.dest || '새'} 여행`, members: ['나'] },
      trip.value?.id,
    )
    router.push({ name: 'trip', params: { id: nid } })
  } else {
    // 새 현지 통화 지출에는 지금 환율을 같이 저장해요. 나중에 환율을 바꿔도 이 지출 금액은 그대로예요.
    if (kind === 'expenses' && !id && fields.cur !== '₩' && rate.value) {
      fields.rate = rate.value
    }
    await store.saveDoc(kind, trip.value.id, id, fields)
    if (kind === 'items' && fields.date) day.value = fields.date // 추가한 날짜로 이동
  }
}

async function onDelete() {
  const { kind, id } = sheet.value
  try {
    if (kind === 'trip') {
      await store.deleteTrip(trip.value.id)
      router.replace('/')
    } else {
      await store.removeDoc(kind, id)
    }
    sheet.value = null
  } catch {
    // 오류 문구는 store.error로 보여줘요.
  }
}

// 시트 없이 바로 저장하는 동작(일행 · 준비물)은 실패해도 오류 문구만 보여주면 돼요.
const quiet = (promise) => promise.catch(() => {})

function pickTrip(id) {
  listOpen.value = false
  router.push({ name: 'trip', params: { id } })
}

// 공유 시트에서 "나가기"를 하면 다른 여행으로
function onLeft() {
  shareOpen.value = false
  router.replace('/')
}

function onLogout() {
  listOpen.value = false
  store.logout()
}

// ===== 일행 =====
const addMember = (name) =>
  quiet(store.updateTrip(trip.value.id, { members: [...(trip.value.members || []), name] }))
const removeMember = (name) =>
  quiet(
    store.updateTrip(trip.value.id, {
      members: (trip.value.members || []).filter((m) => m !== name),
    }),
  )

// ===== 준비물 =====
const addCheck = (text) => quiet(store.saveDoc('check', trip.value.id, null, { text, done: false }))
const toggleCheck = (id, done) => quiet(store.saveDoc('check', trip.value.id, id, { done }))
const removeCheck = (id) => quiet(store.removeDoc('check', id))

// ===== 일정 텍스트 복사 =====
const copyLabel = ref('일정 텍스트 복사')
async function copyText() {
  const text = buildShareText(
    calcTrip.value,
    flights.value,
    hotels.value,
    items.value,
    expenses.value,
  )
  try {
    await navigator.clipboard.writeText(text)
    copyLabel.value = '복사됐어요'
  } catch {
    copyLabel.value = '복사할 수 없어요'
  }
  setTimeout(() => (copyLabel.value = '일정 텍스트 복사'), 1800)
}
</script>

<template>
  <TripHeader
    :trip="shownTrip"
    :has-trip="!!trip"
    :can-edit="canEdit"
    :can-share="store.mode === 'api' && store.online"
    @open-list="listOpen = true"
    @edit-trip="openEdit('trip')"
    @share="shareOpen = true"
  />

  <main class="wrap">
    <p v-if="store.mode === 'api' && !store.online" class="err" role="status">
      오프라인이에요. 마지막으로 불러온 내용을 보여줘요. 고치려면 인터넷에 연결해주세요.
    </p>
    <p v-else-if="store.error" class="err" role="alert">{{ store.error }}</p>

    <!-- 서버 모드에서 로그인 전 -->
    <LoginCard v-if="store.needLogin" />

    <!-- 서버에 연결하는 중 (위 안내 문구만 보여줘요) -->
    <template v-else-if="!store.connected"></template>

    <!-- 여행이 하나도 없을 때 -->
    <template v-else-if="!trip">
      <p class="empty">아직 여행이 없어요. 첫 여행을 만들어보세요!</p>
      <button type="button" class="add" @click="openNew('newtrip')">+ 새 여행 만들기</button>
    </template>

    <template v-else>
      <!-- v-model="currentTab": TabBar가 탭을 바꾸면 currentTab의 set이 불려서 주소가 바뀌어요. -->
      <TabBar v-model="currentTab" />

      <OverviewTab
        v-if="currentTab === 'overview'"
        :trip="calcTrip"
        :flights="flights"
        :hotels="hotels"
        :items="items"
        @open-day="openDay"
      />
      <PlanTab
        v-else-if="currentTab === 'plan'"
        v-model:day="day"
        :trip="calcTrip"
        :flights="flights"
        :hotels="hotels"
        :items="items"
        @add="openNew"
        @edit="openEdit"
      />
      <BookTab
        v-else-if="currentTab === 'book'"
        :trip="trip"
        :flights="flights"
        :hotels="hotels"
        @add="openNew"
        @edit="openEdit"
      />
      <MoneyTab
        v-else-if="currentTab === 'money'"
        :trip="calcTrip"
        :expenses="expenses"
        :fx="fx"
        @retry-fx="fxStore.refresh(trip.cur)"
        @add-member="addMember"
        @remove-member="removeMember"
        @add="openNew"
        @edit="openEdit"
      />
      <CheckTab
        v-else
        :items="checks"
        @add="addCheck"
        @toggle="toggleCheck"
        @remove="removeCheck"
      />

      <footer>
        <span>{{ store.mode === 'api' ? '서버(DB)에 저장돼요' : '이 브라우저에 저장돼요' }}</span>
        <button type="button" @click="copyText">{{ copyLabel }}</button>
      </footer>
    </template>
  </main>

  <!-- 시트는 열려 있을 때만 그려요. 열 때마다 새로 만들어지니 입력칸도 매번 새 값으로 채워져요. -->
  <EditSheet
    v-if="sheet"
    :kind="sheet.kind"
    :doc="sheet.doc"
    :defaults="sheet.defaults"
    :trip="trip"
    :can-delete="!!sheet.doc"
    @save="onSave"
    @delete="onDelete"
    @close="sheet = null"
  />
  <TripListSheet
    v-if="listOpen"
    :trips="store.data.trips"
    :current-id="trip?.id"
    :user="store.user"
    @logout="onLogout"
    @pick="pickTrip"
    @create="openNew('newtrip')"
    @close="listOpen = false"
  />

  <ShareSheet v-if="shareOpen && trip" :trip="trip" @close="shareOpen = false" @left="onLeft" />
</template>

<style scoped>
.err {
  margin: 16px 0 0;
  padding: 12px 14px;
  border-radius: 12px;
  background: var(--plumbg);
  color: var(--plum);
  font-size: 14px;
  font-weight: 500;
}
footer {
  border-top: 1px solid var(--line);
  margin-top: 28px;
  padding: 16px 0 40px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 14px;
  color: var(--mut);
}
footer button {
  border: 1px solid var(--line);
  background: var(--card);
  border-radius: 999px;
  padding: 8px 16px;
  min-height: 44px;
  font-weight: 500;
}
</style>
