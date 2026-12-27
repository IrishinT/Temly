import { createVuetify } from 'vuetify'
import { en as vuetifyEn, ru as vuetifyRu } from 'vuetify/locale'
import { createVueI18nAdapter } from 'vuetify/locale/adapters/vue-i18n'
import { useI18n } from 'vue-i18n'
import { i18n } from '@/common/locales'
import { SEMANTIC_COLORS } from '@/common/ui/semanticColors'

i18n.global.mergeLocaleMessage('en', { $vuetify: vuetifyEn })
i18n.global.mergeLocaleMessage('ru', { $vuetify: vuetifyRu })

const temly = {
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
    'primary-pressed': '#7FA7CF',
    'semantic-success': SEMANTIC_COLORS.success,
    'semantic-warning': SEMANTIC_COLORS.warning,
    'semantic-danger': SEMANTIC_COLORS.danger,
    'on-primary': '#16191E',
    'text-primary': '#E5EAF0',
    'text-secondary': '#A6B0BE',
    'on-background': '#E5EAF0',
    'on-surface': '#E5EAF0',
    error: SEMANTIC_COLORS.danger,
    warning: SEMANTIC_COLORS.warning,
    success: SEMANTIC_COLORS.success
  },
  variables: {
    'font-body': "'Manrope', sans-serif",
    'border-color': '#363E49',
    'border-opacity': 1,
    'medium-emphasis-opacity': 0.7
  }
}

export const vuetify = createVuetify({
  locale: { adapter: createVueI18nAdapter({ i18n, useI18n }) },
  theme: {
    defaultTheme: 'temly',
    themes: { temly }
  },
  defaults: {
    VBtn: { class: 'button--default' },
    VTooltip: { location: 'top', openDelay: 500, contentClass: 'edited-tooltip' },
    VDivider: { color: 'border' }
  }
})
