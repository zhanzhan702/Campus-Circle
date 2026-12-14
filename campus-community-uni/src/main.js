import { createSSRApp } from 'vue'
import * as Pinia from 'pinia'
import App from './App.vue'

// uni-app + Vue 3 要求导出 createApp，并返回 { app, Pinia }
export function createApp() {
  const app = createSSRApp(App)
  app.use(Pinia.createPinia())
  return { app, Pinia }
}
