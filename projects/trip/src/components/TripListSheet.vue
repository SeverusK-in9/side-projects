<!-- 여행 목록 시트: 여행을 골라서 전환하거나 새 여행을 만들어요. -->
<script setup>
import { computed } from 'vue'
import BottomSheet from './BottomSheet.vue'
import { md } from '@/utils/date.js'
import { THEMES, setTheme, theme } from '@/utils/theme.js'

const props = defineProps({
  trips: { type: Array, required: true },
  currentId: { type: String, default: null },
  user: { type: Object, default: null }, // 로그인한 사람 (서버 모드에서만)
})
const emit = defineEmits(['pick', 'create', 'close', 'logout'])

// 최근 출발한 여행이 위로
const sorted = computed(() =>
  [...props.trips].sort((a, b) => (b.start || '').localeCompare(a.start || '')),
)
</script>

<template>
  <BottomSheet title="여행 목록" @close="emit('close')">
    <ul class="tl">
      <li v-for="t in sorted" :key="t.id">
        <button
          type="button"
          :aria-current="String(t.id === currentId)"
          @click="emit('pick', t.id)"
        >
          <b>{{ t.title || '여행' }}</b>
          <span v-if="t.role === 'viewer'" class="tag 항공 shared">보기 전용</span>
          <span v-else-if="t.people > 1" class="tag 항공 shared">{{ t.people }}명</span>
          <small>{{ t.dest }} {{ t.start ? `${md(t.start)} – ${md(t.end)}` : '날짜 미정' }}</small>
        </button>
      </li>
    </ul>
    <button type="button" class="add new" @click="emit('create')">+ 새 여행 만들기</button>
    <p class="sample">새 여행을 만들면 지금 여행의 준비물 목록이 체크 해제된 채로 복사돼요.</p>
    <!-- 화면 모드: 자동(기기 설정) / 라이트 / 다크 -->
    <div class="theme" role="group" aria-label="화면 모드">
      <span>화면</span>
      <button
        v-for="t in THEMES"
        :key="t.value"
        type="button"
        :aria-pressed="String(theme === t.value)"
        @click="setTheme(t.value)"
      >
        {{ t.label }}
      </button>
    </div>
    <div v-if="user" class="me">
      <img v-if="user.picture" :src="user.picture" alt="" referrerpolicy="no-referrer" />
      <span>
        <b>{{ user.name }}</b>
        <small>{{ user.email }}</small>
      </span>
      <button type="button" class="out" @click="emit('logout')">로그아웃</button>
    </div>
  </BottomSheet>
</template>

<style scoped>
.theme {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}
.theme span {
  flex: 1;
  font-weight: 700;
  font-size: 14px;
}
.theme button {
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 999px;
  padding: 6px 14px;
  min-height: 36px;
  font: inherit;
  font-size: 14px;
}
.theme button[aria-pressed='true'] {
  background: var(--ind);
  border-color: var(--ind);
  color: #fff;
}
.me {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}
.me img {
  width: 36px;
  height: 36px;
  border-radius: 50%;
}
.me span {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.me small {
  color: var(--mut);
  overflow: hidden;
  text-overflow: ellipsis;
}
.out {
  border: 1px solid var(--line);
  background: none;
  color: var(--ink);
  border-radius: 999px;
  padding: 8px 14px;
  font: inherit;
  font-size: 14px;
}
.shared {
  margin-left: 6px;
}
.new {
  margin: 0 0 8px;
}
</style>
