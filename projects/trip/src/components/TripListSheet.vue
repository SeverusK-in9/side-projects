<!-- 여행 목록 시트: 여행을 골라서 전환하거나 새 여행을 만들어요. -->
<script setup>
import { computed } from 'vue'
import BottomSheet from './BottomSheet.vue'
import { md } from '@/utils/date.js'

const props = defineProps({
  trips: { type: Array, required: true },
  currentId: { type: String, default: null },
})
const emit = defineEmits(['pick', 'create', 'close'])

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
          <span v-if="t.shared" class="tag 항공 shared">공유 중</span>
          <small>{{ t.dest }} {{ t.start ? `${md(t.start)} – ${md(t.end)}` : '날짜 미정' }}</small>
        </button>
      </li>
    </ul>
    <button type="button" class="add new" @click="emit('create')">+ 새 여행 만들기</button>
    <p class="sample">새 여행을 만들면 지금 여행의 준비물 목록이 체크 해제된 채로 복사돼요.</p>
  </BottomSheet>
</template>

<style scoped>
.shared {
  margin-left: 6px;
}
.new {
  margin: 0 0 8px;
}
</style>
