# AGENTS.md — AppBlocker (Pausa)

Guía para agentes que trabajan en este repositorio.

## Proyecto

- **AppBlocker**, con interfaz de usuario llamada **Pausa**: app Android nativa para bloquear apps, poner límites diarios de uso y programar horarios.
- **Stack:** Kotlin, Jetpack Compose + Material 3, Navigation Compose, DataStore Preferences, Room (KSP), Coroutines/Flow, AlarmManager, WorkManager, AccessibilityService, UsageStatsManager.
- **Paquete:** `cl.gabbo.appblocker`. `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`.
- **Toolchain:** JDK 25 (definido en `gradle/gradle-daemon-jvm.properties`), Kotlin 2.2.10, AGP 9.5.3.
- **Inyección de dependencias:** manual con `AppContainer` (sin Hilt; decisión tomada en Fase 6).
- **Idioma:** el código usa identificadores en inglés; los textos de UI, comentarios y documentación van en español.

## Comandos

```bash
./gradlew build              # compila debug/release + tests unitarios + lint
./gradlew testDebugUnitTest  # solo tests unitarios JVM
./gradlew lint               # lint Android
./gradlew installDebug       # instala en dispositivo/emulador conectado
adb devices                  # verifica dispositivo (USB o depuración inalámbrica)
```

- El primer `./gradlew build` puede tardar varios minutos; es normal.
- Si KSP falla con `JsonDecodingException` / JSON vacío al leer el esquema de Room, vuelve a ejecutar la tarea (`./gradlew :app:kspDebugKotlin`) o el build.
- No hay dispositivo/emulador garantizado en el entorno; los tests unitarios y el lint deben pasar siempre.

## Arquitectura

```text
app/src/main/java/cl/gabbo/appblocker/
├── AppBlockerApplication.kt   # crea AppContainer y llama start()
├── MainActivity.kt            # sincroniza UsageMonitorService y alarmas; monta AppNavHost
├── data/                      # repositorios DataStore, Room, permisos, apps instaladas, agregación
├── di/AppContainer.kt         # DI manual: repositorios, estado compartido, refresco de uso
├── service/                   # AccessibilityService, FGS, alarmas, receivers y políticas puras
├── ui/                        # navegación, pantallas Compose, tema, componentes
└── util/                      # formateo de tiempos, horarios, estadísticas
```

- **Room v2** en `data/AppDatabase.kt`: `DailyUsageEntity` y `BlockEventEntity`; migración `MIGRATION_1_2` registrada en el builder. Los esquemas se exportan a `app/schemas/cl.gabbo.appblocker.data.AppDatabase/`.
  - Cualquier cambio de esquema requiere subir la versión, escribir la `Migration` y commitear el nuevo JSON de esquema. No usar `fallbackToDestructiveMigration()`.
- **Lógica pura testeable:** `BlockPolicy`, `DailyLimitPolicy`, `SchedulePolicy`, `StatsAggregator`, `UsageEventAggregator`, codecs y formatos se mantienen sin dependencias de Android para probarlos con JUnit.
- **Servicios clave:**
  - `BlockAccessibilityService` detecta la app en primer plano y lanza `BlockActivity`; registra un `BlockEvent` solo cuando la pantalla de bloqueo se muestra realmente.
  - `UsageMonitorService` es un Foreground Service `specialUse` con notificación persistente; mantiene el uso del día actualizado.
  - `ScheduleAlarmScheduler` + receivers + fallback WorkManager gestionan transiciones de horarios y reprogramación al reiniciar/cambiar hora.
- **Reglas de dominio:**
  - Prioridad de bloqueo: `manual > límite diario > horario`.
  - El día de uso corta a medianoche en la zona horaria local.
  - Anti-lockout: nunca se bloquean la propia app, Ajustes (`com.android.settings`), SystemUI ni el launcher.
  - `UsageStatsManager` solo funciona con el permiso especial de Acceso de uso concedido.

## UI y diseño

- Respetar el sistema visual **Pausa**: tokens en `ui/theme/Color.kt` (`PausaColors`), tipografías Playfair Display (títulos/cifras) e Inter (cuerpo/etiquetas) en `ui/theme/Type.kt`, y componentes reutilizables en `ui/components/` (`PausaCard`, `PausaBottomBar`, `PausaAppIcon`, `PausaChip`, etc.).
- Paleta principal: fondo `#F7F5F0`, superficie `#FFFFFF`, tinta `#1E1E24`, violeta `#5B4FB3`, verde `#547C67`, clay `#B94750`, línea `#E4DFD6`.
- Para pantallas nuevas o rediseños, cargar la skill `frontend-design` y aplicar su proceso, sin romper la identidad Pausa ni caer en plantillas genéricas (pila de tarjetas idénticas, eyebrows en mayúsculas, degradados decorativos).
- La copy de UI va en español, sentence case y tono sereno. En Estadísticas, los bloqueos se presentan como **“Pausas”**; los nombres de regla siguen siendo “Bloqueo total”, “Límite diario” y “Horario”.
- Estado de UI con `ViewModel` + `StateFlow`/`UiState` y recolección con `collectAsStateWithLifecycle()`; la lógica de negocio no va dentro de los composables.
- Modo oscuro automático está **diferido**; el selector de apps y la pantalla de bloqueo conservan su apariencia oscura fija.

## Tests

- JUnit 4 en `app/src/test/java/cl/gabbo/appblocker/`.
- Al cambiar políticas, agregadores, codecs o formatos, actualizar o añadir tests unitarios.
- Mantener la lógica nueva separada de Android cuando sea posible para poder testearla en JVM.

## Git y convenciones

- Commits con Conventional Commits: `feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `chore:`.
- Ramas: `feat/fase-N-descripcion`, `fix/descripcion`, `docs/descripcion`.
- Trabajar desde `main`; no commitear `local.properties`, keystores, tokens, `build/` ni archivos `.env`.
- No hacer commit, push ni PR salvo que el usuario lo pida explícitamente.
- No añadir dependencias nuevas sin justificar su necesidad.

## Estado del roadmap

- Fases 0–6 implementadas (entorno, onboarding, selector, motor de bloqueo, límites diarios, horarios, estadísticas).
- Fase 7 (anti-manipulación) opcional y pendiente.
- Pendientes conocidos: validación en teléfono físico de las fases 3–6 y modo oscuro automático (diferido).
