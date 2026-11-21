# Guía de Conexión de Notificaciones Push (Firebase + Supabase)

El cliente Android ya está **100% configurado** con Google Services, Firebase Messaging y sincronización automática del `fcm_token` al iniciar sesión.

Para que el servidor envíe la notificación a los celulares cuando la app esté cerrada, solo se configuran estos 2 pasos:

---

## 1. Obtener la Service Account de Firebase
1. En la consola de Firebase ([console.firebase.google.com](https://console.firebase.google.com)), abrí el proyecto **planamor-735f4**.
2. Hacé clic en la rueda de engranaje ⚙️ (**Configuración del proyecto**) → pestaña **Cuentas de servicio** (*Service accounts*).
3. Hacé clic en **"Generar nueva clave privada"** (*Generate new private key*) y descargá el archivo JSON.

---

## 2. Configurar el Secret en Supabase
1. Entrá a tu panel de [Supabase Dashboard](https://supabase.com/dashboard).
2. Andá a **Edge Functions** (o **Project Settings** → **Vault / Secrets**).
3. Creá un Secret con:
   - **Name:** `FIREBASE_SERVICE_ACCOUNT`
   - **Value:** el contenido completo del archivo JSON que descargaste en el paso anterior.

---

## 3. Crear el Database Webhook en Supabase
1. En Supabase, andá al menú lateral **Database** → **Webhooks**.
2. Hacé clic en **Create a new webhook**:
   - **Name:** `notificar_latido_webhook`
   - **Table:** `public.toques_amor`
   - **Events:** marcar únicamente **Insert**
   - **Webhook Type:** **Supabase Edge Function**
   - **Edge Function:** seleccioná `notificar-latido` (código disponible en `supabase/functions/notificar-latido/index.ts`).
3. Guardá los cambios.

¡Y listo! Cada vez que cualquiera de los dos toque el corazón en la pantalla principal:
1. Se guarda en la base de datos `toques_amor`.
2. Se transmite inmediatamente por Realtime a la app si está abierta.
3. El webhook dispara la Edge Function que envía el push a través de Firebase al teléfono del compañero, incluso si tiene el celular bloqueado en el bolsillo.
