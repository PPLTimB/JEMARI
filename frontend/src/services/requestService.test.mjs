import assert from 'node:assert/strict'
import { afterEach, beforeEach, test } from 'node:test'
import { requestService } from './requestService.js'

const originalFetch = globalThis.fetch
const originalLocalStorageDescriptor = Object.getOwnPropertyDescriptor(
  globalThis,
  'localStorage'
)

let storage

function jsonResponse(status, body) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => body
  }
}

beforeEach(() => {
  storage = new Map([
    ['jemari_token', 'freelancer-or-umkm-jwt'],
    ['jemari_requests_data', JSON.stringify([{ id: 'mock-request' }])]
  ])
  Object.defineProperty(globalThis, 'localStorage', {
    configurable: true,
    value: {
      getItem: (key) => storage.get(key) ?? null,
      setItem: (key, value) => storage.set(key, value)
    }
  })
})

afterEach(() => {
  globalThis.fetch = originalFetch

  if (originalLocalStorageDescriptor) {
    Object.defineProperty(globalThis, 'localStorage', originalLocalStorageDescriptor)
  } else {
    delete globalThis.localStorage
  }
})

test('createRequest sends the login token and returns the persisted request', async () => {
  let requestOptions
  const persistedRequest = { id: 42, title: 'Request asli', status: 'OPEN' }
  globalThis.fetch = async (_url, options) => {
    requestOptions = options
    return jsonResponse(201, { success: true, data: persistedRequest })
  }

  const result = await requestService.createRequest({
    judul: 'Request asli',
    kategori: 'Fotografi Produk',
    deskripsi: 'Foto produk',
    budgetMin: 100000,
    budgetMax: 150000,
    budget: 150000,
    deadline: '2027-01-15'
  })

  assert.equal(requestOptions.headers.Authorization, 'Bearer freelancer-or-umkm-jwt')
  assert.equal(JSON.parse(requestOptions.body).budget, 150000)
  assert.deepEqual(result, persistedRequest)
})

test('getMyRequests returns an empty API list instead of showing mock requests', async () => {
  let requestHeaders
  globalThis.fetch = async (_url, options) => {
    requestHeaders = options.headers
    return jsonResponse(200, { success: true, data: [] })
  }

  const result = await requestService.getMyRequests()

  assert.deepEqual(result, [])
  assert.equal(requestHeaders.Authorization, 'Bearer freelancer-or-umkm-jwt')
  assert.equal(storage.get('jemari_requests_data'), '[]')
})

test('createRequest surfaces API errors instead of saving a mock request', async () => {
  globalThis.fetch = async () =>
    jsonResponse(401, { message: 'Token tidak valid' })

  await assert.rejects(
    requestService.createRequest({
      judul: 'Request gagal',
      kategori: 'Fotografi Produk',
      deskripsi: 'Foto produk',
      budgetMin: 100000,
      budgetMax: 150000,
      deadline: '2027-01-15'
    }),
    /Token tidak valid/
  )

  assert.equal(storage.get('jemari_requests_data'), JSON.stringify([{ id: 'mock-request' }]))
})
