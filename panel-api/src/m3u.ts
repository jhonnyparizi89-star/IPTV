import crypto from "node:crypto";

export interface M3uChannel {
  id: string;
  name: string;
  logoUrl: string;
  streamUrl: string;
  epgId?: string;
  category: string;
}

const attribute = (line: string, key: string): string => {
  const match = line.match(new RegExp(`${key}="([^"]*)"`, "i"));
  return match?.[1]?.trim() ?? "";
};

export function parseM3u(input: string): M3uChannel[] {
  const lines = input.replace(/^\uFEFF/, "").split(/\r?\n/).map((line) => line.trim());
  if (lines[0] !== "#EXTM3U") throw new Error("INVALID_M3U");
  const channels: M3uChannel[] = [];
  let info = "";
  let group = "";
  for (const line of lines.slice(1)) {
    if (line.startsWith("#EXTINF:")) {
      info = line;
      group = "";
    } else if (line.startsWith("#EXTGRP:")) {
      group = line.slice(8).trim();
    } else if (line && !line.startsWith("#") && info) {
      try {
        const url = new URL(line);
        if (!(["http:", "https:"].includes(url.protocol))) continue;
        const epgId = attribute(info, "tvg-id");
        const name = (info.slice(info.lastIndexOf(",") + 1).trim() || attribute(info, "tvg-name") || "Canal");
        const category = group || attribute(info, "group-title") || "Outros";
        channels.push({
          id: `ch_${crypto.createHash("sha256").update(`${epgId}|${line}`).digest("hex").slice(0, 16)}`,
          name,
          logoUrl: attribute(info, "tvg-logo"),
          streamUrl: line,
          ...(epgId ? { epgId } : {}),
          category
        });
      } catch { /* Ignore malformed stream URLs. */ }
      info = "";
      group = "";
    }
  }
  return channels;
}

export async function loadM3u(sourceUrl: string): Promise<M3uChannel[]> {
  const url = new URL(sourceUrl);
  if (!["http:", "https:"].includes(url.protocol)) throw new Error("INVALID_SOURCE_URL");
  const response = await fetch(url, { signal: AbortSignal.timeout(10000), redirect: "error" });
  if (!response.ok) throw new Error("SOURCE_UNAVAILABLE");
  if (Number(response.headers.get("content-length")) > 5_000_000) throw new Error("SOURCE_TOO_LARGE");
  const text = await response.text();
  if (text.length > 5_000_000) throw new Error("SOURCE_TOO_LARGE");
  return parseM3u(text);
}

export async function m3uEpgUrl(sourceUrl: string): Promise<string | undefined> {
  const url = new URL(sourceUrl);
  if (!["http:", "https:"].includes(url.protocol)) throw new Error("INVALID_SOURCE_URL");
  const response = await fetch(url, { signal: AbortSignal.timeout(10000), redirect: "error" });
  if (!response.ok) throw new Error("SOURCE_UNAVAILABLE");
  const text = await response.text();
  if (text.length > 5_000_000) throw new Error("SOURCE_TOO_LARGE");
  const firstLine = text.replace(/^\uFEFF/, "").split(/\r?\n/, 1)[0];
  const value = attribute(firstLine, "url-tvg") || attribute(firstLine, "x-tvg-url");
  if (!value) return undefined;
  const epgUrl = new URL(value, sourceUrl);
  return ["http:", "https:"].includes(epgUrl.protocol) ? epgUrl.toString() : undefined;
}
