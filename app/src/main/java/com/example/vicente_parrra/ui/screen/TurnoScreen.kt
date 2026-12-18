package com.example.vicente_parrra.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.vicente_parrra.model.Cotizacion
import com.example.vicente_parrra.model.Validaciones
import com.example.vicente_parrra.repository.CambioNota
import com.example.vicente_parrra.ui.components.*
import com.example.vicente_parrra.ui.theme.*
import com.example.vicente_parrra.viewmodel.OperacionUiState
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TurnoScreen(estado: OperacionUiState, sincronizar: () -> Unit, borrar: () -> Unit, notas: () -> Unit) {
    val disponible = !estado.guardando && !estado.cargando
    Pantalla("Room / Sync", "Copia de la operación en este dispositivo") {
        Panel(Modifier.fillMaxWidth()) {
            val ultima = estado.actualizada?.let { DateFormat.getDateTimeInstance().format(Date(it)) }
            Text(ultima ?: "Sin copia guardada", color = AzulBrillante)
            estado.operacion?.let {
                Text("${it.pedidos.size} pedidos · ${it.entregas.size} entregas")
            }
            Accion("Sincronizar", sincronizar, Modifier.fillMaxWidth(), disponible)
            Accion("Borrar copia local", borrar, Modifier.fillMaxWidth(), disponible && ultima != null, secundaria = true)
        }
        Accion("Notas del turno", notas, Modifier.fillMaxWidth(), secundaria = true)
    }
}

@Composable
fun NotasScreen(estado: OperacionUiState, consultar: () -> Unit, guardar: (CambioNota) -> Unit) {
    var editar by rememberSaveable { mutableStateOf<String?>(null) }
    var texto by rememberSaveable { mutableStateOf("") }
    var enviado by rememberSaveable { mutableStateOf(false) }
    var eliminar by rememberSaveable { mutableStateOf<String?>(null) }
    val disponible = !estado.guardando && !estado.cargando
    LaunchedEffect(disponible, estado.notas, estado.error) {
        if (disponible && estado.notas == null && estado.error == null) consultar()
        if (disponible && enviado) {
            if (estado.error == null) {
                texto = ""
                editar = null
            }
            enviado = false
        }
    }
    Pantalla("Notas del turno", "Información de prueba para tu próxima jornada") {
        val error = Validaciones.nota(texto)
        OutlinedTextField(texto, { texto = it.take(240) }, Modifier.fillMaxWidth(), enabled = disponible,
            label = { Text(if (editar == null) "Nueva nota" else "Editar nota") },
            isError = texto.isNotEmpty() && error != null,
            supportingText = { if (texto.isNotEmpty() && error != null) ErrorCampo(error) else Text("${texto.length}/240") })
        Accion("Guardar nota", {
            enviado = true
            guardar(editar?.let { CambioNota.Editada(it, texto.trim()) } ?: CambioNota.Nueva(texto.trim()))
        }, Modifier.fillMaxWidth(), disponible && error == null)
        if (editar != null) Accion("Cancelar edición", { editar = null; texto = "" }, secundaria = true)
        Accion("Actualizar notas", consultar, habilitada = disponible, secundaria = true)
        if (estado.notas?.isEmpty() == true) Text("Todavía no tienes notas.", color = TextoSecundario)
        estado.notas.orEmpty().forEach { nota ->
            Panel(Modifier.fillMaxWidth()) {
                Text(nota.texto)
                Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    if (eliminar == nota.id) {
                        Accion("Confirmar", {
                            if (editar == nota.id) enviado = true
                            guardar(CambioNota.Eliminada(nota.id))
                            eliminar = null
                        }, habilitada = disponible)
                        Accion("Cancelar", { eliminar = null }, secundaria = true)
                    } else {
                        Accion("Editar", { editar = nota.id; texto = nota.texto }, habilitada = disponible, secundaria = true)
                        Accion("Eliminar", { eliminar = nota.id }, habilitada = disponible, secundaria = true)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ValorUf(estado: OperacionUiState, actualizar: () -> Unit) {
    when {
        estado.consultandoUf -> Text("Consultando la UF…", color = TextoSecundario)
        estado.uf != null -> Text(estado.uf.referencia(), color = AzulBrillante)
        else -> Accion("Reintentar consulta de UF", actualizar, secundaria = true)
    }
}

@Composable
fun IndicadorScreen(estado: OperacionUiState, actualizar: () -> Unit) {
    val uf = estado.uf
    var pesos by rememberSaveable { mutableStateOf("") }
    Pantalla("Unidad de fomento", "Referencia comercial · mindicador.cl") {
        Panel(Modifier.fillMaxWidth()) {
            ValorUf(estado, actualizar)
            OutlinedTextField(pesos, { pesos = it.filter(Char::isDigit).take(12) },
                label = { Text("Monto en pesos chilenos") }, singleLine = true)
            if (uf != null) pesos.toLongOrNull()?.let { Text(uf.convertir(it), style = MaterialTheme.typography.titleLarge) }
            if (uf != null) Accion("Actualizar UF", actualizar, habilitada = !estado.consultandoUf)
        }
    }
}

internal fun Cotizacion.convertir(pesos: Long) = String.format(Locale.forLanguageTag("es-CL"), "%.2f UF", pesos / valor)

internal fun Cotizacion.referencia() = String.format(Locale.forLanguageTag("es-CL"), "UF $%,.2f · %s", valor, fecha.take(10))
