# Onda 1B — Histórico unificado: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Unir Histórico e Calendário numa única tela "Histórico" (calendário contínuo, lista alternativa, célula rica, painel inferior do dia), no padrão de fluxo do projeto, sem alterar nenhuma regra de negócio.

**Architecture:** Primeiro protege (testes de caracterização + capturas), depois divide por responsabilidade só movendo código (`HistoryScreen`, `HistoryViewModel`, `HistoryUiState`), depois troca o eixo de carga para uma janela contínua de meses, funde camadas/filtros, entrega o painel do dia e remove a rota `calendario`. O cálculo de saldo continua em `calcularSaldoInicialDoPeriodo` + `MontarDiasHistoricoUseCase`.

**Tech Stack:** Kotlin, Jetpack Compose (Material 3), Hilt, Room (v76), MockK/Turbine/coroutines-test, Roborazzi, JDK 21.

**Spec:** `docs/superpowers/specs/2026-10-25-onda-1b-historico-design.md` (e, acima dela, `docs/superpowers/specs/2026-10-24-fechamento-producao-design.md`).

## Global Constraints

- Pacote de trabalho: `app/src/main/java/br/com/tlmacedo/meuponto/presentation/screen/history/` (daqui em diante `history/`); comentários e KDoc em pt-BR; JDK 21 (`export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home`).
- Regras de negócio validadas intocáveis: nada de mudança em `MontarDiasHistoricoUseCase`, `calcularSaldoInicialDoPeriodo`, `ResumoDiaCompleto`, status do dia, pendências, tolerâncias, banco de horas. Refatoração = mover sem reescrever.
- Ordem a cada divisão: `./gradlew :app:compileDebugKotlin` → `./gradlew :app:testDebugUnitTest` → capturas Roborazzi → commit pequeno. Nunca alterar nem apagar teste para fazê-lo passar (teste de classe removida é portado antes, ver Task 12).
- Todo `.kt` de `presentation/` ≤ 500 linhas (`tools/check_tamanho_arquivos.sh`); `tools/check_tokens.sh` sem dívida nova; cores e raios só por tokens do tema; direção visual A; textos pt-BR; tablet e fonte 2.0× a 360 dp.
- Sem mudar o formato do CSV nem o modelo de dados; sem migração de banco nesta onda.
- `docs/`, `.superpowers/`, `.claude/worktrees/` só locais: não commitar spec nem plano. Commits terminam com `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.
- Aparelho do dono = dados reais: backup prévio, instalar por cima, nunca desinstalar.
- Worktree `.claude/worktrees/onda-1b`, branch `feat/onda-1b-historico`, criada a partir de `feat/fase0-base` (PR #90 ainda aberto); depois rebase em `master`.

## Review Focus

1. Mês de RH com `diaInicio` ≠ 1 e meses curtos (dia 31 em fevereiro; virada de ano): o mês de RH visível e o resumo do cabeçalho devem cobrir exatamente do dia de início ao dia anterior do mês seguinte (Task 6).
2. Rolagem para trás/frente sem repetir nem pular dias: o saldo acumulado de cada dia deve ser idêntico ao da tela atual para os mesmos dados, mesmo ao crescer a janela (Tasks 2, 6).
3. Dia com feriado + várias ausências + ponto: o painel do dia lista um botão por item e nenhum se perde (Task 9).
4. Fonte 2.0× a 360 dp: a grade de 7 colunas cai sozinha para a Lista sem gravar a preferência; em fonte normal a preferência salva vale (Task 8).
5. Sem emprego ativo, sem pontos ou erro de carga: estados vazio/erro com texto pt-BR e ação clara (Task 11).

## Mapa de arquivos (decisões de estrutura)

Todos em `history/` salvo indicação. Alvo: cada arquivo ≤ 500 linhas.

| Arquivo | Responsabilidade |
| --- | --- |
| `HistoryScreen.kt` | Ponto de entrada `HistoryScreen` (coleta estado, efeitos) e `HistoryContent` (Scaffold); só compõe |
| `HistoryCalendarioConteudo.kt` | Calendário contínuo (blocos de mês, rolagem, paginação) |
| `HistoryListaConteudo.kt` | Visão lista (`DiaCard` + estados vazio/erro) |
| `HistoryDiaCard.kt`, `HistoryDiaSecoes.kt` | `DiaCard` e suas seções (turnos, intervalos, saldos, declarações, feriado/ausência) |
| `HistoryResumoCabecalho.kt`, `HistoryResumoPeriodo.kt`, `HistoryResumoConfig.kt` | Cabeçalho compacto, grade de resumo, diálogo de configuração |
| `HistoryFiltros.kt` | Chips (filtros + camadas) e bottom sheet de filtros |
| `HistoryPainelDia.kt` | Painel inferior do dia (ações Corrigir/Editar/Registrar) |
| `HistoryDialogs.kt` | Diálogos de ausências/descanso, eventos de saldo |
| `HistoryAction.kt`, `HistoryUiEvent.kt` | Intenções do usuário e efeitos pontuais |
| `HistoryExportador.kt` | Geração do CSV extraída do ViewModel (corpo movido) |
| `HistoryResumoModelos.kt` | `ResumoPeriodo*` e enums movidos de `HistoryUiState.kt` |
| `MesRh.kt` | Função pura `mesRhDoDia` (Task 6) |
| `components/CalendarView.kt` (+ `CalendarDia.kt` se necessário) | Célula rica; dividir para ≤ 500 |

---

### Task 1: Worktree, linha de base e capturas de referência

**Files:**
- Create: worktree `.claude/worktrees/onda-1b` (branch `feat/onda-1b-historico` a partir de `feat/fase0-base`)
- Create: `app/src/test/java/br/com/tlmacedo/meuponto/presentation/screen/history/captura/HistoricoCapturaTest.kt`

**Interfaces:**
- Produces: `HistoricoCapturaTest` com capturas de `HistoryContent` (o composable já recebe `HistoryUiState` por parâmetro): `calendario`, `lista`, `vazio`, `carregando`, cada uma em claro, escuro, `fonte2x` a 360 dp e `tabletPaisagem`. Imagens de referência locais (padrão de `HomeCapturaTest`).

- [ ] **Step 1:** `git fetch`; `git worktree add .claude/worktrees/onda-1b -b feat/onda-1b-historico feat/fase0-base`; copiar `local.properties`, `secrets.properties`, `app/google-services.json` do checkout principal.
- [ ] **Step 2:** Rodar `./gradlew :app:testDebugUnitTest` e `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh`; anotar totais (esperado 1.801 testes, 0 falhas, catracas OK).
- [ ] **Step 3:** Escrever `HistoricoCapturaTest` seguindo o padrão de `presentation/screen/home/captura/HomeCapturaTest.kt` (mesmas regras de tema/fonte/tamanho), com `HistoryUiState` de fixture (um mês com dias completos, incompleto, feriado, ausência, futuro).
- [ ] **Step 4:** Gravar referências (`record` do Roborazzi conforme o `CLAUDE.md`) e rodar `verify`; Expected: 0 diferenças. Rodar isoladas se houver `OutOfMemoryError` na rodada conjunta.
- [ ] **Step 5:** Commit: `test(history): capturas de referência do Histórico`.

### Task 2: Testes de caracterização do cálculo e do ViewModel

**Files:**
- Create: `app/src/test/java/.../presentation/screen/history/HistoryViewModelCaracterizacaoTest.kt`
- Modify: `app/src/test/java/.../presentation/screen/history/MontarDiasHistoricoUseCaseTest.kt` (só acrescentar casos)

**Interfaces:**
- Produces: rede de proteção que passa contra o código **atual** e continua passando após cada task seguinte.

- [ ] **Step 1:** Em `MontarDiasHistoricoUseCaseTest`, acrescentar `saldoAcumuladoPorDiaIgnoraPeriodoRhEUsaSaldoInicialDoCalendario`: com `saldoInicialCalendario = 120` e dois dias de saldo +30 e −10, `saldosAcumuladosPorDia` = `{d1: 150, d2: 140}` (valores exatos do caso montado no teste).
- [ ] **Step 2:** Criar `HistoryViewModelCaracterizacaoTest` (MockK dos repositórios/casos de uso do construtor, `StandardTestDispatcher`, padrão de `HomeViewModelTest`) com: `alterarFiltro marca e desmarca filtros`, `limparFiltros zera filtros`, `toggleDiaExpandido alterna a lista de dias expandidos`, `toggleVisualizacao grava a preferência de visualização`, `observa a preferência de visualização ao iniciar`, `exportarParaCsv publica csvParaExportar e limparCsvExportado zera`, `saldoAcumuladoAte devolve saldo inicial quando o dia não está no mapa`.
- [ ] **Step 3:** Rodar `./gradlew :app:testDebugUnitTest --tests '*screen.history*'`; Expected: todos PASS contra o código atual (se algum falhar, corrigir o teste, nunca o código).
- [ ] **Step 4:** Commit: `test(history): caracterização do cálculo de saldo e do HistoryViewModel`.

### Task 3: Dividir `HistoryScreen.kt` — resumo e cartões de saldo (só mover)

**Files:**
- Create: `history/HistoryResumoPeriodo.kt`, `history/HistoryResumoConfig.kt`, `history/HistoryDialogs.kt`
- Modify: `history/HistoryScreen.kt`

**Interfaces:**
- Consumes: Task 1 (capturas) e Task 2 (testes) como rede de proteção.
- Produces: composables movidos com a mesma assinatura (`internal`), corpo idêntico: `ResumoMes`, `ResumoPeriodoMasonryGrid`, `ResumoPeriodoCardItem.resumoPeriodoRowSpan`, `mergeVisibleOrderIntoGlobal`, `ResumoPrincipalItemV2`, `ProgressoMeta`/`TipoProgresso`, `ResumoSecundarioItem`/`Chip`, `ResumoPeriodoConfigDialog`, `SaldoCardInfo`, `EventosSaldoBancoCard`/`EventoSaldoLinha`, `AusenciasDetalheDialog`, `DescansoDetalheDialog`, `DetalheDialogLinha`.

- [ ] **Step 1:** Mover os grupos acima para os 3 arquivos (resumo+grid+itens → `HistoryResumoPeriodo.kt`; diálogo de configuração → `HistoryResumoConfig.kt`; diálogos e eventos de saldo → `HistoryDialogs.kt`), trocando `private` por `internal`; sem editar corpos.
- [ ] **Step 2:** `compileDebugKotlin` → `testDebugUnitTest --tests '*screen.history*'` → verify das capturas. Expected: 0 falhas, 0 diferenças.
- [ ] **Step 3:** Se um arquivo novo passar de 500 linhas, dividir por seção coesa (ex.: grid separado dos itens) e repetir o Step 2.
- [ ] **Step 4:** Commit: `refactor(history): move resumo, configuração e diálogos para arquivos próprios`.

### Task 4: Dividir `HistoryScreen.kt` — cartão do dia e filtros (só mover)

**Files:**
- Create: `history/HistoryDiaCard.kt`, `history/HistoryDiaSecoes.kt`, `history/HistoryFiltros.kt`
- Modify: `history/HistoryScreen.kt`

**Interfaces:**
- Produces: `internal fun DiaCard(infoDia, isExpandido, saldoBancoAcumulado, onToggleExpansao, onNavigateToDay, modifier)` (assinatura atual), seções do dia (`InconsistenciasSection*`, `FeriadoInfoSection`, `AusenciaInfoSection`, `DeclaracoesSection`, `TurnosSection`, `IntervaloSection`, `SaldosSection`, helpers `textoHistoricoSemRegistro`, `pendenciaHistorico`, `getStatusColor`), e `SecaoFiltros`, `HistoryFilterSummaryCard`, `HistoryFilterBottomSheet`, `FiltroAtivoIndicator`, `HistoryFilterSection`, `buildHistoryFilterOptions`, `sincronizarFiltrosHistorico`, `PeriodoSelectorDialog` (este último permanece até a Task 6).

- [ ] **Step 1:** Mover os grupos (corpos idênticos; `private`→`internal`).
- [ ] **Step 2:** Verificação da Task 3 (compilar, testes, capturas). Expected: verde.
- [ ] **Step 3:** `wc -l` em todos os arquivos de `history/`; nenhum > 500 (dividir `HistoryDiaSecoes.kt` em duas partes se preciso).
- [ ] **Step 4:** Commit: `refactor(history): move cartão do dia e filtros para arquivos próprios`.

### Task 5: Dividir `HistoryViewModel` e `HistoryUiState` (só mover) e criar `HistoryAction`/`HistoryUiEvent`

**Files:**
- Create: `history/HistoryExportador.kt`, `history/HistoryResumoModelos.kt`, `history/HistoryAction.kt`, `history/HistoryUiEvent.kt`
- Modify: `history/HistoryViewModel.kt` (536 → ≤ 500), `history/HistoryUiState.kt` (700 → ≤ 500), `history/HistoryScreen.kt`

**Interfaces:**
- Produces: `internal class HistoryExportador { fun gerarCsv(...): String }` com o corpo atual de `exportarParaCsv`; `sealed interface HistoryAction` (`AlterarFiltro(filtro: FiltroHistorico)`, `LimparFiltros`, `ToggleDiaExpandido(data: LocalDate)`, `ToggleResumoExpandido`, `ToggleVisualizacao`, `SalvarResumoConfig(itens: Set<ResumoPeriodoCardItem>, ordem: List<ResumoPeriodoCardItem>)`, `DispensarDicaArrastar`, `Exportar`) e `sealed interface HistoryUiEvent` (`CompartilharCsv(csv: String, nomeArquivo: String)`, `MostrarMensagem(texto: String)`); `HistoryViewModel.onAction(action: HistoryAction)`. As funções públicas atuais continuam existindo e são chamadas pelo `onAction` (sem mudar corpo). `uiEvent: Flow<HistoryUiEvent>` substitui `csvParaExportar`/`errorMessage` como efeito pontual.

- [ ] **Step 1:** Mover `ResumoPeriodo*`, `ResumoPeriodoPreset` e enums de resumo de `HistoryUiState.kt` para `HistoryResumoModelos.kt`; extrair a geração de CSV para `HistoryExportador`.
- [ ] **Step 2:** Escrever teste `onAction encaminha cada ação para o comportamento atual` e `exportar emite CompartilharCsv com o mesmo texto de antes` (compara com o CSV gerado pelo código antigo em fixture). Rodar: FAIL (símbolos inexistentes).
- [ ] **Step 3:** Implementar `HistoryAction`, `HistoryUiEvent`, `onAction` e o `SharedFlow`/`Channel` de eventos; `HistoryScreen` passa a coletar eventos para compartilhar CSV e mostrar mensagens (corpo do compartilhamento movido, não reescrito).
- [ ] **Step 4:** Verificação completa (compilar, suíte, capturas). Expected: verde; `wc -l` ≤ 500 nos 3 arquivos.
- [ ] **Step 5:** Commit(s): `refactor(history): extrai exportador e modelos` e `feat(history): HistoryAction e HistoryUiEvent`.

### Task 6: Carga contínua por janela de meses e mês de RH

**Files:**
- Create: `history/MesRh.kt`; `app/src/test/.../history/MesRhTest.kt`, `app/src/test/.../history/HistoryViewModelJanelaTest.kt`
- Modify: `history/HistoryViewModel.kt`, `history/HistoryUiState.kt`, `history/HistoryScreen.kt` (e `HistoryCalendarioConteudo.kt`, novo)

**Interfaces:**
- Produces: `fun mesRhDoDia(data: LocalDate, diaInicio: Int): PeriodoHistorico` (do dia de início, no mês da data ou anterior, até o dia anterior ao início do mês seguinte; `diaInicio` maior que o mês é ajustado ao último dia do mês). Em `HistoryUiState`: `mesMaisAntigoCarregado: YearMonth`, `mesMaisRecenteCarregado: YearMonth`, `diaVisivel: LocalDate`, `val mesRhVisivel: PeriodoHistorico`. Em `HistoryViewModel`: `carregarMesAnterior()`, `carregarProximoMes()` (limite de avanço de um ano, como `CalendarioViewModel.podeAvancarMes`), `definirDiaVisivel(data: LocalDate)`, `irParaHoje()`, `irParaMes(ano: Int, mes: Int)`. Sai do Histórico: `periodosSelecionados`, `periodosDisponiveis`, `showPeriodoSelector`, `togglePeriodoSelection`, `selecionarPeriodoUnico`, `periodoAnterior`, `proximoPeriodo`, `irParaPeriodoAtual`, `PeriodoSelectorDialog` (período e CSV por período vão para os Relatórios, Onda 3; o botão Exportar atual passa a exportar o `mesRhVisivel` até a Onda 3).

- [ ] **Step 1:** Teste `MesRhTest` (falha primeiro): `mesRhDoDia(2026-10-20, 11) = 2026-10-11..2026-11-10`; `mesRhDoDia(2026-10-05, 11) = 2026-09-11..2026-10-10`; `mesRhDoDia(2026-01-05, 11) = 2025-12-11..2026-01-10`; `diaInicio=1` → mês civil; `mesRhDoDia(2026-03-10, 31) = 2026-02-28..2026-03-30` (ajuste ao último dia de fevereiro).
- [ ] **Step 2:** Implementar `mesRhDoDia`; rodar `MesRhTest`; Expected: PASS.
- [ ] **Step 3:** Teste `HistoryViewModelJanelaTest` (falha primeiro): janela inicial = mês do dia atual ±; `carregarMesAnterior` amplia `mesMaisAntigoCarregado` em 1 e relê pontos de `[1º do mês mais antigo, fim do mais recente]`; `carregarProximoMes` não passa de um ano à frente; saldos por dia de um dia comum são **iguais** aos do `MontarDiasHistoricoUseCase` com `saldoInicialCalendario = calcularSaldoInicialDoPeriodo(empregoId, 1º dia da janela)` (mesmo mecanismo do `carregarHistorico` atual, agora para a janela).
- [ ] **Step 4:** Implementar a carga por janela no `HistoryViewModel` reaproveitando o `combine(pontos, ausências, feriados, ajustes)` do `CalendarioViewModel.carregar` e o cálculo de saldo inicial já existente; resumo (`resumoPeriodo`) calculado sobre `mesRhVisivel`; `registrosFiltrados` deixa de restringir por período.
- [ ] **Step 5:** Rodar a suíte do pacote e as capturas (regravar as que mudam por intenção, conferindo cada diff visual); Expected: testes da Task 2 ainda verdes.
- [ ] **Step 6:** Commit: `feat(history): carga contínua por janela de meses e mês de RH`.

### Task 7: Camadas e filtros num único controle

**Files:**
- Modify: `history/HistoryFiltros.kt`, `history/HistoryUiState.kt`, `history/HistoryViewModel.kt`
- Test: `history/HistoryViewModelCaracterizacaoTest.kt` (acrescentar) e `HistoryUiStateFiltrosTest.kt` (novo)

**Interfaces:**
- Produces: chips principais de `FiltroHistorico.principais` + `FERIADOS`, `QUALQUER_AUSENCIA` e `UTEIS` (dias letivos) na mesma barra; `CamadaCalendario` e `paraFiltrosHistorico` deixam de existir.

- [ ] **Step 1:** Testes (falham primeiro): `selecionar Feriados mostra só feriados` e `desmarcar o único chip volta para Todos` (portados de `CalendarioViewModelTest`, agora via `alterarFiltro`), `registrosFiltrados` com `QUALQUER_AUSENCIA` retorna só dias com `temAusencia`.
- [ ] **Step 2:** Implementar a barra única e remover o estado de camadas; garantir que o calendário e a lista leem os mesmos `filtrosAtivos`.
- [ ] **Step 3:** Verificação completa; commit: `feat(history): camadas e filtros num único controle`.

### Task 8: Visão inicial, preferência e queda para Lista em fonte grande

**Files:**
- Create: `history/HistoryVisaoInicial.kt`; `app/src/test/.../history/HistoryVisaoInicialTest.kt`
- Modify: `history/HistoryScreen.kt`, `history/HistoryViewModel.kt`

**Interfaces:**
- Produces: `fun deveForcarLista(fontScale: Float, larguraDp: Int): Boolean` = `fontScale >= 1.6f || larguraDp < 360`. O ViewModel continua usando `observarHistoricoVisualizacaoCalendario`/`definirHistoricoVisualizacaoCalendario` (preferência já existente); a queda automática **não** chama `definir…`.

- [ ] **Step 1:** Teste (falha primeiro): `deveForcarLista(1.59f, 360) = false`; `(1.6f, 411) = true`; `(1.0f, 359) = true`; `(2.0f, 360) = true`.
- [ ] **Step 2:** Implementar; no `HistoryScreen`, `visualizacaoEfetiva = if (deveForcarLista(...)) LISTA else preferência` sem gravar; padrão da primeira abertura = calendário.
- [ ] **Step 3:** Teste do ViewModel: a primeira leitura sem preferência salva devolve `visualizacaoCalendario = true`; alternar grava a preferência.
- [ ] **Step 4:** Verificação completa; commit: `feat(history): visão inicial e queda para lista em fonte grande`.

### Task 9: Painel inferior do dia e ações do dia

**Files:**
- Create: `history/HistoryPainelDia.kt`; `app/src/test/.../history/HistoryAcoesDoDiaTest.kt`
- Modify: `history/HistoryScreen.kt`, `history/HistoryCalendarioConteudo.kt`

**Interfaces:**
- Produces: `sealed interface AcaoDoDia { CorrigirPonto(data: LocalDate); EditarFeriado(id: Long); EditarAusencia(id: Long); Registrar(data: LocalDate) }` e `fun acoesDoDia(info: InfoDiaHistorico?, feriado: Feriado?, ausencias: List<Ausencia>): List<AcaoDoDia>`; `HistoryPainelDia(info, saldoAcumulado, acoes, onAcao, onDismiss)` (ModalBottomSheet com horas, intervalos, saldo, pendências e os botões).
- Consumes: `onNavigateToDay` (edição do dia existente), `onEditarFeriado`/`onEditarAusencia` (rotas atuais `editarFeriado`/`editarAusencia`), `onNovaAusencia`, `onNovoFeriado`.

- [ ] **Step 1:** Testes (falham primeiro): dia com pontos e sem itens → `[CorrigirPonto]`; dia vazio → `[Registrar]`; dia com 1 feriado + 2 ausências + pontos → `[CorrigirPonto, EditarFeriado(f), EditarAusencia(a1), EditarAusencia(a2)]` (ordem fixa); feriado inativo não gera `EditarFeriado`.
- [ ] **Step 2:** Implementar `acoesDoDia` e o painel; o toque no dia (calendário) e o toque no cartão (lista) abrem o painel; remover a navegação direta atual.
- [ ] **Step 3:** Capturas do painel (claro, escuro, fonte 2.0× a 360 dp, tablet) e verificação completa; commit: `feat(history): painel inferior do dia com ações`.

### Task 10: Menu da tela, FAB, importação de feriados e ativar/desativar feriado

**Files:**
- Modify: `history/HistoryScreen.kt`, `history/HistoryViewModel.kt`, `history/HistoryAction.kt`, `history/HistoryUiEvent.kt`
- Test: `history/HistoryViewModelCaracterizacaoTest.kt` (acrescentar)

**Interfaces:**
- Produces: `HistoryAction.ImportarFeriados`, `HistoryAction.ConfirmarImportacaoFeriados`, `HistoryAction.AlternarFeriadoAtivo(feriado: Feriado)`, `HistoryAction.IrParaHoje`, `HistoryAction.IrParaMes(ano: Int, mes: Int)`; estados `mostrarDialogoImportacao`, `importacaoEmAndamento`; mensagens via `HistoryUiEvent.MostrarMensagem`. Constrói sobre `ImportarFeriadosNacionaisUseCase` e o diálogo `ImportarFeriadosDialog` já existentes; menu com Importar feriados, Exportar CSV (mês de RH visível), Gráficos; FAB com Novo feriado / Nova ausência.

- [ ] **Step 1:** Portar de `CalendarioViewModelTest` para o novo ViewModel os testes `toggleFeriadoAtivo reativa feriado inativo via repositorio`, `importarFeriadosNacionais publica mensagem de sucesso e encerra carregamento`, `importarFeriadosNacionais sem conexao informa o usuario` e as regras de FAB (`fab cria diretamente quando só Ausências está ativo` vira `fab abre menu com Novo feriado e Nova ausência`); rodar: FAIL.
- [ ] **Step 2:** Implementar as ações movendo o corpo de `importarFeriadosNacionais` e `toggleFeriadoAtivo` do `CalendarioViewModel`; ativar/desativar feriado aparece só na visão Lista.
- [ ] **Step 3:** Verificação completa; commit: `feat(history): importação e gestão de feriados na tela única`.

### Task 11: Célula rica, estados explícitos e passada de design (Impeccable)

**Files:**
- Modify: `components/CalendarView.kt` (541 → dividir em `CalendarView.kt` + `CalendarDia.kt`, ≤ 500), `history/HistoryCalendarioConteudo.kt`, `history/HistoryListaConteudo.kt`, `history/HistoryResumoCabecalho.kt`, `history/HistoryScreen.kt`
- Test: capturas de `HistoricoCapturaTest`

**Interfaces:**
- Consumes: tokens da direção A em `presentation/theme/*`; `ResponsiveLayout`.
- Produces: `HistoryResumoCabecalho(mesRh: PeriodoHistorico, resumo: ResumoPeriodo, onClick)` compacto; `HistoryEstadoVazio`/`HistoryEstadoErro` com texto pt-BR e ação ("Tentar de novo"); `CalendarDia` com horas, saldo do dia e marca de pendência; legenda em `CalendarLegend`.

- [ ] **Step 1:** Rodar `critique` do Impeccable na tela atual e anotar desvios do padrão (relatório em `.superpowers/`, local).
- [ ] **Step 2:** Dividir `CalendarView.kt` movendo `CalendarDay` e helpers para `CalendarDia.kt`; capturas sem diferença.
- [ ] **Step 3:** Aplicar a célula rica, o cabeçalho compacto (`quieter`), estados vazio/erro/carregando (`harden`), `adapt` (tablet e fonte 2.0× a 360 dp) e `optimize` (chaves estáveis e `remember` na rolagem contínua), `polish`; sem literais de cor/raio.
- [ ] **Step 4:** Regravar capturas intencionalmente alteradas, revisando cada imagem; rodar a suíte; `tools/check_tokens.sh` sem dívida nova nos arquivos da onda.
- [ ] **Step 5:** Commit(s) por tema: `feat(history): célula rica e cabeçalho compacto`, `feat(history): estados vazio e erro`.

### Task 12: Remover Calendário e ajustar a navegação

**Files:**
- Modify: `navigation/MeuPontoNavHost.kt` (remover `composable(CALENDARIO_BASE)`; `onNavigateToCalendarioGeral` → `navigate(HISTORY_BASE)`), `navigation/MeuPontoDestinations.kt` (remover `CALENDARIO_BASE`), `screen/settings/main/SettingsMainScreen.kt` (rótulo do item "Calendário" → "Histórico"; manter as palavras-chave de busca)
- Delete: `screen/calendario/` (4 arquivos) e `app/src/test/.../screen/calendario/CalendarioViewModelTest.kt` **somente depois** de portados todos os casos aplicáveis (Tasks 7 e 10); casos sem equivalente (ex.: `nao avanca mes alem do limite de um ano`, `emprego nulo limpa os dias do calendario`) já viram testes de `HistoryViewModelJanelaTest`.

- [ ] **Step 1:** Conferir com `grep` que nada mais referencia `CALENDARIO_BASE`, `CalendarioScreen`, `CamadaCalendario`, `CalendarioViewModel` (fora dos arquivos a remover); conferir os chamadores de `HISTORY`/`history?filtro=` e que `FiltroHistorico.CALENDARIO`/`LISTA` escolhem a visão inicial quando vierem pelo argumento.
- [ ] **Step 2:** Remover rota, constante e pacote; compilar; rodar a suíte completa. Expected: contagem de testes = 1.801 + novos − os casos migrados, 0 falhas.
- [ ] **Step 3:** Commit: `refactor(history): remove tela Calendário e unifica a navegação`.

### Task 13: Portão da onda

- [ ] **Step 1:** `./gradlew :app:testDebugUnitTest`, `:app:lintDebug`, `tools/check_tokens.sh`, `tools/check_tamanho_arquivos.sh` (regerar a allowlist só depois de conferir que nenhum arquivo cresceu e que `HistoryScreen`, `HistoryViewModel` e `HistoryUiState` saíram dela). Expected: 0 falhas, catracas OK.
- [ ] **Step 2:** Capturas Roborazzi: calendário, lista, painel do dia, vazio/erro, claro/escuro, tablet, fonte 2.0× a 360 dp: todas verdes.
- [ ] **Step 3:** Roteiro seguro de aparelho para o dono (backup `tools/db_manage.sh`, `adb install -r`, conferir rolagem contínua, saldos iguais aos da versão anterior em 3 dias conhecidos, painel, feriados, exportação CSV) em `docs/superpowers/plans/onda-1b-roteiro-aparelho.md`.
- [ ] **Step 4:** Atualizar `docs/PLANEJAMENTO.md` com o resumo da onda; abrir PR (somente com confirmação do dono para push) contra `master`, ou contra `feat/fase0-base` se o PR #90 ainda estiver aberto.

---

## Self-review (spec × plano)

- **Cobertura da spec:** tela única e rota removida (T12); calendário contínuo sem períodos (T6); lista alternativa e visão lembrada (T8); célula rica (T11); painel do dia (T9); camadas + filtros num controle (T7); importação de feriados, ativar/desativar, FAB (T10); saldo real por mecanismo existente (T2, T6); mês de RH no cabeçalho (T6, T11); CSV mantido com escopo do mês de RH até a Onda 3 (T6, T10); `history?filtro=` (T12); divisão ≤ 500 e padrão de fluxo com `Action`/`UiEvent` (T3–T5, T11); critérios de pronto (T13).
- **Consistência de nomes:** `mesRhDoDia`/`mesRhVisivel`, `HistoryAction.*`, `HistoryUiEvent.*`, `acoesDoDia`/`AcaoDoDia`, `deveForcarLista` usados com a mesma grafia em todas as tasks.
- **Lacunas assumidas (decididas na execução):** valores exatos de espaçamento e tipografia da célula (dentro dos tokens da direção A); número exato de arquivos na divisão final do `DiaCard`; limite de `fontScale`/largura vem do spec (1,6× / 360 dp) e do `ResponsiveLayout`.
- **Proporção:** o plano descreve decisões, assinaturas e asserções; os corpos de código existentes são movidos, não reescritos.
