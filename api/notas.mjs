export async function notasDeTurno(peticion, almacen, usuario, texto) {
  const ruta = new URL(peticion.url).pathname
  const id = ruta.match(/^\/notas\/([a-f0-9-]{36})$/)?.[1]
  const metodo = peticion.method
  const clave = 'turnos/' + usuario.id
  const responder = (estado, cuerpo) => Response.json(cuerpo, { status: estado, headers: { 'Cache-Control': 'no-store' } })
  if (ruta !== '/notas' && !id) return responder(404, { mensaje: 'Ruta de notas incorrecta.' })
  if (['POST', 'PUT'].includes(metodo) && (typeof texto !== 'string' || texto.trim().length < 3 || texto.trim().length > 240)) {
    return responder(422, { mensaje: 'Escribe entre 3 y 240 caracteres.' })
  }
  for (let intento = 0; intento < 5; intento++) {
    const previo = await almacen.get(clave)
    const notas = previo ? await previo.json() : []
    if (!id && metodo === 'GET') return responder(200, notas)
    if (!id && metodo === 'POST') {
      notas.unshift({ id: crypto.randomUUID(), texto: texto.trim() })
    } else if (id && ['PUT', 'DELETE'].includes(metodo)) {
      const indice = notas.findIndex(n => n.id === id)
      if (indice < 0) return responder(404, { mensaje: 'La nota ya no existe. Actualiza tus notas.' })
      if (metodo === 'DELETE') notas.splice(indice, 1)
      else notas[indice].texto = texto.trim()
    } else return responder(405, { mensaje: 'Operación no permitida.' })
    const onlyIf = previo ? { etagMatches: previo.etag } : new Headers({ 'If-None-Match': '*' })
    if (await almacen.put(clave, JSON.stringify(notas), { onlyIf })) return responder(metodo === 'POST' ? 201 : 200, notas)
  }
  return responder(409, { mensaje: 'Actualiza tus notas y vuelve a intentar.' })
}
