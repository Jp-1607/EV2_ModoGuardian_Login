package com.example.vicente_parrra.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.vicente_parrra.model.CantidadPedido
import com.example.vicente_parrra.model.Cliente
import com.example.vicente_parrra.model.NuevoPedido
import com.example.vicente_parrra.model.Pedido
import com.example.vicente_parrra.model.Prioridad
import com.example.vicente_parrra.model.Producto
import com.example.vicente_parrra.model.Venta
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.components.EstadoVisual
import com.example.vicente_parrra.ui.components.Panel
import com.example.vicente_parrra.ui.components.Pantalla
import com.example.vicente_parrra.ui.components.moneda
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.AzulSuave
import com.example.vicente_parrra.ui.theme.BordeSutil
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.Musgo
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.viewmodel.OperacionUiState
import com.example.vicente_parrra.model.Validaciones
import com.example.vicente_parrra.model.Cotizacion
import com.example.vicente_parrra.ui.components.ErrorCampo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun ClientesScreen(clientes: List<Cliente>?) {
    Pantalla("Clientes", "Directorio comercial y sucursales.") {
        TextoLista(clientes, "No hay clientes.")
        clientes.orEmpty().forEach { cliente ->
            Panel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cliente.nombre, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal, modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AzulSuave.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, AzulBrillante.copy(alpha = 0.4f))
                    ) {
                        Text(
                            cliente.sucursal,
                            color = AzulBrillante,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text("ID: ${cliente.id}", style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = TextoSecundario, modifier = Modifier.size(16.dp))
                    Text(cliente.direccion, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
                }
            }
        }
    }
}

@Composable
fun CatalogoScreen(productos: List<Producto>?, uf: Cotizacion?, cotizar: ((String) -> Unit)?) {
    Pantalla("Catálogo de soluciones", "Productos y licencias para cotizar") {
        Text(uf?.referencia() ?: "Precios en CLP · UF sin actualizar", color = AzulBrillante)
        TextoLista(productos, "No hay productos en el catálogo.")
        productos.orEmpty().forEach { producto ->
            Panel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AzulSuave.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, AzulBrillante.copy(alpha = 0.4f))
                    ) {
                        Text(
                            producto.categoria.uppercase(),
                            color = AzulBrillante,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(producto.id, style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
                }
                Text(producto.nombre, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
                Text(producto.descripcion, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
                HorizontalDivider(color = BordeSutil.copy(alpha = 0.5f))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(moneda(producto.precio), color = Musgo, style = MaterialTheme.typography.titleLarge)
                        uf?.let { Text(it.convertir(producto.precio), color = TextoSecundario) }
                    }
                    cotizar?.let { Accion("Cotizar", { it(producto.id) }) }
                }
            }
        }
    }
}

@Composable
fun VentasScreen(ventas: List<Venta>?) {
    Pantalla("Ventas", "Pedidos con entrega confirmada.") {
        TextoLista(ventas, "Todavía no hay ventas registradas.")
        ventas.orEmpty().forEach { venta ->
            Panel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(venta.id, style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
                    Text(venta.fecha, style = MaterialTheme.typography.labelSmall, color = AzulBrillante)
                }
                Text(venta.cliente, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
                Text(moneda(venta.total), color = Musgo, style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PedidosScreen(pedidos: List<Pedido>?, nuevo: (() -> Unit)?) {
    Pantalla("Pedidos", "Consulta los productos y el estado de cada pedido.") {
        nuevo?.let { Accion("Nuevo pedido", it, Modifier.fillMaxWidth()) }
        TextoLista(pedidos, "Todavía no hay pedidos.")
        pedidos.orEmpty().asReversed().forEach { pedido ->
            Panel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pedido.id, style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
                    EstadoVisual(pedido.estado)
                }
                Text(pedido.cliente, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.s), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                    Text("${pedido.fecha} · Prioridad ${pedido.prioridad.etiqueta.lowercase()}", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                }
                HorizontalDivider(color = BordeSutil.copy(alpha = 0.5f))
                pedido.items.forEach {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = AzulBrillante, modifier = Modifier.size(14.dp))
                        Text("${it.cantidad} × ${it.nombre}", style = MaterialTheme.typography.bodyMedium, color = TextoPrincipal)
                    }
                }
                HorizontalDivider(color = BordeSutil.copy(alpha = 0.5f))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
                    Text(moneda(pedido.total), color = Musgo, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun <T> TextoLista(datos: List<T>?, vacia: String) {
    if (datos == null) Text("Todavía no hay información disponible.", color = TextoSecundario)
    else if (datos.isEmpty()) Text(vacia, color = TextoSecundario)
}

@Composable
fun NuevoPedidoScreen(
    estado: OperacionUiState,
    productoInicial: String?,
    guardar: (NuevoPedido) -> Unit,
    verPedidos: () -> Unit
) {
    val clientes = estado.operacion?.clientes.orEmpty()
    val productos = estado.operacion?.productos.orEmpty()
    val rutas = estado.rutasDisponibles.orEmpty()
    var cliente by rememberSaveable { mutableStateOf("") }
    var ruta by rememberSaveable { mutableStateOf("") }
    var fecha by rememberSaveable { mutableStateOf(formatoFecha().format(Date())) }
    var prioridad by rememberSaveable { mutableStateOf(Prioridad.NORMAL.name) }
    var producto by rememberSaveable { mutableStateOf(productoInicial.orEmpty()) }
    var cantidad by rememberSaveable { mutableStateOf(if (productoInicial == null) "" else "1") }
    var idsProductos by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var cantidades by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    val operacion = rememberSaveable { UUID.randomUUID().toString() }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val enviando = estado.guardando
    val guardado = estado.pedidoGuardado

    LaunchedEffect(rutas) {
        if (ruta.isBlank() && rutas.size == 1) ruta = rutas.first().id
    }

    Pantalla("Nuevo pedido", "Completa los datos para registrar un despacho.") {
        if (guardado != null) {
            Panel(Modifier.fillMaxWidth()) {
                Text("Pedido $guardado registrado.", style = MaterialTheme.typography.titleLarge, color = Musgo)
                Accion("Ver pedidos", verPedidos, Modifier.fillMaxWidth())
            }
        } else {
            Selector("Cliente", cliente, clientes.map { it.id to it.nombre }, !enviando) { cliente = it }
            Selector("Ruta de despacho", ruta, rutas.map { it.id to it.nombre }, !enviando) { ruta = it }
            OutlinedTextField(
                fecha, { fecha = it.take(10) }, Modifier.fillMaxWidth(),
                enabled = !enviando,
                label = { Text("Fecha del pedido · AAAA-MM-DD") },
                isError = !Validaciones.fechaValida(fecha),
                supportingText = { if (!Validaciones.fechaValida(fecha)) ErrorCampo("Usa una fecha válida AAAA-MM-DD.") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Selector("Prioridad", prioridad, Prioridad.entries.map { it.name to it.etiqueta }, !enviando) { prioridad = it }
            Panel(Modifier.fillMaxWidth()) {
                Text("Productos del pedido", style = MaterialTheme.typography.titleMedium, color = TextoPrincipal)
                Selector("Producto", producto, productos.map { it.id to it.nombre }, !enviando) { producto = it }
                OutlinedTextField(
                    cantidad, { cantidad = it.filter(Char::isDigit).take(2) }, Modifier.fillMaxWidth(),
                    enabled = !enviando,
                    label = { Text("Cantidad · 1 a 99") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Accion("Agregar producto", {
                    error = Validaciones.producto(producto, cantidad, idsProductos)
                    if (error == null) {
                        idsProductos = ArrayList(idsProductos + producto)
                        cantidades = ArrayList(cantidades + cantidad.toInt())
                        producto = ""
                        cantidad = ""
                    }
                }, Modifier.fillMaxWidth(), habilitada = !enviando, secundaria = true)
                idsProductos.forEachIndexed { indice, id ->
                    val nombre = productos.find { it.id == id }?.nombre ?: id
                    HorizontalDivider(color = BordeSutil.copy(alpha = 0.5f))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${cantidades[indice]} × $nombre", color = TextoPrincipal, modifier = Modifier.weight(1f))
                        Accion("Quitar", {
                            idsProductos = ArrayList(idsProductos.filterIndexed { i, _ -> i != indice })
                            cantidades = ArrayList(cantidades.filterIndexed { i, _ -> i != indice })
                        }, habilitada = !enviando, secundaria = true)
                    }
                }
            }
            error?.let { ErrorCampo(it) }
            Accion(if (enviando) "Registrando…" else "Registrar pedido", {
                val items = idsProductos.zip(cantidades).map { (id, unidades) -> CantidadPedido(id, unidades) }
                val agregar = producto.isNotBlank() || cantidad.isNotBlank()
                error = if (agregar) Validaciones.producto(producto, cantidad, idsProductos) else null
                if (error == null) {
                    val detalle = if (agregar) items + CantidadPedido(producto, cantidad.toInt()) else items
                    error = Validaciones.pedido(cliente, ruta, fecha, detalle)
                    if (error == null) guardar(NuevoPedido(operacion, cliente, ruta, fecha, Prioridad.valueOf(prioridad), detalle))
                }
            }, Modifier.fillMaxWidth(), habilitada = !enviando && !estado.cargando && !estado.sinConexion)
        }
    }
}

@Composable
fun Selector(
    etiqueta: String,
    seleccion: String,
    opciones: List<Pair<String, String>>,
    habilitado: Boolean = true,
    elegir: (String) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    val nombre = opciones.firstOrNull { it.first == seleccion }?.second
    Box {
        Accion(
            if (nombre == null) "Seleccionar ${etiqueta.lowercase()}" else "$etiqueta · $nombre",
            { abierto = true }, Modifier.fillMaxWidth(), habilitado && opciones.isNotEmpty(), secundaria = true
        )
        DropdownMenu(abierto, { abierto = false }) {
            opciones.forEach { (id, texto) ->
                DropdownMenuItem(text = { Text(texto) }, onClick = { elegir(id); abierto = false })
            }
        }
    }
}

private fun formatoFecha() = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
