import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AxiosHeaders, type AxiosAdapter } from 'axios'
import { createPinia, setActivePinia } from 'pinia'
import { api } from '@/common/api/client'
import { useWorkspaceStore } from '@/modules/workspace/stores/workspace'

vi.mock('@/router', () => ({ default: { push: () => Promise.resolve() } }))

describe('workspace request header', () => {
  beforeEach(() => setActivePinia(createPinia()))

  it('keeps an explicit workspace ID and otherwise uses the active workspace', async () => {
    useWorkspaceStore().activeWorkspaceId = 101
    const workspaceIds: string[] = []
    const adapter: AxiosAdapter = async config => {
      workspaceIds.push(String(config.headers.get('X-Workspace-Id')))
      return { config, data: [], headers: new AxiosHeaders(), status: 200, statusText: 'OK' }
    }

    await api.get('/members', { adapter, headers: { 'X-Workspace-Id': '202' } })
    await api.get('/members', { adapter })

    expect(workspaceIds).toEqual(['202', '101'])
  })
})
