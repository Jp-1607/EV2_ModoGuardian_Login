package com.example.vicente_parrra.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedTextField
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vicente_parrra.viewmodel.LoginViewModel
import com.example.vicente_parrra.model.Validaciones
import com.example.vicente_parrra.ui.components.ErrorCampo
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.vicente_parrra.model.Usuario
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.components.Panel
import com.example.vicente_parrra.ui.components.Pantalla
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.AzulPrimario
import com.example.vicente_parrra.ui.theme.AzulSuave
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.ui.theme.VerdeEsmeralda

@Composable
fun PerfilScreen(usuario: Usuario, login: LoginViewModel, salir: () -> Unit, turno: () -> Unit) {
    val acceso by login.estado.collectAsStateWithLifecycle()
    var editando by rememberSaveable(usuario.nombre) { mutableStateOf(false) }
    var nombre by rememberSaveable(usuario.nombre) { mutableStateOf(usuario.nombre) }
    val iniciales = usuario.nombre
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }

    Pantalla("Mi perfil corporativo", "Información de tu cuenta y accesos.") {
        Panel(Modifier.fillMaxWidth()) {
            FotoPerfil(usuario.id, iniciales)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(usuario.nombre, style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
                Text(usuario.correo, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AzulSuave.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, AzulBrillante.copy(alpha = 0.5f))
                ) {
                    Text(
                        usuario.rol.etiqueta.uppercase(),
                        color = AzulBrillante,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
            if (editando) {
                val error = Validaciones.nombre(nombre)
                OutlinedTextField(nombre, { nombre = it.take(80) }, Modifier.fillMaxWidth(),
                    label = { Text("Nombre ficticio") }, singleLine = true, isError = error != null)
                error?.let { ErrorCampo(it) }
                Accion("Guardar perfil", { login.editarPerfil(nombre) }, Modifier.fillMaxWidth(),
                    !acceso.isLoading && error == null && nombre.trim() != usuario.nombre)
                Accion("Cancelar", { editando = false; nombre = usuario.nombre }, secundaria = true)
            } else {
                Accion("Editar perfil", { editando = true }, Modifier.fillMaxWidth(), secundaria = true)
            }
            acceso.errores.general?.let { ErrorCampo(it) }
            acceso.aviso?.let { Text(it, color = VerdeEsmeralda) }
            if (usuario.id !in setOf("admin", "supervisor", "vendedor", "repartidor") && !usuario.correo.startsWith("google-")) {
                Accion("Renovar código de recuperación", login::generarCodigo, habilitada = !acceso.isLoading, secundaria = true)
            }
        }
        Accion("Room / Sync", turno, Modifier.fillMaxWidth(), secundaria = true)
        Panel(Modifier.fillMaxWidth()) {
            Text("Permisos de la cuenta", style = MaterialTheme.typography.titleMedium, color = TextoPrincipal)
            usuario.permisos.forEach {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Espacio.s)
                ) {
                    Box(Modifier.size(8.dp).background(VerdeEsmeralda, CircleShape))
                    Text(etiquetaPermiso(it), color = TextoSecundario, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Accion("Cerrar sesión", salir, Modifier.fillMaxWidth(), secundaria = true)
    }
}

internal fun etiquetaPermiso(permiso: String): String = when (permiso) {
    "usuarios" -> "Gestionar usuarios de prueba y sus roles"
    "comercial" -> "Consultar clientes, catálogo y ventas"
    "pedidos" -> "Consultar pedidos"
    "despacho" -> "Consultar rutas y entregas"
    "indicadores" -> "Consultar indicadores"
    "crearPedido" -> "Registrar pedidos"
    "actualizarEntrega" -> "Actualizar entregas asignadas"
    else -> permiso
}