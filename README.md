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

### Hospedagem gratuita no Render

1. Entre em [Render Dashboard](https://dashboard.render.com/) e escolha **New → Blueprint**.
2. Conecte o GitHub e selecione o repositório `jhonnyparizi89-star/IPTV`, branch `main`. O Render lerá `render.yaml` na raiz e criará o serviço Node.js.
3. Informe uma senha forte para `ADMIN_PASSWORD` quando solicitado. `ADMIN_USERNAME` já está definido como `admin` no Blueprint. Conclua a criação e aguarde o deploy.
4. Copie a URL HTTPS exibida pelo Render, por exemplo `https://iptv-panel-api.onrender.com`. No App Android, toque em **Configurar Servidor** e informe `https://iptv-panel-api.onrender.com/api/v1` (substitua pelo endereço real, mantendo `/api/v1` no final).

O app escuta em `0.0.0.0` na porta fornecida por `PORT`. **No plano gratuito, `data/db.json` é temporário e os cadastros se perdem após reinício ou novo deploy.** Use este serviço para demonstração e testes até conectar um banco persistente. O primeiro acesso após inatividade pode demorar enquanto o serviço inicia.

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
