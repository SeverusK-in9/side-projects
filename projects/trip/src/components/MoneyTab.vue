<!-- 정산 탭: 일행, 환율, 총액, 정산 결과(누가 누구에게 얼마), 지출 내역 -->
<script setup>
import { computed, ref } from 'vue'
import { md } from '@/utils/date.js'
import { curOf, n0 } from '@/utils/money.js'
import { krw, round10, settle } from '@/utils/settle.js'

const props = defineProps({
  trip: { type: Object, required: true },
  expenses: { type: Array, required: true },
})
const emit = defineEmits(['add-member', 'remove-member', 'add', 'edit'])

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
        <button type="button" :aria-label="`${m} 빼기`" @click="emit('remove-member', m)">×</button>
      </span>
      <span v-if="!members.length" class="mem-empty">일행 이름을 추가하세요</span>
    </div>
    <form class="newck mem-form" @submit.prevent="addMember">
      <input v-model="name" placeholder="이름 추가 (예: 지민)" aria-label="일행 이름" />
      <button>추가</button>
    </form>

    <div class="h2">환율</div>
    <div class="fxnow">
      <div>
        <small>{{ cu.name }} 환율 (직접 입력)</small>
        <b>{{ +trip.rate ? `${cu.unit} ${cu.name} = ${n0(trip.rate)}원` : '미입력' }}</b>
      </div>
      <small>‘여행 정보 수정’에서 환율을 넣어 주세요. 자동 환율 기록은 다음 단계에서 붙여요.</small>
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
      지출 내역 <button type="button" @click="emit('add', 'expenses')">+ 지출</button>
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
            <button type="button" @click="emit('edit', 'expenses', e.id)">수정</button>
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
.note {
  margin-top: 8px;
}
</style>
