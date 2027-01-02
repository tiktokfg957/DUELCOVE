// DUELCOVE · Edge Function dc-auth · версия 0.5.0
// Серверная авторизация: регистрация по игровому нику, Standoff 2 ID и паролю,
// вход по нику и паролю, отдельный вход администратора DUELCOVE и безопасное
// изменение профиля. Почта создаётся только как внутренний идентификатор
// Supabase Auth и никогда не возвращается клиенту и не пишется в логи.
// Пароли хранит только Supabase Auth (bcrypt). Секреты используются только на сервере.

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

function isValidNickname(value: string): boolean {
  return value.length >= 3 && value.length <= 20 && /^[A-Za-zА-Яа-яЁё0-9_-]+$/.test(value);
}

function isValidPlayerId(value: string): boolean {
  return value.length >= 4 && value.length <= 20 && /^[A-Za-z0-9_-]+$/.test(value);
}

function passwordProblem(password: string): string | null {
  if (password.length === 0) return "Введите пароль";
  if (password.length < 8) return "Пароль слишком короткий: минимум 8 символов";
  if (password.length > 72) return "Пароль слишком длинный: максимум 72 символа";
  if (!/[A-Za-zА-Яа-яЁё]/.test(password)) return "Пароль должен содержать хотя бы одну букву";
  if (!/[0-9]/.test(password)) return "Пароль должен содержать хотя бы одну цифру";
  return null;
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

async function cleanupAuthUser(userId: string): Promise<void> {
  try {
    await serviceFetch(`/auth/v1/admin/users/${encodeURIComponent(userId)}`, { method: "DELETE" });
  } catch (_) { /* ignore cleanup error */ }
}

/**
 * Регистрация без почты: ник, Standoff 2 ID, пароль.
 * Сервер проверяет все поля и уникальность, создаёт пользователя Supabase Auth
 * с внутренним (невидимым) адресом и профиль в dc_profiles, затем сразу выдаёт сессию.
 */
async function handleRegister(body: Record<string, unknown>): Promise<Response> {
  const nickname = cleanText(body.nickname, 40);
  const playerId = cleanText(body.player_id, 40);
  const password = typeof body.password === "string" ? body.password : "";
  const passwordRepeat = typeof body.password_repeat === "string" ? body.password_repeat : "";

  if (nickname.length === 0) return json({ error: "Введите игровой никнейм" }, 400);
  if (!isValidNickname(nickname)) {
    return json({ error: "Некорректный игровой ник: 3–20 символов, буквы, цифры, дефис и подчёркивание" }, 400);
  }
  if (playerId.length === 0) return json({ error: "Введите ID игрока Standoff 2" }, 400);
  if (!isValidPlayerId(playerId)) {
    return json({ error: "Некорректный ID игрока Standoff 2: 4–20 символов, буквы, цифры, дефис и подчёркивание" }, 400);
  }
  const pwdProblem = passwordProblem(password);
  if (pwdProblem) return json({ error: pwdProblem }, 400);
  if (password !== passwordRepeat) return json({ error: "Пароли не совпадают" }, 400);

  // Предварительная проверка уникальности (окончательную гарантируют уникальные индексы).
  const nickLookupRes = await serviceRpc("dc_auth_lookup", { p_nickname: nickname });
  if (!nickLookupRes.ok) return json({ error: "Сервер авторизации временно недоступен" }, 503);
  const nickLookup = await nickLookupRes.json().catch(() => ({}));
  if (nickLookup?.user_id) return json({ error: "Игровой ник уже занят" }, 409);

  const playerLookupRes = await serviceRpc("dc_auth_lookup_player", { p_player_id: playerId });
  if (!playerLookupRes.ok) return json({ error: "Сервер авторизации временно недоступен" }, 503);
  const playerLookup = await playerLookupRes.json().catch(() => ({}));
  if (playerLookup?.user_id) return json({ error: "Игровой ID уже привязан к другому аккаунту" }, 409);

  const internalEmail = `player-${crypto.randomUUID()}@id.duelcove.app`;
  const createRes = await serviceFetch("/auth/v1/admin/users", {
    method: "POST",
    body: JSON.stringify({
      email: internalEmail,
      password,
      email_confirm: true,
      user_metadata: { nickname, player_id: playerId },
    }),
  });
  const createdText = await createRes.text().catch(() => "");
  if (!createRes.ok) {
    let message = "Не удалось создать аккаунт. Повторите попытку.";
    try {
      const err = JSON.parse(createdText);
      if (typeof err?.msg === "string" && /registered|exists/i.test(err.msg)) {
        message = "Игровой ник уже занят";
      }
    } catch (_) { /* ignore parse */ }
    return json({ error: message }, 409);
  }
  let created: Record<string, unknown> = {};
  try {
    created = JSON.parse(createdText) as Record<string, unknown>;
  } catch (_) { /* ignore parse */ }
  const userId = cleanText((created.user as Record<string, unknown> | undefined)?.id ?? created.id, 64);
  if (!userId) return json({ error: "Не удалось создать аккаунт. Повторите попытку." }, 500);

  const now = Date.now();
  const profileRes = await serviceFetch("/rest/v1/dc_profiles", {
    method: "POST",
    headers: { Prefer: "return=representation" },
    body: JSON.stringify({
      user_id: userId,
      nickname,
      player_id: playerId,
      is_admin: false,
      is_blocked: false,
      blocked_reason: "",
      blocked_at: 0,
      created_at: now,
      updated_at: now,
    }),
  });
  if (!profileRes.ok) {
    const profileError = await profileRes.text().catch(() => "");
    await cleanupAuthUser(userId);
    const lower = profileError.toLowerCase();
    if (lower.includes("nickname")) return json({ error: "Игровой ник уже занят" }, 409);
    if (lower.includes("player_id")) return json({ error: "Игровой ID уже привязан к другому аккаунту" }, 409);
    return json({ error: "Не удалось создать профиль. Повторите попытку." }, 500);
  }

  const login = await verifyPassword(internalEmail, password);
  if (!login.ok || login.data.user.id !== userId) {
    await cleanupAuthUser(userId);
    return json({ error: "Аккаунт создан, но войти не удалось. Повторите попытку." }, 500);
  }
  return json({ ok: true, session: sanitizeSession(login.data) });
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
    const until = Number(lookup.blocked_until ?? 0);
    let term = "";
    if (until > 0) {
      const dt = new Date(until);
      term = ` до ${dt.toLocaleDateString("ru-RU")} ${dt.toLocaleTimeString("ru-RU", { hour: "2-digit", minute: "2-digit" })}`;
    }
    return json({ error: `Аккаунт заблокирован${term}: ${reason}` }, 403);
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

async function handleAdminChangePassword(req: Request, body: Record<string, unknown>): Promise<Response> {
  const authHeader = req.headers.get("Authorization") ?? "";
  const token = authHeader.toLowerCase().startsWith("bearer ") ? authHeader.slice(7).trim() : "";
  if (!token) return json({ error: "Требуется авторизация" }, 401);
  const userRes = await anonFetch("/auth/v1/user", { headers: { Authorization: `Bearer ${token}` } });
  if (!userRes.ok) return json({ error: "Сессия истекла. Войдите снова." }, 401);
  const user = await userRes.json().catch(() => ({}));
  const userId = typeof user?.id === "string" ? user.id : "";
  if (!userId) return json({ error: "Требуется авторизация" }, 401);
  const adminRes = await serviceFetch(`/rest/v1/dc_admin_account?select=admin_user_id&admin_user_id=eq.${encodeURIComponent(userId)}&limit=1`);
  const adminRows = await adminRes.json().catch(() => []);
  if (!adminRes.ok || !Array.isArray(adminRows) || adminRows.length === 0) {
    return json({ error: "Только владелец DUELCOVE может изменить пароль администратора" }, 403);
  }
  const currentPassword = typeof body.current_password === "string" ? body.current_password : "";
  const newPassword = typeof body.new_password === "string" ? body.new_password : "";
  const newPasswordRepeat = typeof body.new_password_repeat === "string" ? body.new_password_repeat : "";
  if (!currentPassword) return json({ error: "Введите текущий пароль" }, 400);
  const pwdProblem = passwordProblem(newPassword);
  if (pwdProblem) return json({ error: pwdProblem }, 400);
  if (newPassword !== newPasswordRepeat) return json({ error: "Пароли не совпадают" }, 400);
  const email = await getEmailByUserId(userId);
  if (!email) return json({ error: "Учётная запись владельца не найдена" }, 404);
  const verify = await verifyPassword(email, currentPassword);
  if (!verify.ok || verify.data.user.id !== userId) return json({ error: "Неверный текущий пароль" }, 401);
  const updateRes = await serviceFetch(`/auth/v1/admin/users/${encodeURIComponent(userId)}`, {
    method: "PUT",
    body: JSON.stringify({ password: newPassword }),
  });
  if (!updateRes.ok) return json({ error: "Не удалось изменить пароль. Повторите попытку." }, 500);
  return json({ ok: true });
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
      case "register":
        return await handleRegister(body);
      case "login":
        return await handleLogin(body);
      case "admin_login":
        return await handleAdminLogin(body);
      case "update_profile":
        return await handleUpdateProfile(req, body);
      case "admin_change_password":
        return await handleAdminChangePassword(req, body);
      case "health":
        return json({ ok: true, service: "duelcove-auth", version: "0.5.0" });
      default:
        return json({ error: "Неизвестное действие" }, 400);
    }
  } catch (_) {
    // Никаких секретов и тел запросов в логах.
    console.error("dc-auth: internal error");
    return json({ error: "Ошибка сервера авторизации. Повторите позже." }, 500);
  }
});
