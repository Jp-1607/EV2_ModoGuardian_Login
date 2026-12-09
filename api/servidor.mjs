import { createServer } from 'node:http'
import { randomBytes } from 'node:crypto'
import { resolve } from 'node:path'
import { readFileSync } from 'node:fs'
import { pathToFileURL } from 'node:url'
import { abrirDatos, claveValida, prepararClave } from './datos.mjs'
import { ErrorApi, exigir, resumen, crearPedido, cambiarEntrega, editarUsuario, registrarCuenta, registrarGoogle, permisosDe, permisosPorRol, usuarioPublico } from './operacion.mjs'
import { crearAccesoGoogle, ErrorGoogle } from './google.mjs'

function responder(respuesta, estado, datos) {
  respuesta.writeHead(estado, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' })
  respuesta.end(JSON.stringify(datos))
}

async function leerCuerpo(peticion) {
  let bytes = 0
  const partes = []
  for await (const parte of peticion) {
    bytes += parte.length
    exigir(bytes <= 16_384, 413, 'La solicitud es demasiado grande.')
    partes.push(parte)
  }
  try {
    const datos = JSON.parse(Buffer.concat(partes).toString('utf8'))
    exigir(datos && typeof datos === 'object' && !Array.isArray(datos), 400, 'Usa un objeto JSON.')
    return datos
  } catch {
    throw new ErrorApi(400, 'Revisa los datos enviados.')
  }
}

export function crearApi(archivo, {
  clienteGoogle, consultarGoogle, claveDemo, habilitarDemoGoogle = false
} = {}) {
  const almacen = abrirDatos(archivo, claveDemo)
  const google = crearAccesoGoogle(clienteGoogle, consultarGoogle, habilitarDemoGoogle)
  const sesiones = new Map()

  function emitirSesion(usuario) {
    for (const [id, sesion] of sesiones) if (sesion.vence <= Date.now()) sesiones.delete(id)
    const token = randomBytes(32).toString('hex')
    sesiones.set(token, {
      id: usuario.id, hash: usuario.hash, rol: usuario.rol,
      permisos: permisosDe(usuario).join(), vence: Date.now() + 28_800_000
    })
    return { usuario: usuarioPublico(usuario), token }
  }

  function modificar(accion) {
    const copia = structuredClone(almacen.datos)
    const resultado = accion(copia)
    almacen.guardar(copia)
    almacen.datos = copia
    return resultado
  }

  function autenticar(peticion) {
    const token = (peticion.headers['x-insertcode-sesion'] ?? peticion.headers.authorization ?? '').match(/^Bearer ([a-f0-9]{64})$/)?.[1]
    const sesion = sesiones.get(token)
    const usuario = sesion && almacen.datos.usuarios.find(u => u.id === sesion.id && u.activo)
    exigir(usuario && sesion.vence > Date.now() && sesion.hash === usuario.hash && sesion.rol === usuario.rol && sesion.permisos === permisosDe(usuario).join(), 401, 'Vuelve a iniciar sesión.')
    return { usuario, token, permisos: permisosDe(usuario) }
  }

  const servidor = createServer(async (peticion, respuesta) => {
    try {
      const ruta = new URL(peticion.url, 'http://localhost').pathname
      const metodo = peticion.method
      if (ruta === '/salud' && metodo === 'GET') return responder(respuesta, 200, { estado: 'ok' })
      const cuerpo = ['POST', 'PATCH', 'PUT'].includes(metodo) ? await leerCuerpo(peticion) : null
      const datos = almacen.datos
      if (ruta === '/sesiones' && metodo === 'POST') {
        const correo = typeof cuerpo.correo === 'string' ? cuerpo.correo.trim().toLowerCase() : ''
        const clave = typeof cuerpo.clave === 'string' ? cuerpo.clave : ''
        const usuario = datos.usuarios.find(u => u.correo === correo && u.activo)
        exigir(usuario?.hash && clave.length <= 64 && claveValida(clave, usuario), 401, 'Correo o contraseña de prueba incorrectos.')
        return responder(respuesta, 201, emitirSesion(usuario))
      }
      if (ruta === '/registro' && metodo === 'POST') {
        const usuario = modificar(copia => registrarCuenta(copia, cuerpo, prepararClave))
        return responder(respuesta, 201, emitirSesion(usuario))
      }
      if (ruta === '/google/desafio' && metodo === 'GET') {
        return responder(respuesta, 200, google.crearDesafio())
      }
      if ((ruta === '/sesiones/google' || ruta === '/registro/google') && metodo === 'POST') {
        const identidad = await google.verificar(cuerpo)
        if (ruta === '/registro/google') {
          const usuario = modificar(copia => registrarGoogle(copia, identidad))
          return responder(respuesta, 201, emitirSesion(usuario))
        }
        const usuario = almacen.datos.usuarios.find(u => u.googleId === identidad.id)
        exigir(usuario, 404, 'Primero registra esta cuenta con Google.')
        exigir(usuario.activo, 403, 'La cuenta está desactivada.')
        return responder(respuesta, 201, emitirSesion(usuario))
      }
      const { usuario, token, permisos } = autenticar(peticion)
      const autorizar = permiso => exigir(permisos.includes(permiso), 403, 'Tu rol no puede realizar esta operación.')
      if (ruta === '/sesiones/actual' && metodo === 'DELETE') {
        sesiones.delete(token)
        return responder(respuesta, 200, { cerrado: true })
      }
      if (ruta === '/operacion' && metodo === 'GET') return responder(respuesta, 200, resumen(datos, usuario, permisos))
      if (ruta === '/rutas-disponibles' && metodo === 'GET') {
        autorizar('crearPedido')
        return responder(respuesta, 200, datos.rutas.map(({ id, nombre }) => ({ id, nombre })))
      }
      if (ruta === '/pedidos' && metodo === 'POST') {
        autorizar('crearPedido')
        return responder(respuesta, 201, modificar(copia => crearPedido(copia, cuerpo, usuario)))
      }
      const idEntrega = ruta.match(/^\/entregas\/([\w-]+)\/estado$/)?.[1]
      if (idEntrega && metodo === 'PATCH') {
        autorizar('actualizarEntrega')
        return responder(respuesta, 200, modificar(copia => cambiarEntrega(copia, usuario, idEntrega, cuerpo.estado)))
      }
      if (ruta === '/usuarios' && metodo === 'GET') {
        autorizar('usuarios')
        return responder(respuesta, 200, { usuarios: datos.usuarios.map(usuarioPublico), permisosPorRol })
      }
      const idUsuario = ruta.match(/^\/usuarios\/([\w-]+)$/)?.[1]
      if ((ruta === '/usuarios' && metodo === 'POST') || (idUsuario && metodo === 'PUT')) {
        autorizar('usuarios')
        return responder(respuesta, idUsuario ? 200 : 201, modificar(copia => editarUsuario(copia, idUsuario, cuerpo, usuario, prepararClave)))
      }
      throw new ErrorApi(404, 'No se encontró la operación.')
    } catch (error) {
      const conocido = error instanceof ErrorApi || error instanceof ErrorGoogle
      if (!conocido) process.stderr.write(`${error.message}\n`)
      responder(respuesta, conocido ? error.estado : 500, {
        mensaje: conocido ? error.message : 'No se pudo completar la operación.'
      })
    }
  })
  return { servidor, accesos: almacen.accesos }
}

function clienteGoogleLocal() {
  if (process.env.INSERTCODE_GOOGLE_CLIENT_ID) return process.env.INSERTCODE_GOOGLE_CLIENT_ID.trim()
  try {
    return readFileSync('api/datos/google-client-id.txt', 'utf8').trim()
  } catch (error) {
    if (error.code !== 'ENOENT') throw error
    return undefined
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  const { servidor, accesos } = crearApi(process.env.INSERTCODE_DATOS ?? 'api/datos/operacion.json', {
    clienteGoogle: clienteGoogleLocal(), claveDemo: process.env.INSERTCODE_CLAVE_DEMO,
    habilitarDemoGoogle: process.argv.includes('--demo-google')
  })
  const puerto = Number(process.env.INSERTCODE_PUERTO ?? 8080)
  servidor.listen(puerto, '127.0.0.1', () => {
    process.stdout.write(`API de prueba InsertCode en http://127.0.0.1:${puerto}\n`)
    for (const { correo, clave } of accesos) process.stdout.write(`${correo}  ${clave}\n`)
  })
}
