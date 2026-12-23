# TASKS.md — Plano de Trabalho Compartilhado

Legenda: `[ ]` Pendente | `[/]` Em andamento | `[x]` Concluído

## Fase 1 — Fundação e Contrato
- [x] Criar estrutura inicial e repositório Git (`Antigravity`)
- [x] Definir `AGENTS.md` para colaboração Antigravity + Codex (`Antigravity`)
- [x] Especificar contrato REST em `docs/API_CONTRACT.md` (`Antigravity`)

## Fase 2 — Painel Web e API (`panel-api/`)
- [x] Configurar Blueprint Render gratuito e publicar em `main` (`Codex`)
- [x] Inicializar projeto Node.js + TypeScript + Express (`Antigravity`)
- [x] Implementar endpoints de dispositivo (`/devices/register`, `/devices/:deviceId/status`) (`Antigravity`)
- [x] Implementar parser de playlists M3U para canais ao vivo (`Codex`)
- [x] Implementar conector Xtream Codes para canais, filmes e lista de séries (`Codex`)
- [x] Expandir UI do painel web com seletor de temas (estilo Tema 2), banner, usuários e fontes M3U/Xtream (`Antigravity`)
- [x] Implementar detalhes de temporadas e episódios Xtream (`Codex`)
- [x] Implementar EPG XMLTV para `/epg` (`Codex`)
- [x] Implementar autenticação JWT e hash scrypt de senha no admin, com login no painel web (`Codex`)

## Fase 3 — App Android TV Box e Celular (`android-app/`)
- [x] Estruturar projeto Gradle Kotlin + Jetpack Compose + Media3 + Compose for TV (`Antigravity`)
- [x] Criar modelos de dados e cliente HTTP conforme `docs/API_CONTRACT.md` (`Antigravity`)
- [x] Criar tela de ativação/pareamento por Device ID e código de 6 dígitos (`Antigravity`)
- [x] Implementar reprodutor Media3/ExoPlayer com controles de toque (Mobile) e D-Pad (TV Box) (`Antigravity`)
- [x] Implementar Dashboard estilo Tema 2 + telas de Canais ao Vivo, EPG, Filmes, Séries (temporadas/episódios), Favoritos e Retomada (`Antigravity`)
- [ ] Configurar build/testes no Android Studio com JDK 17 + Android SDK (`Usuário / Codex / Antigravity`)
