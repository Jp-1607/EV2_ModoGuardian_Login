# InsertCode Ventas y Distribución

MVP para Android de la Evaluación 3 de DSY1105-004D. Un vendedor registra un pedido, un repartidor actualiza la entrega y un supervisor consulta el efecto en las ventas y los indicadores. La API compartida conserva los cambios entre dispositivos.

## Probar en el celular

1. Extrae el ZIP, instala **InsertCode-Evaluacion-3.apk** en un teléfono Android 7.0 o superior y abre **InsertCode · Ventas y Distribución** con Wi-Fi o datos móviles.
2. Espera el mensaje **API de prueba conectada**. La aplicación consulta el servicio al abrir la pantalla de acceso. Si vuelves a la app con una sesión abierta, actualiza los datos de ese perfil.
3. Ingresa con una de las siguientes cuentas. La contraseña de las cuatro es **InsertCode2026!**. El archivo **ACCESOS-DE-PRUEBA.txt** también contiene estos datos.

| Perfil | Correo de prueba | Qué comprobar |
| --- | --- | --- |
| Vendedor | vendedor@insertcode.test | Consulta clientes y catálogo. Crea un pedido con fecha, prioridad y cantidades. Anota su número. |
| Repartidor | repartidor@insertcode.test | Busca el pedido en la ruta asignada. Inicia el despacho y confirma su entrega. |
| Supervisor | supervisor@insertcode.test | Actualiza el panel y revisa el pedido entregado y las ventas. |
| Administrador | admin@insertcode.test | Registra una cuenta ficticia y edita sus permisos. Los cuatro accesos base se conservan para futuras evaluaciones. |

Con la operación ya cargada, corta internet y pulsa **Actualizar**. La app permite consultar la copia de Room correspondiente al usuario y sus permisos. Restablece internet y pulsa **Actualizar** para ver los cambios del servidor. La sesión necesita internet para abrirse y los cambios de pedidos y entregas requieren conexión.

## Registro y Google

**Ingresar** muestra las validaciones incluso con los campos vacíos. Desde **Crear cuenta** puedes dar de alta un vendedor ficticio con nombre, correo terminado en **@insertcode.test** y contraseña de 8 a 64 caracteres.

Para probar Google, pulsa **Crear cuenta → Registrarse con Google**. Elige **Usar cuenta ficticia** o **Elegir cuenta del dispositivo** en un Android con una cuenta de Google guardada. Cierra sesión desde **Perfil**, pulsa **Ingresar con Google** y elige la misma cuenta en esa instalación. La demostración usa un identificador por instalación. El correo personal permanece en el dispositivo. Este flujo simula la identidad y la API le asigna el rol Vendedor. OAuth con validación por Google queda fuera de la demostración publicada.

## Abrir el código

Abre el proyecto de la rama **evaluacion-3** en Android Studio con JDK 17 y SDK 35. Sincroniza Gradle y ejecuta **app**. Debug y release usan la misma API HTTPS. El servicio de salud devuelve un objeto JSON con el estado del almacenamiento.

[Estado de la API](https://insertcode-ventas-dsy1105-004d.proudgnat21.chatgpt.site/salud)

## Arquitectura y pruebas

Kotlin y Jetpack Compose forman la interfaz. Los ViewModels mantienen el estado y los repositorios coordinan Retrofit y Room. El servidor verifica el rol y los permisos antes de guardar. El identificador de operación permite reintentar el mismo pedido sin duplicarlo.

La implementación publicada está en **api/alojada.mjs**, comparte las reglas de pedidos, entregas y usuarios de **api/operacion.mjs** e inicializa el almacenamiento de prueba con **api/semilla.json**. La escritura condicional en R2 evita reemplazar los cambios de otra sesión. La variante Node en **api/servidor.mjs** se conserva para pruebas de desarrollo.

Desde la raíz del proyecto:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
node --test api/*.test.mjs
```

Las pruebas instrumentadas requieren un emulador o teléfono. En Windows usa **gradlew.bat** para los comandos de desarrollo. Para instalar la entrega basta el APK.
