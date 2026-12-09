<!-- 여행 · 항공편 · 숙소 · 일정 입력 시트. 어떤 입력칸을 그릴지는 utils/fields.js 설정을 따라요. -->
<script setup>
import { computed, reactive, ref, watch } from 'vue'
import BottomSheet from './BottomSheet.vue'
import { FORMS } from '@/utils/fields.js'
import { CUR } from '@/utils/money.js'

const props = defineProps({
  kind: { type: String, required: true }, // 'trip' | 'newtrip' | 'flights' | 'hotels' | 'items'
  doc: { type: Object, default: null }, // 수정할 항목 (새로 만들 때는 null)
  defaults: { type: Object, default: () => ({}) }, // 새로 만들 때 미리 채울 값
  trip: { type: Object, default: null }, // 지금 여행 (항공편 출발/도착 공항 채우기에 사용)
  canDelete: { type: Boolean, default: false },
})
const emit = defineEmits(['save', 'delete', 'close'])

const form_ = FORMS[props.kind === 'newtrip' ? 'trip' : props.kind]

// 입력값을 담는 반응형 객체. 원본(doc)을 바로 고치지 않고 복사본을 고쳐요. (취소하면 원본은 그대로)
const form = reactive({ ...props.defaults, ...props.doc })

const title = computed(() => {
  if (props.kind === 'trip') return '여행 정보 수정'
  if (props.kind === 'newtrip') return '새 여행'
  return props.doc ? `${form_.name} 수정` : `새 ${form_.name}`
})

// 투어 전용 칸은 분류가 '투어'일 때만 보여요.
const visible = (f) => !f.tour || form.cat === '투어'

// 항공편 구분(가는 편/오는 편)을 바꾸면 공항과 날짜를 여행 정보에서 채워줘요.
// watch: 값이 바뀔 때마다 할 일을 정해요. (jQuery의 $('#dir').on('change', ...))
if (props.kind === 'flights' && props.trip) {
  watch(
    () => form.dir,
    (dir) => {
      const back = dir === '오는 편'
      form.from = (back ? props.trip.airport : props.trip.home) || ''
      form.to = (back ? props.trip.home : props.trip.airport) || ''
      form.date = (back ? props.trip.end : props.trip.start) || ''
    },
  )
}

function submit() {
  const out = {}
  for (const f of form_.fields) {
    const v = form[f.key]
    out[f.key] = f.type === 'bool' ? !!v : typeof v === 'string' ? v.trim() : (v ?? '')
  }
  emit('save', out)
}

// 삭제는 실수 방지로 두 번 눌러야 해요.
const delArm = ref(false)
function onDelete() {
  if (!delArm.value) {
    delArm.value = true
    return
  }
  emit('delete')
}
</script>

<template>
  <BottomSheet :title="title" @close="emit('close')">
    <form @submit.prevent="submit">
      <template v-for="f in form_.fields" :key="f.key">
        <div v-if="f.type === 'bool'" class="fld">
          {{ f.label }}
          <span class="chk">
            <label><input v-model="form[f.key]" type="checkbox" />공유하기</label>
          </span>
        </div>

        <!-- v-show: 안 보일 때도 그려두고 숨기기만 해요. (v-if는 아예 안 그림) -->
        <label v-else v-show="visible(f)" class="fld">
          {{ f.label }}
          <select v-if="f.type === 'select'" v-model="form[f.key]">
            <option v-for="o in f.options" :key="o">{{ o }}</option>
          </select>
          <select v-else-if="f.type === 'currency'" v-model="form[f.key]">
            <option v-for="(c, code) in CUR" :key="code" :value="code">
              {{ code }} · {{ c.name }}
            </option>
          </select>
          <textarea v-else-if="f.type === 'area'" v-model="form[f.key]" rows="2"></textarea>
          <input
            v-else
            v-model="form[f.key]"
            :type="f.type || 'text'"
            :inputmode="f.type === 'number' ? 'decimal' : undefined"
            :step="f.type === 'number' ? 'any' : undefined"
          />
        </label>
      </template>

      <div class="btns">
        <button v-if="canDelete" type="button" class="del" @click="onDelete">
          {{ delArm ? (kind === 'trip' ? '이 여행 전체 삭제?' : '정말 삭제?') : '삭제' }}
        </button>
        <button type="button" @click="emit('close')">취소</button>
        <button class="pri">저장</button>
      </div>
    </form>
  </BottomSheet>
</template>
