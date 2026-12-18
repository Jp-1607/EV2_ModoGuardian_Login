package com.example.vicente_parrra.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vicente_parrra.model.Entrega
import com.example.vicente_parrra.model.EstadoPedido
import com.example.vicente_parrra.model.Ruta
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.components.EstadoVisual
import com.example.vicente_parrra.ui.components.Panel
import com.example.vicente_parrra.ui.components.Pantalla
import com.example.vicente_parrra.ui.theme.Ambar
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.BordeSutil
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.FondoOscuro
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.ui.theme.VerdeEsmeralda

@Composable
fun RutasScreen(rutas: List<Ruta>?, entregas: List<Entrega>, verEntregas: () -> Unit) {
    Pantalla("Ruta GPS de despacho", "Paradas simuladas · distancia desde el teléfono") {
        if (rutas.isNullOrEmpty()) Text("No hay rutas disponibles.", color = TextoSecundario)
        rutas.orEmpty().forEach { ruta ->
            val paradas = entregas.filter { it.rutaId == ruta.id }.sortedBy { it.orden }
            Panel(Modifier.fillMaxWidth()) {
                Text(ruta.nombre, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
                Text("${ruta.vehiculo} · ${ruta.sucursal}", color = AzulBrillante, style = MaterialTheme.typography.labelMedium)
                Text("Repartidor: ${ruta.repartidor}", color = TextoSecundario, style = MaterialTheme.typography.bodySmall)
                Mapa(ruta, paradas)
                paradas.firstOrNull { it.estado != EstadoPedido.ENTREGADO }?.let { DistanciaEntrega(it) }
                paradas.forEach {
                    HorizontalDivider(color = BordeSutil.copy(alpha = 0.5f))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${it.orden}. ${it.cliente} · ${it.horario}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoPrincipal,
                            modifier = Modifier.weight(1f)
                        )
                        EstadoVisual(it.estado)
                    }
                }
                Accion("Ver entregas", verEntregas, Modifier.fillMaxWidth(), secundaria = true)
            }
        }
    }
}

@Composable
fun EntregasScreen(entregas: List<Entrega>?, operativo: Boolean, cambiar: ((Entrega) -> Unit)?) {
    Pantalla("Entregas", "Gestiona el estado de cada despacho asignado.") {
        if (entregas.isNullOrEmpty()) Text("No hay entregas disponibles.", color = TextoSecundario)
        entregas.orEmpty().sortedBy { it.orden }.forEach { entrega ->
            Panel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${entrega.id} · ${entrega.pedidoId}", style = MaterialTheme.typography.labelMedium, color = TextoSecundario)
                    EstadoVisual(entrega.estado)
                }
                Text(entrega.cliente, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
                Text(entrega.direccion, color = TextoSecundario)
                Text("Horario: ${entrega.horario}", style = MaterialTheme.typography.bodySmall, color = AzulBrillante)
                val siguiente = entrega.estado.siguiente()
                if (cambiar != null && siguiente != null) {
                    Accion(
                        if (siguiente == EstadoPedido.EN_RUTA) "Iniciar despacho" else "Confirmar entrega",
                        { cambiar(entrega) }, Modifier.fillMaxWidth(), habilitada = operativo
                    )
                }
            }
        }
    }
}

@Composable
private fun Mapa(ruta: Ruta, entregas: List<Entrega>) {
    val puntos = listOf(ruta.longitud to ruta.latitud) + entregas.map { it.longitud to it.latitud }
    val izquierda = puntos.minOf { it.first }
    val oesteEste = (puntos.maxOf { it.first } - izquierda).coerceAtLeast(0.002)
    val abajo = puntos.minOf { it.second }
    val surNorte = (puntos.maxOf { it.second } - abajo).coerceAtLeast(0.002)
    val descripcion = "Ruta simulada desde ${ruta.sucursal}. ${entregas.size} paradas en orden debajo del mapa."

    Canvas(
        Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .aspectRatio(1.85f)
            .clip(RoundedCornerShape(14.dp))
            .background(FondoOscuro)
            .border(1.dp, BordeSutil, RoundedCornerShape(14.dp))
            .semantics { contentDescription = descripcion }
    ) {
        val borde = 24.dp.toPx()
        val ancho = (size.width - 2 * borde).coerceAtLeast(1f)
        val alto = (size.height - 2 * borde).coerceAtLeast(1f)
        val coordenadas = puntos.map { (x, y) ->
            Offset(
                borde + ancho * ((x - izquierda) / oesteEste).toFloat(),
                size.height - borde - alto * ((y - abajo) / surNorte).toFloat()
            )
        }
        for (i in 1..7) {
            val x = size.width * i / 8
            val y = size.height * i / 8
            drawLine(BordeSutil.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            drawLine(BordeSutil.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val trazo = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))
        coordenadas.zipWithNext().forEach { (origen, destino) ->
            drawLine(AzulBrillante, origen, destino, 2.5.dp.toPx(), pathEffect = trazo)
        }
        coordenadas.forEachIndexed { indice, punto ->
            val color = when (entregas.getOrNull(indice - 1)?.estado) {
                EstadoPedido.PENDIENTE -> Ambar
                EstadoPedido.EN_RUTA -> AzulBrillante
                EstadoPedido.ENTREGADO -> VerdeEsmeralda
                null -> AzulBrillante
            }
            drawCircle(color.copy(alpha = 0.25f), 13.dp.toPx(), punto)
            drawCircle(FondoOscuro, 8.dp.toPx(), punto)
            drawCircle(color, 5.5.dp.toPx(), punto)
        }
    }
}