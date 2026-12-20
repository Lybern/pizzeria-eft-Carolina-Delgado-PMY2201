# Napoli Brava — Pizzería Artesanal

Aplicación móvil nativa para **Android** desarrollada en **Kotlin**, **Jetpack Compose** y **Material Theme 3** orientada a la gestión integral de una pizzería artesanal al horno a leña.

Integra una experiencia dual autenticada —**Panel Operativo para Personal Autorizado** y **Portal Cliente**— sobre una arquitectura multimódulo **MVVM + SOLID** con componentes nativos de Android (*Activities*, *Intents* explícitos e implícitos, *Foreground Service*, *BroadcastReceiver* y *ContentProvider* respaldado por SQLite).

---

## Características Principales

### Autenticación y Seguridad (`:core` + `:datos` + `AuthViewModel`)
- Inicio de sesión seguro para **Personal Autorizado** y **Clientes**, con registro de nuevos clientes y elección de masa artesanal favorita.
- Contraseñas protegidas con hash **SHA-256 + salt aleatorio de 16 bytes** y comparación en tiempo constante (`MessageDigest.isEqual`).
- Evaluación en tiempo real de la fortaleza de contraseña y bloqueo temporal tras intentos fallidos consecutivos.
- Flujo completo de **recuperación de contraseña en 3 etapas** mediante código **OTP temporal de 6 dígitos** entregado por notificación del sistema.

### Panel Operativo (Personal Autorizado)
- **Dashboard en tiempo real:** indicadores consolidados (`StateFlow.combine`) de ventas, pedidos por etapa, clientes VIP, disponibilidad de flota, animación vectorial Lottie del horno a leña, monitor en vivo del sistema Android, alertas de stock crítico y difusión automática de promociones.
- **Gestión integral de pedidos:** seguimiento en vivo con barra de progreso animada, línea de tiempo de eventos, filtros combinados (texto, estado, modalidad de entrega), 4 criterios de ordenamiento, avance de etapa, asignación de repartidor (automática al más cercano o manual), edición de entrega, cancelación, eliminación y fusión de pedidos activos del mismo cliente mediante sobrecarga del operador `+`.
- **Gestión de clientes (CRUD):** registro, edición, eliminación, prevención de correos duplicados, categorías (`VIP`, `Frecuente`, `Nuevo`), búsqueda y ordenamiento.
- **Catálogo, Inventario y Flota:** CRUD completo de pizzas y combos (`@Promocionable`), reposición de ingredientes con alertas de stock mínimo y administración de repartidores con estado y distancia en km.

### Portal Cliente
- **Menú Artesanal:** catálogo visual con recursos `.webp` optimizados, modalidad *Express 25 min* o *Retiro en Horno*, agregado rápido al carrito y acceso al personalizador paso a paso (tamaño, masa, ingredientes extra `+$ 990` y cantidad `1..100`).
- **Mis Pedidos:** seguimiento en tiempo real de sus órdenes, detalle de descuentos/IVA/envío, historial cronológico, compartir comprobante y llamada directa al contacto o repartidor.
- **Alertas y Perfil:** bandeja reactiva de confirmaciones, recordatorios de entrega y promociones vigentes, más edición de perfil del cliente.

---

## Arquitectura Multimódulo y Patrones

El proyecto separa estrictamente la lógica de dominio, utilidades y presentación en tres módulos Gradle:

```text
PizzeriaEFT/
├── core/        # Utilidades puras JVM: Seguridad (SHA-256/OTP), Validaciones (Regex/Ranges),
│                # Formato CLP/fechas, reglas de Promociones y jerarquía sealed PizzeriaException
├── datos/       # Modelos de dominio puros (sin imports Android) y 6 contratos de repositorio
│                # con implementaciones reactivas StateFlow
└── app/         # Capa Android + UI 100% Jetpack Compose (Material Theme 3), 5 ViewModels SRP,
                 # inyección manual DIP (AppContainer / PizzeriaViewModelFactory), 3 Activities,
                 # Service, BroadcastReceiver y ContentProvider SQLite
```

### Principios Aplicados
- **MVVM unidireccional:** cada pantalla observa un único `StateFlow` de estado inmutable y delega acciones a ViewModels especializados (`AuthViewModel`, `DashboardViewModel`, `ClientesViewModel`, `CatalogoLogisticaViewModel`, `PedidosViewModel`).
- **SOLID (SRP, ISP, DIP):** los ViewModels dependen de interfaces de repositorio (`AuthRepository`, `ClienteRepository`, `CatalogoRepository`, `RepartidorRepository`, `PedidoRepository`, `NotificacionRepository`), permitiendo inyectar implementaciones *Fake* aisladas en las pruebas unitarias.
- **Diseño visual "Napoli Brava":** tema oscuro cálido Material 3 centralizado en `Color.kt`, `Type.kt` y `Theme.kt`, listas optimizadas con `LazyColumn(key = { it.id })`, `@Preview` en pantallas y componentes, y animaciones fluidas (`Crossfade`, `fadeIn`/`fadeOut`, `AnimatedVisibility`, `animateFloatAsState`, Lottie).

---

## Componentes Nativos Android

| Componente | Implementación | Función |
| :--- | :--- | :--- |
| **Activities (3)** | `MainActivity`, `NuevoPedidoActivity`, `SeguimientoPedidosActivity` | Navegación principal, personalizador de pedidos y seguimiento en vivo; las tres registran sus 7 callbacks del ciclo de vida bajo `Log.d("CicloVida", ...)`. |
| **Intents Explícitos** | `IntentExtras` | Paso tipado de cliente, pizza, filtro de estado y código de pedido entre Activities. |
| **Intents Implícitos** | `ACTION_SEND`, `ACTION_VIEW`, `ACTION_DIAL` | Recepción de notas externas (`text/plain`) en `NuevoPedidoActivity`, deep link `pizzeria://pedido/{codigo}` en `SeguimientoPedidosActivity`, exportación de comprobantes y marcador telefónico. |
| **Service** | `PedidoNotificacionService` (`dataSync`) | Emite notificaciones automáticas de pedidos, programa un recordatorio automático cuando un pedido pasa a *En camino*, envía promociones y códigos OTP, y sincroniza pedidos en SQLite sin bloquear la UI. |
| **BroadcastReceiver + NetworkCallback** | `SistemaEventosReceiver`, `PizzeriaApplication` + `MonitorSistema` | Registrados a nivel de `Application` (`RECEIVER_NOT_EXPORTED` + `ConnectivityManager.NetworkCallback`) para reaccionar a conectividad Wi-Fi, modo avión, batería baja y confirmaciones internas incluso en segundo plano. |
| **ContentProvider + SQLite** | `PedidosContentProvider`, `PedidosContract`, `PedidosDatabaseHelper` | Expone `content://com.example.pizzeriaeft.provider/pedidos` con operaciones CRUD, tipos MIME y permisos personalizados `READ_PEDIDOS` y `WRITE_PEDIDOS` con `protectionLevel="signature"`. |

---

## Stack Tecnológico

- **Lenguaje:** Kotlin `2.2.10` (Java `11`)
- **UI:** Jetpack Compose BOM `2026.02.01`, Material Theme 3, Navigation Compose `2.9.3`, Lottie Compose `6.6.6`
- **Asincronía y Estado:** Kotlin Coroutines `1.10.2`, `StateFlow`, `ViewModel`
- **Build System:** Gradle `9.6.0`, Android Gradle Plugin `9.5.2` (built-in Kotlin)
- **Android SDK:** `minSdk 31` (Android 12) · `compileSdk 37` · `targetSdk 37`

---

## Credenciales Preconfiguradas

Para explorar ambos perfiles de forma inmediata al iniciar la aplicación (también disponibles mediante los botones de acceso rápido en la pantalla de login):

| Perfil | Correo | Contraseña |
| :--- | :--- | :--- |
| **Personal Autorizado (Admin)** | `admin@pizzeria.cl` | `Admin1234` |
| **Personal Autorizado (Chef)** | `chef@pizzeria.cl` | `Chef1234` |
| **Cliente VIP** | `carolina@pizzeria.cl` | `Cliente1234` |
| **Cliente Frecuente** | `valentina@pizzeria.cl` | `Cliente1234` |
| **Cliente Regular** | `gonzalo@pizzeria.cl` | `Cliente1234` |

---

## Compilación y Pruebas

### 1. Compilar APK Debug
```bash
./gradlew :app:assembleDebug
```
En Windows PowerShell:
```powershell
.\gradlew.bat :app:assembleDebug
```
El APK generado se ubica en `app/build/outputs/apk/debug/app-debug.apk`.

### 2. Ejecutar Pruebas Unitarias (39 tests)
```bash
./gradlew :core:testDebugUnitTest :datos:testDebugUnitTest :app:testDebugUnitTest
```
Distribución de la suite:
- `:core` (**12 tests**): `SeguridadYFormatoTest` (4), `ValidacionesTest` (5), `PromocionesYExcepcionesTest` (3).
- `:datos` (**12 tests**): `AuthYRecuperacionTest` (4), `DominioYCalculosTest` (4), `RepositoriosCrudYLogisticaTest` (4).
- `:app` (**15 tests**): `AuthViewModelTest` (5), `ClientesYCatalogoViewModelTest` (5), `PedidosYDashboardViewModelTest` (5) inyectando repositorios *Fake* (`RepositoriosFalsos.kt`).

> **Nota para Windows:** si el proyecto se clona en una ruta con caracteres acentuados (por ejemplo `móviles`), el worker JUnit de JDK en Windows puede requerir clonar en una ruta ASCII simple (ej. `C:\dev\PizzeriaEFT`) o redirigir `buildDirectory` mediante un script Gradle.

### 3. Ejecutar Pruebas Instrumentadas (8 tests)
Con un emulador o dispositivo Android 12+ conectado:
```bash
./gradlew :app:connectedDebugAndroidTest
```
Valida:
- `ComponentesAndroidInstrumentedTest` (**6 tests**): `PedidosContentProvider` (CRUD y tipos MIME), `ACTION_SEND`, `ACTION_VIEW pizzeria://pedido/PIZ101`, `SistemaEventosReceiver` (invocación directa + broadcast real capturado desde `Application`) y ejecución en segundo plano de `PedidoNotificacionService`.
- `InterfazComposeInstrumentedTest` (**2 tests** con `createComposeRule`): validación en tiempo real de `AuthScreen` y despliegue/interacción de `PedidoExpandibleCard`.

---

## Comandos Útiles con ADB

```bash
# 1. Probar Deep Link ACTION_VIEW directo a un pedido
adb shell am start -a android.intent.action.VIEW -d "pizzeria://pedido/PIZ101" com.example.pizzeriaeft

# 2. Probar Intent implícito ACTION_SEND hacia NuevoPedidoActivity
adb shell am start -a android.intent.action.SEND -t "text/plain" \
  --es android.intent.extra.TEXT "2 familiares sin aceitunas, tocar timbre" \
  com.example.pizzeriaeft/.NuevoPedidoActivity

# 3. Consultar pedidos expuestos por PedidosContentProvider
adb shell content query --uri content://com.example.pizzeriaeft.provider/pedidos

# 4. Monitorear el ciclo de vida de las 3 Activities y eventos del sistema en Logcat
adb logcat -s CicloVida PedidoService EventosSistema PedidosProvider
```
