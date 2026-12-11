// 주소(URL)와 화면을 연결해요. Spring의 @GetMapping("/trips/{id}")이 화면 쪽에 있다고 보면 돼요.
import { createRouter, createWebHistory } from 'vue-router'
import { usePlannerStore } from '@/stores/planner.js'
import PlannerView from '@/views/PlannerView.vue'
import InviteView from '@/views/InviteView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      // 첫 화면: 보여줄 여행을 골라서 그 주소로 보내요. 여행이 하나도 없으면 시작 화면으로.
      path: '/',
      redirect: () => {
        const id = usePlannerStore().defaultTripId()
        return id ? { name: 'trip', params: { id } } : { name: 'start' }
      },
    },
    { path: '/start', name: 'start', component: PlannerView },
    {
      // /trips/abc123 또는 /trips/abc123/book 처럼 탭까지 주소에 담아요.
      // (overview|plan|...)? 는 이 값들만 허용하고, 생략할 수도 있다는 뜻이에요.
      path: '/trips/:id/:tab(overview|plan|book|money|check)?',
      name: 'trip',
      component: PlannerView,
      props: true, // :id, :tab 값을 화면에 props로 넘겨요. (@PathVariable)
    },
    // 초대 링크: 친구가 이 주소를 열고 로그인 → 참여하기
    { path: '/invite/:code', name: 'invite', component: InviteView, props: true },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

export default router
