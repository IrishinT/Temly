import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { autoAnimatePlugin } from '@formkit/auto-animate/vue'
import { VueQueryPlugin, type VueQueryPluginOptions } from '@tanstack/vue-query'

// Vuetify
import 'vuetify/styles'
import '@mdi/font/css/materialdesignicons.css'
import { vuetify } from '@/common/ui/vuetify'

import App from './App.vue'
import router from './router'
import './style.css'
import '@/common/ui/fonts.css'
import '@/common/ui/tokens.css'
import '@/common/components/BaseButton.css'
import '@/common/components/DialogActions.css'
import '@/common/components/DialogFrame.css'
import '@/common/components/FormControls.css'
import '@/common/components/NumberField.css'
import '@/modules/ui-kit/catalog.css'

import { detectLocale, i18n } from '@/common/locales'
import dayjs from 'dayjs'
import 'dayjs/locale/ru'
import 'dayjs/locale/en'

import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, LineChart, PieChart, HeatmapChart, CustomChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent, TitleComponent, VisualMapComponent } from 'echarts/components'
import VChart from 'vue-echarts'

dayjs.locale(detectLocale())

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
