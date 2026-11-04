# Limpeza PR C — feriados no Histórico (C-09, C-10) e limpezas seguras (C-03)

> **Para executores:** use `superpowers:subagent-driven-development`. Passos com checkbox (`- [ ]`).

**Objetivo:** o filtro "Feriados" passa a ter uma regra única (grade, lista e chip concordam: todo dia com feriado entra, inclusive em férias); feriados desativados aparecem na Lista na ordem cronológica com selo "Desativado" e a ação de reativar; e saem o código morto e os comentários desatualizados do Histórico. Sem banco, sem mudança de cálculo.

**Arquitetura:** C-09 é uma troca de predicado em `HistoryUiState.registrosFiltrados`. C-10 mescla `registrosFiltrados` com os feriados inativos numa lista única ordenada (tipo selado local) em `HistoryCorpo`. C-03 remove a cadeia morta `resumoExpandido`, a preferência órfã, troca o booleano `DA_JANELA` por `enum Fluxo` e corrige comentários.

**Stack:** Kotlin, Compose, MockK/JUnit.

**Spec:** `docs/superpowers/plans/plano-correcoes.md` (C-03, C-09, C-10) e as decisões do dono de 2026-11-02: C-09 "mostrar o dia de férias+feriado na grade e na lista"; C-10 "mostrar na ordem cronológica com rótulo 'desativado'"; grade não muda.

## Global Constraints

- JDK 21; **um Gradle por vez** (`ps aux | grep GradleWrapperMain` antes); testes focados com `--tests`; suíte completa só na Task 4, em segundo plano (~10–16 min; esperado: 0 falhas).
- pt-BR em código, KDoc, mensagens e testes. Datas de teste fixas; `Clock` do harness (`relogio`), sem `now()` real novo.
- Só tokens do tema (nada de `Color(0x…)`/raios fixos); `.kt` de `presentation/` ≤ 500 linhas fora da allowlist: **`HistoryViewModel.kt` está em exatamente 500** (a Task 2 libera linhas ao remover `resumoExpandido`; nenhuma tarefa pode deixá-lo acima de 500) e `HistoryUiState.kt` em 480.
- Telas alteradas validadas a 360dp com fonte 2.0× (selo "Desativado" sem texto cortado). Números do Histórico inalterados.

## Rulings do plano (conferir)

1. **Fora do PR C (issue):** C-18 (redesenho da célula: tipo do feriado, cores de feriado/férias/falta — decisão do dono, exige brainstorming/spec), C-06 (arraste duplo: hipótese de conflito de gesto com o `ModalBottomSheet`, precisa de teste manual no aparelho), C-03 itens `debounce`/`distinctUntilChanged` em `sinaisDoSaldo` (precisa medir antes), `init` que reaplica filtro após morte do processo, estado travado se a configuração do emprego falhar (todos mexem em comportamento). Custo se errado: continuam abertos.
2. **Rótulo "Comp."** (C-03): o código usa "Comp." (não "Compens."); fica como está até decidir com o dono (sugestão "Banco"). Custo: rótulo ambíguo segue.
3. **Preferência órfã** `calendario_geral_visualizacao_lista`: removida do repositório e da interface (nenhum uso em main); a chave já gravada no DataStore do aparelho fica sem efeito. Custo se errado: teste/fake externo que a use deixa de compilar (o compilador acusa).
4. **C-10 só sem filtro ativo**, como hoje (feriado desativado não aparece com filtro ligado).

## Review Focus

1. **Filtro "Feriados" na lista, grade e chip dão o mesmo conjunto** (inclusive dia de férias que cai em feriado).
2. **Feriado desativado aparece no dia certo da Lista, na ordem cronológica**, com "Desativado", e reativar funciona; com filtro ativo ele não aparece; a rolagem até uma data (`indexOfFirst`) continua caindo no dia certo com os itens extras.
3. **Grade inalterada** (feriado inativo não ganha nada nela).
4. **Remover `resumoExpandido`** não muda o cabeçalho (o resumo continua expandido como hoje: `isExpandido = true`).
5. **Preferência órfã:** nenhum uso restante; os testes que a exercitavam saem junto.

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; testes em `app/src/test/java/br/com/tlmacedo/meuponto/`; `history/` = `presentation/screen/history/`)

| Arquivo | Mudança |
| --- | --- |
| `history/HistoryUiState.kt` (`registrosFiltrados` ~l.408) | T1 |
| `history/HistoryViewModel.kt`, `HistoryUiState.kt`, `HistoryAction.kt`, `HistoryScreen.kt`, `HistoryResumoCabecalho.kt`, `HistoryFeriados.kt` (comentários), `HistoryCarga.kt` (`enum Fluxo`), `data/repository/PreferenciasRepositoryImpl.kt`, `domain/repository/PreferenciasRepository.kt` | T2 |
| `history/HistoryCorpo.kt`, `history/HistoryFeriados.kt` | T3 |

---

### Task 1: regra única do filtro "Feriados" (C-09)

**Files:** `history/HistoryUiState.kt` (`FERIADOS ->` em `registrosFiltrados` ~l.408) · Test: `HistoryViewModelCaracterizacaoTest.kt` (perto do teste `registrosFiltrados FERIADOS devolve so dias com feriado`, ~l.488).

**Comportamento:** `FERIADOS -> dia.resumoCompleto.temFeriado` (sem `&& !isFerias`). A grade (`components/CalendarView.kt:164`) e o chip (`HistoryFiltros.kt:210-214`, `diasFeriado`) já seguem essa regra, então os três ficam iguais.

- [ ] **Step 1 (teste que falha):** dia com `temFeriado = true` e `isFerias = true` entra em `registrosFiltrados` com o filtro FERIADOS; dia só de férias (sem feriado) continua fora; o teste de união com `QUALQUER_AUSENCIA` segue verde.
- [ ] **Step 2:** `--tests '*HistoryViewModelCaracterizacaoTest'` → falha. **Step 3:** trocar o predicado. **Step 4:** passa. **Step 5:** commit `fix(historico): filtro Feriados inclui dia de férias que cai em feriado`.

### Task 2: limpezas seguras (C-03)

**Files:** os arquivos do mapa · Test: `HistoryActionTest.kt` (~l.155-157), `captura/HistoricoFixtures.kt` (~l.159, 200), `data/repository/PreferenciasRepositoryCalendarioTest.kt` (~l.74-82), `HistoryCargaInvalidacaoTest`, `HistoryCargaFontesInvalidamTest`.

**Comportamento (nenhum muda):** (1) remover a cadeia morta `resumoExpandido`: campo em `HistoryUiState` (~l.361), `HistoryAction.ToggleResumoExpandido` (~l.15), `toggleResumoExpandido()` em `HistoryViewModel` (~l.377/483), o parâmetro `onToggleResumoExpandido` em `HistoryScreen` (~l.103, 138, 184, 223); o parâmetro `isExpandido` de `ResumoMes` e `isExpandido = true` em `HistoryResumoCabecalho` (~l.292) **ficam** (o resumo continua expandido). (2) trocar os comentários "ex-CalendarioViewModel" em `HistoryFeriados.kt` (~l.27, 118) e nos testes (`HistoryViewModelCaracterizacaoTest` ~l.168, `HistoryViewModelFeriadosTest` ~l.44) por texto atual. (3) remover a preferência órfã `CALENDARIO_GERAL_VISUALIZACAO_LISTA` e seus 3 métodos de `PreferenciasRepositoryImpl` (~l.130-131, 746-757) e da interface (~l.412-414), com o teste que a exercita. (4) trocar `DA_JANELA: Boolean` por `enum class Fluxo { JANELA, RESUMO }` em `HistoryCarga.kt` (~l.58, 110, 171, 195; a chave `Pair<Long, Boolean>` vira `Pair<Long, Fluxo>`).

- [ ] **Step 1 (testes):** `HistoryActionTest`/fixtures sem `ToggleResumoExpandido`/`resumoExpandido`; `PreferenciasRepositoryCalendarioTest` sem a preferência órfã; os testes de carga seguem cobrindo a invalidação por fluxo (ajustar para `Fluxo`).
- [ ] **Step 2:** rodar `--tests '*HistoryActionTest' --tests '*HistoryCarga*' --tests '*PreferenciasRepositoryCalendarioTest' --tests '*HistoryViewModel*'` → falham/não compilam. **Step 3:** implementar. **Step 4:** passam; `compileDebugKotlin` e `compileDebugUnitTestKotlin` ok (acusa fake/mock da interface); `HistoryViewModel.kt` ≤ 495 linhas depois da remoção. **Step 5:** commit `refactor(historico): remove código morto do resumo, preferência órfã e booleano de fluxo`.

### Task 3: feriados desativados na Lista em ordem cronológica (C-10)

**Files:** `history/HistoryCorpo.kt` (~l.197-214 e 63, 127-128, 150), `history/HistoryFeriados.kt` (`feriadosInativosNoPeriodo` ~l.120; `FeriadoInativoItem` ~l.135) · Test: `HistoryFeriadosInativosTest.kt` (nova função pura), `HistoryCapturaTest` se existir captura da lista.

**Interfaces — Produces:** `internal sealed interface ItemLista { data class Dia(val info: InfoDiaHistorico): ItemLista; data class FeriadoInativo(val feriado: Feriado, val data: LocalDate): ItemLista }` e `internal fun mesclarListaComFeriadosInativos(dias: List<InfoDiaHistorico>, inativos: List<Pair<Feriado, LocalDate>>): List<ItemLista>` (mesma ordem de `registrosFiltrados`, data decrescente; em empate o dia vem antes do feriado inativo da mesma data; só chamada quando `filtrosAtivos.isEmpty()`). `HistoryCorpo` renderiza a lista mesclada com chaves distintas (`data.toString()` para dia, `"feriado-inativo-<id>"`), o selo **"Desativado"** (token do tema, texto curto, quebra por palavra a 2.0×) no `FeriadoInativoItem`, e o índice de rolagem até uma data (`indexOfFirst` ~l.150) calculado sobre a lista mesclada.

- [ ] **Step 1 (testes que falham):** a mesclagem ordena por data decrescente; empate → dia antes do feriado inativo; lista vazia de inativos devolve só `Dia`; com `filtrosAtivos` não vazio a função não é usada (cobrir pela condição no corpo ou por teste da função que a decide); índice de rolagem até uma data com feriado inativo acima dela aponta para o item `Dia` correto.
- [ ] **Step 2:** rodar `--tests '*HistoryFeriadosInativosTest' --tests '*HistoryViewModelFeriadosTest'` → falham. **Step 3:** implementar sem crescer `HistoryCorpo.kt` além de 500 (hoje 226). **Step 4:** passam; `check_tokens.sh` e `check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(historico): feriados desativados aparecem na Lista em ordem cronológica`.

### Task 4: portão do PR C

- [ ] **Step 1:** suíte completa e lint em segundo plano (`:app:testDebugUnitTest :app:lintDebug --continue`), `check_tokens.sh`, `check_tamanho_arquivos.sh`; **esperado 0 falhas**.
- [ ] **Step 2:** `/code-review` (o diff é de UI e remoção de código; `/pr-review-toolkit:review-pr` só se tocar cálculo); corrigir Critical/Important numa rodada única.
- [ ] **Step 3 (aparelho, se conectado e desbloqueado):** backup, `adb install -r`, Histórico em modo Lista com filtro "Feriados" (dia de férias em feriado, se houver), desativar um feriado e vê-lo na ordem certa com "Desativado", reativá-lo, conferir 360dp/2.0×; números do Histórico iguais.
- [ ] **Step 4:** abrir o PR ("Parte de #103"), mesclar com permissão, voltar à master, `git pull`, apagar a branch; atualizar `plano-correcoes.md` (C-09, C-10, C-03 parcial) e `PLANEJAMENTO.md`; atualizar a issue #112.

## Auto-revisão

- **Cobertura:** C-09 (T1), C-03 seguro (T2), C-10 (T3); fora: C-18, C-06 e C-03 de comportamento (Ruling 1).
- **Tipos consistentes:** `ItemLista` e `mesclarListaComFeriadosInativos` definidos e usados só na T3.
- **Proporção:** 4 tarefas; texto = comportamento, assinaturas e testes.
