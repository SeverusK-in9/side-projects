<!-- 한눈에 탭 맨 위 숙소 카드: 날짜 · 체크인/아웃 · 메모(시설 정보) · 근처 편의점 · 식당 -->
<script setup>
import { computed, watchEffect } from 'vue'
import { md, nights } from '@/utils/date.js'
import { mapSearchUrl } from '@/utils/plan.js'
import { API_URL } from '@/api/planner.js'
import { useTransferStore } from '@/stores/transfer.js'

const props = defineProps({
  hotels: { type: Array, required: true },
})

// 근처에서 찾을 것: 종류, 제목, 몇 곳
const KINDS = [
  { type: 'convenience_store', label: '🏪 편의점', count: 3 },
  { type: 'restaurant', label: '🍜 식당', count: 6 },
]

const transfer = useTransferStore()
const hasPos = (h) => h.lat !== '' && h.lat != null && h.lng !== '' && h.lng != null

// 체크인 날짜 순으로
const list = computed(() =>
  [...props.hotels].sort((a, b) => (a.in || '').localeCompare(b.in || '')),
)

// 좌표가 있는 숙소는 근처 장소를 한 번 불러와요. (브라우저에 30일 기억)
watchEffect(() => {
  for (const h of list.value) {
    if (hasPos(h)) for (const k of KINDS) transfer.ensureNearby(h, k.type, k.count)
  }
})

const distText = (m) => (m < 1000 ? `${Math.round(m / 10) * 10}m` : `${(m / 1000).toFixed(1)}km`)
// 걸어서 분당 약 80m
const walkText = (m) => `도보 ${Math.max(1, Math.round(m / 80))}분`
</script>

<template>
  <article v-for="h in list" :key="h.id" class="hotel">
    <header class="h-head">
      <h3>
        <span class="tag 숙소">숙소</span>
        <a
          :href="mapSearchUrl(h.name + ' ' + (h.addr || ''), h.placeId)"
          target="_blank"
          rel="noopener"
          >{{ h.name }}</a
        >
      </h3>
      <p class="when">
        {{ md(h.in) }} – {{ md(h.out) }}
        <span v-if="nights(h.in, h.out)">· {{ nights(h.in, h.out) }}박</span>
        <span v-if="h.cinT || h.coutT">
          · 체크인 {{ h.cinT || '—' }} / 체크아웃 {{ h.coutT || '—' }}</span
        >
      </p>
    </header>

    <p v-if="h.memo" class="memo">{{ h.memo }}</p>

    <template v-if="hasPos(h) && API_URL">
      <div v-for="k in KINDS" :key="k.type" class="near">
        <h4>{{ k.label }}</h4>
        <ul v-if="transfer.nearbyOf(h, k.type)?.length">
          <li v-for="p in transfer.nearbyOf(h, k.type)" :key="p.placeId">
            <a :href="mapSearchUrl(p.name, p.placeId)" target="_blank" rel="noopener">{{
              p.name
            }}</a>
            <span v-if="p.rating" class="star">★{{ p.rating.toFixed(1) }}</span>
            <span class="dist">{{ walkText(p.meters) }} · {{ distText(p.meters) }}</span>
          </li>
        </ul>
        <p v-else-if="transfer.nearbyOf(h, k.type)" class="none">반경 500m 안에 없어요.</p>
        <p v-else class="none">불러오는 중…</p>
      </div>
    </template>
    <p v-else-if="API_URL" class="none">
      숙소를 수정에서 🔍 구글 검색으로 고르면 근처 편의점 · 식당이 보여요.
    </p>
  </article>
</template>

<style scoped>
.hotel {
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 14px 16px;
  margin-bottom: 12px;
  background: var(--plumbg);
}
.h-head h3 {
  margin: 0;
  font-size: 17px;
  color: light-dark(var(--ind), var(--ink));
}
.h-head h3 a {
  color: inherit;
  text-decoration: none;
}
.h-head .tag {
  vertical-align: 2px;
}
.when {
  margin: 4px 0 0;
  color: var(--mut);
  font-size: 13px;
  font-variant-numeric: tabular-nums;
}
.memo {
  margin: 10px 0 0;
  white-space: pre-wrap;
  font-size: 14px;
  line-height: 1.6;
}
.near {
  margin-top: 10px;
}
.near h4 {
  margin: 0 0 2px;
  font-size: 13px;
  font-weight: 700;
}
.near ul {
  list-style: none;
  margin: 0;
  padding: 0;
}
.near li {
  display: flex;
  align-items: baseline;
  gap: 6px;
  padding: 4px 0;
  border-top: 1px solid var(--line);
  font-size: 14px;
}
.near li:first-child {
  border-top: 0;
}
.near li a {
  color: var(--ink);
  text-decoration: none;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.star {
  flex: none;
  color: var(--plum);
  font-size: 13px;
  font-weight: 500;
}
.dist {
  flex: none;
  margin-left: auto;
  color: var(--mut);
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}
.none {
  margin: 4px 0 0;
  color: var(--mut);
  font-size: 13px;
}
</style>
