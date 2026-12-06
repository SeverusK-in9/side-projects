import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // 빌드 결과물이 어느 주소에 올라가도 파일을 찾을 수 있게 상대 경로로 만들어요.
  // (GitHub Pages에서는 /side-projects/projects/budget/ 아래에 올라가요.)
  base: './',
})
