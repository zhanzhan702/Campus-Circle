import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// 校园圈 H5 开发端口 5181（后端 Spring Boot 监听 3100）
export default defineConfig({
  plugins: [uni()],
  server: {
    port: 5181,
    host: true,
    watch: {
      usePolling: true,
      interval: 300,
      ignored: ['**/.*', '**/*.zip', '**/*.docx', '**/*.mp4', '**/_shots/**']
    }
  }
})
