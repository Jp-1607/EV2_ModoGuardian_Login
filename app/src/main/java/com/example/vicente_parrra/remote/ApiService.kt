package com.example.vicente_parrra.remote

import com.example.vicente_parrra.model.Administracion
import com.example.vicente_parrra.model.CambioEntrega
import com.example.vicente_parrra.model.CambiosUsuario
import com.example.vicente_parrra.model.CredencialGoogle
import com.example.vicente_parrra.model.Credenciales
import com.example.vicente_parrra.model.DesafioGoogle
import com.example.vicente_parrra.model.RegistroCuenta
import com.example.vicente_parrra.model.Entrega
import com.example.vicente_parrra.model.NuevoPedido
import com.example.vicente_parrra.model.Operacion
import com.example.vicente_parrra.model.Pedido
import com.example.vicente_parrra.model.RutaDisponible
import com.example.vicente_parrra.model.Sesion
import com.example.vicente_parrra.model.Usuario
import com.example.vicente_parrra.model.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {
    @POST("recuperacion")
    suspend fun recuperar(@Body solicitud: Recuperacion): Map<String, Boolean>

    @PUT("perfil")
    suspend fun perfil(@Header("X-InsertCode-Sesion") sesion: String, @Body perfil: Perfil): Usuario

    @POST("perfil/codigo")
    suspend fun codigo(@Header("X-InsertCode-Sesion") sesion: String, @Body datos: Map<String, String>): Codigo

    @GET("notas")
    suspend fun notas(@Header("X-InsertCode-Sesion") sesion: String): List<Nota>

    @POST("notas")
    suspend fun crearNota(@Header("X-InsertCode-Sesion") sesion: String, @Body datos: TextoNota): List<Nota>

    @PUT("notas/{id}")
    suspend fun editarNota(@Header("X-InsertCode-Sesion") sesion: String, @Path("id") id: String, @Body datos: TextoNota): List<Nota>

    @DELETE("notas/{id}")
    suspend fun borrarNota(@Header("X-InsertCode-Sesion") sesion: String, @Path("id") id: String): List<Nota>

    @GET("salud")
    suspend fun salud(): SaludApi

    @POST("sesiones")
    suspend fun autenticar(@Body datos: Credenciales): Sesion

    @POST("registro")
    suspend fun registrar(@Body datos: RegistroCuenta): Sesion

    @GET("google/desafio")
    suspend fun desafioGoogle(): DesafioGoogle

    @POST("sesiones/google")
    suspend fun ingresarGoogle(@Body datos: CredencialGoogle): Sesion

    @POST("registro/google")
    suspend fun registrarGoogle(@Body datos: CredencialGoogle): Sesion

    @DELETE("sesiones/actual")
    suspend fun cerrar(@Header("X-InsertCode-Sesion") sesion: String): Response<Unit>

    @GET("operacion")
    suspend fun consultar(@Header("X-InsertCode-Sesion") sesion: String): Operacion

    @GET("rutas-disponibles")
    suspend fun rutasDisponibles(@Header("X-InsertCode-Sesion") sesion: String): List<RutaDisponible>

    @POST("pedidos")
    suspend fun crearPedido(@Header("X-InsertCode-Sesion") sesion: String, @Body datos: NuevoPedido): Pedido

    @PATCH("entregas/{id}/estado")
    suspend fun actualizarEntrega(
        @Header("X-InsertCode-Sesion") sesion: String,
        @Path("id") id: String,
        @Body datos: CambioEntrega
    ): Entrega

    @GET("usuarios")
    suspend fun usuarios(@Header("X-InsertCode-Sesion") sesion: String): Administracion

    @POST("usuarios")
    suspend fun crearUsuario(@Header("X-InsertCode-Sesion") sesion: String, @Body datos: CambiosUsuario): Usuario

    @PUT("usuarios/{id}")
    suspend fun editarUsuario(
        @Header("X-InsertCode-Sesion") sesion: String,
        @Path("id") id: String,
        @Body datos: CambiosUsuario
    ): Usuario
}

data class SaludApi(val estado: String)
