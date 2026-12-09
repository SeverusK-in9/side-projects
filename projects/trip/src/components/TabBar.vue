<!-- 상단에 붙는 탭: 일정 / 항공·숙소 / 정산 / 준비물 -->
<script setup>
defineProps({
  modelValue: { type: String, required: true }, // 부모의 v-model="tab" 값이 여기로 들어와요.
})
const emit = defineEmits(['update:modelValue'])

const TABS = [
  { key: 'overview', label: '한눈에' },
  { key: 'plan', label: '일정' },
  { key: 'book', label: '항공·숙소' },
  { key: 'money', label: '정산' },
  { key: 'check', label: '준비물' },
]
</script>

<template>
  <nav class="tabs">
    <div class="wrap" role="tablist">
      <button
        v-for="t in TABS"
        :key="t.key"
        type="button"
        role="tab"
        :aria-selected="String(t.key === modelValue)"
        @click="emit('update:modelValue', t.key)"
      >
        {{ t.label }}
      </button>
    </div>
  </nav>
</template>

<style scoped>
.tabs {
  position: sticky;
  top: 0;
  z-index: 5;
  background: var(--bg);
  border-bottom: 1px solid var(--line);
  margin: 0 -16px;
  padding: 0 16px;
}
.tabs .wrap {
  display: flex;
  gap: 4px;
  padding: 0;
}
.tabs button {
  flex: 1;
  background: none;
  border: 0;
  border-bottom: 3px solid transparent;
  padding: 14px 4px;
  min-height: 48px;
  font-weight: 500;
  color: var(--mut);
}
.tabs button {
  white-space: nowrap;
}
/* 탭이 5개라 좁은 휴대폰에서는 글씨를 조금 줄여요. */
@media (max-width: 420px) {
  .tabs .wrap {
    gap: 0;
  }
  .tabs button {
    font-size: 14px;
    padding-inline: 2px;
  }
}
.tabs button[aria-selected='true'] {
  color: var(--ink);
  border-color: var(--plum);
  font-weight: 700;
}
</style>
