import { createRenderer, h, type Component, type VNodeChild } from 'vue'
import { createVuetify } from 'vuetify'
import { VSelect, VTextField } from 'vuetify/components'
import { describe, expect, it, vi } from 'vitest'
import UiKitButton from '@/common/components/UiKitButton.vue'
import UiKitFormControls from '@/common/components/UiKitFormControls.vue'
import UiKitNumberField from '@/common/components/UiKitNumberField.vue'

type HostNode = {
  type: string
  text: string
  props: Record<string, unknown>
  children: HostNode[]
  parent: HostNode | null
}

function node(type: string, text = ''): HostNode {
  return { type, text, props: {}, children: [], parent: null }
}

const renderer = createRenderer<HostNode, HostNode>({
  createElement: type => node(type),
  createText: text => node('#text', text),
  createComment: text => node('#comment', text),
  setText: (target, text) => { target.text = text },
  setElementText: (target, text) => { target.text = text; target.children = [] },
  patchProp: (target, key, _previous, value) => { target.props[key] = value },
  insert: (child, parent, anchor) => {
    if (child.parent) {
      const oldIndex = child.parent.children.indexOf(child)
      if (oldIndex >= 0) child.parent.children.splice(oldIndex, 1)
    }
    child.parent = parent
    const index = anchor ? parent.children.indexOf(anchor) : -1
    parent.children.splice(index < 0 ? parent.children.length : index, 0, child)
  },
  remove: child => {
    if (!child.parent) return
    const index = child.parent.children.indexOf(child)
    if (index >= 0) child.parent.children.splice(index, 1)
    child.parent = null
  },
  parentNode: target => target.parent,
  nextSibling: target => {
    if (!target.parent) return null
    return target.parent.children[target.parent.children.indexOf(target) + 1] ?? null
  }
})

function render(component: Component, props: Record<string, unknown>, slots: Record<string, () => VNodeChild> = {}) {
  const root = node('root')
  const app = renderer.createApp({ render: () => h(component, props, slots) })
  app.use(createVuetify())
  app.mount(root)
  return { root, unmount: () => app.unmount() }
}

function findAll(root: HostNode, predicate: (target: HostNode) => boolean): HostNode[] {
  return [
    ...(predicate(root) ? [root] : []),
    ...root.children.flatMap(child => findAll(child, predicate))
  ]
}

function textContent(root: HostNode): string {
  return `${root.text}${root.children.map(textContent).join('')}`
}

function classText(target: HostNode): string {
  return String(target.props.class ?? '')
}

describe('UI-kit component adapters', () => {
  it('applies an opt-in typography role to standard form controls without changing defaults', () => {
    const typed = render({
      render: () => h(UiKitFormControls, { typography: 'control' }, {
        default: () => [h(VTextField, { label: 'Task' }), h(VSelect, { items: ['Project'] })]
      })
    }, {})
    const unchanged = render({
      render: () => h(UiKitFormControls, {}, { default: () => h(VTextField, { label: 'Task' }) })
    }, {})

    try {
      expect(findAll(typed.root, target => classText(target).includes('ui-type-control'))).toHaveLength(2)
      expect(findAll(unchanged.root, target => classText(target).includes('ui-type-'))).toHaveLength(0)
    } finally {
      typed.unmount()
      unchanged.unmount()
    }
  })

  it('renders the button default and named Vuetify slots, icon props, and fallthrough attributes', () => {
    const view = render({
      render: () => h('div', [
        h(UiKitButton, {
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
        h(UiKitButton, { kind: 'ghost', icon: 'mdi-close', 'aria-label': 'Close action', ripple: false }),
        h(UiKitButton, { kind: 'outlined', prependIcon: 'mdi-play', ripple: false }, { default: () => 'Start' })
      ])
    }, {})

    try {
      const buttons = findAll(view.root, target => target.type === 'button')
      const button = buttons[0]!
      const iconButton = buttons[1]!
      const iconPropButton = buttons[2]!
      expect(textContent(button)).toContain('Save changes')
      expect(textContent(button)).toContain('Before')
      expect(textContent(button)).toContain('After')
      expect(textContent(button)).toContain('Working')
      expect(findAll(iconButton, target => classText(target).includes('mdi-close'))).toHaveLength(1)
      expect(findAll(iconPropButton, target => classText(target).includes('mdi-play'))).toHaveLength(1)
      expect(classText(button)).toContain('ui-kit-semantic-filled')
      expect(classText(button)).toContain('ui-kit-semantic-success')
      expect(button.props.title).toBe('Save')
      expect(button.props['aria-label']).toBe('Save action')
      expect(button.props['data-test']).toBe('action-button')
      expect(button.props.disabled).toBe(true)
      expect(button.props['aria-busy']).toBe(true)
      expect(iconButton.props['aria-label']).toBe('Close action')
    } finally {
      view.unmount()
    }
  })

  it('forwards click listeners to Vuetify and preserves each button preset', () => {
    const click = vi.fn()
    const variants = [
      ['primary', undefined, 'ui-kit-primary-action'],
      ['secondary', undefined, 'ui-kit-secondary-neutral'],
      ['outlined', undefined, 'ui-kit-outlined-action'],
      ['ghost', undefined, 'ui-kit-ghost-action'],
      ['semantic-filled', 'warning', 'ui-kit-semantic-filled'],
      ['semantic-soft', 'error', 'ui-kit-semantic-soft'],
      ['semantic-outlined', 'success', 'ui-kit-semantic-outlined']
    ] as const

    for (const [kind, semantic, expectedClass] of variants) {
      const view = render(UiKitButton, { kind, semantic, ripple: false, onClick: click }, {
        default: () => 'Action label'
      })
      try {
        const button = findAll(view.root, target => target.type === 'button')[0]!
        expect(classText(button)).toContain(expectedClass)
        expect(textContent(button)).toContain('Action label')
        const handler = button.props.onClick
        for (const callback of Array.isArray(handler) ? handler : [handler]) {
          if (typeof callback === 'function') callback({ button: 0, metaKey: false, ctrlKey: false, shiftKey: false })
        }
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
      const view = render(UiKitNumberField, {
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
        expect(findAll(view.root, target => classText(target).includes('test-number-append'))).toHaveLength(1)
        expect(findAll(view.root, target => classText(target).includes('test-number-prepend'))).toHaveLength(1)
        const input = findAll(view.root, target => target.type === 'input')[0]
        const wrapper = findAll(view.root, target => classText(target).includes('ui-kit-number-field'))[0]
        expect(input).toBeDefined()
        expect(input.props['aria-label']).toBe('Hours')
        expect(input.props.placeholder).toBe('Hours')
        expect(classText(wrapper)).toContain('number-field-hook')
        expect(wrapper.props.onChange).toBeUndefined()
        expect(findAll(view.root, target => target.props.onChange === change)).toHaveLength(1)
        if (mode === 'arrows') {
          expect(findAll(view.root, target => classText(target).includes('mdi-chevron-up'))).toHaveLength(1)
          expect(findAll(view.root, target => classText(target).includes('mdi-chevron-down'))).toHaveLength(1)
        }
      } finally {
        view.unmount()
      }
    }
  })

  it('shows the stepper unit and prevents edits in readonly mode', () => {
    const view = render(UiKitNumberField, {
      modelValue: 3500,
      'onUpdate:modelValue': () => {},
      mode: 'stepper',
      unit: '₽/ч',
      showUnit: true,
      readonly: true
    })

    try {
      const input = findAll(view.root, target => target.type === 'input')[0]
      const buttons = findAll(view.root, target => target.type === 'button')
      expect(textContent(view.root)).toContain('₽/ч')
      expect(input?.props.readonly).toBe(true)
      expect(buttons).toHaveLength(2)
      expect(buttons.every(button => button.props.disabled)).toBe(true)
    } finally {
      view.unmount()
    }
  })
})
