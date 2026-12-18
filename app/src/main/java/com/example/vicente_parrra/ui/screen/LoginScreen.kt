package com.example.vicente_parrra.ui.screen

import android.accounts.AccountManager
import com.example.vicente_parrra.ui.components.Pantalla
import com.example.vicente_parrra.ui.components.ErrorCampo
import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vicente_parrra.model.DesafioGoogle
import com.example.vicente_parrra.model.LoginUiState
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.components.Opcion
import com.example.vicente_parrra.ui.theme.Ambar
import com.example.vicente_parrra.ui.theme.AzulBrillante
import com.example.vicente_parrra.ui.theme.AzulPrimario
import com.example.vicente_parrra.ui.theme.AzulSuave
import com.example.vicente_parrra.ui.theme.BordeSutil
import com.example.vicente_parrra.ui.theme.Espacio
import com.example.vicente_parrra.ui.theme.FondoOscuro
import com.example.vicente_parrra.ui.theme.RojoError
import com.example.vicente_parrra.ui.theme.SuperficieElevada
import com.example.vicente_parrra.ui.theme.SuperficieOscura
import com.example.vicente_parrra.ui.theme.TextoPrincipal
import com.example.vicente_parrra.ui.theme.TextoSecundario
import com.example.vicente_parrra.ui.theme.VerdeEsmeralda
import com.example.vicente_parrra.ui.theme.Vicente_parrraTheme
import com.example.vicente_parrra.ui.utils.GoogleCuentaAndroid
import com.example.vicente_parrra.ui.utils.WindowSizeClass
import com.example.vicente_parrra.ui.utils.rememberWindowSizeClass
import com.example.vicente_parrra.viewmodel.LoginViewModel
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(modelo: LoginViewModel) {
    val estado by modelo.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var desafioDemo by remember { mutableStateOf<DesafioGoogle?>(null) }
    val elegirCuenta = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        val desafio = desafioDemo
        val nombre = resultado.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        val tipo = resultado.data?.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE)
        if (resultado.resultCode == Activity.RESULT_OK && desafio != null && !nombre.isNullOrBlank() && tipo == "com.google") {
            desafioDemo = null
            modelo.ingresarGoogleDemo(desafio, GoogleCuentaAndroid.seudonimoDemo(contexto, nombre))
        }
    }
    if (estado.recuperando) {
        androidx.activity.compose.BackHandler(enabled = !estado.isLoading) { modelo.recuperar() }
        Pantalla("Recuperar contraseña", "Usa el código que guardaste al crear tu cuenta de prueba.") {
            OutlinedTextField(estado.email, modelo::onEmailChange, Modifier.fillMaxWidth(),
                label = { Text("Correo @insertcode.test") }, singleLine = true, isError = estado.errores.email != null)
            estado.errores.email?.let { ErrorCampo(it) }
            OutlinedTextField(estado.codigo, modelo::codigo, Modifier.fillMaxWidth(),
                label = { Text("Código de recuperación") }, singleLine = true)
            estado.errores.general?.let { ErrorCampo(it) }
            OutlinedTextField(estado.password, modelo::onPasswordChange, Modifier.fillMaxWidth(),
                label = { Text("Nueva contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                isError = estado.errores.password != null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            estado.errores.password?.let { ErrorCampo(it) }
            Accion("Cambiar contraseña", modelo::iniciarSesion, Modifier.fillMaxWidth(), !estado.isLoading)
            Accion("Volver al ingreso", modelo::recuperar, Modifier.fillMaxWidth(), !estado.isLoading, secundaria = true)
        }
        return
    }
    Acceso(
        estado, modelo::onNombreChange, modelo::onEmailChange, modelo::onPasswordChange, modelo::recordarCorreo,
        modelo::iniciarSesion, modelo::cambiarModo, recuperar = modelo::recuperar, google = {
            alcance.launch {
                modelo.iniciarGoogle({ desafioDemo = it }) { cliente, nonce ->
                    GoogleCuentaAndroid.token(contexto, cliente, nonce)
                }
            }
        }
    )
    desafioDemo?.let { desafio ->
        SelectorGoogleDemo(
            elegirFicticia = {
                desafioDemo = null
                modelo.ingresarGoogleDemo(desafio, GoogleCuentaAndroid.seudonimoDemo(contexto, "cuenta-ficticia"))
            },
            elegirDispositivo = {
                try {
                    elegirCuenta.launch(GoogleCuentaAndroid.selectorDemo())
                } catch (_: ActivityNotFoundException) {
                    desafioDemo = null
                    modelo.avisar("Android no tiene un selector disponible. Vuelve a Google y usa la cuenta ficticia.")
                }
            },
            cerrar = { desafioDemo = null }
        )
    }
}

@Composable
private fun SelectorGoogleDemo(elegirFicticia: () -> Unit, elegirDispositivo: () -> Unit, cerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = cerrar,
        containerColor = SuperficieOscura,
        title = { Text("Google · modo demostración", color = TextoPrincipal) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                Text("Prueba el registro o el acceso con una cuenta ficticia o selecciona una cuenta guardada en Android.", color = TextoSecundario)
                Text("La demostración no autentica con Google ni guarda tu correo personal.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                Accion("Usar cuenta ficticia", elegirFicticia, Modifier.fillMaxWidth())
                Accion("Elegir cuenta del dispositivo", elegirDispositivo, Modifier.fillMaxWidth(), secundaria = true)
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text("Cancelar", color = AzulBrillante) } }
    )
}

@Composable
private fun Acceso(
    estado: LoginUiState,
    nombre: (String) -> Unit,
    correo: (String) -> Unit,
    clave: (String) -> Unit,
    recordar: (Boolean) -> Unit,
    entrar: () -> Unit,
    cambiarModo: () -> Unit,
    google: () -> Unit,
    recuperar: () -> Unit = {}
) {
    val compacto = rememberWindowSizeClass() == WindowSizeClass.COMPACT
    val formulario: @Composable (Modifier) -> Unit = { modifier ->
        FormularioLogin(estado, nombre, correo, clave, recordar, entrar, cambiarModo, google, recuperar, modifier)
    }
    Box(
        Modifier
            .fillMaxSize()
            .imePadding()
            .background(FondoOscuro),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .widthIn(max = 960.dp)
                .verticalScroll(rememberScrollState())
                .padding(Espacio.l),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (compacto) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Espacio.l),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Marca(Modifier.fillMaxWidth(), compacto = true)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = SuperficieOscura,
                        border = BorderStroke(1.dp, BordeSutil)
                    ) {
                        formulario(Modifier.padding(Espacio.l))
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Espacio.xxl),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Marca(Modifier.weight(1f), compacto = false)
                    Surface(
                        modifier = Modifier.weight(1.1f),
                        shape = RoundedCornerShape(20.dp),
                        color = SuperficieOscura,
                        border = BorderStroke(1.dp, BordeSutil)
                    ) {
                        formulario(Modifier.padding(Espacio.xl))
                    }
                }
            }
        }
    }
}

@Composable
private fun Marca(modifier: Modifier, compacto: Boolean) {
    Column(
        modifier = modifier.padding(vertical = if (compacto) Espacio.s else Espacio.l),
        horizontalAlignment = if (compacto) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(Espacio.s)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = AzulPrimario,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("</>", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = AzulSuave.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, AzulBrillante.copy(alpha = 0.4f))
        ) {
            Text(
                "Acceso Seguro",
                color = AzulBrillante,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        Text(
            "InsertCode",
            color = TextoPrincipal,
            style = if (compacto) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displaySmall
        )
        Text(
            "Plataforma de ventas y distribución",
            color = TextoSecundario,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun FormularioLogin(
    estado: LoginUiState,
    nombre: (String) -> Unit,
    correo: (String) -> Unit,
    clave: (String) -> Unit,
    recordar: (Boolean) -> Unit,
    entrar: () -> Unit,
    cambiarModo: () -> Unit,
    google: () -> Unit,
    recuperar: () -> Unit,
    modifier: Modifier
) {
    var visible by rememberSaveable(estado.registrando) { mutableStateOf(false) }
    val registro = estado.registrando
    val coloresCampo = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SuperficieElevada,
        unfocusedContainerColor = SuperficieElevada,
        focusedBorderColor = AzulBrillante,
        unfocusedBorderColor = BordeSutil,
        focusedTextColor = TextoPrincipal,
        unfocusedTextColor = TextoPrincipal,
        focusedLabelColor = AzulBrillante,
        unfocusedLabelColor = TextoSecundario
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
        Text(
            if (registro) "Crear cuenta de prueba" else "Iniciar sesión",
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = TextoPrincipal
        )

        val (conexion, colorConexion) = when (estado.disponible) {
            true -> "API conectada" to VerdeEsmeralda
            false -> "Sin conexión a la API" to RojoError
            null -> "Conectando con la API…" to Ambar
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Espacio.s),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Box(Modifier.size(8.dp).background(colorConexion, CircleShape))
            Text(conexion, style = MaterialTheme.typography.labelMedium, color = colorConexion)
        }

        if (registro) {
            OutlinedTextField(
                estado.nombre, nombre, Modifier.fillMaxWidth(),
                enabled = !estado.isLoading,
                label = { Text("Nombre ficticio") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = coloresCampo,
                isError = estado.errores.nombre != null,
                supportingText = estado.errores.nombre?.let { error -> { ErrorCampo(error) } }
            )
        }
        OutlinedTextField(
            estado.email, correo, Modifier.fillMaxWidth(),
            enabled = !estado.isLoading,
            label = { Text(if (registro) "Correo @insertcode.test" else "Correo electrónico") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = coloresCampo,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = estado.errores.email != null,
            supportingText = estado.errores.email?.let { error -> { ErrorCampo(error) } }
        )
        OutlinedTextField(
            estado.password, clave, Modifier.fillMaxWidth(),
            enabled = !estado.isLoading,
            label = { Text("Contraseña") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = coloresCampo,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            isError = estado.errores.password != null,
            supportingText = estado.errores.password?.let { error -> { ErrorCampo(error) } },
            trailingIcon = {
                TextButton(onClick = { visible = !visible }) {
                    Text(if (visible) "Ocultar" else "Ver", color = AzulBrillante)
                }
            }
        )
        if (!registro) {
            Opcion("Recordar correo", estado.recordarCorreo, !estado.isLoading, recordar)
            TextButton(onClick = recuperar, enabled = !estado.isLoading) { Text("¿Olvidaste tu contraseña?") }
        }
        estado.aviso?.let { Text(it, color = VerdeEsmeralda) }
        estado.errores.general?.let {
            Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(Espacio.xs))
        Accion(if (registro) "Registrar cuenta" else "Ingresar", entrar, Modifier.fillMaxWidth())
        Accion(
            if (registro) "Registrarse con Google" else "Ingresar con Google",
            google, Modifier.fillMaxWidth(), habilitada = !estado.isLoading, secundaria = true
        )
        TextButton(
            onClick = cambiarModo,
            enabled = !estado.isLoading,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(if (registro) "Volver al ingreso" else "Crear cuenta", color = AzulBrillante)
        }
        if (estado.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = AzulBrillante)
    }
}

@Preview(widthDp = 380, heightDp = 760)
@Preview(widthDp = 900, heightDp = 580)
@Composable
private fun VistaAcceso() {
    Vicente_parrraTheme { Acceso(LoginUiState(), {}, {}, {}, {}, {}, {}, {}) }
}