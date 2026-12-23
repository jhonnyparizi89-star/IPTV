import assert from "node:assert/strict";
import test from "node:test";
import { parseXmltv } from "./xmltv.js";
import { xtreamSeriesDetails } from "./xtream.js";
import { SourceRecord } from "./types.js";
import { verifyAdminToken } from "./adminAuth.js";
import crypto from "node:crypto";

test("XMLTV filtra canal, decodifica texto e converte fuso", () => {
  const xml = `<tv><programme start="20261223120000 -0300" stop="20261223130000 -0300" channel="abc"><title>Notícias &amp; Mais</title><desc>Ao vivo</desc></programme><programme start="20261223120000 -0300" stop="20261223130000 -0300" channel="outro"><title>Outro</title></programme></tv>`;
  assert.deepEqual(parseXmltv(xml, "abc"), [{ title: "Notícias & Mais", start: "2026-12-23T15:00:00.000Z", end: "2026-12-23T16:00:00.000Z", description: "Ao vivo" }]);
});

test("JWT administrativo aceita assinatura válida e rejeita token alterado", () => {
  const secret = crypto.randomBytes(32).toString("hex");
  const db = { adminAuth: { username: "admin", salt: "", passwordHash: "", jwtSecret: secret } } as any;
  const header = Buffer.from(JSON.stringify({ alg: "HS256", typ: "JWT" })).toString("base64url");
  const payload = Buffer.from(JSON.stringify({ sub: "admin", exp: Math.floor(Date.now() / 1000) + 60 })).toString("base64url");
  const signature = crypto.createHmac("sha256", Buffer.from(secret, "hex")).update(`${header}.${payload}`).digest("base64url");
  assert.equal(verifyAdminToken(`${header}.${payload}.${signature}`, db), true);
  assert.equal(verifyAdminToken(`${header}.${payload}.invalid`, db), false);
});

test("Xtream transforma temporadas e episódios em URLs de reprodução", async () => {
  const source: SourceRecord = { id: "src", name: "Teste", sourceType: "xtream", url: "https://example.com/", username: "user", password: "pass", createdAt: "" };
  const original = globalThis.fetch;
  globalThis.fetch = async (input) => {
    const url = new URL(String(input));
    assert.equal(url.searchParams.get("action"), "get_series_info");
    assert.equal(url.searchParams.get("series_id"), "7");
    return new Response(JSON.stringify({ info: { name: "Série", cover: "https://example.com/cover.jpg" }, episodes: { "1": [{ id: "42", title: "Piloto", episode_num: 1, container_extension: "mp4", info: { duration_secs: 60 } }] } }));
  };
  try {
    const details = await xtreamSeriesDetails(source, "series_x_7");
    assert.equal(details?.seasons[0].episodes[0].durationMs, 60000);
    assert.equal(details?.seasons[0].episodes[0].streamUrl, "https://example.com/series/user/pass/42.mp4");
  } finally { globalThis.fetch = original; }
});
