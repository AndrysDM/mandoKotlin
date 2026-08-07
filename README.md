# Mando Kotlin

**Usa tu movil como mando de Xbox 360 en PC.**

Reimplementacion en Kotlin del proyecto [Mando](https://github.com/AndrysDM/Mando) (servidor Python + app React Native). Consta de un servidor JVM para Windows que inyecta un gamepad virtual Xbox 360 via el driver [ViGEmBus](https://github.com/nefarius/ViGEmBus), y una app Android nativa (Jetpack Compose) que envia el estado del mando por WebSocket.

---

## Caracteristicas

- Gamepad virtual Xbox 360 completo (sticks analogicos, triggers, bumpers, D-pad, botones A/B/X/Y/Start/Back/Guide)
- Auto-descubrimiento via broadcast UDP (sin configurar IP manualmente)
- Protocolo binario de 12 bytes (baja latencia) o JSON
- Multi-touch completo (hasta 4 dedos simultaneos)
- Configuracion por stick: dead zone, sensibilidad, invertir Y
- Vibracion (si el juego la soporta)
- PIN opcional para conexion segura
- Compatible con cualquier juego que soporte mando XInput

---

## Instalacion rapida (sin compilar)

### Requisitos

| Componente | Requisito |
|------------|-----------|
| **PC** | Windows 10/11 (64-bit) |
| **Movil** | Android 8.0 (API 26) o superior |
| **Red** | Ambos en la misma WiFi |

### Paso 1: Descargar los archivos

| Archivo | Tamano | Enlace |
|---------|--------|--------|
| `mando-server-v1.0.0.zip` | ~60 MB | [GitHub Releases](https://github.com/AndrysDM/mandoKotlin/releases/download/v1.0.0/mando-server-v1.0.0.zip) |
| `app-release.apk` | ~8 MB | [GitHub Releases](https://github.com/AndrysDM/mandoKotlin/releases/download/v1.0.0/app-release.apk) |

> El zip incluye el servidor, JRE 17 portable, y el driver ViGEmBus. No necesitas nada mas instalado.

### Paso 2: Instalar el servidor en PC

1. Descomprime `mando-server-v1.0.0.zip` en cualquier carpeta
2. Haz doble clic en `start-server.bat`
3. El script detectara automaticamente si ViGEmBus esta instalado:
   - **Si no esta instalado**: lo instala en silencio (requiere permisos de administrador)
   - **Si ya esta instalado**: lo omite
4. El servidor arranca y muestra `Server started on ws://0.0.0.0:8080/gamepad`

```
mando-server/
├── mando-server.jar       # Servidor (15.6 MB)
├── config.json            # Configuracion
├── start-server.bat       # Script de inicio
├── ViGEmBusSetup.exe      # Driver ViGEmBus (6 MB)
└── jre/                   # JRE 17 portable (42 MB)
```

### Paso 3: Instalar la app en el movil

1. Transfiere `app-release.apk` al movil (WiFi, USB, Bluetooth, etc.)
2. Al abrirlo, Android pedira permiso para instalar desde fuentes desconocidas
3. Activa esa opcion y continua con la instalacion
4. Abre la app "Mando"

### Paso 4: Conectar

1. En la PC, verifica que el servidor este corriendo (ventana con `Server started`)
2. En el movil, abre la app Mando
3. Toca **"Auto-discover"** o escribe la IP de tu PC manualmente
4. Aparecera un gamepad virtual en pantalla
5. Toca los botones y verifica en la PC que el gamepad Xbox 360 responde

---

## Configuracion del servidor

El archivo `config.json` permite ajustar el comportamiento del servidor:

| Clave | Descripcion | Por defecto |
|-------|-------------|-------------|
| `host` | IP de escucha del WebSocket | `"0.0.0.0"` |
| `port` | Puerto del WebSocket | `8080` |
| `discovery_port` | Puerto UDP para auto-descubrimiento | `45678` |
| `discovery_enabled` | Activa respuesta de deteccion UDP | `true` |
| `ping_interval` | Intervalo de ping WebSocket (segundos) | `2.0` |
| `auth_enabled` | Requiere PIN para conectar | `false` |
| `pin_code` | PIN de conexion (si `auth_enabled` es true) | `""` |
| `max_clients` | Maximo de clientes simultaneos | `1` |

### Variables de entorno

Todas las claves se pueden sobrescribir con variables de entorno:

```bash
export MANDO_PORT=9090
export MANDO_PIN=1234
export MANDO_DISCOVERY=true
```

---

## Compilar desde codigo fuente

### Estructura del proyecto

```
mandoKotlin/
├── server/                 # Servidor Kotlin/JVM
│   └── src/main/kotlin/
│       └── com/mando/server/
│           ├── Main.kt
│           ├── config/         # Lectura de config.json + env vars
│           ├── auth/           # Autenticacion SHA-256
│           ├── discovery/      # Servidor UDP de auto-descubrimiento
│           ├── gamepad/        # Binding JNA a ViGEmClient.dll
│           └── websocket/      # Servidor WebSocket Ktor
├── app/                    # App Android (Jetpack Compose)
│   └── src/main/kotlin/
│       └── com/mando/app/
│           ├── MainActivity.kt
│           ├── data/           # WebSocketClient, Protocol, Settings
│           ├── net/            # WebSocket y Discovery UDP
│           └── ui/             # GamepadLayout, ConnectionScreen, SettingsScreen
├── build.gradle.kts        # Build root (AGP, Kotlin, Shadow)
├── settings.gradle.kts     # Modulos :server y :app
└── gradle.properties
```

### Servidor

```bash
# Compilar
./gradlew :server:build

# Ejecutar con config por defecto
./gradlew :server:run

# Ejecutar con config personalizada
./gradlew :server:run --args="ruta/a/config.json"

# Generar fat JAR (mando-server.jar)
./gradlew :server:shadowJar
```

El fat JAR queda en `server/build/libs/mando-server.jar`.

**Dependencias del servidor:**
- Ktor 3.1.2 (WebSocket + Netty)
- JNA 5.16 (binding a ViGEmClient.dll)
- kotlinx-serialization 1.8.1
- kotlinx-coroutines 1.10.2

### App Android

```bash
# APK debug (necesita USB debugging)
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk

# APK release (firmado, instalable en cualquier movil)
./gradlew :app:assembleRelease
adb install app/build/outputs/apk/release/app-release.apk
```

**Dependencias de la app:**
- Jetpack Compose (BOM 2025.05.00)
- OkHttp 4.12.0 (WebSocket)
- DataStore Preferences (configuracion local)
- kotlinx-serialization 1.8.1

---

## Protocolo de comunicacion

El cliente envia el estado completo del mando a cada tick (por defecto 60 Hz).

### Binario (12 bytes, little-endian)

| Bytes | Contenido | Rango |
|-------|-----------|-------|
| 0-1 | Bitmask de botones (13 botones) | 0x0000 - 0x1FFF |
| 2-3 | Left stick X | -32767 .. 32767 |
| 4-5 | Left stick Y | -32767 .. 32767 |
| 6-7 | Right stick X | -32767 .. 32767 |
| 8-9 | Right stick Y | -32767 .. 32767 |
| 10 | Left trigger | 0 - 255 |
| 11 | Right trigger | 0 - 255 |

### JSON

```json
{
  "buttons": { "a": true, "b": false, "x": false, "y": false },
  "leftStick": { "x": 0.0, "y": 0.5 },
  "rightStick": { "x": -0.3, "y": 0.0 },
  "lt": 0.0,
  "rt": 128
}
```

### Ping

- Cliente envia: `0x01`
- Servidor responde: `0x02`
- La app calcula la latencia en ms restando el timestamp

---

## Puertos utilizados

| Puerto | Protocolo | Uso |
|--------|-----------|-----|
| 8080 | TCP (WebSocket) | Conexion principal app-servidor |
| 45678 | UDP | Auto-descubrimiento (broadcast) |

---

## Troubleshooting

### "ViGEmBus not installed"
- Ejecuta `ViGEmBusSetup.exe` como administrador desde la carpeta del servidor
- Reinicia el servidor despues de instalar

### La app no encuentra el servidor
- Verifica que PC y movil esten en la misma red WiFi
- Desactiva el firewall temporalmente o agrega una excepcion para el puerto 8080
- Prueba conexion manual escribiendo la IP de la PC (usa `ipconfig` en la PC)

### El gamepad virtual no aparece en juegos
- Verifica en el Administrador de dispositivos -> System devices -> "Nefarius Virtual Gamepad Emulation Bus"
- Algunos juegos necesitan reiniciarse para detectar el gamepad
- Asegurate de que solo haya un gamepad virtual activo (`max_clients = 1`)

### La app se desconecta instantaneamente
- Verifica que el servidor este corriendo
- Revisa que no haya otro proceso usando el puerto 8080
- El timeout de conexion es de 10 segundos por defecto

### Error "Server full"
- El servidor solo acepta 1 conexion simultanea (`max_clients = 1`)
- Cierra cualquier otra instancia del servidor o conexion activa

---

## Arquitectura

```
┌─────────────┐      WebSocket (12 bytes)      ┌─────────────────┐
│  App Android │  ◄──────────────────────────►  │  Server Kotlin   │
│  (OkHttp)    │         UDP broadcast          │  (Ktor WS)       │
└─────────────┘      ┌───────────────────►      └────────┬────────┘
                     │                                   │
                     │  "mando-server:8080"               │ JNA
                     │                                   ▼
                     │                          ┌─────────────────┐
                     │                          │  ViGEmClient.dll │
                     │                          │  (libreria C)    │
                     └──────────────────        └────────┬────────┘
                                                         │
                                                         ▼
                                                ┌─────────────────┐
                                                │  ViGEmBus Driver │
                                                │  (kernel-mode)   │
                                                └────────┬────────┘
                                                         │
                                                         ▼
                                                ┌─────────────────┐
                                                │  Xbox 360 Virtual│
                                                │  Gamepad (XInput)│
                                                └─────────────────┘
```

---

## Tecnologias utilizadas

| Componente | Tecnologia | Version |
|------------|------------|---------|
| Servidor | Kotlin/JVM | 2.1.20 |
| WebSocket | Ktor | 3.1.2 |
| Gamepad virtual | JNA + ViGEmClient | 5.16 |
| Serializacion | kotlinx-serialization | 1.8.1 |
| App Android | Jetpack Compose | BOM 2025.05.00 |
| WebSocket client | OkHttp | 4.12.0 |
| Build system | Gradle | 8.13 |

---

## Licencia

MIT
