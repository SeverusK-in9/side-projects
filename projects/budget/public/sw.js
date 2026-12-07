// 서비스 워커: 앱 파일을 휴대폰(브라우저)에 저장해두고, 인터넷이 끊겨도 앱이 열리게 해줘요.
// 화면 코드와 별개로 브라우저 뒤에서 돌아가는 스크립트예요.

// 캐시 이름. 저장 방식을 크게 바꿀 때 v2, v3로 올리면 예전 캐시가 정리돼요.
const CACHE = 'budget-v1'

// 1. 설치: 앱의 첫 화면을 미리 저장해둬요.
self.addEventListener('install', (event) => {
  event.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(['./', './manifest.webmanifest'])))
  self.skipWaiting() // 새 버전이 오면 기다리지 않고 바로 적용해요.
})

// 2. 활성화: 이름이 다른 예전 캐시를 지워요.
self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  )
})

// 3. 요청 가로채기: 브라우저가 파일을 요청할 때마다 여기를 거쳐요.
self.addEventListener('fetch', (event) => {
  const { request } = event
  // 같은 사이트의 GET 요청만 처리해요. (다른 사이트 요청은 그대로 통과)
  if (request.method !== 'GET' || new URL(request.url).origin !== self.location.origin) return

  if (request.mode === 'navigate') {
    // 페이지(HTML)는 "인터넷 먼저": 새 버전이 배포되면 바로 받아오고, 끊기면 저장본을 보여줘요.
    event.respondWith(
      fetch(request)
        .then((response) => {
          const copy = response.clone()
          caches.open(CACHE).then((cache) => cache.put('./', copy))
          return response
        })
        .catch(() => caches.match('./')),
    )
    return
  }

  // JS, CSS, 아이콘 같은 파일은 "저장본 먼저": 빠르게 열리고, 없을 때만 받아와서 저장해요.
  // 빌드할 때마다 파일 이름이 바뀌어서(index-AbC123.js) 예전 파일을 잘못 쓸 걱정이 없어요.
  event.respondWith(
    caches.match(request).then(
      (cached) =>
        cached ||
        fetch(request).then((response) => {
          if (response.ok) {
            const copy = response.clone()
            caches.open(CACHE).then((cache) => cache.put(request, copy))
          }
          return response
        }),
    ),
  )
})
