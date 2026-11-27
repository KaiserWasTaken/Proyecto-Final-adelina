import assert from 'node:assert/strict'
import { afterEach, describe, it } from 'node:test'
import { AxiosError } from 'axios'
import apiClient, { AUTH_EXPIRED_EVENT, AUTH_TOKEN_KEY } from './client.js'

const originalAdapter = apiClient.defaults.adapter
const originalWindow = globalThis.window

afterEach(() => {
  apiClient.defaults.adapter = originalAdapter
  if (originalWindow === undefined) {
    delete globalThis.window
  } else {
    globalThis.window = originalWindow
  }
})

describe('API client authentication', () => {
  it('adds the stored bearer token to protected requests', async () => {
    let requestConfig
    globalThis.window = {
      localStorage: { getItem: (key) => key === AUTH_TOKEN_KEY ? 'token-value' : null },
    }
    apiClient.defaults.adapter = async (config) => {
      requestConfig = config
      return { data: {}, status: 200, statusText: 'OK', headers: {}, config }
    }

    await apiClient.get('/api/titles')

    assert.equal(requestConfig.headers.get('Authorization'), 'Bearer token-value')
  })

  it('does not send an existing token to login', async () => {
    let requestConfig
    globalThis.window = {
      localStorage: { getItem: () => 'existing-token' },
    }
    apiClient.defaults.adapter = async (config) => {
      requestConfig = config
      return { data: {}, status: 200, statusText: 'OK', headers: {}, config }
    }

    await apiClient.post('/api/auth/login', {})

    assert.equal(requestConfig.headers.get('Authorization'), undefined)
  })

  it('only sends the bearer token when linking Google to an existing account', async () => {
    const requestConfigs = []
    globalThis.window = { localStorage: { getItem: () => 'existing-token' } }
    apiClient.defaults.adapter = async (config) => {
      requestConfigs.push(config)
      return { data: {}, status: 200, statusText: 'OK', headers: {}, config }
    }

    await apiClient.post('/api/auth/google', {})
    await apiClient.post('/api/auth/google/link', {})

    assert.equal(requestConfigs[0].headers.get('Authorization'), undefined)
    assert.equal(requestConfigs[1].headers.get('Authorization'), 'Bearer existing-token')
  })

  it('does not send an existing token to password recovery endpoints', async () => {
    const requestConfigs = []
    globalThis.window = {
      localStorage: { getItem: () => 'existing-token' },
    }
    apiClient.defaults.adapter = async (config) => {
      requestConfigs.push(config)
      return { data: {}, status: 200, statusText: 'OK', headers: {}, config }
    }

    await apiClient.post('/api/auth/forgot-password', {})
    await apiClient.post('/api/auth/reset-password', {})

    assert.equal(requestConfigs[0].headers.get('Authorization'), undefined)
    assert.equal(requestConfigs[1].headers.get('Authorization'), undefined)
  })

  it('notifies the auth provider when a protected request returns 401', async () => {
    const events = []
    globalThis.window = {
      localStorage: { getItem: () => 'expired-token' },
      dispatchEvent: (event) => events.push(event.type),
    }
    apiClient.defaults.adapter = async (config) => {
      const response = { data: {}, status: 401, statusText: 'Unauthorized', headers: {}, config }
      throw new AxiosError('Unauthorized', AxiosError.ERR_BAD_REQUEST, config, null, response)
    }

    await assert.rejects(
      apiClient.get('/api/titles'),
      (error) => error.response?.status === 401,
    )

    assert.deepEqual(events, [AUTH_EXPIRED_EVENT])
  })
})
