# PlanPareja

[![Android CI](https://github.com/AlexisTorrez/PlanPareja/actions/workflows/android-ci.yml/badge.svg)](https://github.com/AlexisTorrez/PlanPareja/actions/workflows/android-ci.yml)

**Ningún plan juntos vuelve a quedar en el aire.**

PlanPareja es una aplicación Android nativa construida con **Kotlin** y **Jetpack Compose** junto a un backend serverless en **Supabase** y **Firebase Cloud Messaging**. Nace para resolver un problema cotidiano en pareja: guardar ideas de salidas que aparecen en redes sociales, organizarlas en un almanaque compartido, llevar un watchlist de películas y transformar cada salida en un álbum de recuerdos privado.

> [!TIP]
> **¿Querés probarla sin configurar credenciales?** La pantalla de inicio incluye un **Modo Demo** integrado (tanto con pareja vinculada como en flujo de onboarding) para recorrer todas las pantallas y funcionalidades de forma local.

---

## Capturas de Pantalla

| Inicio (Nuestra Historia) | Saliditas (Almanaque) | Cine en Pareja (Pelis) | Álbum de Recuerdos |
| :---: | :---: | :---: | :---: |
| ![Inicio](docs/screenshots/home.png) | ![Saliditas](docs/screenshots/saliditas.png) | ![Pelis](docs/screenshots/pelis.png) | ![Recuerdos](docs/screenshots/recuerdos.png) |

---

## Funcionalidades Principales

* **Nuestra Historia (Dashboard):** Contador de días juntos, cuenta regresiva al próximo mesaniversario y aniversario, y botón interactivo de **Latido de Amor** con feedback háptico, sincronización en tiempo real y notificación push.
* **Saliditas (Almanaque Compartido):** Calendario mensual con soporte para eventos multi-día, estados (*Propuesta*, *Confirmado*, *Completado*, *Cancelado*), presupuesto por persona o planes gratuitos, ubicación en Google Maps y enlace al post original.
* **Pelis (Cine en Pareja):** Lista compartida de películas por ver, calificación con estrellas, reseña y fecha de visualización.
* **Recuerdos (Álbum Compartido):** Galería de salidas completadas filtrable por categoría, con notas y múltiples fotos almacenadas en bucket privado.
* **Vinculación Segura de Pareja:** Onboarding con códigos de invitación efímeros, previsualización previa a unirse y gestión de desvinculación/eliminación desde el perfil.
* **Accesibilidad y Tematización:** Paleta Light y Dark (*Noche ciruela*) diseñadas con contraste WCAG AA y tipografía personalizada (Nunito).

---

## Arquitectura

La aplicación sigue una arquitectura **MVVM** con flujo unidireccional de estado (`StateFlow` / `SharedFlow`) y backend desacoplado sobre Supabase:

```mermaid
flowchart LR
    UI["Jetpack Compose UI (Material 3)"] --> VM["PlanParejaViewModel (StateFlow)"]
    VM --> Repos["Domain Repositories (Auth, Pareja, Eventos, Películas, Latidos) via Koin DI"]
    Repos --> Keystore["EncryptedSessionManager (Android Keystore AES-256-GCM)"]
    Repos --> SupaAuth["Supabase Auth + Google Credential Manager"]
    Repos --> SupaDB["Supabase Postgrest + RLS"]
    Repos --> SupaStorage["Supabase Storage (Bucket Privado + Signed URLs)"]
    Repos --> SupaRT["Supabase Realtime (Postgres Changes + Broadcast)"]
    SupaDB -->|"Webhook + Vault Secret"| EdgeFn["Supabase Edge Function (notificar-latido)"]
    EdgeFn -->|"FCM HTTP v1"| FCM["Firebase Cloud Messaging"]
    FCM -->|"Push Notification"| UI
```

---

## Stack Tecnológico

| Capa | Tecnología |
| :--- | :--- |
| **Lenguaje & UI** | Kotlin `2.3.21`, Jetpack Compose (BOM `2026.02.01`), Material 3, Coil 3 |
| **Asincronía & Red** | Kotlin Coroutines & Flow, Ktor Client Android `3.6.0`, Kotlinx Serialization |
| **Inyección de Dependencias** | Koin `4.0.2` (`koin-android`, `koin-androidx-compose`) |
| **Backend as a Service** | Supabase (`supabase-kt` `3.9.0`: Auth, ComposeAuth, Postgrest, Storage, Realtime) |
| **Base de Datos & Seguridad** | PostgreSQL con Row Level Security (RLS), RPCs y Supabase Vault |
| **Notificaciones** | Firebase Cloud Messaging (`firebase-bom` `33.10.0`) + Edge Function en Deno |
| **Testing** | JUnit 4, `kotlinx-coroutines-test` |

---

## Decisiones Técnicas y de Seguridad Destacadas

* **Sesiones cifradas en dispositivo:** Implementación propia de `SessionManager` (`EncryptedSessionManager`) usando **AES-256-GCM** con clave protegida por **Android Keystore**.
* **Storage privado con Signed URLs:** Las fotos de recuerdos se suben a un bucket privado (`eventos-media`) protegido por políticas RLS por pareja y validadas previamente por *magic bytes* y tamaño (`ImageValidator` + `ImageCompressor`).
* **Hardening de Android & Release:** `allowBackup="false"`, `usesCleartextTraffic="false"` en `AndroidManifest.xml`, y R8/ProGuard (`isMinifyEnabled = true`, `isShrinkResources = true`) en builds de release.
* **Webhooks autenticados:** La Edge Function `notificar-latido` valida el secreto `x-webhook-secret` contra Supabase Vault mediante RPC antes de emitir notificaciones FCM.
* **Manejo seguro de errores:** `ErrorMapper` filtra detalles técnicos de infraestructura/SQL antes de mostrarlos en la UI, conservando únicamente mensajes de validación de dominio.

---

## Cómo Probar y Ejecutar el Proyecto

### Opción 1: Descargar el APK directamente (solo Modo Demo local)
Si quieres probar la app en tu celular Android sin compilar ni configurar servidor:
1. Descargá el APK desde [**GitHub Releases**](https://github.com/AlexisTorrez/PlanPareja/releases) (`PlanPareja-v1.0.1-demo.apk`).
2. Instalalo en tu dispositivo (habilitando orígenes desconocidos si Android lo solicita).
3. En la pantalla inicial, tocá **"Explorar Modo Demo (con pareja)"** o **"Probar flujo de bienvenida (Onboarding)"**.
   *(Este APK está compilado sin credenciales de backend, por lo que funciona 100% local en Modo Demo).*

### Opción 2: Compilar en Modo Demo (desde Android Studio)
1. Cloná el repositorio y abrilo en **Android Studio**.
2. Copiá `local.properties.example` a `local.properties` (solo necesitás definir `sdk.dir` si Android Studio no lo crea automáticamente) y `app/google-services.json.example` a `app/google-services.json`.
3. Ejecutá la app en emulador o dispositivo físico (`minSdk = 26`, `targetSdk = 36`).
4. En la pantalla de login, elegí **"Explorar Modo Demo (con pareja)"** para recorrer la app completa sin cuentas ni servidor.

### Opción 3: Configuración completa (Supabase + Google Auth + FCM)
1. Seguí la guía paso a paso en [`supabase/README_SUPABASE.md`](supabase/README_SUPABASE.md) para aplicar las migraciones SQL de `supabase/migrations/` y habilitar Google Auth.
2. Completá `local.properties` usando [`local.properties.example`](local.properties.example) como plantilla:
   ```properties
   sdk.dir=/ruta/a/tu/Android/Sdk
   SUPABASE_URL=https://tu-proyecto.supabase.co
   SUPABASE_PUBLISHABLE_KEY=tu_publishable_o_anon_key
   GOOGLE_WEB_CLIENT_ID=tu_web_client_id.apps.googleusercontent.com
   ```
3. Descargá tu archivo real `google-services.json` desde Firebase Console y ubicalo en `app/google-services.json` (ignorado por Git).
4. Para notificaciones push de latidos, desplegá `supabase/functions/notificar-latido` configurando los secrets `FIREBASE_SERVICE_ACCOUNT` y (opcionalmente) `FIREBASE_PROJECT_ID` en Supabase.

---

## Tests

Para ejecutar los tests unitarios de lógica de dominio, cálculo de fechas, serialización de DTOs, validación de imágenes y mapeo de errores:

```bash
./gradlew testDebugUnitTest
```

---

## Próximas Mejoras Planificadas

* Tests de UI automatizados en Jetpack Compose (`androidTest`).
* Internacionalización completa (`strings.xml` en español e inglés).
