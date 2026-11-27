import { strict as assert } from 'node:assert'
import { test } from 'node:test'
import { validateAvatar } from './avatar.js'

test('accepts a JPEG or PNG of at most 2 MB', () => {
  assert.equal(validateAvatar({ type: 'image/png', size: 2 * 1024 * 1024 }), '')
  assert.equal(validateAvatar({ type: 'image/jpeg', size: 100 }), '')
})

test('rejects unsupported, empty and oversized files', () => {
  assert.ok(validateAvatar({ type: 'image/svg+xml', size: 10 }))
  assert.ok(validateAvatar({ type: 'image/png', size: 0 }))
  assert.ok(validateAvatar({ type: 'image/jpeg', size: 2 * 1024 * 1024 + 1 }))
})
