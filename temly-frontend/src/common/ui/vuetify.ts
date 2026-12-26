import { createVuetify } from 'vuetify'
import { UI_KIT_SEMANTIC_COLORS } from '@/modules/ui-kit/uiKitSemanticColors'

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
    error: UI_KIT_SEMANTIC_COLORS.danger,
    warning: UI_KIT_SEMANTIC_COLORS.warning,
    success: UI_KIT_SEMANTIC_COLORS.success
  },
  variables: {
    'font-body': "'Manrope', sans-serif",
    'border-color': '#363E49',
    'border-opacity': 1,
    'medium-emphasis-opacity': 0.7
  }
}

export const vuetify = createVuetify({
  theme: {
    defaultTheme: 'temly',
    themes: { temly }
  },
  defaults: {
    VBtn: { class: 'ui-kit-default-button' }
  }
})
