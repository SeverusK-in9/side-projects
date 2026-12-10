<!-- 일정 탭: Day 칩으로 날짜를 고르고, 그날 일정을 시간순으로 보여줘요. -->
<script setup>
import { computed, ref, watch } from 'vue'
import { md, tripDays } from '@/utils/date.js'
import { curOf, n0, wonText } from '@/utils/money.js'
import {
  PIN_EMPTY_TIME,
  PIN_LABEL,
  buildDayRows,
  mapSearchUrl,
  routeLink,
  stops,
  tourMeta,
} from '@/utils/plan.js'
import { MAPS_KEY, buildMapPoints } from '@/utils/maps.js'
import TripMap from './TripMap.vue'

const props = defineProps({
  trip: { type: Object, required: true },
  flights: { type: Array, required: true },
  hotels: { type: Array, required: true },
  items: { type: Array, required: true },
  day: { type: String, default: null }, // 부모의 v-model:day
})
const emit = defineEmits(['update:day', 'add', 'edit'])

const days = computed(() => tripDays(props.trip.start, props.trip.end))
// 고른 날이 여행 기간 밖이면(여행 날짜를 바꾼 경우 등) 첫날을 보여줘요.
const current = computed(() => (days.value.includes(props.day) ? props.day : days.value[0]))

const rows = computed(() =>
  current.value
    ? buildDayRows(current.value, props.trip, props.flights, props.hotels, props.items)
    : [],
)
const route = computed(() => routeLink(rows.value, props.trip))

// ===== 지도 =====
// 펼침/접힘은 이 브라우저에 기억해요. (다음에 열어도 그대로)
const MAP_KEY = 'planner.mapOpen'
const mapOpen = ref(localStorage.getItem(MAP_KEY) === '1')
watch(mapOpen, (v) => localStorage.setItem(MAP_KEY, v ? '1' : '0'))
const mapPoints = computed(() => buildMapPoints(rows.value))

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
      <!-- 지도 버튼 줄: 앱 안 지도 펼치기(지도 키가 있을 때) + 구글맵 앱으로 동선 열기(장소 2곳 이상일 때) -->
      <div v-if="MAPS_KEY || route" class="mapbar">
        <button
          v-if="MAPS_KEY"
          type="button"
          class="mapb"
          :aria-expanded="String(mapOpen)"
          @click="mapOpen = !mapOpen"
        >
          🗺 {{ mapOpen ? '지도 접기' : '지도 보기' }}
        </button>
        <a v-if="route" class="mapb" :href="route.url" target="_blank" rel="noopener">
          🧭 구글맵으로 동선 보기
          <small>{{ route.count }}곳{{ route.cut ? ' (앞 10곳)' : '' }}</small>
        </a>
      </div>
      <template v-if="MAPS_KEY">
        <template v-if="mapOpen">
          <TripMap
            v-if="mapPoints.markers.length"
            :markers="mapPoints.markers"
            :path="mapPoints.path"
          />
          <p v-else class="map-note">
            이 날은 지도에 표시할 장소가 없어요. 일정이나 숙소를 🔍 구글 검색으로 고르면 지도에
            나와요.
          </p>
          <p v-if="mapPoints.markers.length && mapPoints.missing" class="map-note">
            지도에 안 보이는 일정 {{ mapPoints.missing }}개 · 수정에서 🔍 장소 찾기로 고르면 나와요.
          </p>
        </template>
      </template>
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
                <div v-if="stops(r.it).length" class="course">
                  <template v-for="(s, i) in stops(r.it)" :key="i">
                    <span v-if="i">→</span>{{ s }}
                  </template>
                </div>
              </template>
              <p v-if="r.it.memo">{{ r.it.memo }}</p>
              <div class="acts">
                <span v-if="+r.it.cost" class="yen">{{ sym }}{{ n0(r.it.cost) }}</span>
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
                <button type="button" @click="emit('edit', 'items', r.it.id)">수정</button>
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

    <div class="two add-row">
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
.mapbar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}
.mapb {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  text-decoration: none;
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 999px;
  padding: 8px 16px;
  min-height: 40px;
  font-size: 14px;
  font-weight: 500;
}
.mapb small {
  color: var(--mut);
  font-size: 12px;
}
.mapb[aria-expanded='true'] {
  border-color: var(--ind);
}
.map-note {
  margin: 8px 0 0;
  color: var(--mut);
  font-size: 13px;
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
.add-row {
  margin: 16px 0;
}
.add-row .add {
  margin: 0;
}
</style>
