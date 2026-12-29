// Follow this setup guide to integrate the Deno Edge Function with Supabase & Firebase
import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.39.0";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL")!;
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
const FIREBASE_PROJECT_ID_ENV = Deno.env.get("FIREBASE_PROJECT_ID");

// Service account JSON guardado en los Secrets de Supabase como FIREBASE_SERVICE_ACCOUNT
const FIREBASE_SERVICE_ACCOUNT = Deno.env.get("FIREBASE_SERVICE_ACCOUNT");

serve(async (req) => {
  try {
    const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);

    // 0. Validar secreto del webhook (enviado por el trigger desde Supabase Vault)
    const webhookSecret = req.headers.get("x-webhook-secret") ?? "";
    const { data: esValido, error: errorSecret } = await supabase.rpc(
      "verificar_webhook_secret",
      { p_secret: webhookSecret }
    );

    if (errorSecret || !esValido) {
      return new Response(JSON.stringify({ error: "No autorizado" }), {
        status: 401,
        headers: { "Content-Type": "application/json" },
      });
    }

    const payload = await req.json();
    const record = payload.record;

    if (!record || !record.pareja_id || !record.enviado_por) {
      return new Response(JSON.stringify({ error: "No se proporcionó registro válido" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 1. Obtener al compañero/a de la pareja
    const { data: miembros, error: errorMiembros } = await supabase
      .from("pareja_miembros")
      .select("usuario_id")
      .eq("pareja_id", record.pareja_id)
      .neq("usuario_id", record.enviado_por);

    if (errorMiembros || !miembros || miembros.length === 0) {
      return new Response(JSON.stringify({ message: "No se encontró pareja para notificar" }), { status: 200 });
    }

    const receptorId = miembros[0].usuario_id;

    // 2. Obtener el fcm_token del compañero/a
    const { data: usuario, error: errorUsuario } = await supabase
      .from("usuarios")
      .select("fcm_token, nombre")
      .eq("id", receptorId)
      .single();

    if (errorUsuario || !usuario || !usuario.fcm_token) {
      return new Response(JSON.stringify({ message: "El compañero no tiene fcm_token registrado aún" }), { status: 200 });
    }

    const remitente = record.nombre_remitente || "Tu pareja";

    // 3. Enviar Push Notification vía Firebase Cloud Messaging v1
    if (FIREBASE_SERVICE_ACCOUNT) {
      const serviceAccount = JSON.parse(FIREBASE_SERVICE_ACCOUNT);
      const firebaseProjectId = FIREBASE_PROJECT_ID_ENV || serviceAccount.project_id;
      if (!firebaseProjectId) {
        return new Response(
          JSON.stringify({ error: "Falta FIREBASE_PROJECT_ID en variables de entorno o en FIREBASE_SERVICE_ACCOUNT" }),
          { status: 500, headers: { "Content-Type": "application/json" } }
        );
      }
      const accessToken = await getAccessToken(serviceAccount);

      const fcmResponse = await fetch(
        `https://fcm.googleapis.com/v1/projects/${firebaseProjectId}/messages:send`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${accessToken}`,
          },
          body: JSON.stringify({
            message: {
              token: usuario.fcm_token,
              notification: {
                title: "Latido de amor ❤️",
                body: `¡${remitente} te acaba de enviar un latido de amor!`,
              },
              data: {
                tipo: "latido",
                remitente: remitente,
              },
              android: {
                priority: "high",
                notification: {
                  channel_id: "canal_latidos_amor",
                  sound: "default",
                  default_vibrate_timings: true,
                },
              },
            },
          }),
        }
      );

      const fcmResult = await fcmResponse.json();
      return new Response(JSON.stringify({ success: fcmResponse.ok, fcmResult }), {
        status: fcmResponse.ok ? 200 : fcmResponse.status,
        headers: { "Content-Type": "application/json" },
      });
    }

    return new Response(JSON.stringify({ message: "Notificación procesada (pendiente configurar FIREBASE_SERVICE_ACCOUNT en secrets)" }), {
      headers: { "Content-Type": "application/json" },
    });
  } catch (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }
});

// Helper para generar OAuth2 token con la clave de servicio de Firebase
async function getAccessToken(serviceAccount: any): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = { alg: "RS256", typ: "JWT" };
  const claimSet = {
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    exp: now + 3600,
    iat: now,
  };

  const encodeBase64Url = (str: string) =>
    btoa(str).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");

  const encodedHeader = encodeBase64Url(JSON.stringify(header));
  const encodedClaimSet = encodeBase64Url(JSON.stringify(claimSet));
  const unsignedToken = `${encodedHeader}.${encodedClaimSet}`;

  // Importar clave privada PEM
  const pemHeader = "-----BEGIN PRIVATE KEY-----";
  const pemFooter = "-----END PRIVATE KEY-----";
  const pemContents = serviceAccount.private_key
    .replace(pemHeader, "")
    .replace(pemFooter, "")
    .replace(/\s/g, "");
  const binaryDerString = atob(pemContents);
  const binaryDer = new Uint8Array(binaryDerString.length);
  for (let i = 0; i < binaryDerString.length; i++) {
    binaryDer[i] = binaryDerString.charCodeAt(i);
  }

  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    binaryDer.buffer,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );

  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    new TextEncoder().encode(unsignedToken)
  );

  const signatureString = String.fromCharCode(...new Uint8Array(signature));
  const encodedSignature = encodeBase64Url(signatureString);
  const jwt = `${unsignedToken}.${encodedSignature}`;

  const tokenResponse = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${jwt}`,
  });

  const tokenData = await tokenResponse.json();
  return tokenData.access_token;
}

