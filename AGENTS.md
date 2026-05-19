# MeuPonto — Guia de Desenvolvimento

## Comandos essenciais

```bash
# Testes unitários
./gradlew :app:testDebugUnitTest

# Lint
./gradlew :app:lintDebug

# Build debug
./gradlew :app:assembleDebug

# Build release AAB
./gradlew :app:bundleRelease

# Testes de migração Room (requer dispositivo/emulador)
./gradlew :app:connectedAndroidTest
```

## Arquitetura

Clean Architecture com três camadas:

- **domain/** — Modelos, casos de uso, interfaces de repositório (sem dependências Android)
- **data/** — Implementação de repositórios, Room, DataStore, workers, remote
- **presentation/** — Composables, ViewModels, navegação (Compose)

DI via Hilt. Async via Coroutines + Flow. Banco Room versão 48 com 47+ migrações exportadas.

## Convenções

- Nomes de domínio em **pt-BR** (ex: `RegistrarPontoUseCase`, `EmpregoEntity`)
- Nomes técnicos/Android em inglês (ex: `ViewModel`, `Worker`, `Composable`)
- Cada migration em arquivo próprio: `Migration_NN_MM.kt`
- Sempre exportar schema Room (`exportSchema = true`) e commitar os JSONs em `app/schemas/`

## Banco de dados (Room)

- Versão atual: **48**
- Ao adicionar campo em entidade: criar `Migration_NN_MM.kt`, incrementar `version`, registrar em
  `MeuPontoDatabase.MIGRATIONS`
- Não usar `RENAME COLUMN` — incompatível com SQLite < 3.25 (API < 30). Usar recriação de tabela
- Testes de migração em `app/src/androidTest/.../migration/MigrationTest.kt`

## Segurança de senhas

Senhas armazenadas com PBKDF2WithHmacSHA256 + salt aleatório via `util/security/SenhaHasher.kt`.
Usuários legados (senhaSalt vazio) são migrados automaticamente no primeiro login bem-sucedido.

## Segredos e chaves

Nunca commitar `secrets.properties`. Usar `local.defaults.properties` como template.

Chaves necessárias para build de release (adicionar em `secrets.properties`):

- `ADMOB_INTERSTITIAL_ID_RELEASE` — AdMob interstitial de produção
- `DROPBOX_APP_KEY` — chave do app Dropbox
- `ONEDRIVE_CLIENT_ID` — client ID Azure AD para OneDrive
- `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` —
  keystore

## CI/CD

- **ci.yml** — roda em push/PR para main/develop: testes unitários + lint
- **release.yml** — roda em tag `v*`: gera AAB assinado e cria GitHub Release

Secrets necessários no GitHub: `GOOGLE_SERVICES_JSON`, `RELEASE_KEYSTORE_BASE64`,
`RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`, `RELEASE_STORE_PASSWORD`,
`ADMOB_INTERSTITIAL_ID_RELEASE`, `DROPBOX_APP_KEY`, `ONEDRIVE_CLIENT_ID`

## Features Premium

Recursos bloqueados por assinatura usam `PremiumLockComposable`. Verificar
`PodeExibirAnunciosUseCase` para lógica de anúncios.

## minSdk

**minSdk = 26** (Android 8.0, ~97% dos dispositivos). Não usar APIs exclusivas de versões superiores
sem verificação de versão ou `@RequiresApi`.
