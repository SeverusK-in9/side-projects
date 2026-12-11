<!-- 한눈에 보기 탭: 여행 전체 일정을 Day 1부터 끝까지 이어서 보여줘요. (보기 전용) -->
<script setup>
import { computed, inject, ref, watch } from 'vue'
import { md, tripDays } from '@/utils/date.js'
import { curOf, n0, wonText } from '@/utils/money.js'
import { PIN_LABEL, buildDayRows, routeLink, safeLink, stops } from '@/utils/plan.js'
import { MAPS_KEY, MODE_ICON, buildMapPoints, flightAirport, minText } from '@/utils/maps.js'
import { API_URL, routeLegs } from '@/api/planner.js'
import { useTransferStore } from '@/stores/transfer.js'
import TripMap from './TripMap.vue'
import HotelCard from './HotelCard.vue'
import { isDark } from '@/utils/theme.js'

const props = defineProps({
  trip: { type: Object, required: true },
  flights: { type: Array, required: true },
  hotels: { type: Array, required: true },
  items: { type: Array, required: true },
})
const emit = defineEmits(['open-day'])

// 보기 전용이면 고치는 버튼을 숨겨요. (PlannerView가 provide한 값, 서버도 403으로 막아요)
const canEdit = inject('canEdit', ref(true))

const sym = computed(() => curOf(props.trip.cur).sym)

// 날짜마다 { date, rows, total } 를 미리 계산해요. 일정 탭과 같은 계산(buildDayRows)을 그대로 써요.
const days = computed(() =>
  tripDays(props.trip.start, props.trip.end).map((date, i) => {
    const rows = buildDayRows(
      date,
      props.trip,
      props.flights,
      props.hotels,
      props.items,
      transfer.transferOf,
    )
    return {
      date,
      no: i + 1,
      rows,
      route: routeLink(rows, props.trip), // 구글맵 길찾기 링크 (장소 2곳 이상일 때)
      total: props.items.filter((x) => x.date === date).reduce((s, x) => s + (+x.cost || 0), 0),
    }
  }),
)

// ===== 지도 =====
// 한 번에 한 날짜만 펼쳐요. (지도를 여러 개 띄우면 무겁고 무료 사용량도 빨리 줄어요)
const openMap = ref(null) // 펼친 날짜 (없으면 null)
const toggleMap = (date) => (openMap.value = openMap.value === date ? null : date)
// 공항 좌표: 처음 한 번만 장소 검색으로 찾고 이 브라우저에 기억해요. (stores/transfer.js)
const transfer = useTransferStore()

const openDay = computed(() => days.value.find((x) => x.date === openMap.value) || null)
// 펼친 날에 항공편이 있으면 그 공항 좌표를 찾아둬요.
watch(openDay, (d) => {
  for (const r of d?.rows || []) {
    const code = r.fl && flightAirport(r.fl, props.trip)
    if (code) transfer.findAirport(code)
  }
})

const mapPoints = computed(() =>
  openDay.value
    ? buildMapPoints(openDay.value.rows, props.trip, (code) => transfer.airports[code])
    : null,
)

// 지도를 펼치면 구간별 실제 경로를 서버에 물어봐요. (서버 모드에서만, 실패하면 점선 직선으로)
const legs = ref(null)
const legMsg = ref('')
let asked = '' // 마지막으로 물어본 지점 목록 (같은 동선이면 다시 묻지 않아요)
watch(
  () => mapPoints.value?.path,
  async (path) => {
    const sig = JSON.stringify(path?.map((p) => [p.lat, p.lng]) || [])
    if (sig === asked) return
    asked = sig
    legs.value = null
    legMsg.value = ''
    if (!API_URL || !path || path.length < 2) return
    legMsg.value = '경로 불러오는 중…'
    try {
      const result = await routeLegs(path)
      if (asked !== sig) return // 그 사이 다른 날짜를 열었으면 버려요.
      legs.value = result
      legMsg.value = ''
    } catch (e) {
      if (asked === sig) legMsg.value = `${e.message} · 직선으로 보여드려요.`
    }
  },
)

// 지도 아래 요약: "H → 1 🚇 23분 · 1 → 2 🚶 8분"
const legSummary = computed(() => {
  const path = mapPoints.value?.path
  if (!legs.value || !path) return []
  return legs.value.map((leg, i) => ({
    from: path[i].label,
    to: path[i + 1].label,
    text: leg.minutes ? `${MODE_ICON[leg.mode] || ''} ${minText(leg.minutes)}` : '경로 없음',
  }))
})
const legTotal = computed(() => (legs.value || []).reduce((s, l) => s + (l.minutes || 0), 0))
// 대중교통 대신 차 경로로 바꾼 구간이 있으면 안내해요. (일본은 Google API가 대중교통 경로를 주지 않아요)
const noTransit = computed(() => (legs.value || []).some((l) => l.noTransit))
const allTotal = computed(() => props.items.reduce((s, x) => s + (+x.cost || 0), 0))
</script>

<template>
  <section class="overview">
    <p v-if="!days.length" class="empty">
      상단의 ‘여행 정보 수정’에서 날짜를 정하면 전체 일정이 여기에 보여요.
    </p>

    <!-- 숙소 카드: 날짜 · 메모(시설) · 근처 편의점 · 식당 -->
    <HotelCard v-if="hotels.length" :hotels="hotels" />

    <article v-for="d in days" :key="d.date" class="day">
      <header class="day-head">
        <div class="head-l">
          <h3>
            Day {{ d.no }} <span>{{ md(d.date) }}</span>
          </h3>
          <!-- 지도: 앱 안에서 펼치기 (지도 키가 있을 때) / 동선: 구글맵 길찾기 (장소 2곳 이상일 때) -->
          <button
            v-if="MAPS_KEY"
            type="button"
            class="mapb"
            :aria-expanded="String(openMap === d.date)"
            :aria-label="openMap === d.date ? '지도 접기' : '지도 보기'"
            @click="toggleMap(d.date)"
          >
            🗺 지도
          </button>
          <a
            v-if="d.route"
            class="mapb"
            :href="d.route.url"
            target="_blank"
            rel="noopener"
            :aria-label="`구글맵으로 동선 보기 (${d.route.count}곳)`"
            :title="`구글맵 길찾기 · ${d.route.count}곳${d.route.cut ? ' (앞 10곳)' : ''}`"
          >
            🧭 동선
          </a>
        </div>
        <button v-if="canEdit" type="button" class="edit" @click="emit('open-day', d.date)">
          편집
        </button>
      </header>

      <template v-if="openMap === d.date && mapPoints">
        <!-- 장소가 없으면 안내만, 있으면 지도 + 구간 요약 + 안내들 -->
        <p v-if="!mapPoints.markers.length" class="map-note">
          이 날은 지도에 표시할 장소가 없어요. 일정이나 숙소를 🔍 구글 검색으로 고르면 지도에
          나와요.
        </p>
        <template v-else>
          <!-- 화면 모드를 바꾸면 지도를 새로 만들어요. (지도 색은 만들 때만 정할 수 있어요) -->
          <TripMap
            :key="String(isDark)"
            :markers="mapPoints.markers"
            :path="mapPoints.path"
            :legs="legs"
          />
          <p v-if="legMsg" class="map-note">{{ legMsg }}</p>
          <p v-if="legSummary.length" class="map-note legs">
            <span v-for="(l, i) in legSummary" :key="i">
              <b>{{ l.from }}</b> → <b>{{ l.to }}</b> {{ l.text }}
            </span>
            <span v-if="legTotal" class="total">이동 합계 {{ minText(legTotal) }}</span>
          </p>
          <p v-if="noTransit" class="map-note">
            🚗 표시 구간은 차(택시) 기준이에요. 이 지역은 Google이 대중교통 경로를 앱 밖으로 주지
            않아서, 대중교통은 🧭 동선(구글맵 앱)에서 확인하세요.
          </p>
          <p v-if="mapPoints.missing" class="map-note">
            지도에 안 보이는 일정 {{ mapPoints.missing }}개 · 수정에서 🔍 장소 찾기로 고르면 나와요.
          </p>
        </template>
      </template>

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
              <a
                v-if="safeLink(r.it.link)"
                class="lk"
                :href="safeLink(r.it.link)"
                target="_blank"
                rel="noopener"
                :aria-label="`${r.it.title} 링크 열기`"
                >🔗</a
              >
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
.head-l {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.head-l h3 {
  margin-right: 2px;
}
/* 지도 · 동선 버튼: 작은 알약 모양 */
.mapb {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  text-decoration: none;
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 999px;
  padding: 4px 10px;
  min-height: 34px;
  font-size: 13px;
  font-weight: 500;
}
.mapb[aria-expanded='true'] {
  border-color: var(--ind);
}
.lk {
  margin-left: 4px;
  text-decoration: none;
}
.map-note {
  margin: 8px 0 0;
  color: var(--mut);
  font-size: 13px;
}
.map-note.legs {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
}
.map-note.legs b {
  color: var(--ink);
}
.map-note.legs .total {
  color: var(--ink);
  font-weight: 500;
}
.day-head .edit {
  flex: none;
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
