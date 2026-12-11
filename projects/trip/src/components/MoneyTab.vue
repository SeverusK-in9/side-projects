<!-- 정산 탭: 일행, 환율, 총액, 정산 결과(누가 누구에게 얼마), 지출 내역 -->
<script setup>
import { computed, inject, ref } from 'vue'
import { md } from '@/utils/date.js'
import { curOf, n0 } from '@/utils/money.js'
import { krw, round10, settle } from '@/utils/settle.js'

const props = defineProps({
  trip: { type: Object, required: true }, // rate에는 실제 계산에 쓰는 환율(고정 또는 자동)이 들어 있어요.
  expenses: { type: Array, required: true },
  fx: { type: Object, required: true }, // { records(최신순), source, status, fixed }
})
const emit = defineEmits(['add-member', 'remove-member', 'add', 'edit', 'retry-fx'])

// 보기 전용이면 고치는 버튼을 숨겨요. (PlannerView가 provide한 값, 서버도 403으로 막아요)
const canEdit = inject('canEdit', ref(true))

// ===== 자동 환율 =====
const latest = computed(() => props.fx.records[0] || null)
const prev = computed(() => props.fx.records[1] || null)
const diff = computed(() => (latest.value && prev.value ? latest.value.rate - prev.value.rate : 0))
const rate2 = (v) =>
  (+v).toLocaleString('ko-KR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

// 최근 30개 기록으로 작은 추이 그래프(스파크라인)의 점 좌표를 만들어요. (가로 300 × 세로 60)
const sparkPoints = computed(() => {
  const a = props.fx.records.slice(0, 30).reverse()
  if (a.length < 2) return ''
  const v = a.map((x) => x.rate)
  const mn = Math.min(...v)
  const r = Math.max(...v) - mn || 1
  return v
    .map(
      (y, i) =>
        `${((i * 300) / (v.length - 1)).toFixed(1)},${(55 - ((y - mn) / r) * 50).toFixed(1)}`,
    )
    .join(' ')
})

const cu = computed(() => curOf(props.trip.cur))
const members = computed(() => props.trip.members || [])

// ===== 일행 =====
const name = ref('')
function addMember() {
  const v = name.value.trim()
  if (!v || members.value.includes(v)) return
  emit('add-member', v)
  name.value = ''
}

// ===== 합계와 정산 =====
const total = computed(() => props.expenses.reduce((s, e) => s + krw(e, props.trip), 0))
const result = computed(() => settle(props.trip, props.expenses))
const names = computed(() => Object.keys(result.value.bal))

// 최근 지출이 위로
const sorted = computed(() =>
  [...props.expenses].sort(
    (a, b) => (b.date || '').localeCompare(a.date || '') || (b.ts || 0) - (a.ts || 0),
  ),
)

// "약 12,000원 (100엔 910원)" — 현지 통화 지출의 원화 환산 설명
function krwNote(e) {
  if (e.cur === '₩') return ''
  const rate = +e.rate || +props.trip.rate
  if (!rate) return ''
  return ` · 약 ${n0(krw(e, props.trip))}원 (${cu.value.unit}${cu.value.name} ${n0(rate)}원)`
}
const balClass = (v) => (v > 0.5 ? 'pos' : v < -0.5 ? 'neg' : '')
</script>

<template>
  <section>
    <div class="h2">일행</div>
    <div class="mem">
      <span v-for="m in members" :key="m">
        {{ m }}
        <button
          v-if="canEdit"
          type="button"
          :aria-label="`${m} 빼기`"
          @click="emit('remove-member', m)"
        >
          ×
        </button>
      </span>
      <span v-if="!members.length" class="mem-empty">일행 이름을 추가하세요</span>
    </div>
    <form v-if="canEdit" class="newck mem-form" @submit.prevent="addMember">
      <input v-model="name" placeholder="이름 추가 (예: 지민)" aria-label="일행 이름" />
      <button>추가</button>
    </form>

    <div class="h2">환율</div>
    <!-- 자동 환율 기록이 있을 때: 최신값, 전 기록 대비 등락, 추이 그래프, 기록 표 -->
    <template v-if="latest">
      <div class="fxnow">
        <div>
          <small>최신 {{ cu.name }} 환율 · {{ md(latest.date) }} 기준</small>
          <b>{{ cu.unit }}{{ cu.name }} = {{ rate2(latest.rate) }}원</b>
          <span v-if="prev" :class="diff > 0 ? 'neg' : diff < 0 ? 'pos' : ''">
            전 기록보다 {{ diff > 0 ? '▲' : diff < 0 ? '▼' : '' }}{{ Math.abs(diff).toFixed(2) }}원
          </span>
        </div>
        <small v-if="fx.fixed">계산에는 고정 환율 {{ n0(fx.fixed) }}원을 쓰는 중</small>
        <small v-else>계산에 이 환율을 써요</small>
      </div>
      <svg
        v-if="sparkPoints"
        class="spark"
        viewBox="0 0 300 60"
        preserveAspectRatio="none"
        aria-hidden="true"
      >
        <polyline
          fill="none"
          stroke="var(--plum)"
          stroke-width="2"
          vector-effect="non-scaling-stroke"
          :points="sparkPoints"
        />
      </svg>
      <details>
        <summary>환율 기록 {{ fx.records.length }}건</summary>
        <table class="bal">
          <tbody>
            <tr v-for="x in fx.records.slice(0, 60)" :key="x.date">
              <td>{{ md(x.date) }}</td>
              <td>{{ rate2(x.rate) }}원</td>
            </tr>
          </tbody>
        </table>
      </details>
      <p v-if="fx.source" class="sample">
        <a :href="fx.source.url" target="_blank" rel="noopener">{{ fx.source.name }}</a>
        기준이에요. 실제 환전 · 카드 결제 환율과는 차이가 있어요. 고정하고 싶으면 ‘여행 정보
        수정’에서 환율을 넣어 주세요.
      </p>
    </template>

    <!-- 아직 자동 환율이 없을 때 -->
    <div v-else class="fxnow">
      <div>
        <small>{{ cu.name }} 환율</small>
        <b>{{ fx.fixed ? `${cu.unit} ${cu.name} = ${n0(fx.fixed)}원` : '불러오는 중' }}</b>
      </div>
      <small v-if="fx.status === 'error'">
        자동 환율을 불러오지 못했어요.
        <button type="button" class="retry" @click="emit('retry-fx')">다시 시도</button>
      </small>
      <small v-else-if="fx.status === 'loading'">자동 환율을 불러오는 중이에요…</small>
    </div>

    <div class="tot">
      <div>
        <small>총 지출</small><b>{{ n0(total) }}원</b>
      </div>
      <div>
        <small>1인당 평균</small
        ><b>{{ members.length ? n0(total / members.length) + '원' : '–' }}</b>
      </div>
    </div>

    <div class="h2">정산 결과</div>
    <p v-if="!names.length || !expenses.length" class="empty">
      지출을 추가하면 누가 누구에게 얼마를 보내면 되는지 계산해 드려요.
    </p>
    <template v-else>
      <ul class="xfer">
        <li v-for="([from, to, x], i) in result.tr" :key="i">
          {{ from }} → {{ to }} <b>{{ n0(round10(x)) }}원</b>
        </li>
        <li v-if="!result.tr.length">모두 정산 완료예요</li>
      </ul>
      <table class="bal">
        <thead>
          <tr>
            <th>이름</th>
            <th>낸 돈</th>
            <th>쓴 몫</th>
            <th>차액</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="k in names" :key="k">
            <td>{{ k }}</td>
            <td>{{ n0(result.paid[k]) }}</td>
            <td>{{ n0(result.share[k]) }}</td>
            <td :class="balClass(result.bal[k])">
              {{ result.bal[k] > 0.5 ? '+' : '' }}{{ n0(result.bal[k]) }}
            </td>
          </tr>
        </tbody>
      </table>
      <p class="sample note">현지 통화 지출은 입력한 날의 환율로 원화 환산해요.</p>
    </template>

    <div class="h2">
      지출 내역
      <button v-if="canEdit" type="button" @click="emit('add', 'expenses')">+ 지출</button>
    </div>
    <ul class="list">
      <li v-for="e in sorted" :key="e.id" class="row">
        <div class="t none">{{ md(e.date) || '날짜 없음' }}</div>
        <div>
          <h3>
            {{ e.title || '지출' }}
            <span class="yen"
              >{{ e.cur === '₩' ? '' : e.cur || cu.sym }}{{ n0(e.amount)
              }}{{ e.cur === '₩' ? '원' : '' }}</span
            >
          </h3>
          <p>
            {{ e.payer || '?' }} 결제 ·
            {{ (e.split && e.split.length ? e.split : ['모두']).join(', ') }}{{ krwNote(e)
            }}{{ e.memo ? '\n' + e.memo : '' }}
          </p>
          <div class="acts">
            <button v-if="canEdit" type="button" @click="emit('edit', 'expenses', e.id)">
              수정
            </button>
          </div>
        </div>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.mem {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 8px 0;
}
.mem > span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: var(--plumbg);
  border-radius: 999px;
  padding: 4px 4px 4px 14px;
  font-weight: 500;
}
.mem > span.mem-empty {
  padding: 6px 14px;
}
.mem span button {
  background: none;
  border: 0;
  min-width: 32px;
  min-height: 32px;
  color: var(--mut);
  font-size: 18px;
}
.mem-form {
  margin-top: 4px;
}
.tot {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 10px;
  margin: 12px 0;
}
.tot div {
  background: var(--ind);
  color: #fff;
  border-radius: 16px;
  padding: 14px 16px;
}
.tot div:last-child {
  background: var(--card);
  color: var(--ink);
  border: 1px solid var(--line);
}
.tot b {
  display: block;
  font-size: clamp(22px, 6vw, 28px);
  line-height: 1.15;
  white-space: nowrap;
}
.tot small {
  font-size: 13px;
  opacity: 0.8;
}
.bal {
  width: 100%;
  border-collapse: collapse;
  font-size: 15px;
}
.bal th,
.bal td {
  padding: 10px 4px;
  border-bottom: 1px solid var(--line);
  text-align: right;
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}
.bal th:first-child,
.bal td:first-child {
  text-align: left;
}
.bal th {
  font-size: 13px;
  color: var(--mut);
  font-weight: 500;
}
.pos {
  color: #2f7a52;
  font-weight: 700;
}
.neg {
  color: #c0262d;
  font-weight: 700;
}
.xfer {
  list-style: none;
  padding: 0;
  margin: 8px 0;
}
.xfer li {
  padding: 12px 14px;
  border-radius: 12px;
  background: var(--plumbg);
  margin-bottom: 8px;
  font-weight: 500;
}
.xfer li b {
  white-space: nowrap;
}
.fxnow {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 8px;
  flex-wrap: wrap;
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 14px 16px;
}
.fxnow small {
  display: block;
  color: var(--mut);
  font-size: 13px;
}
.fxnow b {
  display: block;
  font-size: clamp(22px, 6vw, 28px);
  white-space: nowrap;
}
.fxnow span {
  font-size: 14px;
}
.spark {
  width: 100%;
  height: 60px;
  display: block;
  margin: 8px 0;
}
details summary {
  cursor: pointer;
  color: var(--plum);
  font-weight: 500;
  min-height: 44px;
  display: flex;
  align-items: center;
}
.sample a {
  color: inherit;
}
.retry {
  border: 0;
  background: none;
  color: var(--plum);
  font-weight: 700;
  padding: 0;
}
.note {
  margin-top: 8px;
}
</style>
