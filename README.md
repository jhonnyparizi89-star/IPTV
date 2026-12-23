# Plataforma IPTV (App Android TV/Mobile + Painel Web)

Projeto colaborativo desenvolvido em conjunto (Antigravity + Codex) em uma mesma pasta compartilhada.

## Estrutura do Projeto

```text
iptv-platform/
├── AGENTS.md              # Regras de colaboração entre Antigravity e Codex
├── TASKS.md               # Checklist vivo de tarefas e divisão de módulos
├── README.md              # Este arquivo
├── docs/
│   └── API_CONTRACT.md    # Contrato REST compartilhado entre Painel/API e App Android
├── panel-api/             # Backend REST + Painel Web Admin (Node.js + TypeScript)
└── android-app/           # App Android para TV Box e Celular (Kotlin + Jetpack Compose + Media3)
```

## Como rodar

### 1. Painel Web e API (`panel-api/`)
Requer Node.js 20+:
```powershell
cd panel-api
npm install
$env:ADMIN_PASSWORD = "defina-uma-senha-forte"
npm run dev
```
Acesse o painel em `http://localhost:3000`.
O usuário inicial é `admin` (personalizável por `ADMIN_USERNAME`). A senha é armazenada como hash scrypt no banco local na primeira execução; se `ADMIN_PASSWORD` não estiver definida, o servidor gera uma senha inicial e a mostra uma única vez no console. Alterar `ADMIN_PASSWORD` depois da primeira execução não troca a senha já cadastrada.

### 2. App Android (`android-app/`)
**Opção A — Gerar o APK na nuvem (sem Android Studio):**
1. Suba esta pasta para um repositório no GitHub.
2. Abra a aba **Actions** → **Build Android APK** → **Run workflow** (ou faça push).
3. Baixe o arquivo `iptv-player-debug-apk` gerado nos artefatos e instale o `app-debug.apk` no celular ou TV Box.

**Opção B — Localmente (requer JDK 17 e Android SDK):**
```powershell
cd android-app
gradle assembleDebug
```
