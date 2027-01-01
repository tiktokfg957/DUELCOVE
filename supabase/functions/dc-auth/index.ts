// DUELCOVE · Edge Function dc-auth
// Серверная авторизация: вход по игровому нику и паролю, отдельный вход
// администратора DUELCOVE, восстановление пароля и безопасное изменение профиля.
// Пароли и электронная почта никогда не возвращаются клиенту и не пишутся в логи.
// Секреты (SUPABASE_SERVICE_ROLE_KEY) используются только на сервере.

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? "";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json; charset=utf-8" },
  });
}

function cleanText(value: unknown, max = 200): string {
  return typeof value === "string" ? value.trim().slice(0, max) : "";
}

function isValidEmail(email: string): boolean {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

async function serviceFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers);
  headers.set("apikey", SERVICE_KEY);
  headers.set("Authorization", `Bearer ${SERVICE_KEY}`);
  if (init.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  return await fetch(`${SUPABASE_URL}${path}`, { ...init, headers });
}

async function anonFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers);
  headers.set("apikey", ANON_KEY);
  if (!headers.has("Authorization")) headers.set("Authorization", `Bearer ${ANON_KEY}`);
  if (init.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  return await fetch(`${SUPABASE_URL}${path}`, { ...init, headers });
}

async function serviceRpc(name: string, params: Record<string, unknown>): Promise<Response> {
  return await serviceFetch(`/rest/v1/rpc/${name}`, {
    method: "POST",
    body: JSON.stringify(params),
  });
}

async function getEmailByUserId(userId: string): Promise<string | null> {
  try {
    const res = await serviceFetch(`/auth/v1/admin/users/${encodeURIComponent(userId)}`);
    if (!res.ok) return null;
    const data = await res.json();
    return typeof data?.email === "string" ? data.email : null;
  } catch (_) {
    return null;
  }
}

async function verifyPassword(email: string, password: string) {
  try {
    const res = await anonFetch("/auth/v1/token?grant_type=password", {
      method: "POST",
      body: JSON.stringify({ email, password }),
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok || !data?.access_token || !data?.user?.id) {
      return { ok: false as const, status: res.status, data };
    }
    return { ok: true as const, data };
  } catch (_) {
    return { ok: false as const, status: 0, data: {} };
  }
}

/** Сессия без почты: клиент получает только токены и внутренний id. */
function sanitizeSession(data: Record<string, unknown>) {
  const user = (data.user ?? {}) as Record<string, unknown>;
  return {
    access_token: data.access_token,
    refresh_token: data.refresh_token,
    expires_in: data.expires_in ?? 3600,
    expires_at: data.expires_at,
    token_type: "bearer",
    user: { id: user.id },
  };
}

async function handleLogin(body: Record<string, unknown>): Promise<Response> {
  const nickname = cleanText(body.nickname, 40);
  const password = typeof body.password === "string" ? body.password : "";
  if (nickname.length < 3 || password.length < 1) {
    return json({ error: "Введите игровой ник и пароль" }, 400);
  }
  const lookupRes = await serviceRpc("dc_auth_lookup", { p_nickname: nickname });
  if (!lookupRes.ok) return json({ error: "Сервер авторизации временно недоступен" }, 503);
  const lookup = await lookupRes.json().catch(() => ({}));
  if (!lookup?.user_id) return json({ error: "Неверный игровой ник или пароль" }, 401);
  if (lookup.is_blocked) {
    const reason = cleanText(lookup.blocked_reason, 300) || "нарушение правил";
    return json({ error: `Аккаунт заблокирован: ${reason}` }, 403);
  }
  const email = await getEmailByUserId(lookup.user_id);
  if (!email) return json({ error: "Неверный игровой ник или пароль" }, 401);
  const login = await verifyPassword(email, password);
  if (!login.ok) {
    if (login.status === 429) {
      return json({ error: "Слишком много попыток входа. Повторите позже." }, 429);
    }
    return json({ error: "Неверный игровой ник или пароль" }, 401);
  }
  if (login.data.user.id !== lookup.user_id) {
    return json({ error: "Неверный игровой ник или пароль" }, 401);
  }
  return json({ ok: true, session: sanitizeSession(login.data) });
}

async function handleAdminLogin(body: Record<string, unknown>): Promise<Response> {
  const adminName = cleanText(body.admin_name, 40);
  const password = typeof body.password === "string" ? body.password : "";
  if (adminName.length < 3 || password.length < 1) {
    return json({ error: "Введите имя администратора и пароль" }, 400);
  }
  const res = await serviceFetch("/rest/v1/dc_admin_account?select=admin_name,admin_user_id&limit=1");
  if (!res.ok) return json({ error: "Сервер авторизации временно недоступен" }, 503);
  const rows = await res.json().catch(() => []);
  const account = Array.isArray(rows) ? rows[0] : null;
  if (!account?.admin_user_id || String(account.admin_name).toLowerCase() !== adminName.toLowerCase()) {
    return json({ error: "Неверное имя администратора или пароль" }, 401);
  }
  const email = await getEmailByUserId(account.admin_user_id);
  if (!email) return json({ error: "Учётная запись владельца не настроена" }, 403);
  const login = await verifyPassword(email, password);
  if (!login.ok || login.data.user.id !== account.admin_user_id) {
    if (login.status === 429) {
      return json({ error: "Слишком много попыток входа. Повторите позже." }, 429);
    }
    return json({ error: "Неверное имя администратора или пароль" }, 401);
  }
  return json({
    ok: true,
    admin: { name: account.admin_name },
    session: sanitizeSession(login.data),
  });
}

async function handleRecover(body: Record<string, unknown>): Promise<Response> {
  const email = cleanText(body.email, 254).toLowerCase();
  if (!isValidEmail(email)) return json({ error: "Введите корректный адрес электронной почты" }, 400);
  const res = await anonFetch("/auth/v1/recover", {
    method: "POST",
    body: JSON.stringify({ email }),
  });
  if (res.status === 429) {
    return json({ error: "Слишком много запросов. Повторите позже." }, 429);
  }
  if (!res.ok) {
    return json({ error: "Не удалось отправить письмо. Попробуйте позже." }, 502);
  }
  // Одинаковый ответ скрывает, зарегистрирована ли почта.
  return json({ ok: true });
}

async function handleUpdateProfile(req: Request, body: Record<string, unknown>): Promise<Response> {
  const authHeader = req.headers.get("Authorization") ?? "";
  const token = authHeader.toLowerCase().startsWith("bearer ") ? authHeader.slice(7).trim() : "";
  if (!token) return json({ error: "Требуется авторизация" }, 401);
  const userRes = await anonFetch("/auth/v1/user", {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!userRes.ok) return json({ error: "Сессия истекла. Войдите снова." }, 401);
  const user = await userRes.json().catch(() => ({}));
  const userId = user?.id;
  const email = user?.email;
  if (!userId || !email) return json({ error: "Требуется авторизация" }, 401);

  const password = typeof body.password === "string" ? body.password : "";
  const nickname = cleanText(body.nickname, 20);
  const playerId = cleanText(body.player_id, 20);
  if (!password) return json({ error: "Введите текущий пароль для подтверждения изменений" }, 400);
  if (nickname.length < 3) return json({ error: "Введите игровой ник: минимум 3 символа" }, 400);
  if (playerId.length < 4) return json({ error: "Введите ID игрока Standoff 2: минимум 4 символа" }, 400);

  const verify = await verifyPassword(email, password);
  if (!verify.ok) return json({ error: "Неверный пароль" }, 401);
  if (verify.data.user.id !== userId) return json({ error: "Неверный пароль" }, 401);

  const updateRes = await serviceRpc("dc_update_profile_service", {
    p_user_id: userId,
    p_nickname: nickname,
    p_player_id: playerId,
  });
  const text = await updateRes.text().catch(() => "");
  if (!updateRes.ok) {
    let message = "Не удалось изменить профиль";
    try {
      const err = JSON.parse(text);
      if (typeof err?.message === "string") message = err.message;
    } catch (_) { /* ignore parse */ }
    return json({ error: message }, 400);
  }
  let profile: Record<string, unknown> = {};
  try {
    profile = JSON.parse(text);
  } catch (_) { /* ignore parse */ }
  return json({
    ok: true,
    profile: {
      nickname: profile.nickname ?? nickname,
      player_id: profile.player_id ?? playerId,
    },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "Метод не поддерживается" }, 405);
  if (!SUPABASE_URL || !SERVICE_KEY || !ANON_KEY) {
    return json({ error: "Сервер авторизации не настроен" }, 503);
  }
  let body: Record<string, unknown> = {};
  try {
    body = await req.json();
  } catch (_) {
    return json({ error: "Некорректный запрос" }, 400);
  }
  const action = cleanText(body.action, 32).toLowerCase();
  try {
    switch (action) {
      case "login":
        return await handleLogin(body);
      case "admin_login":
        return await handleAdminLogin(body);
      case "recover":
        return await handleRecover(body);
      case "update_profile":
        return await handleUpdateProfile(req, body);
      case "health":
        return json({ ok: true, service: "duelcove-auth" });
      default:
        return json({ error: "Неизвестное действие" }, 400);
    }
  } catch (_) {
    // Никаких секретов и тел запросов в логах.
    console.error("dc-auth: internal error");
    return json({ error: "Ошибка сервера авторизации. Повторите позже." }, 500);
  }
});
