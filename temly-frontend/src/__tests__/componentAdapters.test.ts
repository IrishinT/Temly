// @vitest-environment happy-dom
import { createApp, h, type Component, type VNodeChild } from 'vue'
import { createI18n } from 'vue-i18n'
import { createVuetify } from 'vuetify'
import { VSelect, VTextField } from 'vuetify/components'
import { describe, expect, it, vi } from 'vitest'
import BaseButton from '@/common/components/BaseButton.vue'
import FormControls from '@/common/components/FormControls.vue'
import NumberField from '@/common/components/NumberField.vue'

function render(component: Component, props: Record<string, unknown>, slots: Record<string, () => VNodeChild> = {}) {
  const root = document.createElement('div')
  const app = createApp({ render: () => h(component, props, slots) })
  app.use(createI18n({
    legacy: false,
    locale: 'en',
    messages: { en: { common: { decreaseValue: 'Decrease', increaseValue: 'Increase' } } }
  }))
  app.use(createVuetify())
  app.mount(root)
  return { root, unmount: () => app.unmount() }
}

describe('UI-kit component adapters', () => {
  it('applies an opt-in typography role to standard form controls without changing defaults', () => {
    const typed = render({
      render: () => h(FormControls, { typography: 'control' }, {
        default: () => [h(VTextField, { label: 'Task' }), h(VSelect, { items: ['Project'] })]
      })
    }, {})
    const unchanged = render({
      render: () => h(FormControls, {}, { default: () => h(VTextField, { label: 'Task' }) })
    }, {})

    try {
      expect(typed.root.querySelectorAll('[class*="ui-type-control"]')).toHaveLength(2)
      expect(unchanged.root.querySelectorAll('[class*="ui-type-"]')).toHaveLength(0)
    } finally {
      typed.unmount()
      unchanged.unmount()
    }
  })

  it('renders the button default and named Vuetify slots, icon props, and fallthrough attributes', () => {
    const view = render({
      render: () => h('div', [
        h(BaseButton, {
          kind: 'semantic-filled',
          semantic: 'success',
          title: 'Save',
          'aria-label': 'Save action',
          'data-test': 'action-button',
          disabled: true,
          loading: true,
          ripple: false
        }, {
          default: () => h('span', { class: 'test-button-label' }, 'Save changes'),
          prepend: () => h('span', { class: 'test-button-prepend' }, 'Before'),
          append: () => h('span', { class: 'test-button-append' }, 'After'),
          loader: () => h('span', { class: 'test-button-loader' }, 'Working')
        }),
        h(BaseButton, { kind: 'ghost', icon: 'mdi-close', 'aria-label': 'Close action', ripple: false }),
        h(BaseButton, { kind: 'outlined', prependIcon: 'mdi-play', ripple: false }, { default: () => 'Start' })
      ])
    }, {})

    try {
      const buttons = view.root.querySelectorAll('button')
      const button = buttons[0]!
      const iconButton = buttons[1]!
      const iconPropButton = buttons[2]!
      expect(button.textContent).toContain('Save changes')
      expect(button.textContent).toContain('Before')
      expect(button.textContent).toContain('After')
      expect(button.textContent).toContain('Working')
      expect(iconButton.querySelectorAll('[class*="mdi-close"]')).toHaveLength(1)
      expect(iconPropButton.querySelectorAll('[class*="mdi-play"]')).toHaveLength(1)
      expect(button.className).toContain('button--semantic-filled')
      expect(button.className).toContain('button--success')
      expect(button.title).toBe('Save')
      expect(button.getAttribute('aria-label')).toBe('Save action')
      expect(button.getAttribute('data-test')).toBe('action-button')
      expect(button.disabled).toBe(true)
      expect(button.getAttribute('aria-busy')).toBe('true')
      expect(iconButton.getAttribute('aria-label')).toBe('Close action')
    } finally {
      view.unmount()
    }
  })

  it('forwards click listeners to Vuetify and preserves each button preset', () => {
    const click = vi.fn()
    const variants = [
      ['primary', undefined, 'button--primary-filled'],
      ['secondary', undefined, 'button--secondary-neutral'],
      ['outlined', undefined, 'button--outlined'],
      ['ghost', undefined, 'button--ghost'],
      ['semantic-filled', 'warning', 'button--semantic-filled'],
      ['semantic-soft', 'error', 'button--semantic-soft'],
      ['semantic-outlined', 'success', 'button--semantic-outlined']
    ] as const

    for (const [kind, semantic, expectedClass] of variants) {
      const view = render(BaseButton, { kind, semantic, ripple: false, onClick: click }, {
        default: () => 'Action label'
      })
      try {
        const button = view.root.querySelectorAll('button')[0]!
        expect(button.className).toContain(expectedClass)
        expect(button.textContent).toContain('Action label')
        button.click()
      } finally {
        view.unmount()
      }
    }

    expect(click).toHaveBeenCalledTimes(7)
  })

  it('forwards field slots in every number mode and composes append-inner with arrows', () => {
    const externalSlot = () => h('span', { class: 'test-number-append' }, 'Unit detail')
    const prependSlot = () => h('span', { class: 'test-number-prepend' }, 'Before number')
    const change = vi.fn()

    for (const mode of ['plain', 'stepper', 'arrows'] as const) {
      const view = render(NumberField, {
        modelValue: 4,
        'onUpdate:modelValue': () => {},
        mode,
        ariaLabel: 'Hours',
        placeholder: 'Hours',
        class: 'number-field-hook',
        onChange: change
      }, {
        'prepend-inner': prependSlot,
        'append-inner': externalSlot
      })

      try {
        expect(view.root.querySelectorAll('[class*="test-number-append"]')).toHaveLength(1)
        expect(view.root.querySelectorAll('[class*="test-number-prepend"]')).toHaveLength(1)
        const input = view.root.querySelector('input')!
        const wrapper = view.root.querySelector('.number-field-hook')!
        expect(input).toBeDefined()
        expect(input.getAttribute('aria-label')).toBe('Hours')
        expect(input.placeholder).toBe('Hours')
        expect(wrapper.className).toContain('number-field-hook')
        change.mockClear()
        wrapper.dispatchEvent(new Event('change'))
        expect(change).not.toHaveBeenCalled()
        input.dispatchEvent(new Event('change', { bubbles: true }))
        expect(change).toHaveBeenCalledTimes(1)
        if (mode === 'arrows') {
          expect(view.root.querySelectorAll('[class*="mdi-chevron-up"]')).toHaveLength(1)
          expect(view.root.querySelectorAll('[class*="mdi-chevron-down"]')).toHaveLength(1)
        }
      } finally {
        view.unmount()
      }
    }
  })

  it('shows the stepper unit and prevents edits in readonly mode', () => {
    const view = render(NumberField, {
      modelValue: 3500,
      'onUpdate:modelValue': () => {},
      mode: 'stepper',
      unit: '₽/ч',
      showUnit: true,
      readonly: true
    })

    try {
      const input = view.root.querySelector('input')!
      const buttons = view.root.querySelectorAll('button')
      expect(view.root.textContent).toContain('₽/ч')
      expect(input?.readOnly).toBe(true)
      expect(buttons).toHaveLength(2)
      expect(Array.from(buttons).every(button => button.disabled)).toBe(true)
    } finally {
      view.unmount()
    }
  })
})
