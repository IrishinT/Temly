import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { autoAnimatePlugin } from '@formkit/auto-animate/vue'
import { VueQueryPlugin, type VueQueryPluginOptions } from '@tanstack/vue-query'

// Vuetify
import 'vuetify/styles'
import '@mdi/font/css/materialdesignicons.css'
import { createVuetify } from 'vuetify'

import App from './App.vue'
import router from './router'
import './style.css'
import '@/modules/ui-kit/uiKitFonts.css'
import '@/modules/ui-kit/uiKitTokens.css'
import '@/modules/ui-kit/uiKitComponentStyles.css'
import '@/modules/ui-kit/uiKitFieldStyles.css'

import { detectLocale, i18n } from '@/common/locales'
import dayjs from 'dayjs'
import 'dayjs/locale/ru'
import 'dayjs/locale/en'

import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, LineChart, PieChart, HeatmapChart, CustomChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent, VisualMapComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import { UI_KIT_SEMANTIC_COLORS } from '@/modules/ui-kit/uiKitSemanticColors'

dayjs.locale(detectLocale())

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

const uiKitDustyBlue = {
  dark: true,
  colors: {
    background: '#141619',
    sidebar: '#1A1D21',
    surface: '#202328',
    'surface-elevated': '#2C3036',
    'surface-bright': '#2C3036',
    'surface-light': '#2C3036',
    border: '#343941',
    'control-border': '#505761',
    primary: '#93AFC8',
    'primary-hover': '#A6BFD5',
    'primary-pressed': '#7E9AB5',
    'on-primary': '#141619',
    'text-primary': '#DDE1E6',
    'text-secondary': '#9BA3AF',
    'on-background': '#DDE1E6',
    'on-surface': '#DDE1E6',
    error: '#ef4444',
    success: '#22c55e'
  },
  variables: {
    'border-color': '#343941',
    'border-opacity': 1,
    'medium-emphasis-opacity': 0.68
  }
}

const uiKitColdGraphite = {
  dark: true,
  colors: {
    background: '#16191E',
    sidebar: '#1D2128',
    surface: '#252A32',
    'surface-elevated': '#303743',
    'surface-bright': '#303743',
    'surface-light': '#303743',
    border: '#363E49',
    'control-border': '#48525F',
    primary: '#8FB8E0',
    'primary-hover': '#A2C7EA',
    'primary-pressed': '#7FA7CF',
    'semantic-success': UI_KIT_SEMANTIC_COLORS.success,
    'semantic-warning': UI_KIT_SEMANTIC_COLORS.warning,
    'semantic-danger': UI_KIT_SEMANTIC_COLORS.danger,
    'on-primary': '#16191E',
    'text-primary': '#E5EAF0',
    'text-secondary': '#A6B0BE',
    'on-background': '#E5EAF0',
    'on-surface': '#E5EAF0',
    error: '#ef4444',
    success: '#22c55e'
  },
  variables: {
    'border-color': '#363E49',
    'border-opacity': 1,
    'medium-emphasis-opacity': 0.7
  }
}

const uiKitManrope = {
  ...uiKitColdGraphite,
  variables: { ...uiKitColdGraphite.variables, 'font-family': "'Manrope', sans-serif" }
}

const vuetify = createVuetify({
  theme: {
    defaultTheme: 'temlyTheme',
    themes: {
      temlyTheme,
      uiKitDustyBlue,
      uiKitColdGraphite,
      uiKitManrope,
    }
  }
})

// Настройки кэширования TanStack Query
const vueQueryPluginOptions: VueQueryPluginOptions = {
  queryClientConfig: {
    defaultOptions: {
      queries: {
        // Включаем обновление при фокусе (Свернули вкладку, развернули -> данные тихо обновились)
        refetchOnWindowFocus: true,

        // 1 повторная попытка при нестабильном интернете (по умолчанию их 3, это слишком долго)
        retry: 1,

        // Данные считаются "свежими" 30 секунд.
        // Если вы переходите между страницами туда-сюда быстрее 30 секунд - спиннеров и сетевых запросов не будет.
        staleTime: 1000 * 30
      }
    }
  }
}

use([
  CanvasRenderer,
  BarChart, LineChart, PieChart, HeatmapChart, CustomChart,
  GridComponent, TooltipComponent, LegendComponent, TitleComponent, VisualMapComponent
])

const app = createApp(App)

app.component('v-chart', VChart)

app.use(createPinia())
app.use(router)
app.use(autoAnimatePlugin)
app.use(vuetify)
app.use(VueQueryPlugin, vueQueryPluginOptions)
app.use(i18n)

app.mount('#app')
