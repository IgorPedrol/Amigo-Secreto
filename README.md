# Amigo Secreto — Stateless & WhatsApp

Sistema de sorteio de Amigo Secreto **100% stateless** (sem banco de dados), sem spoilers para o organizador, com envio pelo WhatsApp via **Evolution API** e página natalina de revelação em **React + TypeScript**.

## Arquitetura do Monorepo

```text
AmigoSecreto/
├── backend/              # API REST em Kotlin + Spring Boot 4 (Java 21, Arquitetura em Camadas)
├── frontend/             # Página natalina de revelação em React + TypeScript (Vite)
├── android/              # App nativo Android em Kotlin + Jetpack Compose (MVVM + Clean Architecture)
├── docker-compose.yml    # Evolution API v2 local (WhatsApp)
├── render.yaml           # Blueprint de deploy do back-end no Render
└── .env.example          # Modelo de variáveis de ambiente
```

### Destaques Técnicos
- **Algoritmo de Sattolo ($O(n)$):** garante matematicamente que nenhum participante tira a si mesmo, formando um único ciclo fechado.
- **Tokens Stateless com AES-256-GCM (AEAD):** cada link carrega o resultado criptografado e autenticado (com expiração automática), sem salvar nomes ou telefones em banco de dados.
- **Privacidade by Design:** telefones mascarados em logs (`****9999`), respostas de erro no padrão **RFC 7807 (`ProblemDetail`)** e retorno operacional sem spoilers (com `linkFallback` criptografado apenas para números que falharem no envio).
- **Strategy Pattern no envio WhatsApp:** alterna via `WHATSAPP_PROVIDER` entre `console` (dev) e `evolution` (Evolution API v2).

---

## Rodando Localmente

1. Crie o `.env` na raiz:
   ```powershell
   Copy-Item .env.example .env
   ```
2. Suba a Evolution API (opcional, para envio real no WhatsApp):
   ```powershell
   docker compose up -d
   ```
3. Suba o back-end:
   ```powershell
   cd backend
   .\gradlew.bat bootRun
   ```
4. Suba o front-end:
   ```powershell
   cd frontend
   npm.cmd run dev
   ```

---

## Deploy Definitivo Gratuito (Render + Vercel)

### 1. Gerar uma chave AES-256 definitiva (32 bytes em Base64)
No PowerShell:
```powershell
[Convert]::ToBase64String((1..32 | ForEach-Object { [byte](Get-Random -Minimum 0 -Maximum 256) }))
```
Guarde essa chave — você vai usar a **mesma** `REVEAL_SECRET_KEY` no Render e no seu `.env` local.

### 2. Subir o código no GitHub
Crie um repositório no GitHub e faça push da pasta `C:\AmigoSecreto` (o `.gitignore` já protege o `.env`).

### 3. Deploy do Back-end no Render
1. Acesse [render.com](https://render.com) → **New + → Web Service** (ou **Blueprint** usando o `render.yaml`).
2. Conecte seu repositório e configure:
   - **Root Directory:** `backend`
   - **Runtime:** `Docker`
   - **Instance Type:** `Free`
   - **Health Check Path:** `/actuator/health`
3. Adicione as variáveis de ambiente:
   - `REVEAL_SECRET_KEY` = *(sua chave Base64 gerada no passo 1)*
   - `WHATSAPP_PROVIDER` = `console`
   - `CORS_ALLOWED_ORIGINS` = `https://SEU-PROJETO.vercel.app` *(preencha após o passo 4)*
   - `REVEAL_BASE_URL` = `https://SEU-PROJETO.vercel.app/r`

### 4. Deploy do Front-end na Vercel
1. Acesse [vercel.com](https://vercel.com) → **Add New Project** → importe o mesmo repositório.
2. Configure:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Vite`
3. Adicione a variável de ambiente:
   - `VITE_API_BASE_URL` = `https://SUA-API.onrender.com` *(URL gerada pelo Render, sem barra no final)*
4. Faça o deploy e copie a URL da Vercel (`https://SEU-PROJETO.vercel.app`) para preencher `CORS_ALLOWED_ORIGINS` e `REVEAL_BASE_URL` no Render.

### 5. Disparar do seu PC com links 100% online
No seu `C:\AmigoSecreto\.env` local, coloque:
```env
REVEAL_SECRET_KEY=<MESMA_CHAVE_DO_RENDER>
REVEAL_BASE_URL=https://SEU-PROJETO.vercel.app/r
WHATSAPP_PROVIDER=evolution
```
Reinicie o back-end local: agora todo sorteio disparado pela sua Evolution API envia links `https://SEU-PROJETO.vercel.app/r/...` que qualquer pessoa abre no celular pela internet!
