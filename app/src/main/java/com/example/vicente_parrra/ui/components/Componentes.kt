package com.example.vicente_parrra.ui.components

import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.vicente_parrra.model.EstadoPedido
import com.example.vicente_parrra.ui.theme.Ambar
import com.example.vicente_parrra.ui.theme.AmbarFondo
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.AzulPrimario
import com.example.vicente_parrra.ui.theme.AzulSuave
import com.example.vicente_parrra.ui.theme.BordeSutil
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.FondoOscuro
import com.example.vicente_parrra.ui.theme.SuperficieElevada
import com.example.vicente_parrra.ui.theme.SuperficieOscura
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.ui.theme.VerdeEsmeralda
import com.example.vicente_parrra.ui.theme.VerdeFondo
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.vicente_parrra.ui.theme.Arcilla
import com.example.vicente_parrra.ui.theme.Arena
import com.example.vicente_parrra.ui.theme.Granate
import com.example.vicente_parrra.ui.theme.Musgo
import com.example.vicente_parrra.ui.theme.Ocre
import com.example.vicente_parrra.ui.theme.Salvia
import java.text.NumberFormat
import java.util.Locale
import com.example.vicente_parrra.ui.theme.Tinta
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.LinearProgressIndicator

@Composable
fun Pantalla(
    titulo: String,
    subtitulo: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoOscuro)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacio.l, vertical = Espacio.l),
        verticalArrangement = Arrangement.spacedBy(Espacio.m)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineMedium, color = TextoPrincipal)
            if (!subtitulo.isNullOrBlank()) {
                Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
            }
        }
        content()
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SuperficieOscura,
        border = BorderStroke(1.dp, BordeSutil)
    ) {
        Column(
            modifier = Modifier.padding(Espacio.l),
            verticalArrangement = Arrangement.spacedBy(Espacio.s),
            content = content
        )
    }
}

@Composable
fun Accion(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitada: Boolean = true,
    secundaria: Boolean = false
) {
    val forma = RoundedCornerShape(12.dp)
    if (secundaria) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.heightIn(min = 48.dp),
            enabled = habilitada,
            shape = forma,
            border = BorderStroke(1.dp, if (habilitada) BordeSutil else BordeSutil.copy(alpha = 0.4f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SuperficieElevada,
                contentColor = TextoPrincipal,
                disabledContainerColor = SuperficieElevada.copy(alpha = 0.4f),
                disabledContentColor = TextoSecundario.copy(alpha = 0.5f)
            ),
            contentPadding = PaddingValues(horizontal = Espacio.l, vertical = Espacio.m)
        ) {
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.heightIn(min = 48.dp),
            enabled = habilitada,
            shape = forma,
            colors = ButtonDefaults.buttonColors(
                containerColor = AzulPrimario,
                contentColor = Color.White,
                disabledContainerColor = AzulPrimario.copy(alpha = 0.4f),
                disabledContentColor = Color.White.copy(alpha = 0.6f)
            ),
            contentPadding = PaddingValues(horizontal = Espacio.l, vertical = Espacio.m)
        ) {
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun EstadoVisual(estado: EstadoPedido) {
    val (fondo, borde, textoColor, etiqueta) = when (estado) {
        EstadoPedido.PENDIENTE -> Quad(AmbarFondo, Ambar.copy(alpha = 0.5f), Ambar, "PENDIENTE")
        EstadoPedido.EN_RUTA -> Quad(AzulSuave.copy(alpha = 0.6f), AzulBrillante.copy(alpha = 0.5f), AzulBrillante, "EN RUTA")
        EstadoPedido.ENTREGADO -> Quad(VerdeFondo, VerdeEsmeralda.copy(alpha = 0.5f), VerdeEsmeralda, "ENTREGADO")
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = fondo,
        border = BorderStroke(1.dp, borde)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(6.dp).background(textoColor, CircleShape))
            Text(etiqueta, color = textoColor, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun Opcion(
    etiqueta: String,
    checked: Boolean,
    habilitada: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = habilitada) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = TextoPrincipal, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = habilitada,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AzulPrimario,
                uncheckedThumbColor = TextoSecundario,
                uncheckedTrackColor = SuperficieElevada,
                uncheckedBorderColor = BordeSutil
            )
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

enum class Tono { INFO, ALERTA, ERROR }
@Composable
fun Mensajes(
    cargando: Boolean,
    sinConexion: Boolean,
    actualizada: Long?,
    error: String?,
    aviso: String?,
    actualizar: () -> Unit
) {
    AnimatedVisibility(cargando || sinConexion || error != null || aviso != null) {
        Column(
            Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(Espacio.xs)
        ) {
            if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (sinConexion) {
                Surface(color = Arena, contentColor = Ocre) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Espacio.l, vertical = Espacio.xs),
                        horizontalArrangement = Arrangement.spacedBy(Espacio.s),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (actualizada == null) "Sin conexión con la API." else "Sin conexión · datos guardados",
                            Modifier.weight(1f), style = MaterialTheme.typography.labelMedium
                        )
                        Accion("Reintentar", actualizar, habilitada = !cargando, secundaria = true)
                    }
                }
            }
            if (error != null) Text(error, Modifier.padding(horizontal = Espacio.l), color = MaterialTheme.colorScheme.error)
            if (aviso != null) Text(aviso, Modifier.padding(horizontal = Espacio.l), color = Musgo)
        }
    }
}

fun moneda(pesos: Long): String = "$" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CL")).format(pesos)

@Composable
fun ErrorCampo(mensaje: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
        Text(mensaje, color = MaterialTheme.colorScheme.error)
    }
}
