package com.example.vicente_parrra

import android.app.Application
import android.content.SharedPreferences
import com.example.vicente_parrra.local.DistribucionDao
import com.example.vicente_parrra.model.*
import com.example.vicente_parrra.navigation.Screen
import com.example.vicente_parrra.remote.*
import com.example.vicente_parrra.repository.*
import com.example.vicente_parrra.viewmodel.LoginViewModel
import com.example.vicente_parrra.viewmodel.OperacionViewModel
import io.mockk.*
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody
import org.junit.*
import org.junit.Assert.*
import retrofit2.HttpException
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class TurnoTest {
    private val app = mockk<Application>(relaxed = true)
    private val api = mockk<ApiService>()
    private val dao = mockk<DistribucionDao>(relaxed = true)
    private val uf = mockk<IndicadoresApi>()
    private val preferencias = mockk<SharedPreferences>(relaxed = true)
    private val permisos = listOf("pedidos", "comercial", "crearPedido", "despacho", "indicadores")
    private val usuario = Usuario("u1", "Ventas", "ventas@insertcode.test", Rol.VENDEDOR, true, permisos)
    private val sesion = Sesion(usuario, "token")
    private val operacion = Operacion(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), null)
    private val datos = DistribucionRepository(dao, api)
    private val turno = TurnoRepository(api)
    private val login by lazy { LoginViewModel(app, AuthRepository(api), preferencias) }
    private val modelo by lazy { OperacionViewModel(app, datos, turno, uf) }

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { preferencias.getString(any(), any()) } returns null
        coEvery { dao.consultar(any()) } returns null
        coEvery { api.consultar("Bearer token") } returns operacion
        coEvery { api.rutasDisponibles(any()) } returns listOf(RutaDisponible("R1", "Alameda"))
    }

    @After
    fun cerrar() = Dispatchers.resetMain()

    @Test
    fun cincoDestinosDistintosSegunPermisos() {
        val grupos = listOf(permisos, permisos + "usuarios", permisos - "crearPedido", listOf("despacho"), emptyList())
        for (grupo in grupos) {
            val cuenta = usuario.copy(permisos = grupo)
            val menu = Screen.menu(cuenta)
            assertEquals(5, menu.distinct().size)
            assertTrue(menu.all { it.disponible(cuenta) })
            assertEquals(Screen.Perfil, menu.last())
        }
        assertEquals(listOf(Screen.Inicio, Screen.Pedidos, Screen.Catalogo, Screen.Rutas, Screen.Perfil), Screen.menu(usuario))
    }

    @Test
    fun revisaCamposYDependencias() {
        assertNotNull(Validaciones.nombre("  a"))
        assertNotNull(Validaciones.correo("prueba"))
        assertNotNull(Validaciones.clave("1234"))
        assertNotNull(Validaciones.nota(" "))
        assertNull(Validaciones.nota("Entrega en recepción"))
        assertNotNull(Validaciones.permisos(listOf("crearPedido")))
        assertNotNull(Validaciones.permisos(listOf("actualizarEntrega")))
        assertNull(Validaciones.permisos(permisos))
        assertNotNull(Validaciones.producto("", "1", emptyList()))
        assertNotNull(Validaciones.producto("P", "100", emptyList()))
        assertNotNull(Validaciones.producto("P", "2", listOf("P")))
        assertNull(Validaciones.producto("P", "2", emptyList()))
        assertNotNull(Validaciones.pedido("", "", "", emptyList()))
        assertNotNull(Validaciones.pedido("C", "", "", emptyList()))
        assertNotNull(Validaciones.pedido("C", "R", "", emptyList()))
        assertNotNull(Validaciones.pedido("C", "R", "2026-12-18", emptyList()))
        assertNull(Validaciones.pedido("C", "R", "2026-12-18", listOf(CantidadPedido("P", 1))))
    }

    @Test
    fun registraEditaYRecuperaCuenta() = runTest {
        coEvery { api.salud() } returns SaludApi("ok")
        login.comprobarConexion()
        assertTrue(login.estado.value.disponible == true)
        login.iniciarSesion()
        assertNotNull(login.estado.value.errores.email)
        login.cambiarModo()
        login.onNombreChange(usuario.nombre)
        login.onEmailChange(usuario.correo)
        login.onPasswordChange("clavePrueba")
        login.recordarCorreo(true)
        coEvery { api.registrar(any()) } returns sesion
        login.iniciarSesion()
        assertEquals(sesion, login.estado.value.sesion)
        login.editarPerfil("")
        assertNotNull(login.estado.value.errores.general)
        coEvery { api.perfil(any(), Perfil("Juan")) } returns usuario.copy(nombre = "Juan")
        login.editarPerfil("Juan")
        assertEquals("Juan", login.estado.value.sesion?.usuario?.nombre)
        val codigo = "0123456789ABCDEF"
        coEvery { api.codigo(any(), any()) } returns Codigo(codigo)
        login.generarCodigo()
        assertEquals(codigo, login.estado.value.sesion?.codigo)
        login.ocultarCodigo()
        assertNull(login.estado.value.sesion?.codigo)
        val acceso = LoginViewModel(app, AuthRepository(api), preferencias)
        acceso.recuperar()
        acceso.onEmailChange(usuario.correo)
        acceso.onPasswordChange("claveNueva")
        assertFalse(acceso.validarFormulario())
        acceso.codigo(codigo)
        coEvery { api.recuperar(Recuperacion(usuario.correo, codigo, "claveNueva")) } returns mapOf("actualizada" to true)
        acceso.iniciarSesion()
        assertFalse(acceso.estado.value.recuperando)
        acceso.onPasswordChange("claveNueva")
        coEvery { api.autenticar(any()) } returns sesion
        acceso.iniciarSesion()
        assertEquals(sesion, acceso.estado.value.sesion)
    }

    @Test
    fun ingresoGoogleYErrorDeConexion() = runTest {
        coEvery { api.salud() } throws IOException()
        login.comprobarConexion()
        assertEquals(false, login.estado.value.disponible)
        val desafio = DesafioGoogle("demo", "nonce", null)
        coEvery { api.desafioGoogle() } returns desafio
        coEvery { api.ingresarGoogle(any()) } returns sesion
        login.iniciarGoogle({ assertEquals(desafio, it) }) { _, _ -> error("Se esperaba la demo") }
        login.ingresarGoogleDemo(desafio, "demo")
        assertEquals(sesion, login.estado.value.sesion)
        coEvery { api.desafioGoogle() } returns DesafioGoogle("oauth", "nonce", "cliente")
        login.iniciarGoogle({ fail() }) { cliente, nonce -> "$cliente-$nonce" }
        coVerify { api.ingresarGoogle(CredencialGoogle("nonce", token = "cliente-nonce")) }
    }

    @Test
    fun sincronizaYModificaNotas() {
        modelo.conectar(sesion)
        assertEquals(operacion, modelo.estado.value.operacion)
        val primera = Nota("n", "Preparar despacho")
        val ultima = primera.copy(texto = "Despacho listo")
        coEvery { api.notas(any()) } returns emptyList()
        coEvery { api.crearNota("Bearer token", TextoNota(primera.texto)) } returns listOf(primera)
        coEvery { api.editarNota(any(), "n", TextoNota(ultima.texto)) } returns listOf(ultima)
        coEvery { api.borrarNota(any(), "n") } returns emptyList()
        modelo.notas()
        modelo.guardarNota(CambioNota.Nueva(primera.texto))
        assertEquals(primera, modelo.estado.value.notas?.single())
        modelo.guardarNota(CambioNota.Editada("n", ultima.texto))
        assertEquals(ultima, modelo.estado.value.notas?.single())
        modelo.guardarNota(CambioNota.Eliminada("n"))
        assertTrue(modelo.estado.value.notas?.isEmpty() == true)
        modelo.borrarCopia()
        assertNull(modelo.estado.value.actualizada)
        modelo.conectar(sesion)
        assertNotNull(modelo.estado.value.actualizada)
        coEvery { uf.uf() } returns IndicadorUf(listOf(Cotizacion("2026-12-18", 40000.0)))
        modelo.consultarUf()
        assertEquals(40000.0, modelo.estado.value.uf?.valor)
        coEvery { uf.uf() } throws IOException()
        modelo.consultarUf()
        assertNull(modelo.estado.value.uf)
        assertEquals(operacion, modelo.estado.value.operacion)
        modelo.conectar(null)
        assertNull(modelo.estado.value.operacion)
    }

    @Test
    fun registraPedidoYAvanzaEntrega() {
        modelo.conectar(sesion)
        val nuevo = NuevoPedido("id", "C", "R", "2026-12-18", Prioridad.ALTA, listOf(CantidadPedido("P", 1)))
        val pedido = Pedido("p1", "C", "Tienda", nuevo.fecha, nuevo.prioridad, EstadoPedido.PENDIENTE, 2000, emptyList())
        coEvery { api.crearPedido(any(), nuevo) } returns pedido
        modelo.crearPedido(nuevo)
        assertEquals("p1", modelo.estado.value.pedidoGuardado)
        modelo.limpiarFormulario()
        assertNull(modelo.estado.value.pedidoGuardado)
        val entrega = Entrega("e", "p1", "R", 1, "Tienda", "Local", "16", EstadoPedido.PENDIENTE, 0.0, 0.0)
        coEvery { api.actualizarEntrega(any(), "e", any()) } returns entrega.copy(estado = EstadoPedido.EN_RUTA)
        modelo.cambiarEntrega(entrega)
        modelo.cambiarEntrega(entrega.copy(estado = EstadoPedido.ENTREGADO))
        coVerify(exactly = 1) { api.actualizarEntrega(any(), "e", CambioEntrega(EstadoPedido.EN_RUTA)) }
    }

    @Test
    fun administraYDetectaSesionVencida() {
        val admin = sesion.copy(usuario = usuario.copy(rol = Rol.ADMIN, permisos = listOf("usuarios")))
        coEvery { api.usuarios(any()) } returns Administracion(emptyList(), emptyMap())
        modelo.conectar(admin)
        val cambios = CambiosUsuario(usuario.nombre, usuario.correo, usuario.rol, true, null, permisos)
        coEvery { api.crearUsuario(any(), cambios) } returns usuario
        coEvery { api.editarUsuario(any(), usuario.id, cambios) } returns usuario
        modelo.guardarUsuario(null, cambios)
        modelo.guardarUsuario(usuario.id, cambios)
        assertEquals(listOf(usuario), modelo.estado.value.usuarios)
        coEvery { api.consultar(any()) } throws IOException()
        modelo.actualizar()
        assertTrue(modelo.estado.value.sinConexion)
        coEvery { api.consultar(any()) } throws HttpException(Response.error<Unit>(401, ResponseBody.create(null, "{}")))
        modelo.actualizar()
        assertTrue(modelo.estado.value.sesionVencida)
        coVerify { dao.borrar(any()) }
    }
}
