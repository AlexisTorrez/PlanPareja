import { serve } from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.39.0";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL")!;
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
const FIREBASE_PROJECT_ID_ENV = Deno.env.get("FIREBASE_PROJECT_ID");
const FIREBASE_SERVICE_ACCOUNT = Deno.env.get("FIREBASE_SERVICE_ACCOUNT");

serve(async (req) => {
  try {
    const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);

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

    if (!record || !record.pareja_id || !record.autor_id || !record.storage_path) {
      return new Response(JSON.stringify({ error: "Registro de dibujo inválido" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    const { data: miembros, error: errorMiembros } = await supabase
      .from("pareja_miembros")
      .select("usuario_id")
      .eq("pareja_id", record.pareja_id)
      .neq("usuario_id", record.autor_id);

    if (errorMiembros || !miembros || miembros.length === 0) {
      return new Response(JSON.stringify({ message: "No se encontró pareja para notificar" }), { status: 200 });
    }

    const receptorId = miembros[0].usuario_id;

    const [{ data: receptor }, { data: autor }, signedRes] = await Promise.all([
      supabase.from("usuarios").select("fcm_token").eq("id", receptorId).single(),
      supabase.from("usuarios").select("nombre").eq("id", record.autor_id).single(),
      supabase.storage.from("eventos-media").createSignedUrl(record.storage_path, 3600),
    ]);

    if (!receptor || !receptor.fcm_token) {
      return new Response(JSON.stringify({ message: "El compañero no tiene fcm_token registrado aún" }), { status: 200 });
    }

    const nombreAutor = autor?.nombre || "Tu pareja";
    const signedUrl = signedRes.data?.signedUrl ?? "";

    if (!FIREBASE_SERVICE_ACCOUNT) {
      return new Response(JSON.stringify({ message: "Pendiente FIREBASE_SERVICE_ACCOUNT" }), { status: 200 });
    }

    const serviceAccount = JSON.parse(FIREBASE_SERVICE_ACCOUNT);
    const firebaseProjectId = FIREBASE_PROJECT_ID_ENV || serviceAccount.project_id;
    const accessToken = await getAccessToken(serviceAccount);

    // Data-only message (sin bloque `notification`) para garantizar que onMessageReceived()
    // se ejecute incluso con la app cerrada y actualice el Widget Glance inmediatamente.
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
            token: receptor.fcm_token,
            data: {
              tipo: "dibujo",
              pareja_id: String(record.pareja_id),
              autor_id: String(record.autor_id),
              nombre_remitente: nombreAutor,
              storage_path: String(record.storage_path),
              signed_url: signedUrl,
              actualizado_en: String(record.actualizado_en ?? ""),
            },
            android: {
              priority: "high",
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
  } catch (error) {
    console.error("Error en notificar-dibujo:", error);
    return new Response(JSON.stringify({ error: "Error interno al procesar la notificación" }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }
});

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

  const pemContents = serviceAccount.private_key
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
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
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: jwt,
    }),
  });

  const tokenData = await tokenResponse.json();
  return tokenData.access_token;
}
