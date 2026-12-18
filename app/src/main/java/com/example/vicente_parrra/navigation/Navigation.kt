package com.example.vicente_parrra.navigation

import com.example.vicente_parrra.model.Usuario

enum class Screen(val route: String, val titulo: String, val permiso: String? = null) {
    Inicio("inicio", "Dashboard"),
    Pedidos("pedidos", "Pedidos", "pedidos"),
    Catalogo("catalogo", "Catálogo", "comercial"),
    Clientes("clientes", "Clientes", "comercial"),
    Ventas("ventas", "Ventas", "comercial"),
    Rutas("rutas", "Ruta GPS", "despacho"),
    Entregas("entregas", "Entregas", "despacho"),
    Turno("turno", "Room / Sync"),
    Notas("notas", "Notas"),
    Indicador("uf", "UF"),
    Perfil("perfil", "Perfil"),
    Usuarios("usuarios", "Usuarios", "usuarios"),
    NuevoPedido("nuevo_pedido", "Nuevo pedido", "crearPedido");

    fun disponible(usuario: Usuario): Boolean = permiso == null || usuario.puede(permiso)

    companion object {
        fun menu(usuario: Usuario): List<Screen> {
            val opciones = listOf(Pedidos, Catalogo, Entregas, Turno, Notas, Indicador)
            val centrales = opciones.filter { it.disponible(usuario) }.take(if (Rutas.disponible(usuario)) 2 else 3)
            return listOf(Inicio) + centrales + listOf(Rutas, Perfil).filter { it.disponible(usuario) }
        }
    }
}
