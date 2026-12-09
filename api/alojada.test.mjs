import assert from 'node:assert/strict'
import test from 'node:test'
import api from './alojada.mjs'

function almacenPrueba() {
  let contenido
  let revision = 0
  return {
    async head() { return contenido ? { etag: String(revision) } : null },
    async get() {
      const lectura = contenido
      return lectura ? { etag: String(revision), json: async () => JSON.parse(lectura) } : null
    },
    async put(_nombre, valor, { onlyIf }) {
      if (onlyIf instanceof Headers ? contenido !== undefined : onlyIf.etagMatches !== String(revision)) return null
      contenido = valor
      return { etag: String(++revision) }
    }
  }
}

test('La API alojada comparte pedidos y sesiones entre solicitudes concurrentes', async () => {
  const env = { BUCKET: almacenPrueba() }
  async function llamar(ruta, metodo = 'GET', cuerpo, token) {
    const headers = token ? { 'X-InsertCode-Sesion': 'Bearer ' + token } : {}
    return api.fetch(new Request('https://insertcode.test' + ruta, { method: metodo, headers, body: JSON.stringify(cuerpo) }), env)
  }
  const ingresar = async rol => {
    const r = await llamar('/sesiones', 'POST', { correo: rol + '@insertcode.test', clave: 'InsertCode2026!' })
    assert.equal(r.status, 201)
    return (await r.json()).token
  }
  assert.deepEqual(await (await llamar('/salud')).json(), { estado: 'ok' })
  assert.equal((await llamar('/operacion')).status, 401)
  const [vendedor, repartidor] = await Promise.all([ingresar('vendedor'), ingresar('repartidor')])
  assert.equal((await llamar('/usuarios', 'GET', undefined, vendedor)).status, 403)
  const pedido = { idOperacion: crypto.randomUUID(), clienteId: 'C-01', rutaId: 'R-01', fecha: '2026-12-09',
    prioridad: 'ALTA', items: [{ productoId: 'P-02', cantidad: 2 }] }
  const pedidos = await Promise.all([1, 2].map(async () => {
    const r = await llamar('/pedidos', 'POST', pedido, vendedor)
    assert.equal(r.status, 201)
    return r.json()
  }))
  assert.equal(pedidos[0].id, pedidos[1].id)
  const operacion = await (await llamar('/operacion', 'GET', undefined, repartidor)).json()
  const [entrega] = operacion.entregas.filter(e => e.pedidoId === pedidos[0].id)
  assert.equal((await llamar('/entregas/' + entrega.id + '/estado', 'PATCH', { estado: 'EN_RUTA' }, repartidor)).status, 200)
  assert.equal((await llamar('/sesiones/actual', 'DELETE', undefined, vendedor)).status, 200)
  assert.equal((await llamar('/operacion', 'GET', undefined, vendedor)).status, 401)
})
