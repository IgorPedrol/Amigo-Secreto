# Amigo Secreto — App Android, API Stateless & Página de Revelação

Aplicativo de sorteio de Amigo Secreto **100% stateless (sem banco de dados)**, desenvolvido com foco em privacidade, experiência natalina e zero spoilers para o organizador.


https://github.com/user-attachments/assets/ccbab3e8-795c-4f69-b1c7-2c95495ad54d


## Visão Geral do Monorepo

```text
AmigoSecreto/
├── android/              # App nativo Android (Kotlin + Jetpack Compose + Material 3, MVVM + Clean Architecture)
├── backend/              # API REST stateless (Kotlin + Spring Boot 4 + Java 21, Arquitetura em Camadas)
├── frontend/             # Página natalina de revelação mobile-first (React + TypeScript + Vite)
├── docker-compose.yml    # Ambiente local da Evolution API v2 para desenvolvimento
└── .env.example          # Modelo de variáveis de ambiente para desenvolvimento local
```

## Destaques de Arquitetura e Segurança

- **Zero Persistência (Privacidade by Design):** nenhum nome, telefone ou resultado de sorteio é gravado em banco de dados, `localStorage`, cookies ou logs do servidor (telefones mascarados como `****9999`, `allowBackup="false"` no Android e limpeza da RAM após o envio).
- **Algoritmo de Sattolo (*O(n)*):** garante matematicamente um único ciclo fechado onde nenhum participante tira a si mesmo, sem retentativas.
- **Tokens Stateless Binários Compactos em Base62 (AES-256-GCM + AAD):**
  - Empacotamento binário v3 codificado em **Base62 estritamente alfanumérico (`0-9A-Za-z`)**, reduzindo o tamanho da URL em ~45% e eliminando `_` e `-` para garantir links 100% clicáveis no WhatsApp do iPhone (iOS) e Android;
  - Prefixo de 2 caracteres autenticado via **AAD (Additional Authenticated Data)** contendo a versão e o estilo aleatório da meia de Natal;
  - Expiração embutida e validação criptográfica contra adulteração (qualquer caractere alterado invalida o convite).
- **Respostas de Erro Padronizadas:** **RFC 7807 (`ProblemDetail`)** sem vazamento de dados pessoais ou *stack traces*.
- **Strategy Pattern no envio de mensagens:** desacoplamento via interface `WhatsAppClient` (`ConsoleWhatsAppClient` para testes locais e `EvolutionWhatsAppClient` para integração).
- **App Android Nativo (preparado para Google Play Store):** leitura nativa da agenda via `ContactsContract`, inferência em memória do DDD mais frequente para contatos sem DDD, máscara `R$` no valor sugerido, edição rápida de nomes e **Fila Relâmpago de envio via WhatsApp** (abre cada conversa pronta via `POST /api/v1/sorteios/preparar`, marca automaticamente como enviado ao voltar via `ON_RESUME` e avança para o próximo participante com custo R$ 0 e zero spoilers no texto).

## Stack Tecnológica

| Módulo | Tecnologias |
| --- | --- |
| **Android** | Kotlin, Jetpack Compose, Material 3, Coroutines/StateFlow, Retrofit, OkHttp |
| **Back-end** | Kotlin 2.4, Spring Boot 4, Java 21, Gradle Kotlin DSL, AES-256-GCM, JUnit 5 |
| **Web (Revelação)** | React 19, TypeScript, Vite, SVGs vetoriais natalinos, WCAG 2.2 |

## Testes Automatizados

- **Back-end:** `cd backend && ./gradlew test` (sorteio com 10.000 iterações, criptografia binária v2 + AAD, expiração, normalização E.164 e cliente HTTP mockado).
- **Front-end:** `cd frontend && npm run build` (validação TypeScript estrita + bundle de produção).
- **Android:** suíte `DrawViewModelTest` executável direto no Android Studio.
