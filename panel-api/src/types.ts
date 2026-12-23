export type DevicePlatform = "tv" | "mobile";
export type DeviceStatus = "pending" | "active" | "blocked";
export type SourceType = "m3u" | "xtream";

export interface DeviceRecord {
  deviceId: string;
  deviceName: string;
  platform: DevicePlatform;
  appVersion: string;
  pairingCode: string;
  status: DeviceStatus;
  token?: string;
  userId?: string;
  sourceId?: string;
  createdAt: string;
  updatedAt: string;
}

export interface UserRecord {
  id: string;
  name: string;
  expiresAt: string;
  createdAt: string;
}

export interface SourceRecord {
  id: string;
  name: string;
  sourceType: SourceType;
  url: string;
  username?: string;
  password?: string;
  epgUrl?: string;
  createdAt: string;
}

export interface FavoriteRecord {
  userId: string;
  itemId: string;
  type: "live" | "vod" | "series";
}

export interface ProgressRecord {
  userId: string;
  itemId: string;
  positionMs: number;
  durationMs: number;
  updatedAt: string;
}

export interface AppConfigRecord {
  theme: string;
  brandName: string;
  bannerUrl: string;
  bannerTitle: string;
}

export interface DatabaseState {
  devices: DeviceRecord[];
  users: UserRecord[];
  sources: SourceRecord[];
  favorites: FavoriteRecord[];
  progress: ProgressRecord[];
  appConfig?: AppConfigRecord;
  adminAuth?: { username: string; salt: string; passwordHash: string; jwtSecret: string };
}
