<!-- 여행 · 항공편 · 숙소 · 일정 입력 시트. 어떤 입력칸을 그릴지는 utils/fields.js 설정을 따라요. -->
<script setup>
import { computed, reactive, ref, watch } from 'vue'
import BottomSheet from './BottomSheet.vue'
import SuggestInput from './SuggestInput.vue'
import { FORMS } from '@/utils/fields.js'
import { CUR, curOf } from '@/utils/money.js'
import { HOME_AIRPORTS, airportsOf, flightAirports, suggestCities } from '@/utils/cities.js'
import { AIRLINES, suggestAirlines } from '@/utils/airlines.js'
import { API_URL, lookupFlight, searchPlaces } from '@/api/planner.js'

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
// 배열(나눌 사람)은 복사해야 원본이 같이 바뀌지 않아요. (객체 복사 { ...doc }는 안쪽 배열까지는 복사하지 않아요)
for (const f of form_.fields) if (f.type === 'split') form[f.key] = [...(form[f.key] || [])]

// 지출 입력에 쓰는 값: 일행 목록, 통화 선택지(현지 통화 기호 / 원화)
const members = computed(() => props.trip?.members || [])
const payerOptions = computed(() =>
  // 일행에서 빠진 사람이 결제자로 남아 있으면 그 이름도 보여줘요.
  form.payer && !members.value.includes(form.payer)
    ? [form.payer, ...members.value]
    : members.value,
)
const curOptions = computed(() => [curOf(props.trip?.cur).sym, '₩'])

const title = computed(() => {
  if (props.kind === 'trip') return '여행 정보 수정'
  if (props.kind === 'newtrip') return '새 여행'
  return props.doc ? `${form_.name} 수정` : `새 ${form_.name}`
})

// ===== 도시 · 공항 =====
// 도시를 목록에서 고르면 도착 공항(첫 번째 공항)과 현지 통화를 채워요.
function onPickCity({ city }) {
  form.airport = city.airports[0]?.code || ''
  if (city.cur && CUR[city.cur]) form.cur = city.cur
}
// 공항 칸 아래에 보여줄 공항 버튼
//  - home: 국내 공항 / dest: 지금 고른 도시의 공항 / flight: 이 여행의 공항 + 국내 공항
const airportChoices = (f) => {
  if (f.suggest === 'home') return HOME_AIRPORTS
  if (f.suggest === 'flight') return flightAirports(props.trip)
  return airportsOf(form.dest)
}

// 항공사를 고르면 편명 앞의 항공사 코드를 채워요. (숫자는 그대로: KE123 → 7C123)
function onPickAirline({ airline }) {
  // 앞의 항공사 코드(글자 2개, 또는 글자+숫자 조합 7C · 5J · Z2)만 떼고 나머지 숫자는 남겨요.
  const digits = (form.no || '').replace(/^(?:[A-Z]{2}|[A-Z]\d|\d[A-Z])/i, '')
  form.no = airline.code + digits
}

// ===== 편명으로 스케줄 조회 (서버 모드에서만) =====
// 편명과 날짜를 넣고 누르면 항공사 · 공항 · 출발/도착 시각을 채워요.
const canLookup = props.kind === 'flights' && !!API_URL
const lookupMsg = ref('')
const looking = ref(false)

async function onLookup() {
  if (!form.no || !form.date) {
    lookupMsg.value = '편명과 날짜를 먼저 넣어주세요.'
    return
  }
  looking.value = true
  lookupMsg.value = '조회 중…'
  try {
    const f = await lookupFlight(form.no, form.date)
    if (!f) {
      lookupMsg.value = '그날 이 편명의 항공편을 찾지 못했어요. 편명과 날짜를 확인해주세요.'
      return
    }
    // 항공사 이름은 우리 목록의 한글 이름을 먼저 써요. (없으면 영문)
    form.air = AIRLINES.find((a) => a.code === f.airCode)?.name || f.air || form.air
    form.from = f.from || form.from
    form.to = f.to || form.to
    form.dep = f.dep || form.dep
    form.arr = f.arr || form.arr
    if (f.terminal && !form.memo) form.memo = `출발 터미널 ${f.terminal}`
    const nextDay = f.arrDate && f.date && f.arrDate !== f.date ? ' (도착은 다음 날)' : ''
    lookupMsg.value = `채웠어요: ${f.from} ${f.dep} → ${f.to} ${f.arr}${nextDay}`
  } catch (e) {
    lookupMsg.value = e.message || '조회하지 못했어요.'
  } finally {
    looking.value = false
  }
}

// ===== 구글 장소 검색 (숙소, 서버 모드에서만) =====
// 이름(+ 여행 도시)으로 찾고, 고르면 이름 · 주소 · 좌표를 채워요.
const placeResults = ref([])
const placeMsg = ref('')
const placeKey = ref('') // 어느 칸에서 검색했는지 (결과 목록을 그 칸 아래에만 보여줘요)
const searching = ref(false)

async function onPlaceSearch(f) {
  placeKey.value = f.key
  const name = (form[f.key] || '').trim()
  if (!name) {
    placeMsg.value = '이름을 조금이라도 먼저 입력해주세요.'
    return
  }
  // 도시 이름을 붙여서 같은 이름의 다른 도시 숙소가 섞이지 않게 해요.
  const dest = props.trip?.dest || ''
  const q = dest && !name.includes(dest) ? `${name} ${dest}` : name
  searching.value = true
  placeMsg.value = '검색 중…'
  placeResults.value = []
  try {
    placeResults.value = await searchPlaces(q, f.placeType)
    placeMsg.value = placeResults.value.length
      ? ''
      : '찾지 못했어요. 이름을 바꿔서 다시 검색해보세요.'
  } catch (e) {
    placeMsg.value = e.message || '검색하지 못했어요.'
  } finally {
    searching.value = false
  }
}

function pickPlace(f, p) {
  form[f.key] = p.name
  form.addr = p.addr
  Object.assign(form, { placeId: p.placeId, lat: p.lat, lng: p.lng })
  placeResults.value = []
  placeMsg.value = '📍 지도 위치까지 저장돼요.'
}

// 이름을 손으로 고치면 예전에 고른 장소 정보는 지워요. (다른 곳 좌표가 남지 않게)
// 주소는 화면에 칸이 없는 경우(일정)에만 같이 지워요. (숙소 주소는 사용자가 고칠 수 있는 칸)
function onPlaceTyped() {
  Object.assign(form, { placeId: '', lat: '', lng: '' })
  if (form_.extra?.includes('addr')) form.addr = ''
  placeMsg.value = ''
}

// 투어 전용 칸은 분류가 '투어'일 때만 보여요.
const visible = (f) => !f.tour || form.cat === '투어'
// 장소 검색 칸: 투어의 상품명(plainIfTour)은 검색 없이 글자 칸으로 보여요.
const isPlace = (f) => f.type === 'place' && !(f.plainIfTour && form.cat === '투어')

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
    if (f.type === 'bool') out[f.key] = !!v
    else if (Array.isArray(v)) out[f.key] = [...v]
    else out[f.key] = typeof v === 'string' ? v.trim() : (v ?? '')
  }
  for (const key of form_.extra || []) out[key] = form[key] ?? ''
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

        <!-- 나눌 사람: 체크박스 여러 개를 v-model 하나(배열)에 묶으면, 체크한 값만 배열에 들어가요. -->
        <div v-else-if="f.type === 'split'" class="fld">
          {{ f.label }}
          <span class="chk">
            <label v-for="m in members" :key="m">
              <input v-model="form[f.key]" type="checkbox" :value="m" />{{ m }}
            </label>
            <template v-if="!members.length">일행 없음</template>
          </span>
        </div>

        <!-- 도시 · 항공사: 입력하면 목록이 뜨는 칸 -->
        <label v-else-if="f.type === 'city'" class="fld">
          {{ f.label }}
          <SuggestInput
            v-model="form[f.key]"
            :search="suggestCities"
            placeholder="예: 후쿠오카, osaka, 다낭"
            @pick="onPickCity"
          />
        </label>
        <label v-else-if="f.type === 'airline'" class="fld">
          {{ f.label }}
          <SuggestInput
            v-model="form[f.key]"
            :search="suggestAirlines"
            placeholder="예: 대한항공, 제주, peach"
            @pick="onPickAirline"
          />
        </label>
        <div v-else-if="f.type === 'code'" class="fld">
          <label>
            {{ f.label }}
            <input
              v-model="form[f.key]"
              type="text"
              autocapitalize="characters"
              autocomplete="off"
              @input="form[f.key] = form[f.key].toUpperCase()"
            />
          </label>
          <!-- 편명 조회: 날짜 칸이 아래에 있어도 이미 채워져 있으면(가는 편 · 오는 편 기본값) 바로 눌러도 돼요. -->
          <template v-if="canLookup">
            <button type="button" class="lookup" :disabled="looking" @click="onLookup">
              ✈ 편명으로 시각 채우기
            </button>
            <small v-if="lookupMsg" class="lmsg" role="status">{{ lookupMsg }}</small>
            <small class="credit">항공편 정보: AeroDataBox</small>
          </template>
        </div>

        <!-- 공항 코드: 직접 입력하거나 아래 버튼으로 고르기 -->
        <div v-else-if="f.type === 'airport'" class="fld">
          <label>
            {{ f.label }}
            <input
              v-model="form[f.key]"
              type="text"
              autocapitalize="characters"
              autocomplete="off"
              @input="form[f.key] = form[f.key].toUpperCase()"
            />
          </label>
          <span v-if="airportChoices(f).length" class="aps">
            <button
              v-for="a in airportChoices(f)"
              :key="a.code"
              type="button"
              :aria-pressed="String(form[f.key] === a.code)"
              @click="form[f.key] = a.code"
            >
              <b>{{ a.code }}</b> {{ a.name }}
            </button>
          </span>
        </div>

        <!-- 숙소 이름 · 일정 장소 · 투어 집결 장소: 직접 입력 + 구글 장소 검색 -->
        <div v-else-if="isPlace(f)" v-show="visible(f)" class="fld">
          <label>
            {{ f.label }}
            <input v-model="form[f.key]" type="text" autocomplete="off" @input="onPlaceTyped" />
          </label>
          <template v-if="API_URL">
            <button type="button" class="lookup" :disabled="searching" @click="onPlaceSearch(f)">
              🔍 {{ f.placeType === 'lodging' ? '구글에서 숙소 찾기' : '구글에서 장소 찾기' }}
            </button>
            <small v-if="placeMsg && placeKey === f.key" class="lmsg" role="status">{{
              placeMsg
            }}</small>
            <ul v-if="placeResults.length && placeKey === f.key" class="places">
              <li v-for="p in placeResults" :key="p.placeId">
                <button type="button" @click="pickPlace(f, p)">
                  <b>{{ p.name }}</b>
                  <span>{{ p.addr }}</span>
                </button>
              </li>
            </ul>
          </template>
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
          <select v-else-if="f.type === 'payer'" v-model="form[f.key]">
            <option v-for="m in payerOptions" :key="m">{{ m }}</option>
            <option v-if="!payerOptions.length" value="">정산 탭에서 일행을 먼저 추가하세요</option>
          </select>
          <select v-else-if="f.type === 'localcur'" v-model="form[f.key]">
            <option v-for="c in curOptions" :key="c">{{ c }}</option>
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

<style scoped>
/* 편명 조회 버튼 */
.lookup {
  margin-top: 8px;
  border: 1px solid var(--ind);
  background: var(--bg);
  color: var(--ink);
  border-radius: 999px;
  padding: 8px 16px;
  min-height: 40px;
  font-size: 14px;
  font-weight: 500;
}
.lookup:disabled {
  opacity: 0.6;
}
.lmsg,
.credit {
  display: block;
  margin-top: 6px;
  font-size: 13px;
}
.lmsg {
  color: var(--ink);
}
.credit {
  color: var(--mut);
  font-size: 12px;
}

/* 숙소 검색 결과: 누르면 이름 · 주소가 채워지는 카드 목록 */
.places {
  list-style: none;
  margin: 8px 0 0;
  padding: 0;
  display: grid;
  gap: 6px;
}
.places button {
  display: block;
  width: 100%;
  text-align: left;
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 12px;
  padding: 10px 12px;
  min-height: 44px;
}
.places b {
  display: block;
  font-size: 15px;
  font-weight: 500;
}
.places span {
  display: block;
  margin-top: 2px;
  color: var(--mut);
  font-size: 13px;
}

/* 공항 버튼: 일정 탭의 Day 칩과 같은 모양 (고른 공항은 남색) */
.aps {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}
.aps button {
  border: 1px solid var(--line);
  background: var(--card);
  color: var(--ink);
  border-radius: 999px;
  padding: 6px 12px;
  min-height: 36px;
  font-size: 14px;
}
.aps button b {
  font-weight: 700;
  letter-spacing: 0.04em;
}
.aps button[aria-pressed='true'] {
  background: var(--ind);
  border-color: var(--ind);
  color: #fff;
}
</style>
