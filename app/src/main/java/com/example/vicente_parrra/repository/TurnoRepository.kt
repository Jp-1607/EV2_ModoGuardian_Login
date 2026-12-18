package com.example.vicente_parrra.repository

import com.example.vicente_parrra.model.Nota
import com.example.vicente_parrra.model.TextoNota
import com.example.vicente_parrra.remote.ApiService

sealed class CambioNota {
    abstract suspend fun aplicar(api: ApiService, token: String): List<Nota>

    data class Nueva(val texto: String) : CambioNota() {
        override suspend fun aplicar(api: ApiService, token: String) = api.crearNota(token, TextoNota(texto))
    }

    data class Editada(val id: String, val texto: String) : CambioNota() {
        override suspend fun aplicar(api: ApiService, token: String) = api.editarNota(token, id, TextoNota(texto))
    }

    data class Eliminada(val id: String) : CambioNota() {
        override suspend fun aplicar(api: ApiService, token: String) = api.borrarNota(token, id)
    }
}

class TurnoRepository(private val api: ApiService) {
    suspend fun consultar(token: String) = api.notas("Bearer $token")

    suspend fun guardar(token: String, cambio: CambioNota) = cambio.aplicar(api, "Bearer $token")
}
