# Amigo Secreto — App Android, API Stateless & Página de Revelação

Aplicativo de sorteio de Amigo Secreto **100% stateless (sem banco de dados)**, desenvolvido com foco em privacidade, custo operacional zero para publicação na **Google Play Store** e experiência natalina sem spoilers.


https://github.com/user-attachments/assets/ccbab3e8-795c-4f69-b1c7-2c95495ad54d


## Visão Geral do Monorepo

```text
AmigoSecreto/
├── android/              # App nativo Android (Kotlin + Jetpack Compose + Material 3, MVVM + Clean Architecture)
├── backend/              # API REST stateless (Kotlin + Spring Boot 4 + Java 21, Arquitetura em Camadas)
├── frontend/             # Página natalina de revelação mobile-first (React + TypeScript + Vite)
├── docker-compose.yml    # Ambiente opcional da Evolution API v2 para testes locais de disparo automático
└── .env.example          # Modelo de variáveis de ambiente para desenvolvimento local
```

## Como Funciona (Fluxo Principal — Fila Relâmpago)

1. **Montagem do grupo no App Android:** o organizador seleciona participantes diretamente da agenda nativa (`ContactsContract`) — com inferência automática do DDD mais comum para contatos sem DDD — ou adiciona participantes manualmente (inclusive **sem número de WhatsApp**, para encaminhar o link via um amigo em comum).
2. **Sorteio 100% Stateless na API:** o endpoint `POST /api/v1/sorteios/preparar` executa o **Algoritmo de Sattolo ($O(n)$)** em memória RAM e gera links curtos e criptografados sem gravar nenhum dado em disco ou banco.
3. **Fila Relâmpago de envio (Custo R$ 0):** o app abre cada conversa pronta no WhatsApp do organizador (ou o seletor de contatos do WhatsApp para participantes sem número), detecta o retorno ao app (`ON_RESUME`), marca automaticamente como enviado e avança para o próximo participante — com proteção contra saída acidental (`BackHandler`).
4. **Revelação Natalina na Web:** cada convidado abre seu link exclusivo no celular, vasculha sua meia de Natal animada (6 variações sorteadas) e descobre seu amigo secreto.

## Destaques de Arquitetura e Segurança

- **Zero Persistência (Privacidade by Design):** nenhum nome, telefone ou resultado de sorteio é gravado em banco de dados, `localStorage`, cookies ou logs do servidor (`Cache-Control: no-store` em `/api/v1/revelar`, telefones mascarados como `****9999`, `allowBackup="false"` no Android e limpeza da RAM após o envio).
- **Algoritmo de Sattolo (*O(n)*):** garante matematicamente um único ciclo fechado onde nenhum participante tira a si mesmo, sem retentativas.


- **Tokens Stateless Binários Compactos em Base62 (AES-256-GCM + AAD):**
  - Empacotamento binário v3 codificado em **Base62 estritamente alfanumérico (`0-9A-Za-z`)**, reduzindo o tamanho da URL em ~45% e eliminando `_` e `-` para garantir links 100% clicáveis no WhatsApp do iPhone (iOS) e Android;
  - Prefixo de 2 caracteres autenticado via **AAD (Additional Authenticated Data)** contendo a versão e o estilo aleatório da meia de Natal;
  - Expiração embutida (`410 Gone`) e validação criptográfica contra adulteração (`400 Bad Request`).
- **Respostas de Erro Padronizadas:** **RFC 7807 (`ProblemDetail`)** sem vazamento de dados pessoais ou *stack traces*.
- **Strategy Pattern no Back-end (`WhatsAppClient`):** além do fluxo principal da Fila Relâmpago (`/api/v1/sorteios/preparar`), o back-end mantém a interface `WhatsAppClient` com implementações `ConsoleWhatsAppClient` e `EvolutionWhatsAppClient` como recurso extensível para disparo automático em ambiente de desenvolvimento/testes.
- **UI/UX Polido:** App Android em tema **Branco Clean (60-30-10)** com HTTPS obrigatório (`cleartextTrafficPermitted="false"`) e página web natalina responsiva com acessibilidade WCAG 2.2 e feedback de *cold start*.

## Stack Tecnológica

| Módulo | Tecnologias |
| --- | --- |
| **Android** | Kotlin, Jetpack Compose, Material 3, Coroutines/StateFlow, Retrofit, OkHttp |
| **Back-end** | Kotlin 2.4, Spring Boot 4, Java 21, Gradle Kotlin DSL, AES-256-GCM, JUnit 5 |
| **Web (Revelação)** | React 19, TypeScript, Vite, SVGs vetoriais natalinos, WCAG 2.2 |

## Testes Automatizados

- **Back-end:** `cd backend && ./gradlew test` (sorteio com 10.000 iterações, criptografia Base62 v3 + AAD, expiração, normalização E.164, participantes sem telefone e cliente HTTP mockado).
- **Front-end:** `cd frontend && npm run build` (validação TypeScript estrita + bundle de produção).
- **Android:** suíte `DrawViewModelTest` executável diretamente no Android Studio.
