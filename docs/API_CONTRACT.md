# API Contract — `panel-api` <-> `android-app`

Base URL padrão (desenvolvimento local): `http://localhost:3000/api/v1` (no emulador Android: `http://10.0.2.2:3000/api/v1`).

Formato padrão de erro:
```json
{
  "error": "DEVICE_NOT_FOUND",
  "message": "Dispositivo não encontrado."
}
```

---

## 1. Dispositivos e Pareamento (Fluxo estilo RMA Plus)

### `POST /devices/register`
Registra ou recupera o estado de um aparelho (TV Box ou Celular) no painel.

**Request:**
```json
{
  "deviceId": "a1b2c3d4e5f6",
  "deviceName": "TV Box Sala",
  "platform": "tv",
  "appVersion": "1.0.0"
}
```

**Response `200 OK`:**
```json
{
  "deviceId": "a1b2c3d4e5f6",
  "pairingCode": "482910",
  "status": "pending",
  "expiresAt": "2026-12-23T05:30:00.000Z"
}
```
`status`: `"pending"` | `"active"` | `"blocked"`

### `GET /devices/:deviceId/status`
Consultado pelo app para verificar se o painel já vinculou o aparelho a um usuário/lista.

**Response `200 OK` (quando `active`):**
```json
{
  "deviceId": "a1b2c3d4e5f6",
  "pairingCode": "482910",
  "status": "active",
  "token": "dev_token_abc123",
  "user": {
    "id": "usr_1",
    "name": "Cliente Teste",
    "expiresAt": "2027-01-23T00:00:00.000Z"
  },
  "playlist": {
    "sourceType": "m3u",
    "name": "Lista Principal"
  },
  "appConfig": {
    "theme": "tema2",
    "brandName": "ATV",
    "bannerUrl": "",
    "bannerTitle": "Destaque"
  }
}
```

---

## 2. Catálogo e Guia de Programação (Requer `Authorization: Bearer <token>`)

### `GET /catalog/live`
Retorna canais ao vivo agrupados por categoria.
Para fontes M3U, lê a playlist configurada para o dispositivo e retorna `{ "categories": [{ "id": "cat_...", "name": "Categoria", "channels": [{ "id": "ch_...", "name": "Canal", "logoUrl": "", "streamUrl": "https://...", "epgId": "opcional" }] }] }`.
Fontes Xtream retornam a mesma estrutura, obtida pelas ações `get_live_categories` e `get_live_streams` do Player API. Se não houver fonte vinculada, retorna `422 SOURCE_NOT_CONFIGURED`; se a fonte não puder ser carregada, retorna `502 SOURCE_UNAVAILABLE`.

### `GET /catalog/vod`
Retorna filmes sob demanda.
Para Xtream, retorna `{ "items": [{ "id", "title", "category", "posterUrl", "streamUrl", "durationMs" }] }`.

### `GET /catalog/series`
Retorna séries, temporadas e episódios.
Para Xtream, retorna `{ "items": [{ "id", "title", "category", "posterUrl" }] }`.

### `GET /catalog/series/:id`
Para Xtream, `:id` é o `id` da lista (`series_x_<id>`). Retorna `{ "id", "title", "category", "posterUrl", "seasons": [{ "number", "episodes": [{ "id", "title", "episodeNumber", "streamUrl", "posterUrl", "durationMs" }] }] }`. Fonte M3U retorna `422 SOURCE_NOT_SUPPORTED`; série inexistente retorna `404 SERIES_NOT_FOUND`.

### `GET /epg?channelId=<id>`
No cadastro de fonte (`POST /admin/sources`), o campo opcional `epgUrl` aponta para XMLTV ou XMLTV gzip. Para fontes Xtream, informe esse campo para usar `/epg`.
Retorna `{ "channelId", "programs": [{ "title", "start", "end", "description" }] }` com horários ISO 8601. Para M3U, `channelId` pode ser `tvg-id` ou `ch_...`; XMLTV vem de `source.epgUrl` ou do atributo `url-tvg`/`x-tvg-url` da playlist. Sem EPG configurado retorna `programs: []`.

---

## 3. Favoritos e Retomada (Requer `Authorization: Bearer <token>`)

### `GET /user/favorites`
Lista IDs de canais/filmes/séries favoritados.

### `PUT /user/favorites`
Body: `{ "itemId": "ch_1", "type": "live", "favorite": true }`

### `GET /user/progress`
Lista progresso de reprodução (posição em ms e duração) para retomada.

### `PUT /user/progress`
Body: `{ "itemId": "vod_10", "positionMs": 1245000, "durationMs": 5400000 }`

---

## 4. Endpoints Administrativos (`/admin/...`)

- `POST /admin/login` recebe `{ "username", "password" }` e retorna `{ "token", "expiresIn": 28800 }`. As demais rotas `/admin/*` exigem `Authorization: Bearer <token>` (JWT HS256). O painel web efetua login antes de carregar dados. No primeiro início, defina `ADMIN_PASSWORD` para criar o administrador; sem essa variável, uma senha aleatória é exibida uma vez no console. Usuário padrão: `admin` (ou `ADMIN_USERNAME`).
- `GET /admin/devices` — Lista todos os aparelhos registrados (com `deviceId`, `pairingCode`, `status`)
- `POST /admin/devices/:deviceId/activate` — Vincula um aparelho a um usuário e uma fonte M3U/Xtream
- `POST /admin/devices/:deviceId/block` — Bloqueia um aparelho
- `GET /admin/sources` / `POST /admin/sources` — Cadastra fontes M3U ou Xtream autorizadas
- `GET /admin/users` / `POST /admin/users` — Cadastra clientes/usuários
