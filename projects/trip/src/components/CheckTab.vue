<!-- 준비물 탭: 체크리스트 -->
<script setup>
import { computed, inject, ref } from 'vue'

const props = defineProps({
  items: { type: Array, required: true },
})
const emit = defineEmits(['add', 'toggle', 'remove'])

// 보기 전용이면 고치는 버튼을 숨겨요. (PlannerView가 provide한 값, 서버도 403으로 막아요)
const canEdit = inject('canEdit', ref(true))

const sorted = computed(() => [...props.items].sort((a, b) => (a.ts || 0) - (b.ts || 0)))
const doneCount = computed(() => props.items.filter((c) => c.done).length)

const text = ref('')
function submit() {
  const v = text.value.trim()
  if (!v) return
  emit('add', v)
  text.value = ''
}
</script>

<template>
  <section>
    <div class="h2">
      준비물 · 할 일 <span class="meta count">{{ doneCount }} / {{ items.length }}</span>
    </div>
    <ul class="ck">
      <li v-for="c in sorted" :key="c.id" :class="{ done: c.done }">
        <label>
          <input
            type="checkbox"
            :checked="c.done"
            :disabled="!canEdit"
            @change="emit('toggle', c.id, $event.target.checked)"
          />
          <span>{{ c.text }}</span>
        </label>
        <button
          v-if="canEdit"
          class="x"
          type="button"
          aria-label="삭제"
          @click="emit('remove', c.id)"
        >
          ×
        </button>
      </li>
    </ul>
    <form v-if="canEdit" class="newck" @submit.prevent="submit">
      <input v-model="text" placeholder="예: 트래블카드 충전" aria-label="새 항목" />
      <button>추가</button>
    </form>
  </section>
</template>

<style scoped>
.count {
  font-weight: 400;
}
.ck {
  list-style: none;
  padding: 0;
  margin: 8px 0;
}
.ck li {
  display: flex;
  align-items: center;
  gap: 12px;
  border-bottom: 1px solid var(--line);
  min-height: 52px;
}
.ck label {
  flex: 1;
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 10px 0;
  cursor: pointer;
}
.ck input {
  width: 22px;
  height: 22px;
  accent-color: var(--plum);
  flex: none;
}
.ck .done span {
  text-decoration: line-through;
  color: var(--mut);
}
.ck .x {
  background: none;
  border: 0;
  color: var(--mut);
  min-width: 44px;
  min-height: 44px;
  font-size: 20px;
}
</style>
