package com.example.vicente_parrra.viewmodel

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import com.example.vicente_parrra.model.Validaciones
import com.example.vicente_parrra.model.Recuperacion
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.vicente_parrra.model.CredencialGoogle
import com.example.vicente_parrra.model.DesafioGoogle
import com.example.vicente_parrra.model.LoginErrores
import com.example.vicente_parrra.model.LoginUiState
import com.example.vicente_parrra.model.Sesion
import com.example.vicente_parrra.repository.AuthRepository
import com.example.vicente_parrra.repository.mensajeDe
import com.example.vicente_parrra.ui.utils.ErrorCuentaGoogle
import com.example.vicente_parrra.ui.utils.GoogleCuentaAndroid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    application: Application,
    private val repository: AuthRepository,
    private val preferencias: SharedPreferences
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application, AuthRepository(), application.getSharedPreferences("insertcode", Context.MODE_PRIVATE)
    )

    private val correoRecordado get() = preferencias.getString("ultimo_correo", null)
    private val datos = MutableStateFlow(
        LoginUiState(email = correoRecordado.orEmpty(), recordarCorreo = correoRecordado != null)
    )
    val estado = datos.asStateFlow()

    suspend fun comprobarConexion() {
        val disponible = try {
            repository.disponible()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
        datos.update { it.copy(disponible = disponible) }
    }

    fun onNombreChange(valor: String) = datos.update {
        it.copy(nombre = valor, errores = it.errores.copy(nombre = null, general = null))
    }

    fun onEmailChange(valor: String) = datos.update {
        it.copy(email = valor, errores = it.errores.copy(email = null, general = null))
    }

    fun onPasswordChange(valor: String) = datos.update {
        it.copy(password = valor, errores = it.errores.copy(password = null, general = null))
    }

    fun recordarCorreo(valor: Boolean) = datos.update { it.copy(recordarCorreo = valor) }

    fun cambiarModo() = datos.update {
        if (it.isLoading) it else it.copy(registrando = !it.registrando, recuperando = false, aviso = null, nombre = "", password = "", errores = LoginErrores())
    }

    fun recuperar() = datos.update {
        it.copy(recuperando = !it.recuperando, registrando = false, password = "", codigo = "", aviso = null, errores = LoginErrores())
    }

    fun codigo(valor: String) = datos.update { it.copy(codigo = valor.trim().take(16), errores = LoginErrores()) }

    fun validarFormulario(): Boolean {
        val actual = datos.value
        val correo = actual.email.trim()
        val errores = LoginErrores(
            nombre = if (actual.registrando) Validaciones.nombre(actual.nombre) else null,
            email = Validaciones.correo(correo),
            password = Validaciones.clave(actual.password),
            general = if (actual.recuperando && !actual.codigo.matches(Regex("[a-fA-F0-9]{16}"))) {
                "Escribe el código de 16 caracteres que guardaste."
            } else null
        )
        datos.update { it.copy(errores = errores) }
        return errores == LoginErrores()
    }

    fun iniciarSesion() {
        if (datos.value.isLoading || !validarFormulario()) return
        val solicitud = datos.value
        viewModelScope.launch {
            procesar {
                if (solicitud.recuperando) {
                    repository.recuperar(Recuperacion(solicitud.email.trim(), solicitud.codigo, solicitud.password))
                    datos.value = LoginUiState(email = solicitud.email, disponible = true, aviso = "Contraseña actualizada. Ingresa con tu nueva clave.")
                    return@procesar
                }
                val sesion = if (solicitud.registrando) {
                    repository.registrar(solicitud.nombre, solicitud.email, solicitud.password)
                } else {
                    repository.autenticar(solicitud.email, solicitud.password)
                }
                preferencias.edit().putString("ultimo_correo", sesion.usuario.correo.takeIf { solicitud.recordarCorreo }).apply()
                abrirSesion(sesion)
            }
        }
    }

    suspend fun iniciarGoogle(
        elegirDemo: (DesafioGoogle) -> Unit,
        obtenerToken: suspend (String, String) -> String
    ) {
        procesar {
            val registro = datos.value.registrando
            val desafio = repository.desafioGoogle()
            if (desafio.modo == "demo") {
                elegirDemo(desafio)
            } else {
                val clienteId = desafio.clienteId ?: throw ErrorCuentaGoogle("La API no entregó el cliente de Google.")
                val token = obtenerToken(clienteId, desafio.nonce)
                abrirSesion(repository.autenticarGoogle(CredencialGoogle(desafio.nonce, token = token), registro))
            }
        }
    }

    fun ingresarGoogleDemo(desafio: DesafioGoogle, cuenta: String) {
        viewModelScope.launch {
            procesar {
                val credencial = CredencialGoogle(desafio.nonce, cuentaDemo = cuenta)
                abrirSesion(repository.autenticarGoogle(credencial, datos.value.registrando))
            }
        }
    }

    fun avisar(mensaje: String) = datos.update { it.copy(errores = LoginErrores(general = mensaje)) }

    private fun abrirSesion(sesion: Sesion) {
        datos.update { it.copy(password = "", sesion = sesion, aviso = null) }
    }

    private suspend fun procesar(accion: suspend () -> Unit) {
        if (datos.value.isLoading) return
        datos.update { it.copy(isLoading = true, errores = LoginErrores()) }
        try {
            accion()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ErrorCuentaGoogle) {
            avisar(error.message.orEmpty())
        } catch (error: Exception) {
            avisar(mensajeDe(error))
        } finally {
            datos.update { it.copy(isLoading = false) }
        }
    }

    fun editarPerfil(nombre: String) {
        val sesion = datos.value.sesion ?: return
        Validaciones.nombre(nombre)?.let { avisar(it); return }
        viewModelScope.launch {
            procesar {
                val usuario = repository.perfil(sesion, nombre)
                datos.update { if (it.sesion?.token == sesion.token) it.copy(sesion = sesion.copy(usuario = usuario), aviso = "Perfil actualizado.") else it }
            }
        }
    }

    fun generarCodigo() {
        val sesion = datos.value.sesion ?: return
        viewModelScope.launch {
            procesar {
                val codigo = repository.codigo(sesion)
                datos.update { if (it.sesion?.token == sesion.token) it.copy(sesion = sesion.copy(codigo = codigo)) else it }
            }
        }
    }

    fun ocultarCodigo() = datos.update { it.copy(sesion = it.sesion?.copy(codigo = null)) }

    fun cerrarSesion(aviso: String? = null) {
        val sesion = datos.value.sesion
        datos.value = LoginUiState(
            email = correoRecordado.orEmpty(),
            recordarCorreo = correoRecordado != null,
            errores = LoginErrores(general = aviso)
        )
        if (sesion != null) viewModelScope.launch {
            try {
                repository.cerrar(sesion)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Unit
            } finally {
                GoogleCuentaAndroid.cerrar(getApplication<Application>())
            }
        }
    }
}
