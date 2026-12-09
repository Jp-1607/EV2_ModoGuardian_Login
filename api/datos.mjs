import { randomBytes, scryptSync, timingSafeEqual } from 'node:crypto'
import { mkdirSync, readFileSync, renameSync, writeFileSync } from 'node:fs'
import { dirname } from 'node:path'

import { operacionInicial } from './operacion.mjs'

const cuentas = [
  ['admin', 'Administración', 'ADMIN'],
  ['supervisor', 'Supervisión de operaciones', 'SUPERVISOR'],
  ['vendedor', 'Ventas en terreno', 'VENDEDOR'],
  ['repartidor', 'Distribución Alameda', 'REPARTIDOR']
]

export function prepararClave(clave) {
  const sal = randomBytes(16).toString('hex')
  return { sal, hash: scryptSync(clave, sal, 32).toString('hex') }
}

export function claveValida(clave, usuario) {
  return timingSafeEqual(scryptSync(clave, usuario.sal, 32), Buffer.from(usuario.hash, 'hex'))
}

function datosIniciales(claveDemo) {
  const accesos = cuentas.map(([id, nombre, rol]) => {
    const correo = `${id}@insertcode.test`
    const clave = claveDemo ?? randomBytes(6).toString('base64url')
    return { clave, usuario: { id, nombre, correo, rol, activo: true, ...prepararClave(clave) } }
  })
  return {
    accesos: accesos.map(({ usuario, clave }) => ({ correo: usuario.correo, clave })),
    datos: { usuarios: accesos.map(a => a.usuario), ...operacionInicial() }
  }
}

export function abrirDatos(archivo, claveDemo) {
  if (claveDemo != null && (claveDemo.length < 8 || claveDemo.length > 64)) {
    throw new Error('La contraseña de demostración debe tener entre 8 y 64 caracteres.')
  }
  function guardar(datos) {
    mkdirSync(dirname(archivo), { recursive: true })
    writeFileSync(`${archivo}.tmp`, JSON.stringify(datos), { mode: 0o600 })
    renameSync(`${archivo}.tmp`, archivo)
  }

  try {
    return { datos: JSON.parse(readFileSync(archivo, 'utf8')), accesos: [], guardar }
  } catch (error) {
    if (error.code !== 'ENOENT') throw error
    const inicial = datosIniciales(claveDemo)
    guardar(inicial.datos)
    return { ...inicial, guardar }
  }
}
