<!-- 보딩패스 모양 헤더: 여행 이름, 날짜, 출발 → 도착 공항, D-day -->
<script setup>
import { computed } from 'vue'
import { dday, md, tripDays } from '@/utils/date.js'

const props = defineProps({
  trip: { type: Object, required: true },
  hasTrip: { type: Boolean, default: true }, // 여행이 하나도 없을 때는 버튼을 숨겨요.
  canEdit: { type: Boolean, default: true }, // 보기 전용이면 "여행 정보 수정"을 숨겨요.
  canShare: { type: Boolean, default: false }, // 서버 모드에서만 "공유" 버튼
})
// 부모에게 "버튼이 눌렸다"고 알리는 이벤트. 실제로 무엇을 할지는 부모가 정해요.
const emit = defineEmits(['open-list', 'edit-trip', 'share'])

// 보딩패스 이름 옆 꼬리표: 보기 전용 > 함께 보는 사람 수
const badge = computed(() => {
  if (props.trip.role === 'viewer') return '보기 전용'
  if (props.trip.people > 1) return `${props.trip.people}명이 함께 봐요`
  return ''
})

const datesText = computed(() => {
  const ds = tripDays(props.trip.start, props.trip.end)
  return ds.length
    ? `${md(props.trip.start)} – ${md(props.trip.end)} · ${ds.length - 1}박 ${ds.length}일`
    : '날짜를 입력하세요'
})
const d = computed(() => dday(props.trip.start, props.trip.end))
</script>

<template>
  <header class="hero">
    <svg class="ume" viewBox="0 0 230 200" aria-hidden="true">
      <path
        d="M230 20 C170 40 140 70 100 80 S40 120 20 170"
        stroke="#5a3a2e"
        stroke-width="5"
        fill="none"
        stroke-linecap="round"
      />
      <path d="M150 55 C150 30 175 20 190 8" stroke="#5a3a2e" stroke-width="3" fill="none" />
      <defs>
        <g id="fl">
          <circle r="7" cy="-8" fill="#f7a8c2" />
          <circle r="7" cy="-8" fill="#f7a8c2" transform="rotate(72)" />
          <circle r="7" cy="-8" fill="#f7a8c2" transform="rotate(144)" />
          <circle r="7" cy="-8" fill="#f7a8c2" transform="rotate(216)" />
          <circle r="7" cy="-8" fill="#f7a8c2" transform="rotate(288)" />
          <circle r="4" fill="#d6336c" />
        </g>
      </defs>
      <use href="#fl" x="120" y="74" />
      <use href="#fl" x="178" y="22" />
      <use href="#fl" x="72" y="104" />
      <use href="#fl" x="38" y="146" />
      <use href="#fl" x="160" y="48" />
    </svg>
    <div class="wrap">
      <div class="top">
        <button v-if="hasTrip" class="edit" type="button" @click="emit('open-list')">
          여행 목록 ▾
        </button>
        <span v-else class="brand">나의 여행 플래너</span>
        <span v-if="hasTrip" class="acts">
          <button v-if="canShare" class="edit" type="button" @click="emit('share')">공유</button>
          <button v-if="canEdit" class="edit" type="button" @click="emit('edit-trip')">
            여행 정보 수정
          </button>
        </span>
      </div>
      <div class="pass">
        <div class="main">
          <h1>{{ trip.title || '나의 여행' }}</h1>
          <span v-if="badge" class="tag 항공">{{ badge }}</span>
          <div class="meta">{{ datesText }}</div>
          <div class="route">
            <div>{{ trip.home || 'ICN' }}<small>출발</small></div>
            <span class="ln"></span>
            <div>
              {{ trip.airport || '???' }}<small>{{ trip.dest || '도착지' }}</small>
            </div>
          </div>
        </div>
        <div class="stub">
          <b>{{ d.big }}</b
          ><small>{{ d.label }}</small>
        </div>
      </div>
    </div>
  </header>
</template>

<style scoped>
.hero {
  background: var(--ind);
  color: #fff;
  padding: 20px 0 28px;
  position: relative;
  overflow: hidden;
}
.hero svg.ume {
  position: absolute;
  right: -20px;
  top: -10px;
  width: 230px;
  height: 200px;
  opacity: 0.9;
  pointer-events: none;
}
.pass {
  position: relative;
  background: #fff;
  color: #151a2e;
  border-radius: 18px;
  margin-top: 14px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 120px;
  box-shadow: 0 14px 30px rgba(0, 0, 0, 0.25);
}
.pass .main {
  padding: 18px 18px 16px;
}
.pass .stub {
  border-left: 2px dashed #cfd3df;
  padding: 18px 12px;
  text-align: center;
  display: flex;
  flex-direction: column;
  justify-content: center;
}
.pass .stub b {
  font-size: clamp(30px, 8vw, 40px);
  line-height: 1;
  color: var(--plum);
  white-space: nowrap;
}
.pass .stub small {
  color: #646b80;
  font-size: 13px;
}
.pass h1 {
  margin: 0 0 4px;
  font-size: clamp(24px, 6vw, 34px);
  line-height: 1.1;
  text-wrap: balance;
}
.route {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  font-weight: 700;
  font-size: 22px;
}
.route span.ln {
  flex: 1;
  border-top: 2px dotted #b9bfd0;
  position: relative;
}
.route small {
  display: block;
  font-weight: 400;
  font-size: 13px;
  color: #646b80;
}
.meta {
  font-size: 14px;
  color: #646b80;
}
.edit {
  background: transparent;
  border: 1px solid rgba(255, 255, 255, 0.4);
  color: #fff;
  border-radius: 999px;
  padding: 8px 14px;
  min-height: 40px;
  font-size: 14px;
}
.top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  position: relative;
  min-height: 40px;
}
.acts {
  display: flex;
  gap: 6px;
}
.top .brand {
  font-weight: 700;
  letter-spacing: 0.02em;
}
</style>
