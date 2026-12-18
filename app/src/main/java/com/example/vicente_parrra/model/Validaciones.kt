package com.example.vicente_parrra.model

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale

object Validaciones {
    fun nota(valor: String) = if (valor.trim().length in 3..240) null else "Escribe entre 3 y 240 caracteres."

    private val correo = Regex("[a-z0-9._+-]{1,60}@insertcode\\.test", RegexOption.IGNORE_CASE)
    fun nombre(valor: String) = if (valor.trim().length in 3..80) null else "Ingresa un nombre ficticio de 3 a 80 caracteres."
    fun correo(valor: String) = when {
        valor.isBlank() -> "Ingresa tu correo."
        !correo.matches(valor.trim()) -> "Usa un correo ficticio @insertcode.test."
        else -> null
    }

    fun clave(valor: String) = when {
        valor.isEmpty() -> "Ingresa tu contraseña."
        valor.length !in 8..64 -> "Usa entre 8 y 64 caracteres."
        else -> null
    }

    fun fechaValida(fecha: String): Boolean {
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(fecha)) return false
        val formato = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }
        val posicion = ParsePosition(0)
        return formato.parse(fecha, posicion) != null && posicion.index == fecha.length
    }

    fun permisos(lista: List<String>) = when {
        "crearPedido" in lista && !lista.containsAll(listOf("comercial", "pedidos")) ->
            "Para registrar pedidos, habilita el acceso comercial y la consulta de pedidos."
        "actualizarEntrega" in lista && "despacho" !in lista ->
            "Para actualizar entregas, habilita la consulta de rutas y entregas."
        else -> null
    }

    fun producto(id: String, cantidad: String, agregados: List<String>) = when {
        id.isBlank() -> "Selecciona un producto."
        cantidad.toIntOrNull() !in 1..99 -> "Ingresa una cantidad de 1 a 99."
        id in agregados -> "El producto ya está en el pedido."
        else -> null
    }

    fun pedido(cliente: String, ruta: String, fecha: String, items: List<CantidadPedido>) = when {
        cliente.isBlank() -> "Selecciona un cliente."
        ruta.isBlank() -> "Selecciona una ruta."
        !fechaValida(fecha) -> "Ingresa una fecha válida en formato AAAA-MM-DD."
        items.isEmpty() -> "Agrega al menos un producto."
        else -> null
    }
}
