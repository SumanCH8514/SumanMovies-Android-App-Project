import { Hono } from "hono";

type TvAuthBindings = {
  FIREBASE_PROJECT_ID?: string;
  FIREBASE_CLIENT_EMAIL?: string;
  FIREBASE_PRIVATE_KEY?: string;
};

interface JwkKey {
  kid: string;
  n: string;
  e: string;
  alg?: string;
  kty: string;
}

let cachedJwks: { keys: JwkKey[]; expiresAt: number } | null = null;
let cachedAccessToken: { token: string; expiresAt: number } | null = null;

function base64UrlEncodeBytes(bytes: Uint8Array): string {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function base64UrlEncodeJson(obj: unknown): string {
  return base64UrlEncodeBytes(new TextEncoder().encode(JSON.stringify(obj)));
}

function base64UrlDecodeBytes(input: string): Uint8Array {
  const padded = input.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (input.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function pemToPkcs8ArrayBuffer(pem: string): ArrayBuffer {
  const normalized = pem
    .replace(/\\n/g, "\n")
    .replace(/-----BEGIN PRIVATE KEY-----/g, "")
    .replace(/-----END PRIVATE KEY-----/g, "")
    .replace(/\s+/g, "");
  const binary = atob(normalized);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes.buffer;
}

async function importRsaPrivateKey(pem: string): Promise<CryptoKey> {
  return crypto.subtle.importKey(
    "pkcs8",
    pemToPkcs8ArrayBuffer(pem),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
}

async function signJwtRs256(payload: Record<string, unknown>, privateKeyPem: string): Promise<string> {
  const header = { alg: "RS256", typ: "JWT" };
  const signingInput = `${base64UrlEncodeJson(header)}.${base64UrlEncodeJson(payload)}`;
  const key = await importRsaPrivateKey(privateKeyPem);
  const sigBuffer = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(signingInput)
  );
  return `${signingInput}.${base64UrlEncodeBytes(new Uint8Array(sigBuffer))}`;
}

async function fetchFirebaseJwks(): Promise<JwkKey[]> {
  if (cachedJwks && Date.now() < cachedJwks.expiresAt) {
    return cachedJwks.keys;
  }
  const resp = await fetch(
    "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"
  );
  if (!resp.ok) {
    throw new Error("Failed to fetch Firebase public keys");
  }
  const data = (await resp.json()) as { keys?: JwkKey[] };
  const keys = data.keys || [];
  cachedJwks = { keys, expiresAt: Date.now() + 3600_000 };
  return keys;
}

async function verifyFirebaseIdToken(idToken: string, projectId: string): Promise<string> {
  const parts = idToken.split(".");
  if (parts.length !== 3) {
    throw new Error("Malformed Firebase ID token");
  }
  const header = JSON.parse(new TextDecoder().decode(base64UrlDecodeBytes(parts[0]))) as {
    alg?: string;
    kid?: string;
  };
  const payload = JSON.parse(new TextDecoder().decode(base64UrlDecodeBytes(parts[1]))) as {
    aud?: string;
    iss?: string;
    sub?: string;
    exp?: number;
    iat?: number;
  };

  if (header.alg !== "RS256" || !header.kid) {
    throw new Error("Unsupported token algorithm");
  }
  const nowSec = Math.floor(Date.now() / 1000);
  if (!payload.exp || payload.exp <= nowSec) {
    throw new Error("Firebase ID token expired");
  }
  if (payload.aud !== projectId) {
    throw new Error("Invalid token audience");
  }
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) {
    throw new Error("Invalid token issuer");
  }
  if (!payload.sub || payload.sub.length > 128) {
    throw new Error("Invalid token subject");
  }

  const keys = await fetchFirebaseJwks();
  const jwk = keys.find((k) => k.kid === header.kid);
  if (!jwk) {
    throw new Error("Matching Firebase signing key not found");
  }

  const publicKey = await crypto.subtle.importKey(
    "jwk",
    jwk as JsonWebKey,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );

  const signingInput = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
  const signature = base64UrlDecodeBytes(parts[2]);
  const valid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", publicKey, signature, signingInput);
  if (!valid) {
    throw new Error("Invalid Firebase ID token signature");
  }
  return payload.sub;
}

async function getGoogleAccessToken(clientEmail: string, privateKeyPem: string): Promise<string> {
  if (cachedAccessToken && Date.now() < cachedAccessToken.expiresAt - 60_000) {
    return cachedAccessToken.token;
  }
  const nowSec = Math.floor(Date.now() / 1000);
  const assertion = await signJwtRs256(
    {
      iss: clientEmail,
      scope: "https://www.googleapis.com/auth/datastore",
      aud: "https://oauth2.googleapis.com/token",
      iat: nowSec,
      exp: nowSec + 3600,
    },
    privateKeyPem
  );

  const resp = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  if (!resp.ok) {
    throw new Error("Failed to obtain Google service access token");
  }
  const data = (await resp.json()) as { access_token: string; expires_in: number };
  cachedAccessToken = {
    token: data.access_token,
    expiresAt: Date.now() + (data.expires_in || 3600) * 1000,
  };
  return data.access_token;
}

async function createFirebaseCustomToken(
  uid: string,
  clientEmail: string,
  privateKeyPem: string
): Promise<string> {
  const nowSec = Math.floor(Date.now() / 1000);
  return signJwtRs256(
    {
      iss: clientEmail,
      sub: clientEmail,
      aud: "https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit",
      iat: nowSec,
      exp: nowSec + 3600,
      uid,
    },
    privateKeyPem
  );
}

async function findPendingSessionByCode(
  projectId: string,
  accessToken: string,
  code: string
): Promise<Record<string, any> | null> {
  const url = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents:runQuery`;
  const resp = await fetch(url, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      structuredQuery: {
        from: [{ collectionId: "tv_login_sessions" }],
        where: {
          compositeFilter: {
            op: "AND",
            filters: [
              {
                fieldFilter: {
                  field: { fieldPath: "code" },
                  op: "EQUAL",
                  value: { stringValue: code },
                },
              },
              {
                fieldFilter: {
                  field: { fieldPath: "status" },
                  op: "EQUAL",
                  value: { stringValue: "pending" },
                },
              },
            ],
          },
        },
        limit: 1,
      },
    }),
  });
  if (!resp.ok) return null;
  const rows = (await resp.json()) as Array<{ document?: { fields?: Record<string, any> } }>;
  const doc = rows.find((r) => r.document?.fields)?.document;
  return doc?.fields || null;
}

async function getSessionDoc(
  projectId: string,
  accessToken: string,
  sessionId: string
): Promise<Record<string, any> | null> {
  const url = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents/tv_login_sessions/${encodeURIComponent(
    sessionId
  )}`;
  const resp = await fetch(url, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (!resp.ok) return null;
  const doc = (await resp.json()) as { fields?: Record<string, any> };
  return doc.fields || null;
}

export const tvAuthRouter = new Hono<{ Bindings: TvAuthBindings }>();

tvAuthRouter.get("/pair/lookup", async (c) => {
  try {
    const projectId = c.env?.FIREBASE_PROJECT_ID;
    const clientEmail = c.env?.FIREBASE_CLIENT_EMAIL;
    const privateKey = c.env?.FIREBASE_PRIVATE_KEY;
    if (!projectId || !clientEmail || !privateKey) {
      return c.json({ error: "TV pairing backend secrets are not configured" }, 503);
    }

    const authHeader = c.req.header("authorization") || "";
    const idToken = authHeader.replace(/^Bearer\s+/i, "").trim();
    if (!idToken) {
      return c.json({ error: "Missing authorization token" }, 401);
    }
    await verifyFirebaseIdToken(idToken, projectId);

    const code = (c.req.query("code") || "").trim().toUpperCase();
    if (code.length !== 6) {
      return c.json({ error: "Pairing code must be 6 characters" }, 400);
    }

    const accessToken = await getGoogleAccessToken(clientEmail, privateKey);
    const fields = await findPendingSessionByCode(projectId, accessToken, code);
    if (!fields) {
      return c.json({ error: "Pairing session not found or already used" }, 404);
    }

    const expiresAtMs = Number(fields.expiresAtMs?.integerValue || fields.expiresAtMs?.doubleValue || 0);
    if (expiresAtMs <= Date.now()) {
      return c.json({ error: "Pairing code has expired" }, 410);
    }

    return c.json({
      sessionId: fields.sessionId?.stringValue || "",
      code: fields.code?.stringValue || code,
      deviceName: fields.deviceName?.stringValue || "Android TV",
      expiresAtMs,
    });
  } catch (e: any) {
    return c.json({ error: e?.message || "Lookup failed" }, 400);
  }
});

tvAuthRouter.post("/pair/approve", async (c) => {
  try {
    const projectId = c.env?.FIREBASE_PROJECT_ID;
    const clientEmail = c.env?.FIREBASE_CLIENT_EMAIL;
    const privateKey = c.env?.FIREBASE_PRIVATE_KEY;
    if (!projectId || !clientEmail || !privateKey) {
      return c.json({ error: "TV pairing backend secrets are not configured" }, 503);
    }

    const authHeader = c.req.header("authorization") || "";
    const idToken = authHeader.replace(/^Bearer\s+/i, "").trim();
    if (!idToken) {
      return c.json({ error: "Missing authorization token" }, 401);
    }
    const uid = await verifyFirebaseIdToken(idToken, projectId);

    const body = (await c.req.json().catch(() => ({}))) as {
      sessionId?: string;
      code?: string;
    };
    const requestedSessionId = (body.sessionId || "").trim();
    const requestedCode = (body.code || "").trim().toUpperCase();

    const accessToken = await getGoogleAccessToken(clientEmail, privateKey);
    const fields = requestedSessionId
      ? await getSessionDoc(projectId, accessToken, requestedSessionId)
      : requestedCode.length === 6
      ? await findPendingSessionByCode(projectId, accessToken, requestedCode)
      : null;

    if (!fields) {
      return c.json({ error: "TV pairing session not found" }, 404);
    }

    const sessionId = fields.sessionId?.stringValue || requestedSessionId;
    const status = fields.status?.stringValue || "";
    const code = fields.code?.stringValue || "";
    const expiresAtMs = Number(fields.expiresAtMs?.integerValue || fields.expiresAtMs?.doubleValue || 0);

    if (status !== "pending") {
      return c.json({ error: "Pairing session is no longer pending" }, 409);
    }
    if (requestedCode && requestedCode !== code) {
      return c.json({ error: "Pairing code mismatch" }, 403);
    }
    if (expiresAtMs <= Date.now()) {
      return c.json({ error: "Pairing session has expired" }, 410);
    }

    const customToken = await createFirebaseCustomToken(uid, clientEmail, privateKey);
    const patchUrl =
      `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents/tv_login_sessions/${encodeURIComponent(
        sessionId
      )}?updateMask.fieldPaths=status&updateMask.fieldPaths=approvedByUid&updateMask.fieldPaths=customToken&updateMask.fieldPaths=approvedAt`;

    const patchResp = await fetch(patchUrl, {
      method: "PATCH",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        fields: {
          status: { stringValue: "approved" },
          approvedByUid: { stringValue: uid },
          customToken: { stringValue: customToken },
          approvedAt: { timestampValue: new Date().toISOString() },
        },
      }),
    });

    if (!patchResp.ok) {
      return c.json({ error: "Failed to approve TV session" }, 500);
    }

    return c.json({
      success: true,
      sessionId,
      deviceName: fields.deviceName?.stringValue || "Android TV",
    });
  } catch (e: any) {
    return c.json({ error: e?.message || "Approval failed" }, 400);
  }
});
