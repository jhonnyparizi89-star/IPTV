import crypto from "node:crypto";
import { DatabaseState } from "./types.js";
import { loadDb, saveDb } from "./store.js";

const encode = (value: object): string => Buffer.from(JSON.stringify(value)).toString("base64url");

export function ensureAdmin(): void {
  const db = loadDb();
  if (db.adminAuth) return;
  const password = process.env.ADMIN_PASSWORD || crypto.randomBytes(18).toString("base64url");
  const salt = crypto.randomBytes(16).toString("hex");
  db.adminAuth = {
    username: process.env.ADMIN_USERNAME || "admin",
    salt,
    passwordHash: crypto.scryptSync(password, salt, 64).toString("hex"),
    jwtSecret: crypto.randomBytes(32).toString("hex")
  };
  saveDb(db);
  if (!process.env.ADMIN_PASSWORD) console.log(`Senha inicial do painel (guarde-a): ${password}`);
}

export function login(username: string, password: string): string | null {
  const auth = loadDb().adminAuth;
  if (!auth || username !== auth.username) return null;
  const expected = Buffer.from(auth.passwordHash, "hex");
  const actual = crypto.scryptSync(password, auth.salt, expected.length);
  if (!crypto.timingSafeEqual(expected, actual)) return null;
  const header = encode({ alg: "HS256", typ: "JWT" });
  const payload = encode({ sub: auth.username, iat: Math.floor(Date.now() / 1000), exp: Math.floor(Date.now() / 1000) + 28800 });
  const signature = crypto.createHmac("sha256", Buffer.from(auth.jwtSecret, "hex")).update(`${header}.${payload}`).digest("base64url");
  return `${header}.${payload}.${signature}`;
}

export function verifyAdminToken(token: string, db: DatabaseState): boolean {
  const auth = db.adminAuth;
  if (!auth) return false;
  const parts = token.split(".");
  if (parts.length !== 3) return false;
  const [header, payload, signature] = parts;
  try {
    const headerData = JSON.parse(Buffer.from(header, "base64url").toString("utf8"));
    const data = JSON.parse(Buffer.from(payload, "base64url").toString("utf8"));
    if (headerData.alg !== "HS256" || data.sub !== auth.username || !Number.isInteger(data.exp) || data.exp <= Date.now() / 1000) return false;
    const expected = crypto.createHmac("sha256", Buffer.from(auth.jwtSecret, "hex")).update(`${header}.${payload}`).digest();
    const actual = Buffer.from(signature, "base64url");
    return expected.length === actual.length && crypto.timingSafeEqual(expected, actual);
  } catch { return false; }
}
