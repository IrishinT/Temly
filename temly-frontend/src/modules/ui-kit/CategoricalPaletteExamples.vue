<script setup lang="ts">
import { ref } from 'vue'
import { hexToRgba } from '@/common/utils/colors'
import type { PaletteColor } from '@/common/types/colors'
import ColorPickerPalette from '@/common/components/ColorPickerPalette.vue'
import { UI_KIT_ENTITY_PALETTE } from './uiKitEntityPalette'

const colors = Object.values(UI_KIT_ENTITY_PALETTE)
const selectedColor = ref<PaletteColor>('COLOR_11')
const barValues = [62, 86, 48, 73, 56, 95]
const lineSeries = [
  { colorIndex: 1, points: '0,43 20,34 40,39 60,20 80,27 100,10' },
  { colorIndex: 6, points: '0,50 20,44 40,48 60,36 80,40 100,30' },
  { colorIndex: 11, points: '0,56 20,52 40,41 60,45 80,31 100,35' }
]
const donutShares = [22, 18, 17, 16, 15, 12]

function colorAt(index: number) {
  return colors[index % colors.length]
}

function donutGradient() {
  let start = 0
  const stops = donutShares.map((share, index) => {
    const end = start + share
    const segment = `${colorAt(index * 2)} ${start}% ${end}%`
    start = end
    return segment
  })
  return `conic-gradient(${stops.join(', ')})`
}
</script>

<template>
  <div class="categorical-palette">
    <header class="cp-heading">
      <div>
        <h2 class="ui-type-section-heading">Цветовая палитра сущностей</h2>
        <p class="ui-type-secondary">Сравнение цветов клиентов, проектов, тегов и аналитических диаграмм</p>
      </div>
      <span class="cp-note">Единая палитра для UI-kit демонстраций</span>
    </header>

    <div class="cp-variants">
      <v-card class="cp-variant bg-surface rounded-xl border" elevation="0">
        <div class="cp-variant-heading">
          <div>
            <h3 class="ui-type-card-title">Умеренно приглушённый</h3>
            <p class="ui-type-secondary">Согласованная палитра клиентов, проектов, тегов и аналитических диаграмм</p>
          </div>
        </div>

        <section class="cp-section" aria-label="Палитра выбора цвета клиента">
          <h4>Цвет клиента</h4>
          <ColorPickerPalette v-model="selectedColor" />
        </section>

        <section class="cp-section">
          <h4>Клиенты и проекты</h4>
          <div class="cp-entities">
            <div class="cp-entity"><span class="cp-dot" :style="{ backgroundColor: UI_KIT_ENTITY_PALETTE[selectedColor] }" /><span>Гранд-Строй</span></div>
            <div class="cp-entity cp-project"><span class="cp-dot" :style="{ backgroundColor: colorAt(10) }" /><span>Лендинг ЖК «Северный парк»</span></div>
          </div>
        </section>

        <section class="cp-section">
          <h4>Тег</h4>
          <span class="cp-tag ui-kit-entity-tag" :style="{ color: colorAt(12), backgroundColor: hexToRgba(colorAt(12), 0.15) }">аналитика</span>
        </section>

        <section class="cp-section cp-charts">
          <h4>Диаграммы</h4>
          <div class="cp-chart-grid">
            <div class="cp-chart">
              <span class="cp-chart-title">Столбчатая</span>
              <div class="cp-bars" aria-label="Пример столбчатой диаграммы">
                <span v-for="(value, index) in barValues" :key="index" :style="{ height: `${value}%`, backgroundColor: colorAt(index * 2) }" />
              </div>
            </div>
            <div class="cp-chart">
              <span class="cp-chart-title">Линейная</span>
              <svg class="cp-line-chart" viewBox="0 0 100 64" role="img" aria-label="Пример линейной диаграммы">
                <path d="M0 16H100 M0 36H100 M0 56H100" class="cp-gridline" />
                <polyline v-for="series in lineSeries" :key="series.colorIndex" :points="series.points" :stroke="colorAt(series.colorIndex)" />
              </svg>
            </div>
            <div class="cp-chart">
              <span class="cp-chart-title">Кольцевая</span>
              <div class="cp-donut" :style="{ background: donutGradient() }" role="img" aria-label="Пример кольцевой диаграммы">
                <span>100%</span>
              </div>
            </div>
          </div>
        </section>
      </v-card>
    </div>
  </div>
</template>

<style scoped>
.categorical-palette { display: flex; flex-direction: column; gap: var(--ui-kit-space-4); }
.cp-heading { display: flex; justify-content: space-between; align-items: end; gap: 16px; }
.cp-heading h2, .cp-variant-heading h3 { margin: 0; color: var(--ui-kit-text-primary); }
.cp-heading p, .cp-variant-heading p { margin: 4px 0 0; }
.cp-note { color: var(--ui-kit-text-secondary); font-size: var(--ui-kit-type-metadata-size); }
.cp-variants { display: grid; grid-template-columns: minmax(0, 1fr); gap: var(--ui-kit-space-4); align-items: start; }
.cp-variant { min-width: 0; padding: var(--ui-kit-space-4); }
.cp-variant-heading { min-height: 48px; margin-bottom: var(--ui-kit-space-3); }
.cp-section { padding: 14px 0; border-top: 1px solid var(--ui-kit-border); }
.cp-section h4 { margin: 0 0 10px; color: var(--ui-kit-text-secondary); font-size: var(--ui-kit-type-caption-size); font-weight: 600; }
.cp-entities { display: flex; flex-direction: column; gap: 9px; }
.cp-entity { display: flex; align-items: center; gap: 9px; min-width: 0; color: var(--ui-kit-text-primary); font-size: var(--ui-kit-type-control-size); font-weight: 500; }
.cp-project { color: var(--ui-kit-text-secondary); }
.cp-dot { flex: 0 0 10px; width: 10px; height: 10px; border-radius: 50%; }
.cp-tag { display: inline-flex; align-items: center; min-height: 26px; padding: 3px 9px; border-radius: 6px; font-size: var(--ui-kit-type-control-size); font-weight: 600; }
.cp-charts { padding-bottom: 0; }
.cp-chart-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; }
.cp-chart { min-width: 0; height: 112px; padding: 9px 8px 7px; border: 1px solid var(--ui-kit-border); border-radius: 9px; }
.cp-chart-title { display: block; overflow: hidden; color: var(--ui-kit-text-secondary); font-size: 11px; text-overflow: ellipsis; white-space: nowrap; }
.cp-bars { display: flex; height: 68px; align-items: end; gap: 5px; padding: 8px 4px 0; border-bottom: 1px solid var(--ui-kit-border); }
.cp-bars span { flex: 1; min-width: 4px; border-radius: 3px 3px 0 0; }
.cp-line-chart { width: 100%; height: 78px; overflow: visible; }
.cp-gridline { fill: none; stroke: var(--ui-kit-border); stroke-width: .8; }
.cp-line-chart polyline { fill: none; stroke-width: 2.2; stroke-linecap: round; stroke-linejoin: round; }
.cp-donut { position: relative; display: grid; width: 68px; height: 68px; margin: 8px auto 0; place-items: center; border-radius: 50%; }
.cp-donut::before { position: absolute; width: 43px; height: 43px; border-radius: 50%; background: var(--ui-kit-surface); content: ''; }
.cp-donut span { z-index: 1; color: var(--ui-kit-text-primary); font-size: 10px; font-weight: 600; }
@media (max-width: 1100px) { .cp-variants { grid-template-columns: 1fr; } .cp-chart-grid { grid-template-columns: repeat(3, minmax(0, 120px)); } }
@media (max-width: 600px) { .cp-heading { align-items: start; flex-direction: column; } .cp-variant { padding: 14px; } .cp-chart-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
</style>
