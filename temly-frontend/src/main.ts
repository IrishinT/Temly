import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { autoAnimatePlugin } from '@formkit/auto-animate/vue'

// Vuetify
import 'vuetify/styles'
import '@mdi/font/css/materialdesignicons.css'
import { createVuetify } from 'vuetify'

import App from './App.vue'
import router from './router'
import './style.css'

const temlyTheme = {
  dark: true,
  colors: {
    background: '#121318', // Основной фон приложения (--bg)
    surface: '#20222c',    // Фон карточек, меню, селектов (--card-bg)
    primary: '#aa3bff',    // Наш фиолетовый акцент (--accent)
    error: '#ef4444',
    success: '#22c55e'
  }
}

const vuetify = createVuetify({
  theme: {
    defaultTheme: 'temlyTheme',
    themes: {
      temlyTheme,
    }
  }
})

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(autoAnimatePlugin)
app.use(vuetify)

app.mount('#app')