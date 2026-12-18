export const permisosPorRol = {
  ADMIN: ['usuarios', 'comercial', 'pedidos', 'despacho', 'indicadores'],
  SUPERVISOR: ['pedidos', 'despacho', 'indicadores', 'comercial'],
  VENDEDOR: ['comercial', 'pedidos', 'crearPedido', 'despacho', 'indicadores'],
  REPARTIDOR: ['despacho', 'actualizarEntrega']
}

export function permisosDe(usuario) {
  return usuario.permisos ?? permisosPorRol[usuario.rol]
}

export function usuarioPublico(usuario) {
  const { id, nombre, correo, rol, activo } = usuario
  return { id, nombre, correo, rol, activo, permisos: permisosDe(usuario) }
}

export function operacionInicial() {
  const clientes = [
    { id: 'C-01', nombre: 'Nexo Austral', sucursal: 'Alameda', direccion: 'Punto de prueba Alameda' },
    { id: 'C-02', nombre: 'Mercado Litoral', sucursal: 'Providencia', direccion: 'Punto de prueba Providencia' },
    { id: 'C-03', nombre: 'Trama Comercial', sucursal: 'Las Condes', direccion: 'Punto de prueba Las Condes' }
  ]
  const productos = [
    { id: 'P-01', nombre: 'Panel comercial', categoria: 'Software', descripcion: 'Licencia para consultar ventas e inventario.', precio: 450000 },
    { id: 'P-02', nombre: 'Rastreador de flota', categoria: 'Hardware', descripcion: 'Módulo de seguimiento de vehículos.', precio: 120000 },
    { id: 'P-03', nombre: 'Terminal de despacho', categoria: 'Hardware', descripcion: 'Terminal portátil para confirmar entregas.', precio: 180000 }
  ]
  const pedidos = ['PENDIENTE', 'EN_RUTA', 'ENTREGADO'].map((estado, i) => ({
    id: `PED-00${i + 1}`, clienteId: clientes[i].id, cliente: clientes[i].nombre,
    fecha: new Date().toISOString().slice(0, 10), prioridad: i === 0 ? 'ALTA' : 'NORMAL',
    estado, total: productos[i].precio * (i + 1),
    items: [{ productoId: productos[i].id, nombre: productos[i].nombre, cantidad: i + 1, precio: productos[i].precio }]
  }))
  const entregas = pedidos.map((p, i) => ({
    id: `ENT-00${i + 1}`, pedidoId: p.id, rutaId: 'R-01', orden: i + 1,
    repartidorId: 'repartidor', cliente: p.cliente, direccion: clientes[i].direccion,
    horario: ['09:30–10:00', '10:45–11:15', '12:00–12:30'][i], estado: p.estado,
    latitud: [-33.451, -33.430, -33.413][i], longitud: [-70.668, -70.615, -70.570][i]
  }))
  const rutas = [{
    id: 'R-01', nombre: 'Alameda · Oriente', sucursal: 'Alameda', vehiculo: 'Furgón de prueba 01',
    repartidorId: 'repartidor', repartidor: 'Distribución Alameda', latitud: -33.458, longitud: -70.680
  }]
  return { clientes, productos, pedidos, rutas, entregas, metaVentas: 1500000 }
}

export class ErrorApi extends Error {
  constructor(estado, mensaje) {
    super(mensaje)
    this.estado = estado
  }
}

export function exigir(condicion, estado, mensaje) {
  if (!condicion) throw new ErrorApi(estado, mensaje)
}

function ventasDe(pedidos) {
  return pedidos.filter(p => p.estado === 'ENTREGADO').map(p => ({
    id: p.id, cliente: p.cliente, fecha: p.fecha, total: p.total
  }))
}

export function resumen(datos, usuario, permisos) {
  const comercial = permisos.includes('comercial')
  const despacho = permisos.includes('despacho')
  const repartidor = usuario.rol === 'REPARTIDOR'
  const ventas = ventasDe(datos.pedidos)
  return {
    clientes: comercial ? datos.clientes : [],
    productos: comercial ? datos.productos : [],
    pedidos: permisos.includes('pedidos') ? datos.pedidos : [],
    ventas: comercial ? ventas : [],
    rutas: despacho ? datos.rutas.filter(r => !repartidor || r.repartidorId === usuario.id) : [],
    entregas: despacho ? datos.entregas.filter(e => !repartidor || e.repartidorId === usuario.id) : [],
    indicadores: permisos.includes('indicadores') ? {
      ventas: ventas.reduce((total, venta) => total + venta.total, 0),
      meta: datos.metaVentas,
      pendientes: datos.pedidos.filter(p => p.estado === 'PENDIENTE').length,
      enRuta: datos.pedidos.filter(p => p.estado === 'EN_RUTA').length,
      entregados: datos.pedidos.filter(p => p.estado === 'ENTREGADO').length,
      entregasRealizadas: datos.entregas.filter(e => e.estado === 'ENTREGADO').length,
      entregasPendientes: datos.entregas.filter(e => e.estado !== 'ENTREGADO').length
    } : null
  }
}

export function crearPedido(datos, solicitud, usuario) {
  exigir(/^[a-f0-9-]{36}$/i.test(solicitud.idOperacion ?? ''), 400, 'Falta el identificador del pedido.')
  const existente = datos.pedidos.find(p => p.operacion === solicitud.idOperacion && p.vendedorId === usuario.id)
  const cliente = datos.clientes.find(c => c.id === solicitud.clienteId)
  const ruta = datos.rutas.find(r => r.id === solicitud.rutaId)
  exigir(cliente && ruta, 422, 'Selecciona un cliente y una ruta válidos.')
  const fecha = solicitud.fecha
  const fechaJs = typeof fecha === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(fecha) ? new Date(fecha) : null
  exigir(fechaJs && Number.isFinite(+fechaJs) && fechaJs.toISOString().slice(0, 10) === fecha, 422, 'Ingresa una fecha válida.')
  exigir(['NORMAL', 'ALTA'].includes(solicitud.prioridad), 422, 'Selecciona la prioridad.')
  exigir(Array.isArray(solicitud.items) && solicitud.items.length > 0 && solicitud.items.length <= datos.productos.length, 422, 'Selecciona al menos un producto.')
  const ids = new Set()
  const items = solicitud.items.map(item => {
    const producto = datos.productos.find(p => p.id === item?.productoId)
    exigir(producto && !ids.has(producto.id) && Number.isInteger(item.cantidad) && item.cantidad >= 1 && item.cantidad <= 99, 422, 'Revisa los productos y sus cantidades.')
    ids.add(producto.id)
    return { productoId: producto.id, nombre: producto.nombre, cantidad: item.cantidad, precio: producto.precio }
  })
  if (existente) {
    const entrega = datos.entregas.find(e => e.pedidoId === existente.id)
    const mismoPedido = existente.clienteId === cliente.id && entrega?.rutaId === ruta.id &&
      existente.fecha === fecha && existente.prioridad === solicitud.prioridad &&
      existente.items.length === items.length &&
      items.every(item => existente.items.some(i => i.productoId === item.productoId && i.cantidad === item.cantidad))
    exigir(mismoPedido, 409, 'El pedido original ya quedó registrado. Revísalo en Pedidos.')
    return existente
  }
  const id = `PED-${String(datos.pedidos.length + 1).padStart(3, '0')}`
  const pedido = {
    id, clienteId: cliente.id, cliente: cliente.nombre, fecha, prioridad: solicitud.prioridad,
    estado: 'PENDIENTE', total: items.reduce((suma, item) => suma + item.cantidad * item.precio, 0),
    items, operacion: solicitud.idOperacion, vendedorId: usuario.id
  }
  const orden = datos.entregas.filter(e => e.rutaId === ruta.id).length + 1
  datos.pedidos.push(pedido)
  datos.entregas.push({
    id: id.replace('PED-', 'ENT-'), pedidoId: id, rutaId: ruta.id, orden, repartidorId: ruta.repartidorId,
    cliente: cliente.nombre, direccion: cliente.direccion, horario: 'Por programar',
    estado: pedido.estado, latitud: ruta.latitud + Math.min(orden, 18) * 0.002,
    longitud: ruta.longitud + Math.min(orden, 18) * 0.004
  })
  return pedido
}

export function cambiarEntrega(datos, usuario, id, estado) {
  const entrega = datos.entregas.find(e => e.id === id && e.repartidorId === usuario.id)
  exigir(entrega, 404, 'La entrega no está asignada a esta cuenta.')
  if (entrega.estado === estado) return entrega
  const siguiente = { PENDIENTE: 'EN_RUTA', EN_RUTA: 'ENTREGADO' }
  exigir(siguiente[entrega.estado] && siguiente[entrega.estado] === estado, 409, 'El estado de entrega cambió. Actualiza la información.')
  entrega.estado = estado
  datos.pedidos.find(p => p.id === entrega.pedidoId).estado = estado
  return entrega
}

export function editarUsuario(datos, id, solicitud, actor, prepararClave) {
  const nombre = typeof solicitud.nombre === 'string' ? solicitud.nombre.trim() : ''
  const correo = typeof solicitud.correo === 'string' ? solicitud.correo.trim().toLowerCase() : ''
  const { rol, activo, clave } = solicitud
  exigir(nombre.length >= 3 && nombre.length <= 80, 422, 'El nombre debe tener entre 3 y 80 caracteres.')
  exigir(/^[a-z0-9._+-]{1,60}@insertcode\.test$/.test(correo), 422, 'Usa un correo ficticio @insertcode.test.')
  exigir(Object.hasOwn(permisosPorRol, rol) && typeof activo === 'boolean', 422, 'Selecciona un rol y un estado válidos.')
  const anterior = id ? datos.usuarios.find(u => u.id === id) : null
  exigir(!id || anterior, 404, 'El usuario de prueba no existe.')
  exigir(!datos.usuarios.some(u => u.correo === correo && u.id !== id), 409, 'Ya existe una cuenta con ese correo.')
  exigir(!anterior?.googleDemo || rol === 'VENDEDOR', 422, 'Las cuentas de Google de demostración solo pueden ser Vendedor.')
  const disponibles = permisosPorRol[rol]
  const solicitados = solicitud.permisos ?? disponibles
  exigir(Array.isArray(solicitados) && solicitados.every(p => disponibles.includes(p)), 422, 'El rol no admite uno de los permisos.')
  const permisos = disponibles.filter(p => solicitados.includes(p))
  exigir(!permisos.includes('crearPedido') || (permisos.includes('comercial') && permisos.includes('pedidos')),
    422, 'Registrar pedidos requiere acceso a clientes, catálogo y pedidos.')
  exigir(!permisos.includes('actualizarEntrega') || permisos.includes('despacho'),
    422, 'Actualizar entregas requiere acceso a rutas y entregas.')
  exigir(id !== actor.id || (rol === 'ADMIN' && activo && permisos.includes('usuarios')),
    409, 'Tu cuenta debe conservar permisos de administración.')
  if (anterior?.rol === 'REPARTIDOR' && datos.rutas.some(r => r.repartidorId === id)) {
    exigir(rol === 'REPARTIDOR' && activo, 409, 'Esta cuenta tiene una ruta asignada.')
    datos.rutas.filter(r => r.repartidorId === id).forEach(r => { r.repartidor = nombre })
  }
  exigir((anterior && (clave == null || clave === '')) || (typeof clave === 'string' && clave.length >= 8 && clave.length <= 64), 422, 'La clave de prueba debe tener entre 8 y 64 caracteres.')
  const identidad = clave ? prepararClave(clave) : { sal: anterior.sal, hash: anterior.hash }
  const usuario = { ...anterior, id: anterior?.id ?? crypto.randomUUID(), nombre, correo, rol, activo, permisos, ...identidad }
  if (anterior) datos.usuarios[datos.usuarios.indexOf(anterior)] = usuario
  else datos.usuarios.push(usuario)
  return usuarioPublico(usuario)
}

export function registrarCuenta(datos, solicitud, prepararClave) {
  const nombre = typeof solicitud.nombre === 'string' ? solicitud.nombre.trim() : ''
  const correo = typeof solicitud.correo === 'string' ? solicitud.correo.trim().toLowerCase() : ''
  const clave = solicitud.clave
  exigir(nombre.length >= 3 && nombre.length <= 80, 422, 'Ingresa un nombre ficticio de 3 a 80 caracteres.')
  exigir(/^[a-z0-9._+-]{1,60}@insertcode\.test$/.test(correo), 422, 'Usa un correo ficticio @insertcode.test.')
  exigir(typeof clave === 'string' && clave.length >= 8 && clave.length <= 64, 422, 'Usa entre 8 y 64 caracteres.')
  exigir(!datos.usuarios.some(u => u.correo === correo), 409, 'Ese correo ya está registrado.')
  const usuario = { id: crypto.randomUUID(), nombre, correo, rol: 'VENDEDOR', activo: true, ...prepararClave(clave) }
  datos.usuarios.push(usuario)
  return usuario
}

export function registrarGoogle(datos, { id: googleId, demostracion }) {
  exigir(!datos.usuarios.some(u => u.googleId === googleId), 409, 'Esta cuenta de Google ya está registrada. Usa Ingresar con Google.')
  const id = crypto.randomUUID()
  const usuario = {
    id, nombre: 'Vendedor de prueba', correo: `google-${id}@insertcode.test`,
    rol: 'VENDEDOR', activo: true, googleId, googleDemo: demostracion
  }
  datos.usuarios.push(usuario)
  return usuario
}
