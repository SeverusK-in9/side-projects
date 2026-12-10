<!-- 자동완성 입력칸 (도시 · 항공사 등에 같이 써요) -->
<!-- 글자를 치면 search(글자)가 돌려준 목록을 아래에 보여주고, 고르면 'pick' 이벤트로 그 항목을 부모에게 올려요. -->
<!-- 목록에 없는 값도 그냥 입력하면 돼요. (v-model 값은 입력한 글자 그대로) -->
<!-- search가 돌려주는 항목 모양: { key, label(굵게), sub(회색), tag(오른쪽 코드), value(고르면 칸에 들어갈 값) } -->
<script setup>
import { computed, ref } from 'vue'

// defineModel: 부모의 v-model 값을 바로 읽고 쓰는 변수 (props + emit('update:modelValue')를 한 번에)
const model = defineModel({ type: String, default: '' })
const props = defineProps({
  search: { type: Function, required: true }, // (글자) => 항목 목록
  placeholder: { type: String, default: '' },
})
const emit = defineEmits(['pick'])

const open = ref(false)
const active = ref(0) // 키보드로 고르고 있는 줄
const results = computed(() => (open.value ? props.search(model.value || '') : []))
const shown = computed(() => results.value.length > 0)

function onInput() {
  open.value = true
  active.value = 0
}

function pick(item) {
  model.value = item.value
  open.value = false
  emit('pick', item)
}

// 키보드: ↑↓로 이동, Enter로 고르기, Esc로 닫기
function onKey(e) {
  if (!shown.value) return
  const n = results.value.length
  if (e.key === 'ArrowDown') active.value = (active.value + 1) % n
  else if (e.key === 'ArrowUp') active.value = (active.value - 1 + n) % n
  else if (e.key === 'Enter') pick(results.value[active.value])
  else if (e.key === 'Escape') open.value = false
  else return
  e.preventDefault() // Enter가 폼 저장으로, Esc가 시트 닫기로 가지 않게
  e.stopPropagation()
}
</script>

<template>
  <div class="sug">
    <input
      v-model="model"
      type="text"
      autocomplete="off"
      role="combobox"
      aria-autocomplete="list"
      :aria-expanded="shown"
      :placeholder="placeholder"
      @input="onInput"
      @keydown="onKey"
      @blur="open = false"
    />
    <!-- mousedown.prevent: 목록을 누를 때 입력칸 blur(목록 닫힘)가 먼저 일어나지 않게 막아요. -->
    <ul v-if="shown" class="opts" role="listbox">
      <li
        v-for="(it, i) in results"
        :key="it.key"
        role="option"
        :aria-selected="i === active"
        :class="{ on: i === active }"
        @mousedown.prevent="pick(it)"
        @mouseenter="active = i"
      >
        <b>{{ it.label }}</b>
        <span v-if="it.sub" class="sub">{{ it.sub }}</span>
        <span v-if="it.tag" class="code">{{ it.tag }}</span>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.sug {
  position: relative;
}
.opts {
  position: absolute;
  z-index: 5;
  left: 0;
  right: 0;
  top: calc(100% + 4px);
  margin: 0;
  padding: 6px;
  list-style: none;
  background: var(--bg);
  border: 1px solid var(--line);
  border-radius: 12px;
  box-shadow: 0 8px 24px rgb(0 0 0 / 0.12);
}
.opts li {
  display: flex;
  align-items: baseline;
  gap: 8px;
  min-height: 44px;
  padding: 11px 12px;
  border-radius: 8px;
  cursor: pointer;
  color: var(--ink);
  font-size: 15px;
}
.opts li.on {
  background: var(--card);
}
.opts b {
  font-weight: 500;
}
.sub {
  color: var(--mut);
  font-size: 13px;
}
.code {
  margin-left: auto;
  color: var(--ind);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.04em;
}
@media (prefers-color-scheme: dark) {
  .code {
    color: var(--plum);
  }
}
</style>
