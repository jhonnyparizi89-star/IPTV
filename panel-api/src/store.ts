import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { AppConfigRecord, DatabaseState, DevicePlatform, DeviceRecord, SourceType } from "./types.js";

const DATA_DIR = path.resolve(process.cwd(), "data");
const DB_PATH = path.join(DATA_DIR, "db.json");

export const DEFAULT_APP_CONFIG: AppConfigRecord = {
  theme: "tema2",
  brandName: "ATV",
  bannerUrl: "",
  bannerTitle: "Destaque"
};

const DEFAULT_DB: DatabaseState = {
  devices: [],
  users: [
    {
      id: "usr_demo",
      name: "Cliente Demonstração",
      expiresAt: "2027-12-31T23:59:59.000Z",
      createdAt: new Date().toISOString()
    }
  ],
  sources: [
    {
      id: "src_demo",
      name: "Lista Exemplo (Autorizada)",
      sourceType: "m3u",
      url: "https://example.com/playlist.m3u8",
      createdAt: new Date().toISOString()
    }
  ],
  favorites: [],
  progress: [],
  appConfig: { ...DEFAULT_APP_CONFIG }
};

export function loadDb(): DatabaseState {
  if (!fs.existsSync(DATA_DIR)) {
    fs.mkdirSync(DATA_DIR, { recursive: true });
  }
  if (!fs.existsSync(DB_PATH)) {
    fs.writeFileSync(DB_PATH, JSON.stringify(DEFAULT_DB, null, 2), "utf-8");
    return structuredClone(DEFAULT_DB);
  }
  const raw = fs.readFileSync(DB_PATH, "utf-8");
  const parsed = JSON.parse(raw) as DatabaseState;
  if (!parsed.appConfig) {
    parsed.appConfig = { ...DEFAULT_APP_CONFIG };
  }
  return parsed;
}

export function saveDb(state: DatabaseState): void {
  if (!fs.existsSync(DATA_DIR)) {
    fs.mkdirSync(DATA_DIR, { recursive: true });
  }
  fs.writeFileSync(DB_PATH, JSON.stringify(state, null, 2), "utf-8");
}

export function generatePairingCode(): string {
  return String(crypto.randomInt(100000, 999999));
}

export function generateToken(): string {
  return "dev_" + crypto.randomBytes(18).toString("hex");
}

export function upsertDevice(
  db: DatabaseState,
  input: {
    deviceId: string;
    deviceName: string;
    platform: DevicePlatform;
    appVersion: string;
  }
): DeviceRecord {
  const now = new Date().toISOString();
  const existing = db.devices.find((d) => d.deviceId === input.deviceId);
  if (existing) {
    existing.deviceName = input.deviceName || existing.deviceName;
    existing.platform = input.platform || existing.platform;
    existing.appVersion = input.appVersion || existing.appVersion;
    existing.updatedAt = now;
    return existing;
  }

  const record: DeviceRecord = {
    deviceId: input.deviceId,
    deviceName: input.deviceName || "Dispositivo Android",
    platform: input.platform || "tv",
    appVersion: input.appVersion || "1.0.0",
    pairingCode: generatePairingCode(),
    status: "pending",
    createdAt: now,
    updatedAt: now
  };
  db.devices.push(record);
  return record;
}

export function createUser(db: DatabaseState, name: string, expiresAt: string) {
  const user = {
    id: "usr_" + crypto.randomBytes(4).toString("hex"),
    name,
    expiresAt,
    createdAt: new Date().toISOString()
  };
  db.users.push(user);
  return user;
}

export function createSource(
  db: DatabaseState,
  input: {
    name: string;
    sourceType: SourceType;
    url: string;
    username?: string;
    password?: string;
    epgUrl?: string;
  }
) {
  const source = {
    id: "src_" + crypto.randomBytes(4).toString("hex"),
    name: input.name,
    sourceType: input.sourceType,
    url: input.url,
    username: input.username,
    password: input.password,
    epgUrl: input.epgUrl,
    createdAt: new Date().toISOString()
  };
  db.sources.push(source);
  return source;
}
