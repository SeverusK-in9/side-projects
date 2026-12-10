import './assets/main.css'

import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { usePlannerStore } from './stores/planner.js'

const app = createApp(App)

app.use(createPinia())

// 첫 주소(/)를 정하려면 여행 목록이 있어야 해서, 목록을 받은 뒤에 router를 연결해요.
// (router를 연결하는 순간 첫 화면 이동이 시작돼요. 브라우저 저장 모드에서는 바로 끝나요.)
usePlannerStore()
  .init()
  .finally(() => {
    app.use(router)
    app.mount('#app')
  })
