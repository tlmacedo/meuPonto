# Horas Extras: períodos padrão (RH e banco) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A tela Horas Extras abre no mês vigente do RH, com atalhos "Mês RH" e "Ciclo do banco" e datas livres.

**Architecture:** O `HorasExtrasViewModel` passa a carregar emprego e versão de jornada no `init`, calcular os períodos com `PeriodoRH.criarPara` e `periodoDoCicloBanco` (já existentes) e disparar a busca existente. A tela ganha uma linha de `FilterChip`. `ListarDiasComHoraExtraUseCase` não muda.

**Tech Stack:** Kotlin, Compose Material3, Hilt, Turbine/MockK (JVM), Timber.

**Spec:** `docs/superpowers/specs/2026-11-15-horas-extras-periodos-design.md`

## Global Constraints

- Textos e comentários em pt-BR; chips com os rótulos exatos "Mês RH" e "Ciclo do banco".
- Reaproveitar `PeriodoRH.criarPara(dataReferencia: LocalDate, diaInicioFechamento: Int): PeriodoRH` (campos `dataInicio`, `dataFim`) e `periodoDoCicloBanco(dataReferencia: LocalDate, versao: VersaoJornada): PeriodoCicloBanco?` (campos `dataInicio`, `dataFim`). Não criar novo cálculo de período.
- Versão vigente: `VersaoJornadaRepository.buscarPorEmpregoEData(empregoId: Long, data: LocalDate): VersaoJornada?`.
- "Hoje" vem de `java.time.Clock` injetado (já provido em `di/NotificationModule.kt`, `provideClock()`); nos testes, `Clock.fixed`.
- Cores e raios só por tokens do tema (`tools/check_tokens.sh`); arquivo `.kt` de `presentation/` com no máximo 500 linhas.
- JDK 21: `export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`.
- Trabalhar em worktree `.claude/worktrees/horas-extras-periodos`, branch `feat/horas-extras-periodos`, PR contra `master`.

## Review Focus

- Emprego sem versão de jornada (`buscarPorEmpregoEData` devolve null): abrir no mês civil, sem chip do banco, sem erro.
- Dia de fechamento do RH diferente de 1 (ex.: 21) e virada de ano (hoje 05/01 com fechamento 21 gera 21/12 a 20/01).
- Banco ativo mas `dataInicioCicloBancoAtual` nulo (`periodoDoCicloBanco` devolve null): chip do banco oculto.
- Sem emprego cadastrado ou erro ao obter o emprego: tela abre sem datas, com a mensagem atual e sem travar em `isLoading`.
- Escolher o atalho e depois editar uma data à mão: vira `PERSONALIZADO`, e voltar ao atalho recalcula as duas datas.

---

### Task 1: ViewModel com períodos padrão e atalhos

**Files:**
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/horasextras/HorasExtrasViewModel.kt`
- Test: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/horasextras/HorasExtrasViewModelTest.kt`

**Interfaces:**
- Produces: `enum class PeriodoHorasExtras { MES_RH, CICLO_BANCO, PERSONALIZADO }`; `HorasExtrasUiState` ganha `periodoSelecionado: PeriodoHorasExtras = PERSONALIZADO` e `cicloBancoDisponivel: Boolean = false`; `HorasExtrasAction.SelecionarPeriodo(val periodo: PeriodoHorasExtras)`.
- Construtor novo: `HorasExtrasViewModel(obterEmpregoAtivoUseCase, listarDiasComHoraExtraUseCase, versaoJornadaRepository: VersaoJornadaRepository, clock: Clock)`.

- [ ] **Step 1: Ajustar o `setup()` do teste e escrever os testes novos (vermelhos).** O `setup` passa a criar `versaoJornadaRepository = mockk()` e `Clock.fixed(Instant de 2026-11-10, ZoneId.of("America/Boa_Vista"))`, e a stubar `obterEmpregoAtivoUseCase()` e `buscarPorEmpregoEData` antes de construir o ViewModel (o `init` agora consulta os dois). Os 3 testes atuais continuam valendo, com o stub de `listarDiasComHoraExtraUseCase` aceitando as buscas do `init` (`any()`), e a assertion de `dias` no teste 1 feita após as ações. Testes novos, com versão mockada (`diaInicioFechamentoRH`, `temBancoHoras`, `dataInicioCicloBancoAtual`, período do banco):
  - `abre no mes vigente do RH`: fechamento 21, hoje 10/11/2026 dá `dataInicio == 2026-10-21`, `dataFim == 2026-11-20`, `periodoSelecionado == MES_RH`, e `listarDiasComHoraExtraUseCase(1L, 2026-10-21, 2026-11-20)` foi chamado.
  - `virada de ano`: hoje 05/01/2027, fechamento 21, dá `2026-12-21` a `2027-01-20`.
  - `selecionar CICLO_BANCO preenche datas do ciclo`: ciclo de 3 meses iniciado em 2026-09-01, dá `2026-09-01` a `2026-11-30`, `cicloBancoDisponivel == true`.
  - `sem versao abre no mes civil sem ciclo`: `buscarPorEmpregoEData` devolve null, dá `2026-11-01` a `2026-11-30`, `cicloBancoDisponivel == false`.
  - `banco sem data de inicio do ciclo oculta o atalho`: `temBancoHoras` true e `dataInicioCicloBancoAtual` null, `cicloBancoDisponivel == false`.
  - `editar data manual vira PERSONALIZADO e voltar ao atalho recalcula`: depois de `AlterarDataFim`, `periodoSelecionado == PERSONALIZADO`; depois de `SelecionarPeriodo(MES_RH)`, as duas datas voltam ao mês RH.
  - `sem emprego cadastrado abre sem datas e sem loading`: `NenhumEmpregoCadastrado`, `dataInicio == null`, `isLoading == false`.
- [ ] **Step 2: Rodar `./gradlew :app:testDebugUnitTest --tests "*HorasExtrasViewModelTest"` e ver falhar** (construtor e tipos inexistentes).
- [ ] **Step 3: Implementar no `HorasExtrasViewModel`.** `init { carregarPeriodoPadrao() }` obtém o emprego ativo e a versão de `LocalDate.now(clock)`, guarda a versão e o `empregoId` em campos privados, define `cicloBancoDisponivel = versao != null && periodoDoCicloBanco(hoje, versao) != null` e aplica `MES_RH`. Uma função `aplicarPeriodo(PeriodoHorasExtras)` calcula De/Até (mês civil quando não há versão), atualiza o estado e chama `buscarSePeriodoCompleto()`. `SelecionarPeriodo(PERSONALIZADO)` é ignorada. `AlterarDataInicio/Fim` passam a gravar `periodoSelecionado = PERSONALIZADO`. Falha ao obter emprego deixa o estado sem datas e mantém o tratamento de mensagem atual. Comentários em pt-BR explicando as regras. Logs `Timber` em `carregarPeriodoPadrao` e `aplicarPeriodo` com período escolhido, origem das datas e resultado (esperado × recebido, p. ex. "versão ausente → mês civil").
- [ ] **Step 4: Rodar o mesmo comando e ver passar.**
- [ ] **Step 5: Commit** — `feat(horas-extras): abrir no mês vigente do RH com atalho do ciclo do banco`

### Task 2: Chips na tela

**Files:**
- Modify: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/horasextras/HorasExtrasScreen.kt`

**Interfaces:**
- Consumes: `uiState.periodoSelecionado`, `uiState.cicloBancoDisponivel`, `HorasExtrasAction.SelecionarPeriodo(PeriodoHorasExtras)` (Task 1).

- [ ] **Step 1: Adicionar um composable privado `SeletorPeriodo(periodoSelecionado, cicloBancoDisponivel, onSelecionar)`** com `FilterChip` "Mês RH" e, só se `cicloBancoDisponivel`, "Ciclo do banco"; `selected` reflete `periodoSelecionado`. Usar `FlowRow` (ou `Row` com `horizontalScroll`) para quebrar linha a 360dp com fonte 2.0×. Inserir no topo do `Column`, acima dos seletores de data, e trocar o texto vazio por "Carregando período…" enquanto não houver datas e `isLoading` for verdadeiro; manter a mensagem atual quando não houver emprego.
- [ ] **Step 2: Verificar** — `./gradlew :app:compileDebugKotlin`, `tools/check_tokens.sh` e `tools/check_tamanho_arquivos.sh` sem violações.
- [ ] **Step 3: Se existir captura Roborazzi desta tela, regravar** (`grep -rn HorasExtras app/src/test | grep -i roborazzi`); se não existir, nada a fazer.
- [ ] **Step 4: Commit** — `feat(horas-extras): atalhos de período Mês RH e Ciclo do banco`

### Task 3: Validação completa e aparelho

- [ ] **Step 1:** `./gradlew :app:testDebugUnitTest` com 0 falhas (exceção conhecida: `ValidarIntegridadeDiaUseCaseTest` perto da meia-noite) e `./gradlew :app:assembleDebug`.
- [ ] **Step 2: Aparelho (RXGL20862QW):** `adb devices`, backup (`tools/db_manage.sh` ou `adb exec-out run-as br.com.tlmacedo.meuponto.debug tar -cf - databases files`), instalar por cima (`adb install -r`), abrir Configurações > Horas Extras. Conferir: abre no mês RH com datas preenchidas e lista gerada; "Ciclo do banco" troca as datas; editar uma data desmarca o chip; fonte 2.0× em 360dp sem corte. Capturar tela de evidência e restaurar o backup se algo foi alterado.
- [ ] **Step 3:** Seguir o fluxo pós-desenvolvimento do CLAUDE.md global (code-review, commit-push-pr, merge, voltar à master, limpar worktree). Registrar o chamado como pendente de publicação na 1.2.39 sem mexer nas notas de lançamento.
