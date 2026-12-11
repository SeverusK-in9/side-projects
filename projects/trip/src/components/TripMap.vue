<!-- 하루 일정 지도: 숙소(H) · 일정(번호) 핀과 순서대로 이은 동선(점선) -->
<!-- Google 지도는 Vue가 아니라 Google 스크립트가 직접 그려요. 그래서 빈 div 하나를 넘겨주고(ref), -->
<!-- 핀 목록이 바뀔 때마다 핀과 선을 지우고 다시 그려요. (jQuery 플러그인에 요소를 넘기는 것과 비슷) -->
<script setup>
import { isDark } from '@/utils/theme.js'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { MAP_ID, MODE_ICON, loadMaps, minText } from '@/utils/maps.js'

const props = defineProps({
  markers: { type: Array, required: true }, // [{ lat, lng, label, color, title, time }]
  path: { type: Array, required: true }, // [{ lat, lng }]
  // 구간별 실제 경로 (path[i] → path[i+1]). 없으면(null) 점선 직선으로 이어요.
  legs: { type: Array, default: null }, // [{ mode, minutes, polyline }]
})

const el = ref(null) // 지도를 그릴 div (template의 ref="el")
const error = ref('')

let map = null
let lib = null
let drawn = [] // 지금 지도에 올라간 핀 · 선 (다시 그릴 때 지우려고 기억)
let info = null

onMounted(async () => {
  try {
    const maps = await loadMaps()
    const [
      { Map, InfoWindow, Polyline },
      { AdvancedMarkerElement },
      { LatLngBounds },
      { encoding },
    ] = await Promise.all([
      maps.importLibrary('maps'),
      maps.importLibrary('marker'),
      maps.importLibrary('core'),
      maps.importLibrary('geometry'), // 압축된 경로 문자열(polyline)을 좌표로 풀 때 써요.
    ])
    lib = { InfoWindow, Polyline, AdvancedMarkerElement, LatLngBounds, encoding, maps }
    map = new Map(el.value, {
      mapId: MAP_ID,
      center: { lat: 33.59, lng: 130.4 },
      zoom: 13,
      disableDefaultUI: true,
      zoomControl: true,
      fullscreenControl: true,
      gestureHandling: 'cooperative', // 휴대폰에서 한 손가락 스크롤은 화면 스크롤로 (지도는 두 손가락)
      colorScheme: isDark.value ? 'DARK' : 'LIGHT', // 앱 화면 모드를 따라요. (만들 때만 정할 수 있어요)
    })
    info = new InfoWindow()
    draw()
  } catch (e) {
    error.value = e.message
  }
})

// 날짜를 바꾸거나 일정을 고치면 다시 그려요.
watch(() => [props.markers, props.path, props.legs], draw, { deep: true })

function draw() {
  if (!map) return
  drawn.forEach((d) => (d.setMap ? d.setMap(null) : (d.map = null)))
  drawn = []
  info.close()
  if (!props.markers.length) return

  // 동선: 구간마다 실제 경로(있으면) 또는 점선 직선
  for (let i = 0; i + 1 < props.path.length; i++) {
    const leg = props.legs?.[i]
    const line = leg?.polyline
      ? lib.encoding.decodePath(leg.polyline)
      : [props.path[i], props.path[i + 1]]
    drawn.push(routeLine(line, leg?.polyline ? leg.mode : null))
    // 짧은 구간(1km 미만)은 핀을 가리지 않게 지도 위 시간 표시를 생략해요. (아래 요약에는 나와요)
    if (leg?.minutes && (leg.meters ?? 0) >= 1000) drawn.push(legChip(line, leg))
  }

  // 핀: 동그란 배지 (분류 색 + 흰 글자)
  const bounds = new lib.LatLngBounds()
  for (const m of props.markers) {
    const dot = document.createElement('div')
    dot.className = 'trip-pin'
    dot.style.background = m.color
    dot.textContent = m.label
    dot.style.transform = 'translateY(50%)' // 동그라미 가운데가 장소 위치에 오게 (기본은 아래 끝이 위치)
    const marker = new lib.AdvancedMarkerElement({
      map,
      position: { lat: m.lat, lng: m.lng },
      content: dot,
      title: m.title,
      gmpClickable: true,
      zIndex: 10, // 핀은 항상 시간 표시보다 위에
    })
    // 핀 클릭: Google 권장 방식인 'gmp-click' 이벤트 (예전 addListener('click')는 경고가 나와요)
    marker.addEventListener('gmp-click', () => {
      info.setContent(infoHtml(m))
      info.open({ map, anchor: marker })
    })
    drawn.push(marker)
    bounds.extend({ lat: m.lat, lng: m.lng })
  }

  // 핀이 모두 보이게 화면 맞추기 (한 곳뿐이면 적당히 확대)
  if (props.markers.length === 1) {
    map.setCenter({ lat: props.markers[0].lat, lng: props.markers[0].lng })
    map.setZoom(15)
  } else {
    map.fitBounds(bounds, 48)
  }
}

// 경로 선: 대중교통 · 차는 남색 실선, 도보는 남색 촘촘한 점선, 경로를 모르면 흐린 점선 직선
const NAVY = '#1d2b5a'
const dots = (gap, opacity) => ({
  strokeOpacity: 0,
  icons: [
    {
      icon: { path: 'M 0,-1 0,1', strokeOpacity: opacity, strokeColor: NAVY, scale: 3 },
      offset: '0',
      repeat: gap,
    },
  ],
})
function routeLine(path, mode) {
  const style =
    mode === 'TRANSIT' || mode === 'DRIVE'
      ? { strokeColor: NAVY, strokeOpacity: 0.85, strokeWeight: 5 }
      : mode === 'WALK'
        ? dots('8px', 0.9)
        : dots('12px', 0.5)
  return new lib.Polyline({ map, path, ...style })
}

// 구간 위에 붙는 "🚇 23분" 표시
// 가운데가 아니라 출발점 쪽 40% 지점에 놓아요. 같은 길을 갔다가 돌아오는 두 구간의 표시가
// 길의 양쪽으로 나뉘어서 겹치지 않아요.
function legChip(path, leg) {
  const mid = path[Math.floor((path.length - 1) * 0.4)]
  const chip = document.createElement('div')
  chip.className = 'trip-leg'
  chip.textContent = `${MODE_ICON[leg.mode] || ''} ${minText(leg.minutes)}`
  chip.style.transform = 'translateY(50%)'
  return new lib.AdvancedMarkerElement({ map, position: mid, content: chip, zIndex: 1 })
}

// 핀을 눌렀을 때 뜨는 말풍선 (사용자가 입력한 글자는 HTML로 해석되지 않게 바꿔서 넣어요)
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)
const infoHtml = (m) => `<div class="trip-info"><b>${esc(m.time)}</b> ${esc(m.title)}</div>`

onBeforeUnmount(() => {
  drawn.forEach((d) => (d.setMap ? d.setMap(null) : (d.map = null)))
})
</script>

<template>
  <div class="map-wrap">
    <div ref="el" class="map" role="region" aria-label="그날 일정 지도"></div>
    <p v-if="error" class="map-err">{{ error }}</p>
  </div>
</template>

<style scoped>
.map-wrap {
  position: relative;
  margin-top: 12px;
}
.map {
  height: 340px;
  border-radius: 16px;
  overflow: hidden;
  border: 1px solid var(--line);
  background: var(--card);
}
.map-err {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  margin: 0;
  padding: 16px;
  text-align: center;
  color: var(--mut);
  font-size: 14px;
}
</style>

<!-- 핀 · 말풍선은 Google 스크립트가 만든 요소라 scoped(이 컴포넌트 전용) 스타일이 닿지 않아서 전역으로 적어요. -->
<style>
.trip-pin {
  min-width: 28px;
  height: 28px;
  padding: 0 6px;
  border-radius: 999px;
  border: 2px solid #fff;
  color: #fff;
  font:
    700 13px/24px 'IBM Plex Sans KR',
    sans-serif;
  text-align: center;
  box-shadow: 0 2px 6px rgb(0 0 0 / 0.3);
}
.trip-leg {
  padding: 2px 8px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid #e6e8ef;
  color: #151a2e;
  font:
    700 12px/18px 'IBM Plex Sans KR',
    sans-serif;
  white-space: nowrap;
  box-shadow: 0 1px 4px rgb(0 0 0 / 0.2);
}
.trip-info {
  font:
    500 14px/1.4 'IBM Plex Sans KR',
    sans-serif;
  color: #151a2e;
  padding: 2px 4px;
}
</style>
