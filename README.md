# AppBlocker (Pausa)

Aplicación Android para bloquear aplicaciones y reducir el tiempo de uso del teléfono. Permite elegir qué apps bloquear, aplicar límites diarios de tiempo y programar horarios de bloqueo.

La interfaz se llama **Pausa**. El nombre del repositorio y el paquete (`cl.gabbo.appblocker`) se mantienen como AppBlocker.

Proyecto personal de aprendizaje de desarrollo Android nativo con Kotlin y Jetpack Compose.

## Estado actual

MVP de bloqueo, límites diarios, horarios programados y estadísticas implementado (Fases 1-6): onboarding de permisos, selector de apps, motor de bloqueo basado en `AccessibilityService`, límites diarios de uso con `UsageStatsManager`, Room, Foreground Service de monitoreo, alarmas con `AlarmManager`/WorkManager y pantalla de Estadísticas. Pendiente la validación en teléfono físico y el modo oscuro automático (diferido); la Fase 7 es opcional.

| Fase | Contenido | Estado |
|------|-----------|--------|
| 0 | Entorno y cimientos | Completa |
| 1 | Esqueleto + onboarding de permisos | Completa |
| 2 | Selector de apps | Completa |
| 3 | Motor de bloqueo | Implementada, pendiente validar en teléfono físico |
| 4 | Límites diarios | Implementada, pendiente validar en teléfono físico |
| 5 | Horarios programados | Implementada, pendiente validar en teléfono físico |
| 6 | Persistencia + estadísticas | Implementada, pendiente validar en teléfono físico; modo oscuro automático diferido |
| 7 | Anti-manipulación (opcional) | Pendiente |

## Funcionalidades actuales

- Onboarding con portada y checklist de los permisos especiales requeridos, mostrando su estado real.
- Selector de apps con búsqueda, filtros (todas, bloqueadas, sin bloqueo), switches de bloqueo total y configuración de límite diario y horarios por app.
- Persistencia de bloqueos, límites y horarios con DataStore Preferences.
- Horarios recurrentes por app con múltiples franjas, selección de días, cruce de medianoche y prioridad `manual > límite diario > horario`.
- Alarmas exactas con `AlarmManager` (permiso opcional `SCHEDULE_EXACT_ALARM`) y fallback aproximado con WorkManager si no se concede; reprogramación al reiniciar, cambiar hora/zona o actualizar la app.
- Detección de la app en primer plano mediante `AccessibilityService`.
- Pantalla de bloqueo a pantalla completa con mensaje distinto para bloqueo total, límite diario agotado y horario programado.
- Medición del tiempo de uso diario con `UsageStatsManager` y persistencia en Room (`DailyUsage`).
- Registro de bloqueos en Room (`BlockEvent`) con motivo y fecha, y pantalla de Estadísticas con tiempo de hoy, gráfico de los últimos 7 días, apps más usadas y pausas (bloqueos) de la semana por día y motivo.
- Foreground Service `specialUse` con notificación persistente mientras hay límites activos; el límite se renueva automáticamente a medianoche local.
- Home con tiempo en pantalla real de hoy, estado de protección, apps con bloqueo, límite u horario y resumen de reglas alcanzadas.
- Protección anti-lockout: nunca se bloquean la propia app, Ajustes, SystemUI ni el launcher.

## Tecnologías

- Kotlin
- Jetpack Compose + Material 3
- Navigation Compose
- Lifecycle ViewModel + StateFlow
- DataStore Preferences y Room (KSP, esquema v2 con migración)
- Coroutines y Flow
- AlarmManager, WorkManager, BroadcastReceiver y Foreground Service `specialUse` (Android 14+)
- AccessibilityService, PackageManager y UsageStatsManager
- Gradle Kotlin DSL y core library desugaring (`java.time` en API 24+)
- Tipografías Playfair Display e Inter (OFL en `LICENSES/`)
- Iconos vectoriales propios basados en Material Icons (Apache 2.0 en `LICENSES/`)

## Requisitos

- Android Studio reciente
- JDK 25 (el proyecto define la toolchain en `gradle/gradle-daemon-jvm.properties`)
- Android SDK con `compileSdk = 37`
- Dispositivo o emulador con Android 8.0 (API 24) o superior

## Compilar y ejecutar

```bash
git clone git@github.com:gabboIng/app-blocker.git
cd app-blocker

# Compilar y correr tests unitarios
./gradlew build

# Instalar en un dispositivo conectado por USB con depuración activada
./gradlew installDebug
```

También puedes abrir el proyecto en Android Studio y ejecutarlo con el botón Run.

## Permisos

AppBlocker necesita permisos especiales que el usuario debe conceder manualmente en Ajustes:

- Acceso de uso (necesario para medir el tiempo de pantalla)
- Accesibilidad
- Superponer sobre otras apps
- Notificaciones (Android 13+; usa la notificación del monitor de límites)
- Alarmas exactas (Android 12+, opcional): sin este permiso los horarios usan WorkManager y pueden empezar con algunos minutos de retraso; la app muestra un aviso para activarlo.

En Android 13 o superior, si la app se instala por sideload (APK fuera de Google Play), puede ser necesario activar "Permitir ajustes restringidos" en la información de la app antes de habilitar el servicio de Accesibilidad.

## Estructura del proyecto

```text
app/src/main/java/cl/gabbo/appblocker/
├── AppBlockerApplication.kt
├── MainActivity.kt
├── data/          # Repositorios, Room, permisos y acceso a apps instaladas
├── di/            # Contenedor manual de dependencias
├── service/       # AccessibilityService, monitor Foreground y reglas de bloqueo
├── ui/            # Navegación, pantallas Compose, tema y componentes
└── util/          # Formateo de tiempos y utilidades
```

Las fuentes están en `app/src/main/res/font/`, los iconos en `app/src/main/res/drawable/ic_pausa_*.xml` y sus licencias en `LICENSES/`.

## Notas

- Proyecto personal pensado para uso propio y aprendizaje; no está publicado en Google Play.
- El uso de `AccessibilityService` está sujeto a restricciones de Google Play, pero es válido para instalación directa (sideload).
- Algunos fabricantes (Xiaomi, Huawei, Samsung) pueden detener servicios en segundo plano; las fases posteriores incluyen exención de batería y autoarranque.
