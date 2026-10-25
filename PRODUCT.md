# Product

<!-- impeccable:product-schema 1 -->

## Platform

android (app de telefone) e Wear OS (companion `wear/`, entregue no lançamento)

## Users

Trabalhadores brasileiros regidos pela CLT que precisam registrar e conferir sua jornada de trabalho com precisão jurídica. Usam o app diariamente para bater ponto (múltiplas entradas/saídas), conferir banco de horas, anexar comprovantes e detectar divergências entre o que registraram e o que a empresa aponta. O perfil inclui usuários com múltiplos vínculos empregatícios e jornadas que mudam ao longo do tempo.

## Product Purpose

MeuPonto transforma registros manuais e comprovantes físicos de ponto em dados auditáveis. Calcula banco de horas, tolerâncias, previsão de saída, férias e horas extras aplicando regras da CLT e acordos coletivos, e mantém prova íntegra (hash SHA-256) de comprovantes anexados. Sucesso é o usuário confiar cegamente no saldo mostrado, sem precisar refazer contas manualmente.

## Positioning

Não é só um marcador de horário: é um motor de cálculo jurídico-trabalhista que interpreta jornadas complexas (múltiplos empregos, versões de jornada, tolerâncias, feriados, férias) e cruza isso com OCR de comprovantes físicos para provar divergências — algo que apps genéricos de ponto não fazem.

## Operating Context

- Uso predominante em campo/no trabalho, muitas vezes rápido (bater ponto em poucos toques) e às vezes sem rede: o app é **offline-first**, funciona por inteiro sem internet e sincroniza/faz backup depois.
- Anexar foto de comprovante físico via câmera, com extração automática (ML Kit OCR) de data/hora/NSR.
- Conferência de dashboards e séries temporais para identificar atrasos/horas extras recorrentes.
- Backup em nuvem (Google Drive, Dropbox, OneDrive).
- **Wear OS no lançamento:** o módulo `wear/` (companion, 5 arquivos) faz parte da entrega; o redesenho visual desta rodada cobre o app do telefone.

## Business Model

Assinatura **Premium**, com um nível gratuito útil por si só.

- **Gratuito:** tema claro/escuro, 1 emprego, registrar ponto, histórico e ausências (exceto férias).
- **Premium (assinatura):** férias e todo o resto (a implementar na Fase 4 do plano de fechamento; no código atual ainda não há bloqueio de férias).
- O redesenho deve preservar essa distinção de acesso e comunicá-la sem fricção artificial (ver princípio 5).

## Capabilities and Constraints

- Kotlin 2.1, Jetpack Compose + Material 3, Clean Architecture (domain/data/presentation), MVVM + UDF, Hilt.
- Banco Room 2.6 na **versão 76** (`MeuPontoDatabase.kt`, `version = 76`; 75 schemas exportados em `app/schemas`, de 2 a 76), com migrações versionadas e testadas na JVM. Mudança de tela não deve exigir mudança de schema ou de dados.
- minSdk 26 (Android 8.0+), targetSdk 36.
- **59 telas navegáveis** (59 destinos `composable(` em `MeuPontoNavHost` e `RootNavGraph`; os arquivos `*Screen.kt` em `presentation` somam 56, incluindo placeholders), 57 ViewModels.
- Sistema de responsividade próprio (`presentation/theme/ResponsiveLayout.kt`): avaliar e evoluir, não descartar sem necessidade.
- Segurança: hashing PBKDF2WithHmacSHA256 para senhas, SHA-256 para integridade de arquivos, criptografia local, offline-first. Telas sensíveis (autenticação, dados financeiros/PII) devem manter essas garantias visíveis e coerentes na UI (ex.: feedback de campos sensíveis, biometria).
- Conformidade LGPD (exportação de dados, exclusão de conta) tem telas próprias, que devem seguir o visual atual sem perder clareza legal.
- Acessibilidade: piso mínimo obrigatório, dado o uso diário e apressado (contraste, alvos de toque de 48dp, texto dinâmico até fonte 2.0×).

## Brand Commitments

A direção visual está definida pelo dono: **"A, claro e arejado"** — azul #3059E3 como único acento, cartões grandes arredondados, um botão de ação em destaque por tela, modo escuro como variante. A paleta verde antiga foi abandonada; verde fica restrito ao significado (entrada, saldo positivo). O visual opcional Painel de Embarque existe somente na Home. Detalhes e tokens em `DESIGN.md`. Nome de exibição e logo seguem os atuais.

## Evidence on Hand

- Logo atual em `app/src/main/res/drawable/logo_meu_ponto.png`.
- Código-fonte completo das telas atuais como referência de funcionalidade.
- Sem pesquisa de usuário, benchmarks ou testemunhos documentados — nada disso deve ser inventado.

## Product Principles

1. Confiança pelo cálculo: cada tela que mostra saldo/hora deve deixar claro o que é registrado vs. considerado, sem ambiguidade.
2. Velocidade no fluxo crítico: bater ponto deve ser o gesto mais rápido e óbvio do app, em qualquer tela.
3. Prova íntegra e visível: comprovantes e divergências precisam de destaque visual imediato, nunca escondidos em submenus.
4. Um vínculo, uma jornada, um contexto: com múltiplos empregos/jornadas, a UI sempre deixa claro qual contexto está ativo.
5. Gratuito e Premium coexistem sem fricção artificial: a distinção deve ser clara e honesta, e o que é gratuito nunca fica refém do Premium.
6. Acessibilidade como piso, não como extra.
