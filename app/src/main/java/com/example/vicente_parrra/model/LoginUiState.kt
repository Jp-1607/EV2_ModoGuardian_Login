package com.example.vicente_parrra.model

data class LoginUiState(
    val recuperando: Boolean = false,
    val codigo: String = "",
    val aviso: String? = null,
    val disponible: Boolean? = null,
    val registrando: Boolean = false,
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val recordarCorreo: Boolean = false,
    val sesion: Sesion? = null,
    val errores: LoginErrores = LoginErrores()
)

data class RegistroCuenta(val nombre: String, val correo: String, val clave: String)
data class DesafioGoogle(val modo: String, val nonce: String, val clienteId: String?)
data class CredencialGoogle(val nonce: String, val token: String? = null, val cuentaDemo: String? = null)

data class Recuperacion(val correo: String, val codigo: String, val clave: String)
data class Perfil(val nombre: String)
data class Codigo(val codigo: String)
data class Nota(val id: String, val texto: String)
data class TextoNota(val texto: String)
data class IndicadorUf(val serie: List<Cotizacion>)
data class Cotizacion(val fecha: String, val valor: Double)
