<!-- 한눈에 보기 탭: 여행 전체 일정을 Day 1부터 끝까지 이어서 보여줘요. (보기 전용) -->
<script setup>
import { computed } from 'vue'
import { md, tripDays } from '@/utils/date.js'
import { curOf, n0, wonText } from '@/utils/money.js'
import { PIN_LABEL, buildDayRows, stops } from '@/utils/plan.js'

const props = defineProps({
  trip: { type: Object, required: true },
  flights: { type: Array, required: true },
  hotels: { type: Array, required: true },
  items: { type: Array, required: true },
})
const emit = defineEmits(['open-day'])

const sym = computed(() => curOf(props.trip.cur).sym)

// 날짜마다 { date, rows, total } 를 미리 계산해요. 일정 탭과 같은 계산(buildDayRows)을 그대로 써요.
const days = computed(() =>
  tripDays(props.trip.start, props.trip.end).map((date, i) => ({
    date,
    no: i + 1,
    rows: buildDayRows(date, props.trip, props.flights, props.hotels, props.items),
    total: props.items.filter((x) => x.date === date).reduce((s, x) => s + (+x.cost || 0), 0),
  })),
)
const allTotal = computed(() => props.items.reduce((s, x) => s + (+x.cost || 0), 0))
</script>

<template>
  <section class="overview">
    <p v-if="!days.length" class="empty">
      상단의 ‘여행 정보 수정’에서 날짜를 정하면 전체 일정이 여기에 보여요.
    </p>

    <article v-for="d in days" :key="d.date" class="day">
      <header class="day-head">
        <h3>
          Day {{ d.no }} <span>{{ md(d.date) }}</span>
        </h3>
        <button type="button" @click="emit('open-day', d.date)">편집</button>
      </header>

      <ul v-if="d.rows.length" class="ov-list">
        <template v-for="r in d.rows" :key="r.key">
          <!-- 숙소 고정 일정은 한 줄로 작게 -->
          <li v-if="r.pin" class="ov-row pin">
            <span class="t">{{ r.show }}</span>
            <span
              ><span class="tag 숙소">숙소</span>{{ PIN_LABEL[r.kind] }} · {{ r.pin.name }}
              <small v-if="r.note">{{ r.note }}</small></span
            >
          </li>
          <li v-else-if="r.ap" class="ov-row pin">
            <span class="t">{{ r.show }}</span>
            <span
              ><span class="tag 항공">항공</span>공항 도착 <small>{{ r.note }}</small></span
            >
          </li>
          <li v-else-if="r.fl" class="ov-row">
            <span class="t">{{ r.fl.dep }}</span>
            <span>
              <span class="tag 항공">항공</span>{{ r.fl.from }} → {{ r.fl.to }}
              <small>{{ r.fl.air }} {{ r.fl.no }} · 도착 {{ r.fl.arr }}</small>
            </span>
          </li>
          <li v-else class="ov-row">
            <span class="t">
              {{ r.it.time }}<small v-if="r.it.endT">~{{ r.it.endT }}</small>
            </span>
            <span>
              <span class="tag" :class="r.it.cat">{{ r.it.cat }}</span
              >{{ r.it.title }}
              <small v-if="r.it.cat === '투어' && stops(r.it).length">{{
                stops(r.it).join(' → ')
              }}</small>
              <small v-else-if="r.it.memo">{{ r.it.memo }}</small>
            </span>
            <span v-if="+r.it.cost" class="yen">{{ sym }}{{ n0(r.it.cost) }}</span>
          </li>
        </template>
      </ul>
      <p v-else class="day-empty">비어 있는 날이에요.</p>

      <p v-if="d.total" class="day-sum">
        예상 {{ sym }}{{ n0(d.total) }}{{ wonText(d.total, trip) }}
      </p>
    </article>

    <div v-if="days.length" class="sum">
      <span>여행 전체 예상</span>
      <span>{{ sym }}{{ n0(allTotal) }}{{ wonText(allTotal, trip) }}</span>
    </div>
  </section>
</template>

<style scoped>
.overview {
  padding-top: 16px;
}
.day {
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 12px;
}
.day-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}
.day-head h3 {
  margin: 0;
  font-size: 18px;
  color: light-dark(var(--ind), var(--ink));
}
.day-head h3 span {
  color: var(--mut);
  font-size: 14px;
  font-weight: 500;
  margin-left: 4px;
}
.day-head button {
  font-size: 14px;
  color: var(--plum);
  background: none;
  border: 1px solid var(--line);
  border-radius: 999px;
  padding: 4px 14px;
  min-height: 36px;
  font-weight: 700;
}
.ov-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
.ov-row {
  display: grid;
  grid-template-columns: 56px minmax(0, 1fr) auto;
  gap: 10px;
  align-items: baseline;
  padding: 8px 0;
  border-top: 1px solid var(--line);
  font-size: 15px;
}
.ov-row:first-child {
  border-top: 0;
}
.ov-row .t {
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}
.ov-row .t small {
  display: block;
  font-size: 12px;
  font-weight: 500;
  color: var(--mut);
}
.ov-row small {
  display: block;
  color: var(--mut);
  font-size: 13px;
  margin-top: 2px;
}
.ov-row.pin {
  background: var(--plumbg);
  border-top: 0;
  border-radius: 10px;
  padding: 6px 10px;
  margin: 4px -10px;
  font-size: 14px;
}
.ov-row .tag {
  vertical-align: 1px;
}
.day-empty {
  color: var(--mut);
  font-size: 14px;
  margin: 4px 0;
}
.day-sum {
  margin: 6px 0 0;
  text-align: right;
  font-size: 13px;
  color: var(--mut);
}
</style>
