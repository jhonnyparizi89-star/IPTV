import { SourceRecord } from "./types.js";

type Row = Record<string, unknown>;
const str = (value: unknown): string => value == null ? "" : String(value);

async function requestJson(source: SourceRecord, action: string, extra?: Record<string, string>): Promise<unknown> {
  if (!source.username || !source.password) throw new Error("MISSING_CREDENTIALS");
  const base = new URL(source.url);
  if (!["http:", "https:"].includes(base.protocol)) throw new Error("INVALID_SOURCE_URL");
  const endpoint = new URL("player_api.php", `${base.origin}${base.pathname.replace(/\/?$/, "/")}`);
  endpoint.searchParams.set("username", source.username);
  endpoint.searchParams.set("password", source.password);
  endpoint.searchParams.set("action", action);
  for (const [key, value] of Object.entries(extra ?? {})) endpoint.searchParams.set(key, value);
  const response = await fetch(endpoint, { signal: AbortSignal.timeout(10000), redirect: "error" });
  if (!response.ok || Number(response.headers.get("content-length")) > 10_000_000) throw new Error("SOURCE_UNAVAILABLE");
  const body = await response.text();
  if (body.length > 10_000_000) throw new Error("SOURCE_TOO_LARGE");
  return JSON.parse(body) as unknown;
}

async function request(source: SourceRecord, action: string): Promise<Row[]> {
  const data = await requestJson(source, action);
  if (!Array.isArray(data)) throw new Error("INVALID_SOURCE_RESPONSE");
  return data.filter((item): item is Row => !!item && typeof item === "object" && !Array.isArray(item));
}

const row = (value: unknown): Row => value && typeof value === "object" && !Array.isArray(value) ? value as Row : {};

function streamUrl(source: SourceRecord, kind: "live" | "movie" | "series", id: string, extension: string): string {
  const base = new URL(source.url);
  const prefix = `${base.origin}${base.pathname.replace(/\/?$/, "/")}`;
  return new URL(`${kind}/${encodeURIComponent(source.username!)}/${encodeURIComponent(source.password!)}/${encodeURIComponent(id)}.${extension}`, prefix).toString();
}

export async function xtreamLive(source: SourceRecord) {
  const [categories, streams] = await Promise.all([request(source, "get_live_categories"), request(source, "get_live_streams")]);
  const names = new Map(categories.map((row) => [str(row.category_id), str(row.category_name) || "Outros"]));
  const grouped = new Map<string, Row[]>();
  for (const row of streams) {
    const id = str(row.stream_id);
    if (!id) continue;
    const categoryId = str(row.category_id) || "other";
    const list = grouped.get(categoryId) ?? [];
    list.push({ id: `ch_x_${id}`, name: str(row.name) || "Canal", logoUrl: str(row.stream_icon), streamUrl: streamUrl(source, "live", id, "m3u8"), epgId: str(row.epg_channel_id) });
    grouped.set(categoryId, list);
  }
  return { categories: [...grouped].map(([id, channels]) => ({ id: `cat_x_${id}`, name: names.get(id) || "Outros", channels })) };
}

export async function xtreamVod(source: SourceRecord) {
  const [categories, streams] = await Promise.all([request(source, "get_vod_categories"), request(source, "get_vod_streams")]);
  const names = new Map(categories.map((row) => [str(row.category_id), str(row.category_name) || "Outros"]));
  return { items: streams.filter((row) => str(row.stream_id)).map((row) => {
    const id = str(row.stream_id);
    const ext = /^[a-z0-9]{1,5}$/i.test(str(row.container_extension)) ? str(row.container_extension) : "mp4";
    return { id: `vod_x_${id}`, title: str(row.name), category: names.get(str(row.category_id)) || "Outros", posterUrl: str(row.stream_icon), streamUrl: streamUrl(source, "movie", id, ext), durationMs: 0 };
  }) };
}

export async function xtreamSeries(source: SourceRecord) {
  const [categories, series] = await Promise.all([request(source, "get_series_categories"), request(source, "get_series")]);
  const names = new Map(categories.map((row) => [str(row.category_id), str(row.category_name) || "Outros"]));
  return { items: series.filter((row) => str(row.series_id)).map((row) => ({ id: `series_x_${str(row.series_id)}`, title: str(row.name), category: names.get(str(row.category_id)) || "Outros", posterUrl: str(row.cover) })) };
}

export async function xtreamSeriesDetails(source: SourceRecord, id: string) {
  if (!/^series_x_\d+$/.test(id)) return null;
  const seriesId = id.slice("series_x_".length);
  const data = row(await requestJson(source, "get_series_info", { series_id: seriesId }));
  const info = row(data.info);
  const episodeGroups = row(data.episodes);
  if (!Object.keys(info).length && !Object.keys(episodeGroups).length) return null;
  const seasons = Object.entries(episodeGroups).map(([seasonNumber, value]) => ({
    number: Number(seasonNumber),
    episodes: (Array.isArray(value) ? value : []).map((entry) => {
      const episode = row(entry);
      const episodeId = str(episode.id);
      const ext = /^[a-z0-9]{1,5}$/i.test(str(episode.container_extension)) ? str(episode.container_extension) : "mp4";
      const details = row(episode.info);
      return {
        id: `episode_x_${episodeId}`,
        title: str(episode.title) || `Episódio ${str(episode.episode_num)}`,
        episodeNumber: Number(episode.episode_num) || 0,
        streamUrl: streamUrl(source, "series", episodeId, ext),
        posterUrl: str(details.movie_image) || str(info.cover),
        durationMs: Math.max(0, Number(details.duration_secs) || 0) * 1000
      };
    }).filter((episode) => episode.id !== "episode_x_")
  })).sort((a, b) => a.number - b.number);
  return { id, title: str(info.name), category: str(info.category_id), posterUrl: str(info.cover), seasons };
}
