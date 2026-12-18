# InsertCode · Ventas y distribución móvil

DSY1105-004D · Evaluación 4 · Android 7.0 o superior

[Descargar APK firmado](https://github.com/Jp-1607/EV2_ModoGuardian_Login/raw/refs/heads/evaluacion-4/entrega/InsertCode-EV4.apk) · [Cuentas de prueba](ACCESOS-DE-PRUEBA.txt) · [Historial de cambios](https://github.com/Jp-1607/EV2_ModoGuardian_Login/commits/evaluacion-4/)

## Probar la aplicación

1. Instala `entrega/InsertCode-EV4.apk` y abre InsertCode con acceso a Internet. La aplicación consulta la API automáticamente.
2. Entra con `vendedor@insertcode.test` y la clave de demostración de [ACCESOS-DE-PRUEBA.txt](ACCESOS-DE-PRUEBA.txt).
3. Abre Catálogo, pulsa Cotizar y elige cliente, ruta, fecha, prioridad y cantidad. Registra el pedido y revísalo en Pedidos.
4. Cierra sesión y entra con el perfil de reparto. En Entregas se inicia el despacho y se confirma la recepción. Vuelve a consultar los indicadores con el vendedor o supervisor.
5. En Perfil puedes cambiar el nombre y tomar o quitar una foto local. En Room / Sync puedes actualizar o borrar la copia del dispositivo y acceder a las notas del turno.

| Perfil | Cinco accesos | Funciones del perfil |
| --- | --- | --- |
| Vendedor | Dashboard, Pedidos, Catálogo, Ruta GPS, Perfil | Cotizar y registrar pedidos, consultar clientes, ventas y entregas |
| Supervisor | Dashboard, Pedidos, Catálogo, Ruta GPS, Perfil | Revisar metas, ventas, pedidos y despachos |
| Administrador | Dashboard, Pedidos, Catálogo, Ruta GPS, Perfil | Consultar la operación y administrar cuentas y permisos desde el panel |
| Repartidor | Dashboard, Entregas, Room / Sync, Ruta GPS, Perfil | Consultar paradas y actualizar entregas asignadas |

La barra se adapta a los permisos personalizados. Las acciones rápidas también dan acceso a las notas y a la conversión de pesos a UF. Las ubicaciones de entrega son simuladas. La distancia en línea recta usa la ubicación del teléfono cuando el usuario la autoriza.

### Cuentas

Crea una cuenta ficticia con dominio `@insertcode.test` y guarda el código de recuperación de un solo uso. Para cambiar la contraseña, pulsa **¿Olvidaste tu contraseña?**. Desde Perfil puedes renovar el código de una cuenta registrada con correo.

El acceso con Google funciona en modo demostración. Elige **Crear cuenta → Registrarse con Google** y usa la cuenta ficticia o el selector de cuentas de Android. Para iniciar sesión después, elige la misma cuenta en el mismo dispositivo. El selector genera un identificador local para la prueba. La API publicada trabaja con datos ficticios.

## Código y almacenamiento

- [Aplicación Android](app/src/main/java/com/example/vicente_parrra) en Kotlin y Jetpack Compose. Los ViewModels exponen el estado de cada flujo y los repositorios acceden a Retrofit y Room.
- [API de operación](api/alojada.mjs), [reglas de distribución](api/operacion.mjs) y [servicio de notas](api/notas.mjs). Los módulos comparten el despliegue HTTPS y el almacenamiento de objetos R2. La operación se conserva como un documento con control de versión y las notas se almacenan por separado para cada usuario. La semilla inicial está en [semilla.json](api/semilla.json).
- Room guarda una copia de la última operación por usuario, rol y permisos en `insertcode.db`. Al perder la conexión durante la sesión, la consulta se mantiene y los cambios necesitan conexión. Borrar la copia local conserva los datos del servidor.

### API propia

Base HTTPS en [InsertCode](https://insertcode-ventas-dsy1105-004d.proudgnat21.chatgpt.site/). Las peticiones autenticadas envían la cabecera `X-InsertCode-Sesion` con el esquema Bearer.

| Área | Endpoints |
| --- | --- |
| Conexión y sesión | `GET /salud`, `POST /sesiones`, `DELETE /sesiones/actual` |
| Registro y recuperación | `POST /registro`, `POST /recuperacion`, `POST /perfil/codigo` |
| Google | `GET /google/desafio`, `POST /registro/google`, `POST /sesiones/google` |
| Perfil | `GET /perfil`, `PUT /perfil` |
| Operación | `GET /operacion`, `GET /rutas-disponibles`, `POST /pedidos`, `PATCH /entregas/{id}/estado` |
| Cuentas | `GET /usuarios`, `POST /usuarios`, `PUT /usuarios/{id}` |
| Notas | `GET /notas`, `POST /notas`, `PUT /notas/{id}`, `DELETE /notas/{id}` |

El catálogo consulta el valor de la UF con un cliente Retrofit independiente mediante [GET https://mindicador.cl/api/uf](https://mindicador.cl/api/uf). Si el indicador tarda o falla, se puede cotizar en pesos.

## Compilar y probar

Abre la raíz en Android Studio con JDK 17 y Android SDK 35. Sincroniza Gradle 8.13 y ejecuta el módulo app. En Windows se usa `gradlew.bat` en lugar de `./gradlew` para las tareas de desarrollo.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
node --test api/alojada.test.mjs api/servidor.test.mjs
```

La segunda línea requiere un dispositivo o emulador. Para las pruebas del servidor se utilizó Node.js 24. La versión instalada usa directamente el servicio alojado.

### Cobertura de lógica

JaCoCo 0.8.13 registró 416 de 483 líneas en los paquetes model, repository, viewmodel y navigation durante las 14 pruebas JVM. Para repetir la medición usa el agente runtime y la CLI del mismo número de versión, con sus rutas en JACOCO_AGENT y JACOCO_CLI.

```sh
./gradlew :app:testDebugUnitTest --rerun-tasks -PagenteCobertura="$JACOCO_AGENT"
base=app/build/tmp/kotlin-classes/debug/com/example/vicente_parrra
java -jar "$JACOCO_CLI" report app/build/cobertura.exec --classfiles "$base/model" --classfiles "$base/repository" --classfiles "$base/navigation" --classfiles "$base/viewmodel" --html app/build/reports/cobertura
```

### Firma

El APK de distribución usa el paquete `com.example.vicente_parrra.ev4` y el alias `insertcode-ev4`. El almacén cifrado está en `firma/insertcode-ev4.jks` dentro del ZIP de entrega. Para volver a firmar, coloca el archivo en esa ruta y configura la variable de entorno privada `INSERTCODE_FIRMA` antes de ejecutar `./gradlew :app:assembleRelease`. La configuración está en [app/build.gradle.kts](app/build.gradle.kts).

SHA-256 del APK firmado

```text
58be2fe0968cb77761cfa6327beca99bf1506d22397632a5a7e84797608cfc5e
```

## Participación registrada en GitHub

Autores que aparecen en el historial acumulado hasta la Evaluación 3. Las cuentas identifican aportes al repositorio y pueden corresponder a distintas configuraciones de una misma persona.

| Cuenta | Commits previos | Ejemplo de aporte |
| --- | ---: | --- |
| Jp-1607 | 21 | [Actualización de perfil](https://github.com/Jp-1607/EV2_ModoGuardian_Login/commit/7365dee) |
| Jp-In6 | 2 | [Configuración de Gradle](https://github.com/Jp-1607/EV2_ModoGuardian_Login/commit/74749dd) |
| stevendirtxdd | 2 | [Resolución de conflictos](https://github.com/Jp-1607/EV2_ModoGuardian_Login/commit/219934b) |
| Vichonwos | 1 | [Corrección de duplicación de código](https://github.com/Jp-1607/EV2_ModoGuardian_Login/commit/9a5b8c4) |
