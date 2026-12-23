import { gunzipSync } from "node:zlib";

export interface EpgProgram { title: string; start: string; end: string; description: string }

function decodeXml(value: string): string {
  return value.replace(/&(#x[0-9a-f]+|#\d+|amp|lt|gt|quot|apos);/gi, (match, entity: string) => {
    const named: Record<string, string> = { amp: "&", lt: "<", gt: ">", quot: '"', apos: "'" };
    if (named[entity.toLowerCase()]) return named[entity.toLowerCase()];
    const code = entity.startsWith("#x") ? parseInt(entity.slice(2), 16) : parseInt(entity.slice(1), 10);
    return Number.isInteger(code) && code >= 0 && code <= 0x10ffff ? String.fromCodePoint(code) : match;
  });
}

function attr(tag: string, key: string): string {
  return decodeXml(new RegExp(`\\b${key}=["']([^"']*)["']`, "i").exec(tag)?.[1] ?? "");
}

function field(body: string, key: string): string {
  const match = new RegExp(`<${key}(?:\\s[^>]*)?>([\\s\\S]*?)<\\/${key}>`, "i").exec(body);
  return decodeXml((match?.[1] ?? "").replace(/<[^>]*>/g, "").trim());
}

export function xmltvDate(value: string): string | null {
  const match = /^(\d{4})(\d{2})(\d{2})(\d{2})(\d{2})(\d{2})?\s*([+-]\d{4})?$/.exec(value.trim());
  if (!match) return null;
  const [, y, mo, d, h, mi, s, zone] = match;
  const offset = zone ? (zone[0] === "+" ? 1 : -1) * (Number(zone.slice(1, 3)) * 60 + Number(zone.slice(3, 5))) : 0;
  const date = new Date(Date.UTC(Number(y), Number(mo) - 1, Number(d), Number(h), Number(mi), Number(s || 0)) - offset * 60000);
  return Number.isNaN(date.valueOf()) ? null : date.toISOString();
}

export function parseXmltv(xml: string, channelId: string): EpgProgram[] {
  if (!/<tv(?:\s|>)/i.test(xml)) throw new Error("INVALID_XMLTV");
  const programs: EpgProgram[] = [];
  const regex = /<programme\b([^>]*)>([\s\S]*?)<\/programme>/gi;
  for (const match of xml.matchAll(regex)) {
    if (attr(match[1], "channel") !== channelId) continue;
    const start = xmltvDate(attr(match[1], "start"));
    const end = xmltvDate(attr(match[1], "stop"));
    if (!start || !end) continue;
    programs.push({ title: field(match[2], "title"), start, end, description: field(match[2], "desc") });
  }
  return programs.sort((a, b) => a.start.localeCompare(b.start));
}

export async function loadXmltv(urlText: string, channelId: string): Promise<EpgProgram[]> {
  const url = new URL(urlText);
  if (!["http:", "https:"].includes(url.protocol)) throw new Error("INVALID_EPG_URL");
  const response = await fetch(url, { signal: AbortSignal.timeout(15000), redirect: "error" });
  if (!response.ok || Number(response.headers.get("content-length")) > 20_000_000) throw new Error("EPG_UNAVAILABLE");
  const compressed = Buffer.from(await response.arrayBuffer());
  if (compressed.length > 20_000_000) throw new Error("EPG_TOO_LARGE");
  const data = compressed[0] === 0x1f && compressed[1] === 0x8b
    ? gunzipSync(compressed, { maxOutputLength: 50_000_000 }) : compressed;
  if (data.length > 50_000_000) throw new Error("EPG_TOO_LARGE");
  return parseXmltv(data.toString("utf8"), channelId);
}
