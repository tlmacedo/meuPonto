# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

Trabalhadores brasileiros regidos pela CLT que precisam registrar e conferir sua jornada de trabalho com precisão jurídica. Usam o app diariamente para bater ponto (múltiplas entradas/saídas), conferir banco de horas, anexar comprovantes e detectar divergências entre o que registraram e o que a empresa aponta. Perfil inclui usuários com múltiplos vínculos empregatícios e jornadas que mudam ao longo do tempo.

## Product Purpose

MeuPonto transforma registros manuais e comprovantes físicos de ponto em dados auditáveis. Ele calcula banco de horas, tolerâncias, previsão de saída e horas extras aplicando regras da CLT e acordos coletivos, e mantém prova íntegra (hash SHA-256) de comprovantes anexados. Sucesso é o usuário confiar cegamente no saldo mostrado, sem precisar refazer contas manualmente.

## Positioning

Não é só um marcador de horário: é um motor de cálculo jurídico-trabalhista que interpreta jornadas complexas (múltiplos empregos, versões de jornada, tolerâncias, feriados) e cruza isso com OCR de comprovantes físicos para provar divergências — algo que apps genéricos de ponto não fazem.

## Operating Context

- Uso predominante em campo/no trabalho, muitas vezes rápido (bater ponto em poucos toques) e às vezes offline (offline-first, sincroniza depois).
- Anexar foto de comprovante físico via câmera, com extração automática (ML Kit OCR) de data/hora/NSR.
- Conferência de dashboards e séries temporais para identificar atrasos/horas extras recorrentes.
- Sincronização multi-cloud (Google Drive no free; Dropbox/OneDrive no premium).
- Wear OS: existe um módulo `wear/` companion — fora do escopo deste redesign, que é o app Android (telefone).

## Capabilities and Constraints

- Kotlin 2.0, Jetpack Compose + Material 3, Clean Architecture (domain/data/presentation) com MVVM + UDF.
- Room 2.6 (DB v76) com migrações versionadas e testadas — mudanças de tela não devem exigir mudança de schema/dados.
- minSdk 26 (Android 8.0+), target API 35.
- 54 telas de Compose (`*Screen.kt`) já implementadas, 43+ ViewModels, 30+ rotas de navegação.
- Modelo Free/Premium existente (ex.: temas exclusivos, dashboards completos, multi-cloud, sem anúncios no Premium) — o redesign deve preservar essa distinção de acesso, não removê-la.
- Sistema de responsividade próprio já existe (`presentation/theme/ResponsiveLayout.kt`) — avaliar e evoluir, não descartar sem necessidade.
- Segurança: hashing PBKDF2WithHmacSHA256 para senhas, SHA-256 para integridade de arquivos, criptografia local, offline-first. Telas sensíveis (autenticação, dados financeiros/PII) devem manter essas garantias visíveis/coerentes na UI (ex.: feedback de campos sensíveis, biometria).
- Conformidade LGPD (exportação de dados, exclusão de conta) tem telas próprias que devem seguir o novo mundo visual sem perder clareza legal.

## Brand Commitments

Nenhuma identidade é fixa neste redesign: nome de exibição, logo e paleta atual (verde estilo Android) estão abertos a mudança total se servirem a um design melhor. Redesign visual completo autorizado pelo usuário, preservando lógica, dados e funcionalidades.

## Evidence on Hand

- Logo atual em `app/src/main/res/drawable/logo_meu_ponto.png`.
- Código-fonte completo das 59 telas atuais como referência de funcionalidade (não de estilo-alvo).
- Sem pesquisa de usuário, benchmarks ou testemunhos documentados — nada disso deve ser inventado.

## Product Principles

1. Confiança pelo cálculo: cada tela que mostra saldo/hora deve deixar claro o que é registrado vs. considerado, sem ambiguidade.
2. Velocidade no fluxo crítico: bater ponto deve ser o gesto mais rápido e óbvio do app, em qualquer tela.
3. Prova íntegra e visível: comprovantes e divergências precisam de destaque visual imediato, nunca escondidos em submenus.
4. Um vínculo, uma jornada, um contexto: com múltiplos empregos/jornadas, a UI sempre deixa claro qual contexto está ativo.
5. Free e Premium coexistem sem fricção artificial: a distinção deve ser clara mas não deve degradar a experiência básica.

## Accessibility & Inclusion

Nenhum requisito de acessibilidade específico foi levantado além dos padrões esperados de um app Android moderno (contraste, tamanhos de toque, suporte a texto dinâmico). Tratar como piso mínimo obrigatório dado o uso diário e por vezes apressado do app.
