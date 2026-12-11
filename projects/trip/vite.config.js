import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
import { VitePWA } from 'vite-plugin-pwa'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
    // PWA: 휴대폰 홈 화면에 앱처럼 설치하고, 인터넷이 없어도 마지막으로 본 여행을 보여줘요.
    // - manifest: 앱 이름 · 아이콘 · 색 (설치할 때 쓰는 정보)
    // - service worker: 브라우저와 서버 사이에서 파일 · API 응답을 저장해 두는 작은 프로그램
    //   (빌드할 때 만들어져요. 개발 서버에서는 꺼져 있어요.)
    VitePWA({
      registerType: 'autoUpdate', // 새 버전을 배포하면 다음에 열 때 알아서 바뀌어요.
      includeAssets: ['favicon.ico', 'apple-touch-icon.png', 'icon.svg'],
      manifest: {
        name: '나의 여행 플래너',
        short_name: '여행 플래너',
        description: '일정 · 항공 · 숙소 · 정산 · 준비물을 한곳에서',
        lang: 'ko',
        theme_color: '#1d2b5a',
        background_color: '#1d2b5a',
        display: 'standalone', // 주소창 없이 앱처럼 열려요.
        start_url: '.',
        scope: '.',
        icons: [
          { src: 'pwa-192.png', sizes: '192x192', type: 'image/png' },
          { src: 'pwa-512.png', sizes: '512x512', type: 'image/png' },
          // 안드로이드가 동그라미 · 둥근 네모로 잘라도 매화가 잘리지 않게 그렸어요.
          { src: 'pwa-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
        ],
      },
      workbox: {
        // 화면 파일(js · css · html · 아이콘)은 설치할 때 모두 저장해요. → 오프라인에서도 앱이 열려요.
        globPatterns: ['**/*.{js,css,html,ico,png,svg}'],
        // /trips/1, /invite/abc 같은 주소도 index.html로 열어요. (router가 화면을 골라요)
        navigateFallback: 'index.html',
        runtimeCaching: [
          {
            // 여행 · 항목 조회(GET)와 내 정보: 먼저 서버에 물어보고, 6초 안에 답이 없거나
            // 인터넷이 끊겼으면 마지막으로 받은 응답을 보여줘요. (Render 서버가 잠에서 깨는 동안에도)
            // 로그아웃하면 이 저장소를 지워요. (stores/planner.js)
            urlPattern: ({ url, request }) =>
              request.method === 'GET' && /\/api\/(trips|auth\/me)/.test(url.pathname),
            handler: 'NetworkFirst',
            options: {
              cacheName: 'trip-api',
              networkTimeoutSeconds: 6,
              expiration: { maxEntries: 300, maxAgeSeconds: 60 * 60 * 24 * 60 },
              cacheableResponse: { statuses: [200] },
            },
          },
          {
            // 글꼴(IBM Plex Sans KR)은 바뀌지 않으니 한 번 받으면 계속 써요.
            urlPattern: /^https:\/\/fonts\.(googleapis|gstatic)\.com\//,
            handler: 'CacheFirst',
            options: {
              cacheName: 'fonts',
              expiration: { maxEntries: 30, maxAgeSeconds: 60 * 60 * 24 * 365 },
              cacheableResponse: { statuses: [0, 200] },
            },
          },
        ],
      },
    }),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
})
