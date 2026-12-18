package com.example.vicente_parrra.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.animateContentSize
import com.example.vicente_parrra.model.Entrega
import com.example.vicente_parrra.model.EstadoPedido
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.vicente_parrra.model.Indicadores
import com.example.vicente_parrra.model.Usuario
import com.example.vicente_parrra.navigation.Screen
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.components.Panel
import com.example.vicente_parrra.ui.components.Pantalla
import com.example.vicente_parrra.ui.components.moneda
import com.example.vicente_parrra.ui.theme.Ambar
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.Morado
import com.example.vicente_parrra.ui.theme.SuperficieElevada
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.ui.theme.VerdeEsmeralda

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(usuario: Usuario, indicadores: Indicadores?, entregas: List<Entrega> = emptyList(), ir: (Screen) -> Unit) {
    Pantalla("Panel comercial y operacional", "${usuario.nombre} · ${usuario.rol.etiqueta}") {
        if (usuario.puede("crearPedido")) Accion("Nuevo pedido", { ir(Screen.NuevoPedido) })
        if (usuario.puede("indicadores") && indicadores != null) {
            IndicadoresScreen(indicadores)
        } else if (usuario.puede("despacho")) {
            val pendientes = entregas.filter { it.estado != EstadoPedido.ENTREGADO }.sortedBy { it.orden }
            Panel(Modifier.fillMaxWidth()) {
                Text("Entregas por completar · ${pendientes.size}", style = MaterialTheme.typography.titleMedium)
                pendientes.firstOrNull()?.let {
                    Text(it.cliente, color = AzulBrillante)
                    Text(it.direccion, color = TextoSecundario)
                }
                Accion("Ver entregas", { ir(Screen.Entregas) })
            }
        }
        Panel(Modifier.fillMaxWidth()) {
            Text("Acciones rápidas", style = MaterialTheme.typography.titleMedium)
            val accesos = listOf(Screen.Usuarios, Screen.Pedidos, Screen.Clientes, Screen.Catalogo, Screen.Ventas,
                Screen.Rutas, Screen.Entregas, Screen.Notas, Screen.Turno, Screen.Indicador)
            accesos.filter { it.disponible(usuario) }.forEach { pantalla ->
                Accion(pantalla.titulo, { ir(pantalla) }, Modifier.fillMaxWidth(), secundaria = true)
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun IndicadoresScreen(datos: Indicadores) {
    val porcentaje = if (datos.meta > 0) datos.ventas * 100 / datos.meta else 0
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
        Metrica("Ventas totales", moneda(datos.ventas), "$porcentaje% de la meta", VerdeEsmeralda, Modifier.weight(1f))
        Metrica("Pendientes", datos.pendientes.toString(), "Por despachar", Ambar, Modifier.weight(1f))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
        Metrica("En ruta", datos.enRuta.toString(), "En reparto", AzulBrillante, Modifier.weight(1f))
        Metrica("Entregados", datos.entregados.toString(), "Completados", VerdeEsmeralda, Modifier.weight(1f))
    }
    val totalPedidos = (datos.pendientes + datos.enRuta + datos.entregados).coerceAtLeast(1)
    Panel(Modifier.fillMaxWidth()) {
        Text("Estado de pedidos en terreno", style = MaterialTheme.typography.titleMedium, color = TextoPrincipal)
        Row(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(SuperficieElevada)
        ) {
            if (datos.pendientes > 0) {
                Box(Modifier.weight(datos.pendientes.toFloat() / totalPedidos).height(14.dp).background(Ambar))
            }
            if (datos.enRuta > 0) {
                Box(Modifier.weight(datos.enRuta.toFloat() / totalPedidos).height(14.dp).background(AzulBrillante))
            }
            if (datos.entregados > 0) {
                Box(Modifier.weight(datos.entregados.toFloat() / totalPedidos).height(14.dp).background(VerdeEsmeralda))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
            Leyenda("Pendientes (${datos.pendientes})", Ambar)
            Leyenda("En ruta (${datos.enRuta})", AzulBrillante)
            Leyenda("Entregados (${datos.entregados})", VerdeEsmeralda)
        }
    }
}

@Composable
private fun Metrica(etiqueta: String, valor: String, detalle: String, color: Color, modifier: Modifier) {
    Panel(modifier.animateContentSize()) {
        Text(etiqueta.uppercase(), style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
        Text(valor, color = color, style = MaterialTheme.typography.titleLarge)
        Text(detalle, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
    }
}

@Composable
private fun Leyenda(texto: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
    }
}