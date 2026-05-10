# Fechamento da Fase 1 — Estabilização e Correções Críticas

> Última atualização: 2026-05-10

## Decisão

A Fase 1 está concluída localmente no escopo de código, repositório, documentação e validações disponíveis. A validação em dispositivo/emulador entry-level permanece como checklist de QA pré-release por depender de ambiente dedicado.

## Concluído

- Rotas críticas auditadas.
- Logs sensíveis sanitizados para release.
- R8/minify/shrink habilitados.
- Cálculos centrais validados por testes unitários.
- Banco de horas validado com feriados, ausências, férias e ajustes.
- Múltiplos empregos ativos validados no domínio e nos workers.
- Home/History otimizadas para recomposição.
- Startup validado em release minificado no dispositivo físico disponível.
- Checklist de Firebase/secrets criado.

## Pendências externas ou pós-v1

| Item | Tipo | Situação |
|---|---|---|
| `1.1.2` Google Maps SHA release | Externa/manual | Depende de keystore de produção e Console Google/Firebase |
| `1.4.2` entry-level | QA pré-release | Startup local validado abaixo de 2s; repetir em aparelho/emulador entry-level antes da publicação |
| `1.2.4` Type-Safe Navigation | Pós-v1 | Melhoria não bloqueadora |
| `1.4.4` Baseline Profiles | Pós-v1 | Melhoria não bloqueadora; exige módulo baseline/macrobenchmark |

## Critério para retomar antes da publicação

Antes da publicação na Play Store:

1. Criar keystore de produção.
2. Registrar SHA-1/SHA-256 release no Firebase/Google Cloud.
3. Restringir Google Maps por package + SHA-256.
4. Baixar novo `google-services.json` local.
5. Repetir startup em dispositivo/emulador entry-level.
6. Rodar validação final:
   - `./gradlew :app:testDebugUnitTest --stacktrace`
   - `./gradlew :app:assembleDebug --stacktrace`
   - `./gradlew :app:assembleRelease --stacktrace`
