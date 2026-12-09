<!-- 아래에서 올라오는 시트(넓은 화면에서는 가운데 창). 안에 들어갈 내용은 slot으로 받아요. -->
<!-- slot은 JSP의 <jsp:include>처럼 "여기에 부모가 준 내용을 끼워 넣어라"라는 자리예요. -->
<script setup>
import { onMounted, onUnmounted, ref } from 'vue'

defineProps({
  title: { type: String, required: true },
})
const emit = defineEmits(['close'])

const sheet = ref(null) // 실제 DOM 요소를 담을 변수 (template의 ref="sheet")

function onKey(e) {
  if (e.key === 'Escape') emit('close')
}
onMounted(() => {
  document.addEventListener('keydown', onKey)
  // 열리면 첫 번째 입력칸에 커서를 둬요.
  sheet.value?.querySelector('input, select, textarea')?.focus()
})
// 화면에서 사라질 때 등록한 이벤트를 꼭 지워요. (안 지우면 계속 남아 있어요)
onUnmounted(() => document.removeEventListener('keydown', onKey))
</script>

<template>
  <!-- Teleport: 이 내용을 <body> 바로 아래에 그려요. 다른 요소 밑에 깔리지 않게 하려고요. -->
  <Teleport to="body">
    <!-- @click.self: 바깥 어두운 부분을 눌렀을 때만 닫혀요. (시트 안을 누르면 안 닫힘) -->
    <div class="ov" @click.self="emit('close')">
      <div ref="sheet" class="sheet" role="dialog" aria-modal="true" :aria-label="title">
        <h2>{{ title }}</h2>
        <slot />
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.ov {
  position: fixed;
  inset: 0;
  background: rgba(10, 14, 30, 0.55);
  display: flex;
  align-items: flex-end;
  justify-content: center;
  z-index: 20;
}
.sheet {
  background: var(--bg);
  width: 100%;
  max-width: 560px;
  max-height: 92vh;
  overflow: auto;
  border-radius: 20px 20px 0 0;
  padding: 20px 18px calc(20px + env(safe-area-inset-bottom));
}
@media (min-width: 600px) {
  .ov {
    align-items: center;
  }
  .sheet {
    border-radius: 20px;
  }
}
.sheet h2 {
  margin: 0 0 12px;
  font-size: 20px;
}
</style>
