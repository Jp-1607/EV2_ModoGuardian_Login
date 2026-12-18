import { notasDeTurno } from './notas.mjs'
import { ErrorApi, exigir, resumen, crearPedido, cambiarEntrega, editarUsuario, registrarCuenta, registrarGoogle, permisosDe, permisosPorRol, usuarioPublico } from './operacion.mjs'
import inicial from './semilla.json' with { type: 'json' }

const codificar = valor => new TextEncoder().encode(valor)
const hex = bytes => Array.from(new Uint8Array(bytes), b => b.toString(16).padStart(2, '0')).join('')
const aleatorio = () => hex(crypto.getRandomValues(new Uint8Array(32)))
const huella = async valor => hex(await crypto.subtle.digest('SHA-256', codificar(valor)))

async function identidad(clave, sal = aleatorio()) {
  const llave = await crypto.subtle.importKey('raw', codificar(clave), 'PBKDF2', false, ['deriveBits'])
  const hash = await crypto.subtle.deriveBits({ name: 'PBKDF2', salt: codificar(sal), iterations: 100000, hash: 'SHA-256' }, llave, 256)
  return { sal, hash: hex(hash) }
}

function responder(codigo, datos) {
  return Response.json(datos, { status: codigo, headers: { 'Cache-Control': 'no-store' } })
}

function depurar(tabla) {
  for (const [id, fila] of Object.entries(tabla)) if (fila.vence <= Date.now()) delete tabla[id]
}

async function sesion(datos, usuario) {
  depurar(datos.sesiones)
  const token = aleatorio()
  datos.sesiones[await huella(token)] = {
    id: usuario.id, hash: usuario.hash, rol: usuario.rol, permisos: permisosDe(usuario).join(),
    vence: Date.now() + 28800000
  }
  return { token, usuario: usuarioPublico(usuario) }
}

function autenticarSesion(datos, llaveSesion) {
  const acceso = datos.sesiones[llaveSesion]
  const usuario = acceso && datos.usuarios.find(u => u.id === acceso.id && u.activo)
  exigir(usuario && acceso.vence > Date.now() && acceso.hash === usuario.hash && acceso.rol === usuario.rol &&
    acceso.permisos === permisosDe(usuario).join(), 401, 'Vuelve a iniciar sesión.')
  return usuario
}

async function rutaApi(metodo, ruta, cuerpo, llaveSesion, datos, peticion, almacen) {
  if (metodo === 'POST' && ruta === '/recuperacion') {
    const cuenta = datos.usuarios.find(u => u.activo && u.correo === String(cuerpo.correo).trim().toLowerCase())
    exigir(cuenta?.recuperacion && typeof cuerpo.codigo === 'string' &&
      cuenta.recuperacion === await huella(cuerpo.codigo.trim().toUpperCase()), 403, 'Correo o código de recuperación incorrecto.')
    exigir(typeof cuerpo.clave === 'string' && cuerpo.clave.length >= 8 && cuerpo.clave.length <= 64, 422, 'Usa entre 8 y 64 caracteres.')
    Object.assign(cuenta, await identidad(cuerpo.clave))
    delete cuenta.recuperacion
    return responder(200, { actualizada: true })
  }
  if (metodo === 'POST' && ruta === '/sesiones') {
    const usuario = datos.usuarios.find(u => u.activo && u.correo === String(cuerpo.correo).trim().toLowerCase())
    exigir(usuario?.hash && typeof cuerpo.clave === 'string' && cuerpo.clave.length <= 64 &&
      (await identidad(cuerpo.clave, usuario.sal)).hash === usuario.hash, 401, 'Correo o contraseña de prueba incorrectos.')
    return responder(201, await sesion(datos, usuario))
  }
  if (metodo === 'POST' && ruta === '/registro') {
    const usuario = registrarCuenta(datos, cuerpo, () => ({}))
    Object.assign(usuario, await identidad(cuerpo.clave))
    const codigo = aleatorio().slice(0, 16).toUpperCase()
    usuario.recuperacion = await huella(codigo)
    return responder(201, { ...await sesion(datos, usuario), codigo })
  }
  if (metodo === 'GET' && ruta === '/google/desafio') {
    depurar(datos.desafios)
    exigir(Object.keys(datos.desafios).length < 200, 429, 'Espera un momento y vuelve a intentar.')
    const nonce = aleatorio()
    datos.desafios[nonce] = { vence: Date.now() + 300000 }
    return responder(200, { modo: 'demo', nonce })
  }
  if (metodo === 'POST' && ['/registro/google', '/sesiones/google'].includes(ruta)) {
    exigir(/^[a-f0-9]{64}$/.test(cuerpo.nonce) && datos.desafios[cuerpo.nonce]?.vence > Date.now(), 401, 'Vuelve a seleccionar la cuenta.')
    exigir(typeof cuerpo.cuentaDemo === 'string' && /^[a-f0-9]{64}$/.test(cuerpo.cuentaDemo), 422, 'Selecciona una cuenta de prueba.')
    const id = await huella('demo:' + cuerpo.cuentaDemo)
    const usuario = ruta === '/registro/google'
      ? registrarGoogle(datos, { id, demostracion: true }) : datos.usuarios.find(u => u.googleId === id)
    exigir(usuario, 404, 'Primero registra esta cuenta con Google.')
    exigir(usuario.activo, 403, 'La cuenta está desactivada.')
    delete datos.desafios[cuerpo.nonce]
    return responder(201, await sesion(datos, usuario))
  }
  const usuario = autenticarSesion(datos, llaveSesion)
  if (ruta === '/perfil' && metodo === 'GET') return responder(200, usuarioPublico(usuario))
  if (ruta === '/perfil' && metodo === 'PUT') {
    const nombre = typeof cuerpo.nombre === 'string' ? cuerpo.nombre.trim() : ''
    exigir(nombre.length >= 3 && nombre.length <= 80, 422, 'Usa un nombre de 3 a 80 caracteres.')
    usuario.nombre = nombre
    for (const ruta of datos.rutas) if (ruta.repartidorId === usuario.id) ruta.repartidor = nombre
    return responder(200, usuarioPublico(usuario))
  }
  if (ruta === '/perfil/codigo' && metodo === 'POST') {
    exigir(!usuario.googleId && !inicial.usuarios.some(u => u.id === usuario.id), 409, 'Solo las cuentas creadas con correo requieren un código.')
    const codigo = aleatorio().slice(0, 16).toUpperCase()
    usuario.recuperacion = await huella(codigo)
    return responder(200, { codigo })
  }
  if (ruta === '/notas' || ruta.startsWith('/notas/')) {
    return notasDeTurno(peticion, almacen, usuario, cuerpo?.texto)
  }
  const permisos = permisosDe(usuario)
  const autorizar = permiso => exigir(permisos.includes(permiso), 403, 'Tu rol no puede realizar esta operación.')
  if (ruta === '/sesiones/actual' && metodo === 'DELETE') {
    delete datos.sesiones[llaveSesion]
    return responder(200, { cerrado: true })
  }
  if (ruta === '/operacion' && metodo === 'GET') return responder(200, resumen(datos, usuario, permisos))
  if (ruta === '/rutas-disponibles' && metodo === 'GET') {
    autorizar('crearPedido')
    return responder(200, datos.rutas.map(({ id, nombre }) => ({ id, nombre })))
  }
  if (ruta === '/pedidos' && metodo === 'POST') {
    autorizar('crearPedido')
    return responder(201, crearPedido(datos, cuerpo, usuario))
  }
  const entrega = ruta.match(/^\/entregas\/([\w-]+)\/estado$/)
  if (metodo === 'PATCH' && entrega) {
    autorizar('actualizarEntrega')
    return responder(200, cambiarEntrega(datos, usuario, entrega[1], cuerpo.estado))
  }
  if (ruta === '/usuarios' && metodo === 'GET') {
    autorizar('usuarios')
    return responder(200, { usuarios: datos.usuarios.map(usuarioPublico), permisosPorRol })
  }
  const editar = ruta.match(/^\/usuarios\/([\w-]+)$/)
  if ((ruta === '/usuarios' && metodo === 'POST') || (editar && metodo === 'PUT')) {
    autorizar('usuarios')
    const id = editar?.[1]
    exigir(!inicial.usuarios.some(u => u.id === id), 409, 'Las cuatro cuentas de evaluación son fijas. Puedes editar las cuentas creadas durante la prueba.')
    const resultado = editarUsuario(datos, id, cuerpo, usuario, () => ({}))
    if (cuerpo.clave) {
      const editado = datos.usuarios.find(u => u.id === resultado.id)
      Object.assign(editado, await identidad(cuerpo.clave))
      delete editado.recuperacion
    }
    return responder(id ? 200 : 201, resultado)
  }
  throw new ErrorApi(404, 'No se encontró la operación.')
}

async function leerJson(peticion) {
  const lector = peticion.body?.getReader()
  exigir(lector, 400, 'Faltan los datos.')
  const partes = []
  let longitud = 0
  while (true) {
    const { done, value } = await lector.read()
    if (done) break
    longitud += value.length
    if (longitud > 16384) {
      await lector.cancel()
      throw new ErrorApi(413, 'La solicitud es demasiado grande.')
    }
    partes.push(value)
  }
  try {
    const datos = await new Response(new Blob(partes)).json()
    exigir(datos && typeof datos === 'object' && !Array.isArray(datos), 400, 'Usa un objeto JSON.')
    return datos
  } catch {
    throw new ErrorApi(400, 'Revisa los datos enviados.')
  }
}

export default {
  async fetch(peticion, env) {
    try {
      const ruta = new URL(peticion.url).pathname
      const metodo = peticion.method
      const objeto = 'operacion-academica-v1'
      if (ruta === '/salud' && metodo === 'GET') {
        await env.BUCKET.head(objeto)
        return responder(200, { estado: 'ok' })
      }
      if (ruta === '/' && metodo === 'GET') return responder(200, { servicio: 'InsertCode · API de prueba' })
      const cuerpo = ['POST', 'PUT', 'PATCH'].includes(metodo) ? await leerJson(peticion) : null
      const token = peticion.headers.get('X-InsertCode-Sesion')?.match(/^Bearer ([a-f0-9]{64})$/)?.[1]
      const llave = token ? await huella(token) : ''
      for (let intento = 0; intento < 5; intento++) {
        const actual = await env.BUCKET.get(objeto)
        const datos = actual ? await actual.json() : structuredClone(inicial)
        const respuesta = await rutaApi(metodo, ruta, cuerpo, llave, datos, peticion, env.BUCKET)
        if (ruta === '/notas' || ruta.startsWith('/notas/') || (metodo === 'GET' && ruta !== '/google/desafio')) return respuesta
        const onlyIf = actual ? { etagMatches: actual.etag } : new Headers({ 'If-None-Match': '*' })
        const guardado = await env.BUCKET.put(objeto, JSON.stringify(datos), { onlyIf })
        if (guardado) return respuesta
      }
      throw new ErrorApi(503, 'Otra operación está en curso. Vuelve a intentar.')
    } catch (error) {
      return responder(error instanceof ErrorApi ? error.estado : 503, {
        mensaje: error instanceof ErrorApi ? error.message : 'La API de prueba no está disponible. Vuelve a intentar.'
      })
    }
  }
}
