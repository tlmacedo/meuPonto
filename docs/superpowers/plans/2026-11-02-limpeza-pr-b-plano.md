# Limpeza PR B — relógio injetável, JanelaMeses e falhas de carga do Histórico

> **Para executores:** use `superpowers:subagent-driven-development`. Passos com checkbox (`- [ ]`).

**Objetivo:** o Histórico deixa de depender do relógio real (testes determinísticos; some a falha conhecida de `HistoryViewModelJanelaTest`, #103), a janela pedida/recebida vira um tipo (`JanelaMeses`) e as falhas de carga ao saltar/tentar de novo deixam o estado coerente (C-14 parcial, C-15, C-17). Sem banco, sem mudança de regra de cálculo.

**Arquitetura:** `HistoryViewModel` recebe um `java.time.Clock` (já provido por `di/NotificationModule.kt`) e deriva `hoje`; funções puras ganham `hoje` por parâmetro. Os 4 campos soltos `mesMaisAntigoCarregado`/`mesMaisRecenteCarregado`/`janelaRecebidaAntigo`/`janelaRecebidaRecente` viram dois `JanelaMeses`. As correções de C-17 ficam em `HistoryViewModel`/`HistoryEstadoJanela`/`HistoryResumoCabecalho`.

**Stack:** Kotlin, coroutines/Flow, Compose, MockK/JUnit.

**Spec:** `docs/superpowers/plans/plano-correcoes.md` (C-14, C-15, C-17) e as issues #103/#104. Comportamento visível não muda, exceto C-17 (erros que hoje somem ou deixam estado incoerente).

## Global Constraints

- JDK 21; **um Gradle por vez** (`ps aux | grep GradleWrapperMain` antes); testes focados com `--tests`; suíte completa só na Task 5, em segundo plano (~10–28 min). **Esperado ao final: 0 falhas** (a falha de `HistoryViewModelJanelaTest` deve sumir com o relógio fixo).
- pt-BR em código, KDoc, mensagens e testes. Datas de teste **fixas e passadas**; nada de `LocalDate.now()`/`YearMonth.now()` novo em teste (use o `Clock` do harness).
- `CancellationException` nunca vira erro (relançar antes de `catch (Exception)`).
- Sem `Color(0x…)`/raios novos; `.kt` de `presentation/` ≤ 500 linhas fora da allowlist: **`HistoryViewModel.kt` 479 e `HistoryUiState.kt` 482 — se a mudança passar de 500, extrair para `HistoryEstadoJanela.kt` (105 linhas)**; não entrar na allowlist.
- Números do Histórico, saldo e banco de horas **idênticos** quando nada falha.

## Rulings do plano (conferir)

1. **Fora do PR B:** `HistoryUiState` como `sealed interface` (máquina de estados), `CalendarView` desacoplado de `screen.history`, `InfoDiaHistorico` anêmico, `CargaJanela`×`CargaMesRh`, `AlternarFeriadoAtivo(id, novoValor)`, `IrParaMes(YearMonth)` e `enum Fluxo` (C-14 restante). Custo se errado: C-14 fica parcialmente aberto (cria issue); o ganho do PR é relógio + `JanelaMeses`, o que desbloqueia os testes.
2. **Relógio:** `Clock` injetado no `HistoryViewModel` como **último** parâmetro com default `Clock.systemDefaultZone()` (Hilt resolve o `Clock` do `NotificationModule`; testes posicionais antigos continuam compilando). Defaults de `HistoryUiState` com `now()` ficam (valores iniciais substituídos na carga); `podeAvancarMes` passa a `fun podeAvancarMes(hoje: LocalDate): Boolean`. `MontarDiasHistoricoUseCase`, `HistoryPeriodo` e UI (`HistoryCalendarioConteudo`, `HistoryScreen`) **não mudam** (domínio/UI; custo se errado: ainda há `now()` lá, fora do alvo de C-15).
3. **C-17(a):** `RolarParaData` só é emitido depois de a janela chegar (`carregandoJanela` volta a false); em falha, `diaVisivel` e o resumo voltam ao estado anterior ao salto. **C-17(c):** "Tentar de novo" mantém `erroCarga` até a primeira entrega de dados. **C-17(d):** o erro do resumo aparece mesmo com números anteriores, e `diasDoMesRh` é limpo no erro; a exportação é bloqueada com erro do resumo.

## Review Focus

1. **Cabeçalho/saldo iguais** com o relógio real em qualquer dia do mês (testes com `Clock.fixed` em dia < 11 e ≥ 11 passam).
2. **Saltar para um dia/mês e a carga falhar** não deixa cabeçalho, resumo ou `diaVisivel` no mês do salto.
3. **Falha da observação do emprego** reverte a janela e `carregandoJanela` não fica preso em true.
4. **"Tentar de novo"** não amplia a janela enquanto recarrega.
5. **Erro do resumo** aparece e a exportação não usa dias velhos.
6. `carregarMaisComFiltro` sem emprego atual não zera o erro sem recarregar.

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/` salvo indicação; testes em `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/`)

| Arquivo | Mudança |
| --- | --- |
| `HistoryViewModel.kt`, `HistoryUiState.kt`, `HistoryEstadoJanela.kt`, `HistorySaldoCalculador.kt` | T1 |
| `HistoryJanela.kt`, `HistoryUiState.kt`, `HistoryEstadoJanela.kt`, `HistoryViewModel.kt`, `HistoryCorpo.kt` (chaves ~l.112-113), `captura/HistoricoFixtures.kt` | T2 |
| `HistoryViewModel.kt`, `HistoryEstadoJanela.kt` | T3 |
| `HistoryViewModel.kt`, `HistoryResumoCabecalho.kt` | T4 |

---

### Task 1: relógio injetável (C-15)

**Files:** `HistoryViewModel.kt` (construtor ~l.43-65; `irParaHoje` ~l.325, `irParaMes` ~329, `irParaDia` ~338; criação de `HistoryCarga`/`HistorySaldoCalculador` ~67-74), `HistoryUiState.kt` (`diaRepresentativo` ~l.28, `podeAvancarMes` ~l.450), `HistoryEstadoJanela.kt` (~l.60 e ~82-83), `HistorySaldoCalculador.kt` (~l.42) · Test: `HistoryVmHarness.kt`, `HistoryViewModelTrocaEmpregoTest`, `HistoryActionTest`, `HistorySaldoInicialCacheTest`, `HistoryViewModelJanelaTest`.

**Interfaces — Produces:**
- `HistoryViewModel(…, savedStateHandle: SavedStateHandle, clock: Clock = Clock.systemDefaultZone())`; internamente `hoje = { LocalDate.now(clock) }`, repassado a `HistoryCarga(hoje = …)` e a `HistorySaldoCalculador(calcularBancoHorasUseCase, hoje: () -> LocalDate = { LocalDate.now() })`.
- `fun diaRepresentativo(mes: YearMonth, hoje: LocalDate): LocalDate` (sem `now()`); `HistoryUiState.podeAvancarMes(hoje: LocalDate): Boolean`; `irParaMes`/`irParaDia` usam `YearMonth.from(hoje())`.
- `HistoryVmHarness` expõe `val relogio: Clock` (fixo, p.ex. 2026-10-25) e `mesAtual` derivado dele; `criarViewModel()` passa o `clock`.

- [ ] **Step 1 (testes):** (a) com `Clock.fixed` em dia 2 e em dia 20, `HistoryViewModelJanelaTest` "cabecalho com dia de inicio 11…" e "saldo por dia da janela…" passam nos dois dias (hoje a falha conhecida some); (b) `irParaHoje` usa o relógio injetado; (c) `diaRepresentativo(mes, hoje)` devolve `hoje` quando `mes` é o mês de `hoje` e o dia 15 nos demais; (d) `HistorySaldoInicialCacheTest` e `HistoryViewModelTrocaEmpregoTest`/`HistoryActionTest` sem `now()` real (usam `relogio`).
- [ ] **Step 2:** rodar `--tests '*HistoryViewModel*' --tests '*HistoryActionTest' --tests '*HistorySaldoInicialCacheTest'` → falham/não compilam.
- [ ] **Step 3:** implementar. **Step 4:** passam, **sem** a falha de `HistoryViewModelJanelaTest`; `check_tamanho_arquivos.sh` ok. **Step 5:** commit `refactor(historico): relógio injetável e testes determinísticos`.

### Task 2: `JanelaMeses` pedida/recebida (C-14 parcial)

**Files:** os 6 acima · Test: `HistoryJanelaTest`, `HistoryViewModelFalhaJanelaTest`, `HistoryViewModelTrocaEmpregoTest`, `HistoryEstadoJanelaTest`.

**Interfaces — Produces:** `HistoryUiState.janelaPedida: JanelaMeses` e `janelaRecebida: JanelaMeses` (tipo existente em `HistoryJanela.kt`: `JanelaMeses(maisAntigo, maisRecente)` com `require(maisAntigo <= maisRecente)`) no lugar dos 4 campos soltos; `carregandoJanela` = `janelaRecebida != janelaPedida`; `mesesCarregados`/`podeVoltarMes` e `HistoryCorpo.EfeitosRolagemContinua` leem de `janelaPedida`. `comDadosDaJanela`, `comErroDaJanela` e `paraNovoEmprego` operam sobre os dois tipos.

- [ ] **Step 1 (testes):** `carregandoJanela` verdadeiro quando pedida ≠ recebida e falso depois de `comDadosDaJanela`; `comErroDaJanela` iguala a pedida à recebida; `paraNovoEmprego` reinicia ambas; o invariante de `HistoryViewModelTrocaEmpregoTest` (~l.152-153) passa a comparar `janelaPedida == janelaRecebida`; fixtures (`HistoricoFixtures` ~211-212, 291, 312-313) atualizadas.
- [ ] **Step 2:** rodar `--tests '*HistoryJanelaTest' --tests '*HistoryEstadoJanelaTest' --tests '*HistoryViewModel*'` → falham. **Step 3:** implementar (mecânico; nenhum comportamento muda). **Step 4:** passam; `HistoryUiState.kt` e `HistoryViewModel.kt` ≤ 500; `check_tokens.sh`/`check_tamanho_arquivos.sh` ok. **Step 5:** commit `refactor(historico): janela pedida e recebida como JanelaMeses`.

### Task 3: falhas de salto e de recarga (C-17 a, b, c, e)

**Files:** `HistoryViewModel.kt` (`irParaDia`/`irParaMes` ~l.334-353; observação do emprego ~185-196; `tentarDeNovo` ~307-310; `carregarMaisComFiltro` ~296-301), `HistoryEstadoJanela.kt` (`comErroDaJanela` ~45-54) · Test: `HistoryViewModelFalhaJanelaTest`, `HistoryViewModelObservacaoEmpregoTest`.

**Comportamento:** (a) em `irParaDia`/`irParaMes`, `RolarParaData` só é emitido quando a janela chega (primeira entrega de dados após o salto); em falha, `diaVisivel` e o resumo/cabeçalho voltam ao estado anterior ao salto. (b) o `catch` da observação do emprego usa `comErroDaJanela(mensagem)` (reverte a janela; `carregandoJanela` não fica true). (c) `tentarDeNovo` não limpa `erroCarga` antes da primeira entrega (o próprio `comDadosDaJanela` já o limpa), de modo que a rolagem continue pausada durante o retry. (e) `carregarMaisComFiltro` com `empregoIdAtual == null` chama `tentarDeNovo()` e retorna, sem limpar o erro antes.

- [ ] **Step 1 (testes que falham):** salto com falha de carga → `diaVisivel` original e nenhum `RolarParaData` emitido; salto com sucesso → `RolarParaData` emitido uma vez, depois da chegada; falha da observação do emprego → `carregandoJanela == false` e `erroCarga` preenchido; `tentarDeNovo` com carga em voo → `pedidosAutomaticosPausados` continua verdadeiro e a janela não é ampliada; `carregarMaisComFiltro` sem emprego atual → erro mantido e uma nova tentativa de carga.
- [ ] **Step 2:** rodar `--tests '*HistoryViewModelFalhaJanelaTest' --tests '*HistoryViewModelObservacaoEmpregoTest'` → falham. **Step 3:** implementar; se `HistoryViewModel.kt` passar de 500, extrair a lógica de salto para `HistoryEstadoJanela.kt`. **Step 4:** passam; testes de ViewModel seguem verdes. **Step 5:** commit `fix(historico): salto e nova tentativa deixam o estado coerente quando a carga falha`.

### Task 4: erro do resumo visível e exportação segura (C-17 d)

**Files:** `HistoryViewModel.kt` (catch do resumo ~l.279-283; `exportarParaCsv` ~l.404), `HistoryResumoCabecalho.kt` (~l.134 `if (erroResumo && !numerosEmDia)` e ~l.262) · Test: `HistoryViewModelFalhaResumoTest`.

**Comportamento:** o erro do resumo aparece mesmo quando o mês já tinha números (`if (erroResumo)`), e no erro `diasDoMesRh` é limpo e `periodoDoResumo = null` (`resumoEmDia` falso); `exportarParaCsv` não exporta com `erroResumo` verdadeiro (mostra a mensagem de erro existente do Histórico). Texto de erro existente, pt-BR, sem `e.message`.

- [ ] **Step 1 (testes):** resumo falha com números anteriores → `erroResumo` verdadeiro, `resumoEmDia` falso e `diasDoMesRh` vazio; `exportarParaCsv` com `erroResumo` não chama o exportador e emite mensagem de erro; sem erro, exporta como hoje.
- [ ] **Step 2:** rodar `--tests '*HistoryViewModelFalhaResumoTest' --tests '*HistoryViewModel*'` → falham. **Step 3:** implementar sem crescer `HistoryResumoCabecalho.kt` (~304) além do limite. **Step 4:** passam; `check_tamanho_arquivos.sh` ok. **Step 5:** commit `fix(historico): erro do resumo fica visível e a exportação não usa dados velhos`.

### Task 5: portão do PR B

- [ ] **Step 1:** suíte completa e lint em segundo plano (`:app:testDebugUnitTest :app:lintDebug --continue`), `check_tokens.sh`, `check_tamanho_arquivos.sh`; **esperado 0 falhas**.
- [ ] **Step 2:** `/code-review` (e `/pr-review-toolkit:review-pr`: mexe no estado/saldo do Histórico); corrigir Critical/Important numa rodada única.
- [ ] **Step 3 (aparelho, se conectado e desbloqueado):** backup, `adb install -r`, conferir Histórico (Trabalhado, Saldo, Banco iguais aos de antes; saltar de mês e voltar a hoje funciona; sem "—").
- [ ] **Step 4:** abrir o PR ("Parte de #103"), mesclar com permissão, voltar à master, `git pull`, apagar a branch; atualizar `plano-correcoes.md` (C-14 parcial, C-15, C-17) e `PLANEJAMENTO.md`; abrir issue do restante de C-14.

## Auto-revisão

- **Cobertura:** C-15 (T1), C-14 parcial (T2), C-17 a–e (T3, T4); resto de C-14 fica em issue (Ruling 1).
- **Tipos consistentes:** `JanelaMeses` já existe em `HistoryJanela.kt`; `Clock` já provido em `NotificationModule`.
- **Proporção:** 5 tarefas; texto = assinaturas, comportamento e testes.
