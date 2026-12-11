<!-- 항공·숙소 탭: 항공편은 탑승권 카드, 숙소는 카드로 보여줘요. -->
<script setup>
import { computed, inject, ref } from 'vue'
import { md, nights } from '@/utils/date.js'
import { mapSearchUrl } from '@/utils/plan.js'

const props = defineProps({
  trip: { type: Object, required: true },
  flights: { type: Array, required: true },
  hotels: { type: Array, required: true },
})
const emit = defineEmits(['add', 'edit'])

// 보기 전용이면 고치는 버튼을 숨겨요. (PlannerView가 provide한 값, 서버도 403으로 막아요)
const canEdit = inject('canEdit', ref(true))

// 날짜 + 출발 시각 순서로 정렬
const sortedFlights = computed(() =>
  [...props.flights].sort((a, b) =>
    ((a.date || '') + (a.dep || '')).localeCompare((b.date || '') + (b.dep || '')),
  ),
)
</script>

<template>
  <section>
    <div class="h2">
      항공편 <button v-if="canEdit" type="button" @click="emit('add', 'flights')">+ 추가</button>
    </div>
    <div v-for="f in sortedFlights" :key="f.id" class="tk">
      <div class="hd">
        <b>{{ f.dir }}</b
        ><span>{{ md(f.date) }} · {{ f.air }} {{ f.no }}</span>
      </div>
      <div>
        <div class="ap">{{ f.from }}</div>
        <div class="tm">{{ f.dep }}</div>
      </div>
      <div class="mid">────✈</div>
      <div class="r">
        <div class="ap">{{ f.to }}</div>
        <div class="tm">{{ f.arr }}</div>
      </div>
      <div class="ft">
        <span>{{ f.memo }}</span>
        <button v-if="canEdit" class="tk-edit" type="button" @click="emit('edit', 'flights', f.id)">
          수정
        </button>
      </div>
    </div>
    <p v-if="!flights.length" class="empty">
      항공편을 추가하면 해당 날짜 일정에도 자동으로 보여요.
    </p>

    <div class="h2">
      숙소 <button v-if="canEdit" type="button" @click="emit('add', 'hotels')">+ 추가</button>
    </div>
    <div v-for="h in hotels" :key="h.id" class="ht">
      <h3>{{ h.name }}</h3>
      <div class="meta">
        {{ md(h.in) }} – {{ md(h.out)
        }}{{ nights(h.in, h.out) ? ` · ${nights(h.in, h.out)}박` : '' }}
      </div>
      <div v-if="h.addr" class="meta">{{ h.addr }}</div>
      <div v-if="h.conf" class="meta">예약번호 {{ h.conf }}</div>
      <div v-if="h.memo" class="meta">{{ h.memo }}</div>
      <div class="acts">
        <a
          :href="mapSearchUrl(h.addr || `${h.name || ''} ${trip.dest || ''}`, h.placeId)"
          target="_blank"
          rel="noopener"
          >지도</a
        >
        <button v-if="canEdit" type="button" @click="emit('edit', 'hotels', h.id)">수정</button>
      </div>
    </div>
    <p v-if="!hotels.length" class="empty">
      숙소를 추가하면 일정 화면에 체크인 · 복귀 일정이 자동으로 생겨요.
    </p>
  </section>
</template>

<style scoped>
.tk {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 16px;
  margin-bottom: 12px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  gap: 8px;
  align-items: center;
}
.tk .ap {
  font-size: clamp(24px, 7vw, 30px);
  font-weight: 700;
  line-height: 1;
}
.tk .tm {
  font-size: 15px;
  font-variant-numeric: tabular-nums;
}
.tk .r {
  text-align: right;
}
.tk .mid {
  text-align: center;
  color: var(--mut);
  font-size: 13px;
}
.tk .hd,
.tk .ft {
  grid-column: 1/-1;
  display: flex;
  justify-content: space-between;
  gap: 8px;
  font-size: 14px;
  color: var(--mut);
  flex-wrap: wrap;
}
.tk .hd b {
  color: var(--plum);
}
.tk-edit {
  background: transparent;
  color: var(--plum);
  border: 1px solid var(--line);
  border-radius: 999px;
  min-height: 36px;
  padding: 4px 12px;
  font-size: 14px;
}
.ht {
  background: var(--card);
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 16px;
  margin-bottom: 12px;
}
.ht h3 {
  margin: 0 0 4px;
  font-size: 18px;
}
.ht .meta {
  color: var(--mut);
}
</style>
