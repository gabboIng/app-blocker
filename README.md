# AppBlocker

Aplicación Android para bloquear aplicaciones y reducir el tiempo de uso del teléfono. Permite elegir qué apps bloquear y, en fases posteriores, aplicar límites diarios de tiempo y horarios programados.

Proyecto personal de aprendizaje de desarrollo Android nativo con Kotlin y Jetpack Compose.

## Estado actual

MVP de bloqueo implementado (Fases 1-3): onboarding de permisos, selector de apps y motor de bloqueo basado en `AccessibilityService`. Pendiente la validación en teléfono físico y las fases de límites, horarios y estadísticas.

| Fase | Contenido | Estado |
|------|-----------|--------|
| 0 | Entorno y cimientos | Completa |
| 1 | Esqueleto + onboarding de permisos | Completa |
| 2 | Selector de apps | Completa |
| 3 | Motor de bloqueo | Implementada, pendiente validar en teléfono físico |
| 4 | Límites diarios | Pendiente |
| 5 | Horarios programados | Pendiente |
| 6 | Persistencia + estadísticas | Pendiente |
| 7 | Anti-manipulación (opcional) | Pendiente |

## Funcionalidades actuales

- Onboarding que guía al usuario por los permisos especiales requeridos y muestra su estado real.
- Lista de apps instaladas con buscador visual (ícono, nombre y checkbox) para seleccionar cuáles bloquear.
- Persistencia de la selección con DataStore Preferences.
- Detección de la app en primer plano mediante `AccessibilityService`.
- Pantalla de bloqueo a pantalla completa con opción de volver al inicio.
- Protección anti-lockout: nunca se bloquean la propia app, Ajustes, SystemUI ni el launcher.

## Tecnologías

- Kotlin
- Jetpack Compose + Material 3
- Navigation Compose
- DataStore Preferences
- Coroutines y Flow
- AccessibilityService, PackageManager y UsageStats (según la fase)
- Gradle Kotlin DSL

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

- Acceso de uso
- Accesibilidad
- Superponer sobre otras apps
- Notificaciones (Android 13+)

En Android 13 o superior, si la app se instala por sideload (APK fuera de Google Play), puede ser necesario activar "Permitir ajustes restringidos" en la información de la app antes de habilitar el servicio de Accesibilidad.

## Estructura del proyecto

```text
app/src/main/java/cl/gabbo/appblocker/
├── AppBlockerApplication.kt
├── MainActivity.kt
├── data/          # Repositorios, permisos y acceso a apps instaladas
├── di/            # Contenedor manual de dependencias
├── service/       # AccessibilityService y reglas de bloqueo
└── ui/            # Navegación y pantallas Compose
```

## Notas

- Proyecto personal pensado para uso propio y aprendizaje; no está publicado en Google Play.
- El uso de `AccessibilityService` está sujeto a restricciones de Google Play, pero es válido para instalación directa (sideload).
- Algunos fabricantes (Xiaomi, Huawei, Samsung) pueden detener servicios en segundo plano; las fases posteriores incluyen exención de batería y autoarranque.
