<script setup lang="ts">
import ClientProjectSelector from '@/modules/projects/components/ClientProjectSelector.vue'
import TagSelector from '@/modules/tags/components/TagSelector.vue'
import type { CreateTagRequest, TagResponse } from '@/modules/tags/types'
import { ref } from 'vue'
import { demoProjects, demoTags } from './demoData'

const projects = demoProjects.filter(project => !project.isArchived)
const projectId = ref<number | null>(4)
const tags = ref<TagResponse[]>([...demoTags])
const tagIds = ref([1, 3])
const selectorFills = [
  { title: 'Темнее поверхности · #20252C', fill: 'var(--ui-kit-field-fill-dark)', style: 'darker' },
  { title: 'Светлее поверхности · #2C323A', fill: 'var(--ui-kit-field-fill-light)', style: 'lighter' }
] as const
const selectorVariants = selectorFills.map(variant => ({
  ...variant,
  menuClass: 'ui-kit-selector-preview ui-kit-selector-preview--soft ui-kit-selector-' + variant.style
}))
function createTag(payload: CreateTagRequest): TagResponse {
  const tag = { ...payload, id: tags.value.length + 1 }
  tags.value.push(tag)
  return tag
}
</script>

<template>
  <div class="ui-kit-composites d-flex flex-column ga-6">
    <v-card class="bg-surface rounded-xl border pa-5" elevation="0">
      <h2 class="text-h6 font-weight-medium mb-2">Заливка селекторов проекта и тегов</h2>
      <p class="text-body-2 text-medium-emphasis mb-4">Сравнение заливки контролов в закрытом и открытом состояниях.</p>
      <div class="ui-kit-search-comparison">
        <section v-for="example in selectorVariants" :key="example.title" class="ui-kit-search-example">
          <h3 class="text-subtitle-1 font-weight-medium mb-3">{{ example.title }}</h3>
          <v-defaults-provider :defaults="{ VMenu: { contentClass: example.menuClass } }">
            <div class="ui-kit-composite-controls" :style="{ '--ui-kit-field-fill': example.fill }">
              <ClientProjectSelector v-model="projectId" :projects="projects" />
              <TagSelector v-model="tagIds" :tags="tags" :create-tag="createTag" :max-tags="4" limit-entry-tags />
            </div>
          </v-defaults-provider>
          <h4 class="text-body-2 font-weight-medium mt-5 mb-2">Только чтение</h4>
          <p class="d-sr-only">
            Проект: {{ projects.find(project => project.id === projectId)?.name ?? 'не выбран' }}.
            Теги: {{ tags.filter(tag => tagIds.includes(tag.id)).map(tag => tag.name).join(', ') || 'не выбраны' }}.
          </p>
          <div class="ui-kit-composite-controls ui-kit-composite-readonly" :style="{ '--ui-kit-field-fill': example.fill }" inert>
            <ClientProjectSelector :model-value="projectId" :projects="projects" />
            <TagSelector :model-value="tagIds" :tags="tags" :max-tags="4" limit-entry-tags />
          </div>
        </section>
      </div>
    </v-card>

  </div>
</template>



