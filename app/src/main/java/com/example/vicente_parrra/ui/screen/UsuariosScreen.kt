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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.vicente_parrra.model.Validaciones
import com.example.vicente_parrra.ui.components.ErrorCampo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.vicente_parrra.model.CambiosUsuario
import com.example.vicente_parrra.model.Rol
import com.example.vicente_parrra.model.Usuario
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.components.Opcion
import com.example.vicente_parrra.ui.components.Panel
import com.example.vicente_parrra.ui.components.Pantalla
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.AzulPrimario
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.RojoError
import com.example.vicente_parrra.ui.theme.RojoFondo
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.ui.theme.VerdeEsmeralda
import com.example.vicente_parrra.ui.theme.VerdeFondo
import com.example.vicente_parrra.viewmodel.OperacionUiState

@Composable
fun UsuariosScreen(
    estado: OperacionUiState,
    guardar: (String?, CambiosUsuario) -> Unit,
    limpiar: () -> Unit
) {
    var editando by rememberSaveable { mutableStateOf<String?>(null) }
    val usuarios = estado.usuarios
    val disponible = !estado.cargando && !estado.guardando && !estado.sinConexion && usuarios != null

    LaunchedEffect(estado.usuarioGuardado) {
        if (estado.usuarioGuardado) editando = null
    }

    Pantalla("Usuarios", "Asigna roles y revisa los permisos de cada cuenta.") {
        val seleccionado = editando
        if (seleccionado == null) {
            Accion("Nueva cuenta", { limpiar(); editando = "nueva" }, Modifier.fillMaxWidth(), habilitada = disponible)
            if (usuarios.isNullOrEmpty()) Text("Todavía no hay usuarios disponibles.", color = TextoSecundario)
            usuarios.orEmpty().sortedBy { it.nombre }.forEach { usuario ->
                val iniciales = usuario.nombre.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
                Panel(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Espacio.m)
                    ) {
                        Box(
                            Modifier.size(44.dp).background(AzulPrimario, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(iniciales, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, color = TextoPrincipal)
                            Text(usuario.correo, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                            Text(usuario.rol.etiqueta, style = MaterialTheme.typography.labelSmall, color = AzulBrillante)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (usuario.activo) VerdeFondo else RojoFondo,
                            border = BorderStroke(1.dp, if (usuario.activo) VerdeEsmeralda.copy(alpha = 0.5f) else RojoError.copy(alpha = 0.5f))
                        ) {
                            Text(
                                if (usuario.activo) "ACTIVA" else "INACTIVA",
                                color = if (usuario.activo) VerdeEsmeralda else RojoError,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (usuario.id in setOf("admin", "supervisor", "vendedor", "repartidor")) {
                        Text("Cuenta base de evaluación", style = MaterialTheme.typography.labelSmall, color = TextoSecundario)
                    } else {
                        Accion(
                            "Editar cuenta", { limpiar(); editando = usuario.id },
                            Modifier.fillMaxWidth(), habilitada = disponible, secundaria = true
                        )
                    }
                }
            }
        } else {
            val usuario = usuarios?.find { it.id == seleccionado }
            if (seleccionado == "nueva" || usuario != null) {
                FormularioUsuario(
                    usuario, estado.permisosPorRol, estado.guardando, disponible,
                    { guardar(usuario?.id, it) }, { limpiar(); editando = null }
                )
            }
        }
    }
}

@Composable
private fun FormularioUsuario(
    usuario: Usuario?,
    permisosPorRol: Map<String, List<String>>,
    guardando: Boolean,
    disponible: Boolean,
    guardar: (CambiosUsuario) -> Unit,
    volver: () -> Unit
) {
    var nombre by rememberSaveable(usuario?.id) { mutableStateOf(usuario?.nombre.orEmpty()) }
    var correo by rememberSaveable(usuario?.id) { mutableStateOf(usuario?.correo.orEmpty()) }
    var rol by rememberSaveable(usuario?.id) { mutableStateOf((usuario?.rol ?: Rol.VENDEDOR).name) }
    var activo by rememberSaveable(usuario?.id) { mutableStateOf(usuario?.activo ?: true) }
    var clave by remember(usuario?.id) { mutableStateOf("") }
    var error by rememberSaveable(usuario?.id) { mutableStateOf<String?>(null) }
    val rolElegido = Rol.valueOf(rol)
    var permisos by rememberSaveable(usuario?.id) {
        mutableStateOf(ArrayList(usuario?.permisos ?: permisosPorRol[rol].orEmpty()))
    }

    Text(if (usuario == null) "Nueva cuenta" else "Editar cuenta", style = MaterialTheme.typography.titleLarge, color = TextoPrincipal)
    OutlinedTextField(
        nombre, { nombre = it.take(80) }, Modifier.fillMaxWidth(),
        isError = nombre.isNotEmpty() && Validaciones.nombre(nombre) != null,
        enabled = !guardando, label = { Text("Nombre ficticio") }, singleLine = true, shape = RoundedCornerShape(12.dp)
    )
    OutlinedTextField(
        correo, { correo = it.take(76) }, Modifier.fillMaxWidth(),
        isError = correo.isNotEmpty() && Validaciones.correo(correo) != null,
        enabled = !guardando, label = { Text("Correo @insertcode.test") }, singleLine = true, shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
    )
    OutlinedTextField(
        clave, { clave = it.take(64) }, Modifier.fillMaxWidth(),
        isError = clave.isNotEmpty() && Validaciones.clave(clave) != null,
        enabled = !guardando, label = { Text(if (usuario == null) "Contraseña de prueba" else "Nueva contraseña · opcional") },
        singleLine = true, shape = RoundedCornerShape(12.dp), visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
    Selector("Rol", rol, Rol.entries.map { it.name to it.etiqueta }, !guardando) {
        rol = it
        permisos = ArrayList(permisosPorRol[it].orEmpty())
    }
    Opcion("Cuenta activa", activo, !guardando) { activo = it }
    Panel(Modifier.fillMaxWidth()) {
        Text("Permisos del rol", style = MaterialTheme.typography.titleMedium, color = TextoPrincipal)
        permisosPorRol[rol].orEmpty().forEach { permiso ->
            Opcion(etiquetaPermiso(permiso), permiso in permisos, !guardando) { habilitar ->
                permisos = ArrayList(if (habilitar) permisos + permiso else permisos - permiso)
            }
        }
    }
    error?.let { ErrorCampo(it) }
    Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Accion(if (guardando) "Guardando…" else "Guardar", {
            error = Validaciones.nombre(nombre) ?: Validaciones.correo(correo)
                ?: Validaciones.clave(clave).takeIf { usuario == null || clave.isNotEmpty() }
                ?: Validaciones.permisos(permisos)
            if (error == null) guardar(CambiosUsuario(nombre.trim(), correo.trim(), rolElegido, activo, clave.ifEmpty { null }, permisos))
        }, Modifier.weight(1f), habilitada = disponible)
        Accion("Cancelar", volver, Modifier.weight(1f), habilitada = !guardando, secundaria = true)
    }
}