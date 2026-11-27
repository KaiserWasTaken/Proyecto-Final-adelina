import assert from 'node:assert/strict'
import { describe, it } from 'node:test'
import { buildResourcePayload } from './resources.js'

describe('admin resource payloads', () => {
  it('builds a movie request with numeric genre ids and existing credits', () => {
    assert.deepEqual(buildResourcePayload('titles', {
      type: 'MOVIE',
      name: '  Dune  ',
      synopsis: '  A story  ',
      releaseYear: '2021',
      durationMinutes: '155',
      seasons: '',
      posterUrl: '',
      genreIds: ['2', '5'],
    }, {
      credits: [{ person: { id: 8 }, characterName: 'Paul' }],
    }), {
      type: 'MOVIE',
      name: 'Dune',
      synopsis: 'A story',
      releaseYear: 2021,
      durationMinutes: 155,
      seasons: null,
      posterUrl: null,
      genreIds: [2, 5],
      credits: [{ personId: 8, characterName: 'Paul' }],
    })
  })

  it('builds a series request without a movie duration', () => {
    const payload = buildResourcePayload('titles', {
      type: 'SERIES',
      name: 'The Bear',
      synopsis: 'A restaurant story.',
      releaseYear: '2022',
      durationMinutes: '',
      seasons: '3',
      posterUrl: 'https://example.test/poster.png',
      genreIds: ['4'],
    })

    assert.equal(payload.durationMinutes, null)
    assert.equal(payload.seasons, 3)
    assert.deepEqual(payload.genreIds, [4])
  })

  it('normalizes editable genre, person and user values', () => {
    assert.deepEqual(buildResourcePayload('genres', { name: ' Drama ' }), { name: 'Drama' })
    assert.deepEqual(buildResourcePayload('people', { name: ' Alex ', roleType: 'ACTOR' }), {
      name: 'Alex',
      roleType: 'ACTOR',
    })
    assert.deepEqual(buildResourcePayload('users', {
      email: 'person@example.test',
      fullName: ' Alex Person ',
      phone: '',
      avatarUrl: '',
      role: 'USER',
      enabled: false,
    }), {
      email: 'person@example.test',
      fullName: 'Alex Person',
      phone: null,
      avatarUrl: null,
      role: 'USER',
      enabled: false,
    })
  })
})
