# AGENTS.md — Guia de Colaboração (Antigravity + Codex)

Este repositório é mantido em conjunto por dois agentes (**Antigravity** e **Codex**) trabalhando na mesma pasta.

## Regras de Convivência e Coordenação

1. **Verifique antes de editar:** Sempre rode `git status` e leia `TASKS.md` antes de iniciar uma tarefa para evitar sobrescrever trabalho em andamento.
2. **Contrato como fonte da verdade:** Toda comunicação entre `android-app/` e `panel-api/` segue `docs/API_CONTRACT.md`. Se precisar alterar um endpoint ou payload, atualize `docs/API_CONTRACT.md` primeiro.
3. **Atualize `TASKS.md`:** Marque `[ / ]` ao assumir uma tarefa (indicando `[Antigravity]` ou `[Codex]`) e `[x]` ao concluir.
4. **Divisão recomendada de módulos:**
   - `panel-api/`: Backend Node.js/TypeScript, persistência, parser M3U/Xtream, painel web admin.
   - `android-app/`: App Kotlin + Jetpack Compose (Mobile + TV Box) + Media3/ExoPlayer.
5. **Commits pequenos e descritivos:** Prefira alterações focadas por módulo. Não apague arquivos ou comentários de outro agente sem motivo técnico claro.
6. **Idioma:** Documentação e textos de UI do usuário em Português do Brasil (pt-BR); código, identificadores e comandos em inglês.

## Stack Definida

- **Painel / API (`panel-api/`):** Node.js, TypeScript, Express, armazenamento local em SQLite/JSON (sem dependências pesadas externas para facilitar execução local).
- **App Android (`android-app/`):** Kotlin, Jetpack Compose (Material 3 para celular + `androidx.tv:tv-material` para TV Box), Media3 (`androidx.media3:media3-exoplayer` + HLS), Retrofit/OkHttp ou Ktor, Kotlinx Serialization.
