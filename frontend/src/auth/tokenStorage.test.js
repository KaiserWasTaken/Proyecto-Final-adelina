import assert from 'node:assert/strict'
import { afterEach, describe, it } from 'node:test'
import { AUTH_TOKEN_KEY, clearAccessToken, getAccessToken, saveAccessToken } from './tokenStorage.js'

function createStorage() {
  const values = new Map()
  return {
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: (key) => values.delete(key),
  }
}

const originalWindow = globalThis.window

afterEach(() => {
  if (originalWindow === undefined) {
    delete globalThis.window
  } else {
    globalThis.window = originalWindow
  }
})

describe('access token storage', () => {
  it('uses session storage unless remember me is enabled', () => {
    const localStorage = createStorage()
    const sessionStorage = createStorage()
    globalThis.window = { localStorage, sessionStorage }

    saveAccessToken('temporary-token')
    assert.equal(sessionStorage.getItem(AUTH_TOKEN_KEY), 'temporary-token')
    assert.equal(localStorage.getItem(AUTH_TOKEN_KEY), null)

    saveAccessToken('persistent-token', true)
    assert.equal(localStorage.getItem(AUTH_TOKEN_KEY), 'persistent-token')
    assert.equal(sessionStorage.getItem(AUTH_TOKEN_KEY), null)
  })

  it('reads stored tokens and clears both storage locations', () => {
    const localStorage = createStorage()
    const sessionStorage = createStorage()
    globalThis.window = { localStorage, sessionStorage }
    sessionStorage.setItem(AUTH_TOKEN_KEY, 'session-token')

    assert.equal(getAccessToken(), 'session-token')

    clearAccessToken()
    assert.equal(getAccessToken(), null)
  })
})
