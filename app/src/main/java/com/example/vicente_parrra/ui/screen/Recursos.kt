package com.example.vicente_parrra.ui.screen

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.vicente_parrra.model.Entrega
import com.example.vicente_parrra.ui.components.Accion
import com.example.vicente_parrra.ui.theme.*
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun FotoPerfil(id: String, iniciales: String) {
    val contexto = LocalContext.current
    val archivo = remember(id) { File(contexto.filesDir, "foto-${id.filter(Char::isLetterOrDigit)}.jpg") }
    var foto by remember(id) { mutableStateOf<Bitmap?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    val alcance = rememberCoroutineScope()
    LaunchedEffect(archivo) {
        foto = withContext(Dispatchers.IO) { if (archivo.exists()) BitmapFactory.decodeFile(archivo.path) else null }
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { imagen ->
        if (imagen != null) alcance.launch {
            try {
                withContext(Dispatchers.IO) {
                    val temporal = File.createTempFile("foto", ".jpg", contexto.filesDir)
                    try {
                        val guardada = temporal.outputStream().use { imagen.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                        if (!guardada || !temporal.renameTo(archivo)) throw IOException()
                    } finally {
                        temporal.delete()
                    }
                }
                foto = imagen
                aviso = null
            } catch (_: IOException) {
                aviso = "No se pudo guardar la foto."
            }
        }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = AzulPrimario, modifier = Modifier.size(76.dp)) {
            val actual = foto
            if (actual == null) {
                Box(contentAlignment = Alignment.Center) { Text(iniciales, color = TextoPrincipal, style = MaterialTheme.typography.titleLarge) }
            } else {
                Image(actual.asImageBitmap(), "Foto de perfil", Modifier.clip(CircleShape), contentScale = ContentScale.Crop)
            }
        }
        TextButton(onClick = {
            try {
                camara.launch(null)
            } catch (_: ActivityNotFoundException) {
                aviso = "No hay una cámara disponible."
            } catch (_: SecurityException) {
                aviso = "El dispositivo restringe la cámara."
            }
        }) { Text("Tomar foto") }
        if (foto != null) TextButton(onClick = {
            if (archivo.delete() || !archivo.exists()) foto = null else aviso = "No se pudo eliminar la foto."
        }) { Text("Quitar foto") }
        Text(aviso ?: "La foto se guarda solo en este dispositivo.", style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
    }
}

@Composable
internal fun DistanciaEntrega(parada: Entrega) {
    val contexto = LocalContext.current
    val gestor = contexto.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    var mensaje by remember(parada.id) { mutableStateOf<String?>(null) }
    var solicitud by remember { mutableStateOf<CancellationSignal?>(null) }
    DisposableEffect(parada.id) { onDispose { solicitud?.cancel(); solicitud = null } }
    val precisa = Manifest.permission.ACCESS_FINE_LOCATION
    val aproximada = Manifest.permission.ACCESS_COARSE_LOCATION
    fun permitido(permiso: String) = ContextCompat.checkSelfPermission(contexto, permiso) == PackageManager.PERMISSION_GRANTED
    fun medir() {
        if (!permitido(aproximada) && !permitido(precisa)) {
            mensaje = "Permite la ubicación para calcular la distancia."
            return
        }
        try {
            val proveedores = gestor.getProviders(true)
            val proveedor = when {
                permitido(precisa) && LocationManager.GPS_PROVIDER in proveedores -> LocationManager.GPS_PROVIDER
                LocationManager.NETWORK_PROVIDER in proveedores -> LocationManager.NETWORK_PROVIDER
                else -> {
                    mensaje = "Activa la ubicación del teléfono o permite la ubicación precisa."
                    return
                }
            }
            val actual = CancellationSignal()
            solicitud = actual
            LocationManagerCompat.getCurrentLocation(gestor, proveedor, actual, ContextCompat.getMainExecutor(contexto)) { ubicacion ->
                solicitud = null
                mensaje = if (ubicacion == null) "Sin señal. Vuelve a intentarlo al aire libre." else {
                    val metros = FloatArray(1)
                    Location.distanceBetween(ubicacion.latitude, ubicacion.longitude, parada.latitud, parada.longitud, metros)
                    String.format(Locale.forLanguageTag("es-CL"), "%.2f km en línea recta hasta %s", metros[0] / 1000, parada.cliente)
                }
            }
        } catch (_: SecurityException) {
            solicitud = null
            mensaje = "Revisa los permisos de ubicación."
        }
    }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { medir() }
    Accion(if (solicitud == null) "Distancia a la próxima parada" else "Buscando ubicación…", {
        if (permitido(aproximada) || permitido(precisa)) medir() else permiso.launch(arrayOf(precisa, aproximada))
    }, Modifier.fillMaxWidth(), solicitud == null, secundaria = true)
    mensaje?.let { Text(it, color = AzulBrillante) }
}
