<!-- 일정 탭: Day 칩으로 날짜를 고르고, 그날 일정을 시간순으로 보여줘요. -->
<script setup>
import { computed, inject, ref } from 'vue'
import { md, tripDays } from '@/utils/date.js'
import { curOf, n0, wonText } from '@/utils/money.js'
import {
  PIN_EMPTY_TIME,
  PIN_LABEL,
  buildDayRows,
  courseSteps,
  mapSearchUrl,
  safeLink,
  stops,
  tourMeta,
} from '@/utils/plan.js'
import { useTransferStore } from '@/stores/transfer.js'

const props = defineProps({
  trip: { type: Object, required: true },
  flights: { type: Array, required: true },
  hotels: { type: Array, required: true },
  items: { type: Array, required: true },
  day: { type: String, default: null }, // 부모의 v-model:day
})
const emit = defineEmits(['update:day', 'add', 'edit'])

// 보기 전용이면 고치는 버튼을 숨겨요. (PlannerView가 provide한 값, 서버도 403으로 막아요)
const canEdit = inject('canEdit', ref(true))
// 숙소→공항 실제 이동 시간 (출국 날 체크아웃 시각 계산에 써요)
const transfer = useTransferStore()

const days = computed(() => tripDays(props.trip.start, props.trip.end))
// 고른 날이 여행 기간 밖이면(여행 날짜를 바꾼 경우 등) 첫날을 보여줘요.
const current = computed(() => (days.value.includes(props.day) ? props.day : days.value[0]))

const rows = computed(() =>
  current.value
    ? buildDayRows(
        current.value,
        props.trip,
        props.flights,
        props.hotels,
        props.items,
        transfer.transferOf,
      )
    : [],
)

const sym = computed(() => curOf(props.trip.cur).sym)
const dayTotal = computed(() =>
  props.items.filter((x) => x.date === current.value).reduce((s, x) => s + (+x.cost || 0), 0),
)
const allTotal = computed(() => props.items.reduce((s, x) => s + (+x.cost || 0), 0))
</script>

<template>
  <section>
    <div class="days">
      <button
        v-for="(d, i) in days"
        :key="d"
        type="button"
        :aria-pressed="String(d === current)"
        @click="emit('update:day', d)"
      >
        <b>Day {{ i + 1 }}</b
        ><small>{{ md(d) }}</small>
      </button>
    </div>

    <p v-if="!days.length" class="empty">
      상단의 ‘여행 정보 수정’에서 날짜를 정하면 날짜별 일정이 생겨요.
    </p>

    <template v-else>
      <ul v-if="rows.length" class="list">
        <!-- 한 줄의 종류(숙소 고정 / 항공편 / 일정)에 따라 다른 모양으로 그려요. -->
        <template v-for="r in rows" :key="r.key">
          <li v-if="r.pin" class="row pin">
            <div class="t" :class="{ none: !r.show }">{{ r.show || PIN_EMPTY_TIME[r.kind] }}</div>
            <div>
              <h3><span class="tag 숙소">숙소</span>{{ PIN_LABEL[r.kind] }} · {{ r.pin.name }}</h3>
              <p v-if="r.note">{{ r.note }}</p>
              <div class="acts">
                <a
                  :href="
                    mapSearchUrl(
                      r.pin.addr || `${r.pin.name || ''} ${trip.dest || ''}`,
                      r.pin.placeId,
                    )
                  "
                  target="_blank"
                  rel="noopener"
                  >지도</a
                >
              </div>
            </div>
          </li>

          <!-- 출국 날: 공항 도착 권장 시각 (항공편 시각에서 거꾸로 계산) -->
          <li v-else-if="r.ap" class="row pin">
            <div class="t">{{ r.show }}</div>
            <div>
              <h3><span class="tag 항공">항공</span>공항 도착</h3>
              <p>{{ r.note }}</p>
            </div>
          </li>

          <li v-else-if="r.fl" class="row">
            <div class="t">{{ r.fl.dep }}</div>
            <div>
              <h3>
                <span class="tag 항공">항공</span>{{ r.fl.from }} → {{ r.fl.to }} {{ r.fl.no }}
              </h3>
              <p>{{ r.fl.air }} · 도착 {{ r.fl.arr }}{{ r.fl.memo ? '\n' + r.fl.memo : '' }}</p>
            </div>
          </li>

          <li v-else class="row" :class="{ tour: r.it.cat === '투어' }">
            <div class="t" :class="{ none: !r.it.time }">
              {{ r.it.time || '시간 미정' }}<small v-if="r.it.endT">~{{ r.it.endT }}</small>
            </div>
            <div>
              <h3>
                <span class="tag" :class="r.it.cat">{{ r.it.cat }}</span
                >{{ r.it.title }}
              </h3>
              <template v-if="r.it.cat === '투어'">
                <p v-if="tourMeta(r.it)">{{ tourMeta(r.it) }}</p>
                <!-- 일정표를 붙여 넣었으면(줄 앞에 시각) 작은 시간표로, 아니면 → 로 이어서 -->
                <ol v-if="courseSteps(r.it).some((s) => s.time)" class="steps">
                  <li v-for="(s, i) in courseSteps(r.it)" :key="i">
                    <b
                      >{{ s.time }}<small v-if="s.end">~{{ s.end }}</small></b
                    ><span>{{ s.text }}</span>
                  </li>
                </ol>
                <div v-else-if="stops(r.it).length" class="course">
                  <template v-for="(s, i) in stops(r.it)" :key="i">
                    <span v-if="i">→</span>{{ s }}
                  </template>
                </div>
              </template>
              <p v-if="r.it.memo">{{ r.it.memo }}</p>
              <div class="acts">
                <span v-if="+r.it.cost" class="yen">{{ sym }}{{ n0(r.it.cost) }}</span>
                <a
                  v-if="safeLink(r.it.link)"
                  :href="safeLink(r.it.link)"
                  target="_blank"
                  rel="noopener"
                  >링크</a
                >
                <a
                  :href="
                    mapSearchUrl(
                      r.it.addr || `${r.it.title || ''} ${trip.dest || ''}`,
                      r.it.placeId,
                    )
                  "
                  target="_blank"
                  rel="noopener"
                  >지도</a
                >
                <button v-if="canEdit" type="button" @click="emit('edit', 'items', r.it.id)">
                  수정
                </button>
              </div>
            </div>
          </li>
        </template>
      </ul>
      <p v-else class="empty">이 날은 아직 비어 있어요.</p>

      <div class="sum">
        <span>오늘 예상 {{ sym }}{{ n0(dayTotal) }}{{ wonText(dayTotal, trip) }}</span>
        <span>전체 {{ sym }}{{ n0(allTotal) }}</span>
      </div>
    </template>

    <div v-if="canEdit" class="two add-row">
      <button class="add" type="button" @click="emit('add', 'items', { day: current })">
        + 일정 추가
      </button>
      <button class="add" type="button" @click="emit('add', 'items', { day: current, tour: true })">
        + 패키지 투어
      </button>
    </div>
  </section>
</template>

<style scoped>
.days {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 16px 0 4px;
  scroll-snap-type: x mandatory;
}
.days button {
  flex: none;
  scroll-snap-align: start;
  border: 1px solid var(--line);
  background: var(--card);
  border-radius: 14px;
  padding: 8px 14px;
  min-height: 56px;
  text-align: left;
  line-height: 1.25;
}
.days button b {
  display: block;
  font-size: 15px;
}
.days button small {
  color: var(--mut);
  font-size: 13px;
}
.days button[aria-pressed='true'] {
  background: var(--ind);
  border-color: var(--ind);
  color: #fff;
}
.days button[aria-pressed='true'] small {
  color: #c9cfe6;
}
.row.tour {
  background: light-dark(#eef1fb, #1a2140);
  border-radius: 12px;
  padding-inline: 10px;
  border-bottom: 0;
  margin: 6px -10px; /* 배경만 양옆으로 10px 넓혀서 시각 · 글자 위치는 다른 줄과 맞춰요 */
}
.row.pin {
  background: var(--plumbg);
  border-radius: 12px;
  padding-inline: 10px;
  border-bottom: 0;
  margin: 6px -10px; /* 배경만 양옆으로 10px 넓혀서 시각 · 글자 위치는 다른 줄과 맞춰요 */
}
.course {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 6px;
  margin-top: 6px;
  font-size: 14px;
  font-weight: 500;
}
.course span {
  color: var(--mut);
}
/* 투어 일정표: 왼쪽 시각 열 + 오른쪽 장소, 세로 점선으로 이어요 */
.steps {
  list-style: none;
  margin: 8px 0 2px;
  padding: 0 0 0 10px;
  border-left: 2px dotted light-dark(#b9c3e6, #3a4675);
  font-size: 14px;
}
.steps li {
  display: grid;
  grid-template-columns: 88px 1fr;
  gap: 8px;
  padding: 3px 0;
}
.steps b {
  font-variant-numeric: tabular-nums;
  font-weight: 700;
}
.steps small {
  color: var(--mut);
  font-weight: 500;
}
.add-row {
  margin: 16px 0;
}
.add-row .add {
  margin: 0;
}
</style>
