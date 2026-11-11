# Configuración de Supabase y Google Auth para PlanPareja

No necesitás depender del plugin para dejar el backend 100% operativo. Podés aplicarlo directamente desde el navegador en 3 pasos:

## Paso 1: Ejecutar la Base de Datos, RLS y Storage
1. Entrá a [supabase.com/dashboard](https://supabase.com/dashboard) y creá (o abrí) tu proyecto **PlanPareja**.
2. En el menú lateral izquierdo abrí **SQL Editor** → **New query**.
3. Copiá todo el contenido de `supabase/migrations/20261105120000_init_plan_pareja.sql`, pegalo en el editor y hacé clic en **Run**.
   - Esto crea las 6 tablas, índices, triggers automáticos, funciones RPC de códigos efímeros, políticas RLS y el bucket `eventos-media`.

## Paso 2: Habilitar Login con Google (Android Credential Manager)
1. Entrá a [Google Cloud Console → Credentials](https://console.cloud.google.com/apis/credentials) y configurá la pantalla de consentimiento OAuth (*External*).
2. Creá **2 credenciales OAuth 2.0 Client ID**:
   - **Tipo "Web application":** copiá su **Client ID** (termina en `.apps.googleusercontent.com`) y su **Client Secret**. Este `Web Client ID` es el que se usa tanto en Supabase como en `GOOGLE_WEB_CLIENT_ID` de Android.
   - **Tipo "Android":** poné el package name `com.planpareja.app` y la huella **SHA-1** de tu certificado debug (`keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`).
3. En **Supabase Dashboard → Authentication → Sign In / Providers → Google**:
   - Activá **Enable Sign in with Google**.
   - Pegá el **Client ID (Web)** y el **Client Secret (Web)**.
   - Activá **Skip nonce checks** si usás versiones de Google Identity donde aplica, o mantenelo por defecto (nuestra implementación con `ComposeAuth` envía nonce compatible). Guardá los cambios.

## Paso 3: Cargar claves en `local.properties` (Android)
En el archivo `local.properties` en la raíz del proyecto Android agregá:

```properties
SUPABASE_URL=https://TU_PROYECTO.supabase.co
SUPABASE_PUBLISHABLE_KEY=TU_PUBLISHABLE_O_ANON_KEY
GOOGLE_WEB_CLIENT_ID=TU_WEB_CLIENT_ID.apps.googleusercontent.com
```
*(Las claves de Supabase están en **Project Settings → API**).*

