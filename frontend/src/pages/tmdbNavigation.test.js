import assert from 'node:assert/strict'
import { after, before, it } from 'node:test'
import React from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import { MemoryRouter } from 'react-router-dom'
import { createServer } from 'vite'

let server
let TmdbSearchPage

before(async () => {
  server = await createServer({ server: { middlewareMode: true }, appType: 'custom' })
  ;({ default: TmdbSearchPage } = await server.ssrLoadModule('/src/pages/TmdbSearchPage.jsx'))
})

after(async () => {
  await server?.close()
})

it('restores a search term from the URL', () => {
  const html = renderToStaticMarkup(
    React.createElement(MemoryRouter, { initialEntries: ['/tmdb?query=Dune&page=2'] },
      React.createElement(TmdbSearchPage)),
  )

  assert.match(html, /id="tmdb-query"[^>]*value="Dune"/)
})
