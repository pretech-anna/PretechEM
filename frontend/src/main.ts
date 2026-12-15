import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import './styles/theme.css'

import App from './App.vue'
import router from './router'
import { permission } from './utils/permission'
import { setupI18n } from './locales'
import { setupTheme } from './utils/theme'

const app = createApp(App)

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.directive('permission', permission)
app.use(createPinia())
app.use(router)
app.use(ElementPlus)
setupI18n(app)
setupTheme()

app.mount('#app')
