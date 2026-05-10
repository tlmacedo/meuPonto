# Checklist de Segurança — Firebase, Google APIs e Secrets

> Última atualização: 2026-05-09
> Escopo: Fase 1 — estabilização e preparação de release.

## Objetivo

Garantir que credenciais, arquivos sensíveis e integrações Firebase/Google estejam seguros antes da publicação.

## Status do repositório

| Item | Status | Observação |
|---|---|---|
| app/google-services.json versionado | Concluído | Arquivo removido do Git e mantido apenas localmente |
| local.properties versionado | Concluído | Deve permanecer local |
| secrets.properties versionado | Concluído | Deve permanecer local |
| Keystores/chaves versionados | Concluído | .gitignore cobre .jks, .keystore, .p12, .pem e .key |
| API Key de Maps hardcoded | Concluído | Manifest usa MAPS_API_KEY via secrets.properties |
| Logs sensíveis em release | Concluído | CrashlyticsTree ignora VERBOSE, DEBUG e INFO em release |

## Arquivos sensíveis esperados apenas localmente

Estes arquivos podem existir no disco da máquina de desenvolvimento, mas não devem aparecer em git ls-files:

- app/google-services.json
- local.properties
- secrets.properties
- *.jks
- *.keystore
- *.p12
- *.pem
- *.key

Comando de validação:

    git ls-files | grep -Ei 'google-services\.json|secrets\.properties|local\.properties|\.jks$|\.keystore$|\.p12$|\.pem$|\.key$|service-account|firebase.*json|credentials|oauth|client_secret' || true

O resultado esperado é vazio.

## Firebase usado pelo app

| Produto | Uso atual | Observação |
|---|---|---|
| Firebase Auth | Login/usuário atual | Usado por UsuarioRepositoryImpl |
| Firebase Crashlytics | Relatórios de crash | CrashlyticsTree envia apenas WARN/ERROR em release |
| Firebase Analytics | Dependência configurada | Eventos personalizados ficam para fase própria do roadmap |
| Firestore | Não identificado no código atual | Sem regras locais no repositório |
| Realtime Database | Não identificado no código atual | Sem regras locais no repositório |
| Firebase Storage | Não identificado no código atual | Fotos/backups usam armazenamento local e Google Drive |

## Google APIs usadas pelo app

| Integração | Uso | Segurança esperada |
|---|---|---|
| Google Maps | Seleção/localização de trabalho | Chave via MAPS_API_KEY em secrets.properties |
| Google Drive | Backup em nuvem | Escopo DriveScopes.DRIVE_FILE, limitado aos arquivos criados/abertos pelo app |
| ML Kit / Document Scanner | OCR e scanner | Não exige segredo local no repositório |

## Checklist manual no Firebase Console antes de release

- Confirmar que o app Android correto está registrado no projeto Firebase.
- Confirmar SHA-1/SHA-256 de debug/release quando autenticação Google for usada.
- Confirmar se Firebase Auth permite somente os provedores necessários.
- Confirmar que Crashlytics está recebendo crashes do build correto.
- Confirmar que Analytics respeita política de privacidade e consentimento aplicável.
- Confirmar que Firestore/Realtime Database/Storage não estão habilitados publicamente sem necessidade.
- Confirmar alertas básicos de crash rate no Firebase Console.
- Confirmar que google-services.json usado no release pertence ao projeto correto.
- Confirmar restrições da chave de Google Maps no Google Cloud Console, preferencialmente por app/package/SHA.

## Checklist antes de cada release

Rode:

    git status --short

    git ls-files | grep -Ei 'google-services\.json|secrets\.properties|local\.properties|\.jks$|\.keystore$|\.p12$|\.pem$|\.key$|service-account|firebase.*json|credentials|oauth|client_secret' || true

    ./gradlew :app:testDebugUnitTest --stacktrace
    ./gradlew :app:assembleDebug --stacktrace
    ./gradlew :app:assembleRelease --stacktrace

Critérios:

- git status --short não deve conter arquivos sensíveis.
- A busca por arquivos sensíveis versionados deve retornar vazio.
- Os três comandos Gradle devem terminar com BUILD SUCCESSFUL.

## Decisão da Fase 1

Para o escopo da Fase 1, a auditoria de credenciais Firebase está concluída no repositório:

- segredos fora do Git;
- .gitignore reforçado;
- chave Maps via secrets.properties;
- logs em release endurecidos;
- documentação de revisão manual criada.

A revisão de console permanece como checklist operacional pré-release.

## Diagnóstico 2026-05-10 — Firebase SHA / Google APIs

- Package/applicationId validado: `br.com.tlmacedo.meuponto`.
- `google-services.json` existe apenas localmente e corresponde ao package.
- `google-services.json` não está versionado.
- OAuth Android está ausente no JSON local (`oauth_client_count = 0`).
- SHA debug foi coletada por `keytool` e `signingReport`.
- Signing release está ausente (`release Config: null`).
- Keystore de produção ainda está pendente.
- Restrição da chave Google Maps por SHA-256 de produção depende de ação manual no Google Cloud Console.
- Após cadastrar SHA-1/SHA-256, baixar novo `google-services.json` e manter apenas localmente.
- Diagnósticos não devem executar `assembleRelease` sem necessidade, para evitar efeitos externos como upload de mapping do Crashlytics.
- Para SHA, usar `keytool` e `./gradlew :app:signingReport`.

Script de referência: `docs/security/diagnostico_firebase_sha_sem_build.zsh`.



## Pendências externas para fechamento pré-release

Estas ações não dependem de alteração no repositório, mas devem ser executadas antes da publicação:

| Item | Status | Responsável |
|---|---|---|
| Criar keystore de produção | Pendente | Manual |
| Gerar SHA-1/SHA-256 do keystore de produção | Pendente | Manual |
| Cadastrar SHA-1/SHA-256 no Firebase | Pendente | Firebase Console |
| Restringir chave Google Maps por package + SHA-256 release | Pendente | Google Cloud Console |
| Baixar novo `google-services.json` após cadastro da SHA | Pendente | Manual/local |
| Manter `google-services.json` fora do Git | Obrigatório | Local |

A Fase 1 está concluída no escopo de código/repositório. A publicação continua bloqueada até a execução destas ações externas.


## Validação release signing 2026-05-10

| Item | Status |
|---|---|
| Release signing Gradle | Concluído |
| `:app:signingReport` | BUILD SUCCESSFUL |
| `:app:testDebugUnitTest` | BUILD SUCCESSFUL |
| `:app:assembleDebug` | BUILD SUCCESSFUL |
| `:app:assembleRelease` | BUILD SUCCESSFUL |
| Secrets versionados | Nenhum encontrado |
| `google-services.json` versionado | Não |

Fingerprints release validados:

```text
SHA1: A9:B3:4E:42:7B:DC:8D:78:7F:7B:87:FC:9D:3D:63:20:64:4A:DD:9C
SHA-256: 73:17:BB:2D:28:05:9A:03:DB:93:7A:13:95:FA:C4:33:30:99:B4:F6:B0:62:84:2A:1E:80:56:21:35:AB:FB:46

