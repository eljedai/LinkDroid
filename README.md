<p align="center">
  <img src="docs/banner.png" alt="LinkDroid" width="100%">
</p>

<p align="center">
  <b>ADB inalámbrico para Wear OS, VR y Android.</b><br>
  Administra tu reloj, visor o móvil desde el propio teléfono: apps, DPI, pantalla, sonidos y archivos.<br>
  Sin PC, sin cables y sin root.
</p>

<p align="center">
  <img alt="Android 9+" src="https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/Licencia-GPLv3-blue">
</p>

<p align="center">
  <a href="../../releases/latest">
    <img src="https://img.shields.io/badge/Descargar-APK-22D3EE?style=for-the-badge" alt="Descargar APK">
  </a>
</p>

## ¿Qué es LinkDroid?

LinkDroid es una app Android para administrar otro dispositivo Android por **ADB inalámbrico** desde el móvil. Descubre relojes, visores y teléfonos en la red WiFi, se empareja con ellos y permite gestionarlos sin encender un ordenador.

Todo el protocolo ADB lo implementa [Kadb](https://github.com/flyfishxu/Kadb) directamente contra `adbd`: no se ejecuta el binario `adb`, no hace falta root y no se necesita Shizuku.

## Capturas

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/scan.png" width="200"><br><sub><b>Scan</b><br>Descubrimiento y conexión manual</sub></td>
    <td align="center"><img src="docs/screenshots/device.png" width="200"><br><sub><b>Device</b><br>Batería y sistema</sub></td>
    <td align="center"><img src="docs/screenshots/apps.png" width="200"><br><sub><b>Apps</b><br>Instalar, desinstalar y ocultar</sub></td>
  </tr>
</table>

## Características

- **Scan**: descubrimiento automático por mDNS, lista en vivo y conexión siempre manual. Si el dispositivo lo pide, solo hay que introducir el código de emparejamiento.
- **Device**: batería (nivel, estado, temperatura, voltaje, salud, ciclos, capacidad y autonomía estimada) y sistema (Android, uptime, almacenamiento y RAM).
- **Apps**: instalar APK, desinstalar, buscar y **ocultar apps de sistema** que no se pueden desinstalar, con una vista de ocultas para reactivarlas.
- **Screen**: cambiar y restaurar el **DPI**, hacer capturas con visor y zoom, y grabar la pantalla entre 5 y 180 segundos.
- **Sonido**: enviar un MP3, OGG o WAV como tono de llamada o notificación, listar, eliminar y restaurar los sonidos del sistema.
- **Archivos**: explorar `/sdcard`, subir, descargar, crear carpetas, renombrar y eliminar.
- **Código manual** (avanzado y oculto): ejecutar comandos shell como usuario `shell`, con historial, timeout y salida limitada.
- Interfaz **glass** con desenfoque real, tema claro/oscuro y navegación flotante.

## Requisitos

- Móvil con **Android 9 (API 28)** o superior.
- El dispositivo que quieres administrar debe tener activada la **depuración inalámbrica**.
- Ambos en la **misma red WiFi**.
- No hace falta root.

## Instalación

Descarga el APK desde [Releases](../../releases/latest) e instálalo en el móvil. También puedes hacerlo por ADB:

```bash
adb install LinkDroid-1.0.0.apk
```

El APK de release está minificado con R8 y ocupa unos **10 MB**.

## Uso

1. Activa **Opciones de desarrollador → Depuración inalámbrica** en el reloj, visor o móvil que quieras gestionar.
2. Abre LinkDroid. El escaneo arranca solo.
3. Toca el dispositivo en la lista. Si aparece el diálogo de emparejamiento, introduce el código.
4. Muévete con la barra inferior: **Device · Apps · Screen · Sonido · Archivos**.
5. Para cambiar de dispositivo o desconectar, abre **⋮ → Scan**.

La conexión nunca es automática: la app no se conecta a un dispositivo que no hayas tocado.

## Código manual (avanzado)

Es una función oculta para quien necesite lanzar comandos concretos:

1. Abre **⋮ → Información**.
2. Toca **tres veces** sobre el texto de la versión.
3. Aparecerá **Código manual** en el menú ⋮.

Los comandos se ejecutan como usuario `shell` (no root), con un máximo de 20 segundos y 64 KB de salida. Hay historial de los últimos comandos y opción de desactivar la función.

> **Aviso:** ejecuta solo comandos que conozcas y entiendas. Un comando destructivo puede dejar el dispositivo inservible.

## Privacidad

- Sin telemetría, sin cuentas y sin servidores.
- Todo ocurre entre el móvil y el dispositivo de la red local.
- La clave ADB se guarda en el almacenamiento privado de la app.
- Permisos: dispositivos cercanos/WiFi para el descubrimiento mDNS, Internet para la conexión ADB y almacenamiento solo en Android 9 para guardar capturas.

## Cómo funciona

1. La app descubre los servicios `_adb-tls-connect` y `_adb-tls-pairing` con `NsdManager`.
2. Al tocar un dispositivo, Kadb abre la conexión ADB, negocia la autenticación y, si hace falta, empareja con el código.
3. Una sola conexión activa a la vez. Al cambiar de dispositivo se cierra la anterior.
4. Los comandos, archivos, capturas y grabaciones se ejecutan sobre esa conexión ADB.

## Compilar

Requisitos: JDK 17 o superior y Android SDK 36. El wrapper de Gradle ya está incluido.

```bash
./gradlew :app:assembleDebug
```

El APK de debug queda en `app/build/outputs/apk/debug/app-debug.apk`.

Para el release, crea un `keystore.properties` local (no se versiona):

```properties
storeFile=/ruta/a/tu-keystore.jks
storePassword=…
keyAlias=…
keyPassword=…
```

```bash
./gradlew :app:assembleRelease
```

El APK firmado queda en `app/build/outputs/apk/release/app-release.apk`.

## Estructura

| Archivo | Contenido |
|---|---|
| `MainActivity.kt` | UI Compose, navegación, paneles y diálogos |
| `AdbViewModel.kt` | Estado de la app y acciones |
| `AdbRepository.kt` | Kadb, shell, archivos, capturas y grabación |
| `AdbMdns.kt` | Descubrimiento mDNS con `NsdManager` |
| `DeviceStats.kt` | Parsers de batería, uptime, almacenamiento y RAM |
| `Models.kt` | Modelos de estado y pantallas |
| `Theme.kt` | Tema glass claro/oscuro |
| `DeviceStore.kt` / `HiddenStore.kt` | Persistencia de alias y apps ocultas |

Paquete: `com.eljedai.linkdroid`.

## Licencia

LinkDroid se distribuye bajo **GNU General Public License v3.0**. El texto completo está en [LICENSE](LICENSE).

Los avisos de los componentes de terceros están en [NOTICE](NOTICE).
