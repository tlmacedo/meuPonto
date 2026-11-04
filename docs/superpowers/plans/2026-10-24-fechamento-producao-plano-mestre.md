# MeuPonto — Fechamento para produção: plano mestre

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Levar o MeuPonto do teste interno à produção na Play Store com as ~54 telas modernizadas e refatoradas no mesmo padrão de fluxo, sem alterar nenhuma regra de negócio validada.

**Architecture:** Plano mestre em fases. Fases 0 e 1 são detalhadas até o nível de tarefa (começam já). As demais fases listam tarefas e portões de saída; cada onda de design e cada frente funcional ganha spec e plano detalhado próprios (brainstorming → spec → plano → execução) no início da sua fase, como manda o `CLAUDE.md`. Refatoração é sempre "mover sem reescrever", protegida por testes de caracterização e capturas Roborazzi.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Hilt, Room (versão 76), WorkManager, Firebase (Crashlytics/Analytics/Auth/Messaging/Remote Config), Play Billing 8.3.0, Roborazzi, UI Automator, Wear OS, Impeccable, JDK 21.

**Spec:** `docs/superpowers/specs/2026-10-24-fechamento-producao-design.md`

## Global Constraints

- Conversa, KDoc e comentários em pt-BR; nomes de domínio em pt-BR; pacote raiz `br.com.tlmacedo.meuponto`.
- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- **Regras de negócio validadas são intocáveis** (ponto, CLT, saldo, férias, backup); mudança de comportamento = tarefa separada.
- Suíte JVM `./gradlew :app:testDebugUnitTest` (≈1.400–1.570 testes) com **0 falhas após cada divisão de arquivo**; nunca alterar nem apagar teste para fazê-lo passar. `ValidarIntegridadeDiaUseCaseTest` falha perto da meia-noite (conhecido).
- Ordem a cada passo de refatoração: `./gradlew :app:compileDebugKotlin` → testes JVM → capturas Roborazzi → próximo arquivo. Um commit pequeno e reversível por divisão.
- Mudança de entidade Room exige `MIGRATION_X_Y` em `data/local/database/migration/`, registro em `MeuPontoDatabase.kt`, `<n>.json` em `app/schemas/` e teste de migração na JVM (padrão `Migration75To76Test`).
- Cores e raios só por tokens do tema; `tools/check_tokens.sh` não pode piorar. Validar telas a 360 dp com fonte 2.0×.
- Aparelho do dono tem dados reais: nunca desinstalar nem rodar testes instrumentados sem backup; instalar por cima (`adb install -r`).
- `docs/*`, `.superpowers/` e `.claude/worktrees/` são só locais (`.git/info/exclude`): **não commitar spec nem plano**. Trabalho em worktrees `.claude/worktrees/<nome>` (branch `feat/…`), PRs contra `master`. Antes de afirmar estado de branches/PRs: `git fetch` + `gh pr list`.
- `applicationId` `br.com.tlmacedo.meuponto`; `minSdk 26`, `targetSdk 36`; versão atual `1.2.38` (código 38).
- Escolhas do dono: direção visual **A (claro e arejado, azul #3059E3)**; Painel de Embarque só na Home; Premium por assinatura (`meuponto_premium_monthly`, `meuponto_premium_yearly`); Wear OS no lançamento, validado só em emulador; teste fechado com 12+ testadores por 14 dias seguidos.

## Review Focus

1. Divisão de arquivo que muda comportamento sem querer (ordem de coleta de `Flow`, escopo de `remember`, estado salvo em rotação): exige teste de caracterização do ViewModel e captura antes/depois.
2. Assinatura expirada ou cancelada com dados já criados (segundo emprego, férias): deve virar somente leitura, nunca apagar nem esconder dados.
3. Fonte 2.0× a 360 dp e tablet paisagem em telas novas: nada cortado nem sobreposto.
4. Estado vazio, erro e carregando de cada tela com texto em pt-BR e ação clara.
5. Migração de banco e restauração de backup com cópia do banco real do dono: nenhuma linha perdida.

---

## Mapa de arquivos (decisões de estrutura)

- `docs/superpowers/specs/2026-10-24-fechamento-producao-design.md` — spec aprovada.
- `DESIGN.md`, `PRODUCT.md`, `CLAUDE.md` — atualizados na Fase 0 (padrão de fluxo, limite de tamanho, estado real).
- `tools/check_tokens.sh` + `tools/tokens_allowlist.txt` — catraca de tokens (existente); passa a ter meta de zerar.
- `tools/check_tamanho_arquivos.sh` — **novo**: falha se arquivo de tela/ViewModel exceder o limite fixado na Fase 0, com allowlist decrescente.
- `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/<assunto>/` — por tela: `<Tela>Screen.kt`, `<Tela>ViewModel.kt`, `<Tela>UiState.kt`, `<Tela>Action.kt`, `<Tela>UiEvent.kt`, `components/`.
- `presentation/components/` — componentes reutilizáveis promovidos pelo `extract`.
- `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/<assunto>/` — testes de ViewModel e capturas Roborazzi (pastas existentes: ausencias, calendario, chamado, editponto, ferias, history, home, horasextras, settings).
- `wear/src/main/java/br/com/tlmacedo/meuponto/wear/` — 5 arquivos do relógio.

---

## Fase 0 — Base: documentos, padrão e catraca (detalhada)

### Task 0.1: Linha de base medida

**Files:**
- Create: `docs/superpowers/plans/baseline-2026-10-24.md` (local)

**Interfaces:**
- Produces: números de partida (arquivos acima de 500 linhas, dívida de tokens, testes, tempo de abertura) que os portões das fases citam.

- [ ] **Step 1:** Rodar `tools/check_tokens.sh` e `wc -l tools/tokens_allowlist.txt`; registrar nº de arquivos e soma das ocorrências na allowlist (fonte da verdade da dívida; o número "271 cores / 48 arquivos" do dono é reconferido aqui).
- [ ] **Step 2:** Listar arquivos `.kt` de `presentation/` com mais de 500 linhas: `find app/src/main/java/br/com/tlmacedo/meuponto/presentation -name '*.kt' -exec wc -l {} + | sort -rn | awk '$1>500'`; registrar a lista.
- [ ] **Step 3:** Rodar `./gradlew :app:testDebugUnitTest` e registrar total de testes e falhas (esperado 0, salvo o conhecido de meia-noite).
- [ ] **Step 4:** Registrar no arquivo a versão do banco (76) e `versionCode`/`versionName`. Sem commit (arquivo local).

### Task 0.2: Regerar DESIGN.md e PRODUCT.md

**Files:**
- Modify: `DESIGN.md`, `PRODUCT.md`

**Interfaces:**
- Consumes: código entregue da Home, Férias e tema (`presentation/theme/*`, `DESIGN.md` atual).
- Produces: `DESIGN.md` com a direção A, tokens reais e o **padrão de fluxo de tela** (UiState, Action, UiEvent, ViewModel, Screen só de composição, estados explícitos); `PRODUCT.md` sem a paleta verde, com 76 migrações e a contagem real de telas.

- [ ] **Step 1:** Rodar `impeccable document` (agente `impeccable-documenter`) a partir do código entregue; conferir que as cores batem com `AppColors.kt`/`Color.kt`.
- [ ] **Step 2:** Rodar `impeccable init` para atualizar o `PRODUCT.md`; conferir que cita: banco v76, premium por assinatura, Wear OS, direção A.
- [ ] **Step 3:** Acrescentar ao `DESIGN.md` a seção "Padrão de fluxo de tela" com a lista de 7 artefatos do spec e o limite de tamanho (**500 linhas por arquivo de tela/ViewModel**, confirmado ou ajustado aqui com 1 linha de justificativa).
- [ ] **Step 4:** Mostrar o diff ao dono e esperar aprovação antes de seguir. Commit: `docs: atualiza DESIGN e PRODUCT para o estado entregue` (DESIGN.md e PRODUCT.md são versionados; spec/plano não).

### Task 0.3: Catraca de tamanho de arquivo

**Files:**
- Create: `tools/check_tamanho_arquivos.sh`, `tools/tamanho_allowlist.txt`
- Modify: `CLAUDE.md` (seção Comandos)

**Interfaces:**
- Produces: comando `tools/check_tamanho_arquivos.sh [--gerar]`: sai com código 1 se um `.kt` de `presentation/` passar de 500 linhas **e** não estiver na allowlist, ou se um arquivo da allowlist **crescer**. Mesma mecânica de `check_tokens.sh`.

- [ ] **Step 1:** Escrever o script copiando a estrutura de `tools/check_tokens.sh` (modo `--gerar`, allowlist `caminho:linhas`, falha em arquivo novo grande ou em crescimento).
- [ ] **Step 2:** `tools/check_tamanho_arquivos.sh --gerar` e depois `tools/check_tamanho_arquivos.sh`. Expected: `OK`.
- [ ] **Step 3:** Provar que barra: acrescentar temporariamente 600 linhas em arquivo novo de teste fora da allowlist e rodar; Expected: falha. Desfazer.
- [ ] **Step 4:** Documentar o comando no `CLAUDE.md`. Commit: `chore: catraca de tamanho de arquivos em presentation`.

### Task 0.4: Extract de componentes da Home e das Férias

**Files:**
- Create: arquivos em `presentation/components/` (nomes decididos pelo `impeccable extract` a partir de padrões repetidos ≥ 2 usos)
- Modify: telas `home/` e `ferias/` que usam os padrões
- Test: capturas Roborazzi existentes de `home` e `ferias`

**Interfaces:**
- Produces: componentes reutilizáveis sem dependência de ViewModel, recebendo estado e callbacks por parâmetro; consumidos pelas ondas seguintes.

- [ ] **Step 1:** Rodar `impeccable extract` em `presentation/screen/home` e `presentation/screen/ferias`; aprovar a lista de padrões a promover.
- [ ] **Step 2:** Garantir capturas Roborazzi atuais de Home e Férias gravadas **antes** (rodar a tarefa de verificação do Roborazzi do projeto e guardar as imagens de referência).
- [ ] **Step 3:** Mover cada padrão para `presentation/components/` sem mudar o corpo; trocar as chamadas nas telas.
- [ ] **Step 4:** `compileDebugKotlin` → `testDebugUnitTest` → verificar capturas sem diferença. Expected: 0 falhas, 0 diffs.
- [ ] **Step 5:** `tools/check_tokens.sh` e `tools/check_tamanho_arquivos.sh` sem piora. Commit por grupo de componente.

### Task 0.5: Refatorar HomeViewModel (3.245 linhas)

**Files:**
- Modify: `presentation/screen/home/HomeViewModel.kt`
- Create: classes/arquivos por responsabilidade na mesma pasta (decididos na primeira etapa)
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/home/`

**Interfaces:**
- Consumes: `HomeUiState`, `HomeAction`, `HomeUiEvent` existentes.
- Produces: `HomeViewModel` com API pública **inalterada** (`uiState: StateFlow<HomeUiState>`, `onAction(HomeAction)`, eventos), delegando a colaboradores internos por assunto.

- [ ] **Step 1:** Mapear responsabilidades do arquivo (agrupar funções por assunto: carga do dia, resumo, ações de ponto, busca/prévia de dia, avisos, saldo) e escrever o mapa no topo de um arquivo local de trabalho; aprovar o corte com o dono.
- [ ] **Step 2:** Escrever testes de caracterização do que não tem cobertura (nomear `HomeViewModel…CaracterizacaoTest`, assert sobre `uiState` e eventos emitidos) e rodar: devem **passar** contra o código atual.
- [ ] **Step 3:** Extrair um assunto por vez para colaboradores (classes `internal`, mesmo pacote), mantendo corpos idênticos; após **cada** extração: compilar e rodar `./gradlew :app:testDebugUnitTest --tests '*home*'`.
- [ ] **Step 4:** Suíte JVM completa verde; `tools/check_tamanho_arquivos.sh` mostra `HomeViewModel.kt` ≤ 500 linhas ou novo limite justificado. Commit por extração.

### Task 0.6: Portão da Fase 0

- [ ] **Step 1:** Suíte JVM verde, `check_tokens.sh` e `check_tamanho_arquivos.sh` OK, `DESIGN.md`/`PRODUCT.md` aprovados pelo dono.
- [ ] **Step 2:** Atualizar `docs/PLANEJAMENTO.md` (documento único) com o resumo desta fase. Abrir PR(s) contra `master`.

---

## Fase 1 — Caminho crítico externo (detalhada; roda em paralelo às Fases 0–2)

### Task 1.1: Recrutar testadores (tarefa do dono, com apoio)

**Files:**
- Create: `docs/superpowers/plans/kit-testadores.md` (local)

**Interfaces:**
- Produces: texto de convite em pt-BR, link de adesão do teste fechado, checklist de feedback (5 tarefas curtas: instalar, bater ponto, ver histórico, criar ausência, enviar observação), planilha de acompanhamento.

- [ ] **Step 1:** Redigir o convite e o checklist; dono revisa.
- [ ] **Step 2:** Dono recruta **15 a 20** pessoas (mínimo 12 após descontar desistências) e coleta o e-mail Google de cada uma.
- [ ] **Step 3:** Registrar no kit a data de início e a contagem de dias (14 consecutivos) por testador.

### Task 1.2: Abrir o teste fechado na Play Console (tarefa do dono, com roteiro)

**Files:**
- Create: `docs/superpowers/plans/roteiro-play-console.md` (local)

**Interfaces:**
- Consumes: AAB assinado gerado por `tools/build_release.sh` (conferir o script antes de usar).

- [ ] **Step 1:** Gerar AAB de release com versão nova (`versionCode` maior que 38) a partir do build estável do momento; subir na faixa de **teste fechado**, lista de testadores por e-mail ou grupo.
- [ ] **Step 2:** Conferir que os testadores recebem o link e conseguem instalar; confirmar na Play Console o contador de testadores optados.
- [ ] **Step 3:** Marcar o dia 1 dos 14 e agendar lembrete no dia 14 para solicitar acesso à produção.

### Task 1.3: Cadência de builds durante o teste

- [ ] **Step 1:** Ao fechar cada onda de design, gerar novo AAB (incremento de `versionCode`) e subir para a mesma faixa fechada **sem remover testadores** (isso não reinicia os 14 dias; conferir no console).
- [ ] **Step 2:** Registrar feedback recebido e transformar em itens do `docs/PLANEJAMENTO.md`.

---

## Fase 2 — Ondas de design e refatoração (por onda: spec + plano detalhado ao iniciar)

Cada onda repete o **ciclo padrão** abaixo; o plano detalhado da onda (arquivos exatos, testes, capturas) é escrito no início dela via brainstorming → writing-plans.

**Ciclo padrão por tela (portão de saída da onda):**
- [ ] `critique`/`audit` + levantamento do desvio do padrão de fluxo (UiState, Action/UiEvent, ViewModel, Screen só composição, estados explícitos).
- [ ] Testes de caracterização do ViewModel e capturas Roborazzi **antes**.
- [ ] Divisão por responsabilidade (`distill`/`layout`/`extract`), mover sem reescrever; compilar → testes → capturas a cada divisão.
- [ ] Redesenho com tokens da direção A; `typeset`, `colorize` onde couber; `adapt` (tablet, fonte 2.0× a 360 dp); `optimize` (recomposição); `harden` (vazio/erro/carregando, pt-BR); `quieter` em telas densas; `polish`.
- [ ] `check_tokens.sh` e `check_tamanho_arquivos.sh` sem piora; allowlists reduzidas para os arquivos da onda; PR; novo AAB para o teste fechado.

| Ordem | Onda | Telas | Comandos específicos | Refatoração obrigatória |
| --- | --- | --- | --- | --- |
| 1 | 1B | Histórico, Calendário | critique → distill/layout → adapt → quieter → polish | `HistoryScreen` (3.309 linhas); criar `Action`/`UiEvent` em history e calendario |
| 2 | 1C | Registrar ponto, editar ponto, câmera | shape (diálogo × tela cheia) → animate leve → harden | `UiState` e `ViewModel` para camera |
| 3 | 3 | Relatórios, Gráficos, Horas Extras, Saldo (bancohoras), Ciclos (historicociclos), Auditoria, Pendências, Calculadora | critique → colorize (skill `dataviz`) → typeset → polish | `UiState`/`Action`/`UiEvent` onde faltam (bancohoras, calculadora, graficos, horasextras, relatorios; Action/UiEvent em auditoria, historicociclos, pendencias) |
| 4 | 2 | Configurações (~25 telas; 83 arquivos; 25 ViewModels) | audit por grupo → layout/typeset → clarify (pt-BR) → extract das linhas de configuração | `BackupScreen` (3.249), `BackupViewModel` (1.278), `ImportarPontoFacilScreen` (2.276), `SettingsMainScreen` (2.149) |
| 5 | 4 | Chamados, Ausências, Lixeira, Notificações, Assinatura, Sobre, Ajuda, Atualização | audit → clarify → harden | `ChamadoDetailScreen` (2.047), `ChamadoListScreen` (1.356), `AusenciaFormScreen` (1.528), `AusenciaBanner` (1.175); `UiState` em chamado e notificacoes |
| 6 | 5 | Onboarding, Splash | onboard → delight → animate | `OnboardingScreen` (3.003), `OnboardingViewModel` (929) |
| — | Navegação | `MeuPontoNavHost` (1.065) | — | dividir por área, sem mudar rotas (junto da Onda 4 ou ao final, decidir na spec da onda) |

### Task 2.0: Início de cada onda (modelo)

- [ ] **Step 1:** `git fetch` + `gh pr list`; criar worktree `.claude/worktrees/onda-<id>`, branch `feat/onda-<id>-…`.
- [ ] **Step 2:** Brainstorming curto da onda → spec → plano detalhado em `docs/superpowers/plans/`.
- [ ] **Step 3:** Executar com subagentes e revisão; validar no aparelho **com backup prévio**; fechar com PR e resumo no `docs/PLANEJAMENTO.md`.

---

## Fase 3 — Funcionalidade pendente (spec e plano próprios por item)

- [ ] 3.1 Corrigir crash do ResumoCard Expandido × Painel de Embarque (reproduzir com teste antes; `superpowers:systematic-debugging`).
- [ ] 3.2 Corrigir reimportação Ponto Fácil "sobrescrever dia" que apaga férias sem passar pelo caso de uso (teste de regressão que falha hoje e passa depois); tratar órfãos de arquivos ao excluir emprego/`clearAllTables`.
- [ ] 3.3 Leitura do PDF das férias e registro do valor recebido (migração + teste JVM de migração + classificação da tabela no teste de backup).
- [ ] 3.4 Férias Fase 2 (valores): casos de uso de domínio com testes validados pela CLT (arts. 129–153) e por casos reais do dono; migração se houver entidade nova.
- [ ] 3.5 Ícone de documentos na lista de ausências (`AusenciaCard`).
- [ ] 3.6 Fechar pendências de aparelho do dono: documentos das férias, ensaio da migração 75→76 (e novas) com cópia do banco real.
- [ ] 3.7 **Regra de dias sem registro (CORREÇÃO PRIORITÁRIA — entra logo após o PR da Onda 1B, antes da Onda 1C; decisão do dono, 2026-10-26).** Horas só contam com batida de ponto no dia OU ausência que gera cálculo de horas, sempre. Dia útil depois da 1ª batida do emprego (hoje 11/08/2025) sem ponto e sem ausência = INCONSISTÊNCIA a resolver (bater ponto / registrar ausência / justificar a inconsistência), sem saldo negativo automático; antes da 1ª batida o dia é neutro (sem falta nem pendência). Hoje o dia útil passado sem ponto vira falta de −8h (`ObterResumoDiaCompletoUseCase.saldoDiaMinutos`), e o Histórico mostrou −170h a −248h/mês no início do contrato (pré-existente). Impacto: domínio (saldo do dia, banco `CalcularBancoHorasUseCase`, ciclos e zeramentos automáticos, alertas), Home, Histórico, Relatórios, Pendências/Auditoria (a Onda 3 consome a nova inconsistência "dia sem registro" na tela de Pendências). Começar por brainstorming → spec → plano; validar com dados reais do aparelho (banco de 26/10: admissão 10/11/2021, 1ª batida 11/08/2025, 10 zeramentos automáticos desde 11/08/2021). Issue de acompanhamento: ver GitHub.
- [ ] 3.8 **Seletor "Mês de RH | Ciclo do banco" no cabeçalho do Histórico (correção C-02; decisão do dono, 2026-10-26).** Trabalhado, Saldo e Pendências do cabeçalho passam a ser do mês de RH OU do ciclo do banco de horas que contém o dia à vista, com o intervalo `dd/MM a dd/MM` no rótulo. O calendário continua contínuo (não prende a tela a um período). Sem banco de horas só aparece o mês de RH. A escolha fica lembrada. Vem logo depois de 3.7, porque ambos dependem do mesmo cálculo de ciclo/zeramento. Rastreado em `plano-correcoes.md`.

Portão: suíte JVM verde; nenhuma regra validada alterada; migrações ensaiadas com banco real.

---

## Fase 4 — Cobrança Premium e Wear OS

- [ ] 4.1 **Decisão do dono (bloqueia a fase):** preços mensal e anual e eventual período de teste gratuito.
- [ ] 4.2 Spec da fronteira gratuito × Premium tela a tela: gratuito = tema claro/escuro, 1 emprego, registrar ponto, histórico, ausências exceto férias; Premium = férias e todo o resto. Definir comportamento ao expirar: somente leitura, nunca apagar (teste para cada recurso Premium com assinatura expirada).
- [ ] 4.3 Estado "bloqueado" padronizado (componente em `presentation/components`) com o que é, preço e como assinar; tela de Assinatura com preço e renovação claros em pt-BR; restauração de compra.
- [ ] 4.4 Play Console: criar os dois produtos com os IDs exatos de `domain/model/assinatura/AssinaturaConstantes.kt`; perfil de pagamentos e impostos; testadores licenciados; compra de ponta a ponta, falha, cancelamento e restauração.
- [ ] 4.5 Wear OS (5 arquivos): coerência de cor e tipografia com o sistema; tile e sincronização verificados em emulador Wear pareado ao emulador do celular; capturas para a ficha.

Portão: compra testada de ponta a ponta; app gratuito completo sem assinatura; emulador Wear sincronizando.

---

## Fase 5 — Qualidade e prontidão técnica

- [ ] 5.1 Dados: ensaio de migração e restauração de backup com cópia do banco real; conferir regra de impressão digital do backup.
- [ ] 5.2 Desempenho: medir abertura do app e registro de ponto (antes/depois), fixar metas numéricas; avaliar baseline profile e Macrobenchmark (não existe `baseline-prof.txt`); revisar recomposição das telas pesadas.
- [ ] 5.3 Acessibilidade: TalkBack nos fluxos principais, fonte 2.0×, contraste e alvos de toque.
- [ ] 5.4 Release: build de release (R8) rodado em aparelho com backup prévio; revisar permissões e manifest; confirmar `targetSdk` exigido pela Google na data do envio; versão final e AAB assinado.
- [ ] 5.5 Suíte JVM, `lintDebug`, UI Automator no aparelho (`tools/ui_tests.sh`), catracas de tokens e de tamanho: tudo verde e allowlists zeradas ou justificadas.

---

## Fase 6 — Ficha da Play Store e promoção

- [ ] 6.1 Política de privacidade: atualizar `politica-de-privacidade.md` (hoje de 11/05/2026) para Crashlytics, Analytics, Auth, push, Billing, backup em nuvem e câmera; publicar em URL pública. Conferir no código se o login é obrigatório; se houver conta, implementar/verificar exclusão de conta e dados dentro do app.
- [ ] 6.2 Formulário Segurança dos dados, classificação etária, público-alvo adulto, categoria, declaração de anúncios e de permissões sensíveis.
- [ ] 6.3 Ativos: ícone, imagem de recurso, capturas de celular, tablet 7"/10" e Wear; textos de loja e notas da versão em pt-BR; contato/suporte.
- [ ] 6.4 Após 14 dias consecutivos com 12+ testadores, solicitar acesso à produção; promover o build testado com **rollout gradual** (10–20%), monitorar Crashlytics, pausar diante de crash ou bug de dados; manter caminho de correção rápida.

---

## Critérios de pronto (portão de produção)

1. Teste fechado cumprido e acesso à produção liberado.
2. Nenhuma perda de dados em migração, backup ou reimportação, comprovada com banco real.
3. ~54 telas no sistema novo; `check_tokens.sh` com allowlist zerada; capturas regravadas.
4. Todas as telas no mesmo padrão de fluxo; nenhum arquivo de tela/ViewModel acima do limite; suíte JVM verde após cada divisão; nenhuma regra validada alterada.
5. Textos, estados vazios e de erro revisados em pt-BR.
6. Metas numéricas de desempenho atingidas.
7. Cobrança e restauração testadas; app gratuito completo sem assinatura.
8. Wear funcionando no emulador pareado.
9. Ficha completa e coerente com política e código; `lintDebug` sem erros novos; release (R8) testado.

## Self-review (spec × plano)

- Cobertura: direção A (0.2, Fase 2), Painel só na Home (restrição global), todas as telas (Fase 2), refatoração e regras (Fase 0.3/0.5, ciclo padrão, restrições globais), Premium (Fase 4), Wear (4.5), férias Fase 2 e bugs (Fase 3), teste fechado e recrutamento (Fase 1), ficha, privacidade e rollout (Fase 6), critérios de pronto.
- Lacunas assumidas e sinalizadas: preços (4.1), fronteira Premium por tela (4.2), local da divisão do `MeuPontoNavHost`, metas numéricas de desempenho (5.2) — todas decididas na spec da própria fase.
- Consistência: limite de 500 linhas fixado em 0.2 e usado em 0.3, 0.5 e no ciclo padrão; nomes `check_tamanho_arquivos.sh` e `tamanho_allowlist.txt` idênticos em todas as menções.
