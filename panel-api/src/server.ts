import path from "node:path";
import express, { NextFunction, Request, Response } from "express";
import cors from "cors";
import {
  createSource,
  createUser,
  DEFAULT_APP_CONFIG,
  generateToken,
  loadDb,
  saveDb,
  upsertDevice
} from "./store.js";
import { DeviceRecord } from "./types.js";
import { loadM3u, m3uEpgUrl } from "./m3u.js";
import { xtreamLive, xtreamSeries, xtreamSeriesDetails, xtreamVod } from "./xtream.js";
import { loadXmltv } from "./xmltv.js";
import { ensureAdmin, login, verifyAdminToken } from "./adminAuth.js";

const app = express();
const PORT = Number(process.env.PORT || 3000);

app.use(cors());
app.use(express.json());
app.use(express.static(path.resolve(process.cwd(), "public")));
ensureAdmin();

interface AuthedRequest extends Request {
  device?: DeviceRecord;
}

function requireDeviceToken(req: AuthedRequest, res: Response, next: NextFunction) {
  const header = req.headers.authorization || "";
  const token = header.startsWith("Bearer ") ? header.slice(7).trim() : "";
  if (!token) {
    res.status(401).json({ error: "UNAUTHORIZED", message: "Token não informado." });
    return;
  }
  const db = loadDb();
  const device = db.devices.find((d) => d.token === token && d.status === "active");
  if (!device) {
    res.status(401).json({ error: "INVALID_TOKEN", message: "Dispositivo não autorizado ou bloqueado." });
    return;
  }
  req.device = device;
  next();
}

app.get("/api/v1/health", (_req, res) => {
  res.json({ ok: true, service: "iptv-panel-api", timestamp: new Date().toISOString() });
});

app.post("/api/v1/devices/register", (req, res) => {
  const { deviceId, deviceName, platform, appVersion } = req.body ?? {};
  if (!deviceId || typeof deviceId !== "string") {
    res.status(400).json({ error: "INVALID_DEVICE_ID", message: "deviceId é obrigatório." });
    return;
  }

  const db = loadDb();
  const device = upsertDevice(db, {
    deviceId: deviceId.trim(),
    deviceName: typeof deviceName === "string" ? deviceName.trim() : "Dispositivo Android",
    platform: platform === "mobile" ? "mobile" : "tv",
    appVersion: typeof appVersion === "string" ? appVersion.trim() : "1.0.0"
  });
  saveDb(db);

  res.json({
    deviceId: device.deviceId,
    pairingCode: device.pairingCode,
    status: device.status
  });
});

app.get("/api/v1/devices/:deviceId/status", (req, res) => {
  const db = loadDb();
  const device = db.devices.find((d) => d.deviceId === req.params.deviceId);
  if (!device) {
    res.status(404).json({ error: "DEVICE_NOT_FOUND", message: "Dispositivo não encontrado." });
    return;
  }

  const user = db.users.find((u) => u.id === device.userId);
  const source = db.sources.find((s) => s.id === device.sourceId);

  res.json({
    deviceId: device.deviceId,
    pairingCode: device.pairingCode,
    status: device.status,
    token: device.status === "active" ? device.token : undefined,
    user: device.status === "active" && user ? { id: user.id, name: user.name, expiresAt: user.expiresAt } : undefined,
    playlist:
      device.status === "active" && source
        ? { id: source.id, name: source.name, sourceType: source.sourceType }
        : undefined,
    appConfig:
      device.status === "active"
        ? (db.appConfig ?? DEFAULT_APP_CONFIG)
        : undefined
  });
});

app.get("/api/v1/catalog/live", requireDeviceToken, async (req: AuthedRequest, res) => {
  const db = loadDb();
  const source = db.sources.find((item) => item.id === req.device?.sourceId);
  if (!source) {
    res.status(422).json({ error: "SOURCE_NOT_CONFIGURED", message: "Configure uma fonte para este dispositivo." });
    return;
  }
  try {
    if (source.sourceType === "xtream") {
      res.json(await xtreamLive(source));
      return;
    }
    const channels = await loadM3u(source.url);
    const groups = new Map<string, typeof channels>();
    for (const channel of channels) {
      const list = groups.get(channel.category) ?? [];
      list.push(channel);
      groups.set(channel.category, list);
    }
    res.json({ categories: [...groups].map(([name, items]) => ({
      id: `cat_${Buffer.from(name).toString("hex")}`,
      name,
      channels: items.map(({ category: _category, ...item }) => item)
    })) });
  } catch {
    res.status(502).json({ error: "SOURCE_UNAVAILABLE", message: "Não foi possível carregar a lista M3U." });
  }
});

app.get("/api/v1/catalog/vod", requireDeviceToken, async (req: AuthedRequest, res) => {
  const db = loadDb();
  const source = db.sources.find((item) => item.id === req.device?.sourceId);
  if (!source) { res.status(422).json({ error: "SOURCE_NOT_CONFIGURED", message: "Configure uma fonte." }); return; }
  if (source.sourceType === "m3u") { res.json({ items: [] }); return; }
  try { res.json(await xtreamVod(source)); }
  catch { res.status(502).json({ error: "SOURCE_UNAVAILABLE", message: "Não foi possível carregar os filmes." }); }
});

app.get("/api/v1/catalog/series", requireDeviceToken, async (req: AuthedRequest, res) => {
  const db = loadDb();
  const source = db.sources.find((item) => item.id === req.device?.sourceId);
  if (!source) { res.status(422).json({ error: "SOURCE_NOT_CONFIGURED", message: "Configure uma fonte." }); return; }
  if (source.sourceType === "m3u") { res.json({ items: [] }); return; }
  try { res.json(await xtreamSeries(source)); }
  catch { res.status(502).json({ error: "SOURCE_UNAVAILABLE", message: "Não foi possível carregar as séries." }); }
});

app.get("/api/v1/catalog/series/:id", requireDeviceToken, async (req: AuthedRequest, res) => {
  const db = loadDb();
  const source = db.sources.find((item) => item.id === req.device?.sourceId);
  if (!source) { res.status(422).json({ error: "SOURCE_NOT_CONFIGURED", message: "Configure uma fonte." }); return; }
  if (source.sourceType !== "xtream") { res.status(422).json({ error: "SOURCE_NOT_SUPPORTED", message: "Detalhes de séries exigem fonte Xtream." }); return; }
  try {
    const details = await xtreamSeriesDetails(source, String(req.params.id));
    if (!details) { res.status(404).json({ error: "SERIES_NOT_FOUND", message: "Série não encontrada." }); return; }
    res.json(details);
  } catch { res.status(502).json({ error: "SOURCE_UNAVAILABLE", message: "Não foi possível carregar a série." }); }
});

app.get("/api/v1/epg", requireDeviceToken, async (req: AuthedRequest, res) => {
  const channelId = String(req.query.channelId || "").trim();
  if (!channelId) { res.status(400).json({ error: "INVALID_CHANNEL_ID", message: "channelId é obrigatório." }); return; }
  const db = loadDb();
  const source = db.sources.find((item) => item.id === req.device?.sourceId);
  if (!source) { res.status(422).json({ error: "SOURCE_NOT_CONFIGURED", message: "Configure uma fonte." }); return; }
  try {
    let epgId = channelId;
    let epgUrl = source.epgUrl;
    if (source.sourceType === "m3u") {
      if (!epgUrl) epgUrl = await m3uEpgUrl(source.url);
      if (channelId.startsWith("ch_")) epgId = (await loadM3u(source.url)).find((channel) => channel.id === channelId)?.epgId || channelId;
    } else if (channelId.startsWith("ch_x_")) {
      const live = await xtreamLive(source);
      epgId = String(live.categories.flatMap((category) => category.channels).find((channel) => channel.id === channelId)?.epgId || channelId);
    }
    if (!epgUrl) { res.json({ channelId, programs: [] }); return; }
    res.json({ channelId, programs: await loadXmltv(epgUrl, epgId) });
  } catch { res.status(502).json({ error: "EPG_UNAVAILABLE", message: "Não foi possível carregar o guia." }); }
});

app.get("/api/v1/user/favorites", requireDeviceToken, (req: AuthedRequest, res) => {
  const db = loadDb();
  const userId = req.device?.userId;
  res.json({ items: db.favorites.filter((f) => f.userId === userId) });
});

app.put("/api/v1/user/favorites", requireDeviceToken, (req: AuthedRequest, res) => {
  const userId = req.device?.userId;
  const { itemId, type, favorite } = req.body ?? {};
  if (!userId || !itemId || !type) {
    res.status(400).json({ error: "INVALID_BODY", message: "itemId e type são obrigatórios." });
    return;
  }

  const db = loadDb();
  db.favorites = db.favorites.filter((f) => !(f.userId === userId && f.itemId === itemId));
  if (favorite !== false) {
    db.favorites.push({ userId, itemId, type });
  }
  saveDb(db);
  res.json({ ok: true });
});

app.get("/api/v1/user/progress", requireDeviceToken, (req: AuthedRequest, res) => {
  const db = loadDb();
  const userId = req.device?.userId;
  res.json({ items: db.progress.filter((p) => p.userId === userId) });
});

app.put("/api/v1/user/progress", requireDeviceToken, (req: AuthedRequest, res) => {
  const userId = req.device?.userId;
  const { itemId, positionMs, durationMs } = req.body ?? {};
  if (!userId || !itemId || typeof positionMs !== "number") {
    res.status(400).json({ error: "INVALID_BODY", message: "itemId e positionMs são obrigatórios." });
    return;
  }

  const db = loadDb();
  const existing = db.progress.find((p) => p.userId === userId && p.itemId === itemId);
  const now = new Date().toISOString();
  if (existing) {
    existing.positionMs = positionMs;
    existing.durationMs = typeof durationMs === "number" ? durationMs : existing.durationMs;
    existing.updatedAt = now;
  } else {
    db.progress.push({
      userId,
      itemId,
      positionMs,
      durationMs: typeof durationMs === "number" ? durationMs : 0,
      updatedAt: now
    });
  }
  saveDb(db);
  res.json({ ok: true });
});

// --- Rotas Administrativas do Painel ---
app.post("/api/v1/admin/login", (req, res) => {
  const { username, password } = req.body ?? {};
  if (typeof username !== "string" || typeof password !== "string") { res.status(400).json({ error: "INVALID_BODY", message: "Informe usuário e senha." }); return; }
  const token = login(username, password);
  if (!token) { res.status(401).json({ error: "INVALID_CREDENTIALS", message: "Usuário ou senha inválidos." }); return; }
  res.json({ token, expiresIn: 28800 });
});

app.use("/api/v1/admin", (req, res, next) => {
  const token = req.headers.authorization?.replace(/^Bearer\s+/i, "") || "";
  if (!verifyAdminToken(token, loadDb())) { res.status(401).json({ error: "UNAUTHORIZED", message: "Acesso administrativo não autorizado." }); return; }
  next();
});

app.get("/api/v1/admin/overview", (_req, res) => {
  const db = loadDb();
  res.json({
    devices: db.devices,
    users: db.users,
    sources: db.sources,
    appConfig: db.appConfig ?? DEFAULT_APP_CONFIG
  });
});

app.put("/api/v1/admin/config", (req, res) => {
  const { theme, brandName, bannerUrl, bannerTitle } = req.body ?? {};
  const db = loadDb();
  const current = db.appConfig ?? { ...DEFAULT_APP_CONFIG };
  db.appConfig = {
    theme: typeof theme === "string" && theme.trim() ? theme.trim() : current.theme,
    brandName: typeof brandName === "string" && brandName.trim() ? brandName.trim() : current.brandName,
    bannerUrl: typeof bannerUrl === "string" ? bannerUrl.trim() : current.bannerUrl,
    bannerTitle: typeof bannerTitle === "string" && bannerTitle.trim() ? bannerTitle.trim() : current.bannerTitle
  };
  saveDb(db);
  res.json(db.appConfig);
});

app.post("/api/v1/admin/users", (req, res) => {
  const { name, expiresAt } = req.body ?? {};
  if (!name || typeof name !== "string") {
    res.status(400).json({ error: "INVALID_NAME", message: "Nome do usuário é obrigatório." });
    return;
  }
  const db = loadDb();
  const user = createUser(
    db,
    name.trim(),
    typeof expiresAt === "string" && expiresAt ? expiresAt : "2027-12-31T23:59:59.000Z"
  );
  saveDb(db);
  res.status(201).json(user);
});

app.post("/api/v1/admin/sources", (req, res) => {
  const { name, sourceType, url, username, password, epgUrl } = req.body ?? {};
  if (!name || !url) {
    res.status(400).json({ error: "INVALID_SOURCE", message: "Nome e URL são obrigatórios." });
    return;
  }
  const db = loadDb();
  const source = createSource(db, {
    name: String(name).trim(),
    sourceType: sourceType === "xtream" ? "xtream" : "m3u",
    url: String(url).trim(),
    username: username ? String(username).trim() : undefined,
    password: password ? String(password).trim() : undefined,
    epgUrl: epgUrl ? String(epgUrl).trim() : undefined
  });
  saveDb(db);
  res.status(201).json(source);
});

app.post("/api/v1/admin/devices/:deviceId/activate", (req, res) => {
  const { userId, sourceId } = req.body ?? {};
  const db = loadDb();
  const device = db.devices.find((d) => d.deviceId === req.params.deviceId);
  if (!device) {
    res.status(404).json({ error: "DEVICE_NOT_FOUND", message: "Dispositivo não encontrado." });
    return;
  }
  device.status = "active";
  device.userId = userId || db.users[0]?.id;
  device.sourceId = sourceId || db.sources[0]?.id;
  device.token = device.token || generateToken();
  device.updatedAt = new Date().toISOString();
  saveDb(db);
  res.json(device);
});

app.post("/api/v1/admin/devices/:deviceId/block", (req, res) => {
  const db = loadDb();
  const device = db.devices.find((d) => d.deviceId === req.params.deviceId);
  if (!device) {
    res.status(404).json({ error: "DEVICE_NOT_FOUND", message: "Dispositivo não encontrado." });
    return;
  }
  device.status = "blocked";
  device.updatedAt = new Date().toISOString();
  saveDb(db);
  res.json(device);
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`IPTV Panel & API rodando em 0.0.0.0:${PORT}`);
});
