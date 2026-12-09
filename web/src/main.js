import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { bootstrap } from './store'
import './styles.css'

// 先确定会话状态，再挂载，避免登录页与工作台闪烁
bootstrap().finally(() => {
  createApp(App).use(router).mount('#app')
})
