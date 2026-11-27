import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { buildPageParams } from './pagination.js'

describe('server-side page parameters', () => {
  it('keeps page zero and filters that can contain zero or false', () => {
    assert.deepEqual(
      buildPageParams(0, 20, { year: 0, minRating: 0, enabled: false }),
      { page: 0, size: 20, year: 0, minRating: 0, enabled: false },
    )
  })

  it('omits empty filters and trims search values', () => {
    assert.deepEqual(
      buildPageParams(2, 10, { search: '  Dune  ', type: '', genreId: null }),
      { page: 2, size: 10, search: 'Dune' },
    )
  })
})
