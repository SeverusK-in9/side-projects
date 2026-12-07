import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)

// 서비스 워커 등록 (PWA)
// 개발 중(npm run dev)에는 저장본 때문에 수정한 내용이 안 보일 수 있어서, 배포용 빌드에서만 켜요.
if (import.meta.env.PROD && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('./sw.js').catch(() => {
      // 등록에 실패해도 앱은 그대로 쓸 수 있어요.
    })
  })
}
