# Limpeza PR A — falhas silenciosas, saldo inicial indisponível e dívida da #98

> **Para executores:** use `superpowers:subagent-driven-development`. Passos com checkbox (`- [ ]`).

**Objetivo:** o Histórico deixa de mostrar saldo inicial 0 quando o cálculo falha (mostra "—"), o cache de saldo não grava valor velho depois de `invalidar()`, cancelamentos de corrotina deixam de ser engolidos e as mensagens de erro ficam claras; fecha também a dívida que sobrou da #98 (lote, Pendências, Home). Sem banco de dados, sem mudança de regra de cálculo.

**Arquitetura:** `HistorySaldoInicialCache.obter` passa a devolver `Int?` (null = indisponível) e a propagar isso por `CargaHistorico` até `HistoryUiState` (flag), onde a UI troca o número por "—". Um contador de geração no cache descarta gravação de cálculo iniciado antes de `invalidar()`. Os demais itens são correções locais (catch, mensagens, Job).

**Stack:** Kotlin, coroutines/Flow, Compose, MockK/JUnit.

**Spec:** não há spec novo: os itens vêm de `docs/superpowers/plans/plano-correcoes.md` (C-12, C-13, C-16) e das issues #103/#104; a dívida da #98 está em `docs/PLANEJAMENTO.md`. Regra de cálculo **não muda**; spec = comportamento atual, salvo "—" no lugar de 0 falso.

## Global Constraints

- JDK 21; **um Gradle por vez** (`ps aux | grep GradleWrapperMain` antes); testes focados com `--tests`; suíte completa só na Task 6, em segundo plano (~10–28 min; esperado: só a falha conhecida de `HistoryViewModelJanelaTest`, #103, se ainda ocorrer).
- pt-BR em código, KDoc, mensagens ao usuário (sem texto técnico de exceção) e testes. Datas de teste fixas e passadas.
- Sem `Color(0x…)`/raios novos (`tools/check_tokens.sh`); `.kt` de `presentation/` ≤ 500 linhas e sem crescer arquivo da allowlist (`tools/check_tamanho_arquivos.sh`). Folgas: `HistoryUiState.kt` 476, `HistoryViewModel.kt` 472, `PendenciasScreen.kt` 498 (2 linhas).
- `CancellationException` nunca vira erro: relançar antes de qualquer `catch (Exception)` introduzido ou tocado.
- Telas alteradas validadas a 360dp com fonte 2.0×. Saldo/banco de horas/ciclos: valores **idênticos** quando o cálculo funciona.

## Rulings do plano (conferir)

1. **Divisão da limpeza em 3 PRs** (A: correção/falhas silenciosas; B: tipos, relógio injetável, C-14/C-15/C-17; C: visual e limpezas, C-09/C-10/C-03). Custo se errado: a ordem muda.
2. **C-12 sem cache negativo** (a spec do item o chama de opcional): saldo indisponível é recalculado na próxima carga. Custo: N tentativas repetidas enquanto falhar.
3. **"—" na UI:** `saldoInicialIndisponivel` esconde o número nos cartões "Saldo inicial" e "Banco de horas" e faz `saldoAcumuladoAte(data)` devolver `null` (o painel do dia já aceita `Int?`). Os saldos do dia (não acumulados) continuam.
4. **Preferências do Histórico (DataStore):** falha de leitura mantém o último valor; falha de escrita mostra um aviso discreto já existente (`errorMessage`/snackbar do Histórico), sem travar a tela.
5. **Dívida #98 fora do PR A:** transação/atomicidade do lote, Desfazer apagando justificativa editada depois, aviso da Home defasado após lote de ausência, sábado/domingo com ponto engolido por trecho — ficam como issue (fora de escopo; custo: dívida pequena).

## Review Focus

1. **Falha no cálculo do saldo inicial nunca mostra 0 como se fosse real** (cabeçalho, cartões, painel do dia); com cálculo ok, números idênticos aos de hoje.
2. **`invalidar()` durante um cálculo em voo** não deixa o valor velho no cache (nem devolve-o a quem pediu depois).
3. **Cancelar uma carga** (troca de mês/emprego) não mostra erro nem "—": o cancelamento é silencioso e correto.
4. **Falha ao importar feriados** mostra mensagem em pt-BR sem `e.message` técnico.
5. **Lote com todos os trechos recusados** mostra erro (não "sucesso") e **mantém o sheet aberto** com o motivo digitado.
6. **Desfazer** usa o emprego do lote, não o ativo no momento do toque.

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; testes em `app/src/test/java/br/com/tlmacedo/meuponto/`; `history/` = `presentation/screen/history/`)

| Arquivo | Mudança |
| --- | --- |
| `history/HistorySaldoInicialCache.kt`, `history/HistoryCarga.kt`, `history/HistoryViewModel.kt`, `history/HistoryEstadoJanela.kt`, `history/HistoryUiState.kt` | T1 |
| `history/HistoryResumoPeriodo.kt`, `history/HistoryResumoCabecalho.kt`, `history/HistoryPainelDia.kt` | T2 |
| `history/HistorySaldoCalculador.kt`, `history/HistoryPreferenciasObservador.kt`, `history/HistoryExportador.kt`, `domain/usecase/feriado/ImportarFeriadosNacionaisUseCase.kt`, `history/HistoryFeriados.kt` | T3 |
| `domain/usecase/pendencias/ResolverInconsistenciaUseCase.kt`, `presentation/screen/pendencias/PendenciasViewModel.kt`, `PendenciasUiState.kt` | T4 |
| `presentation/screen/home/HomeCargaDoDia.kt` | T5 |

---

### Task 1: saldo inicial indisponível e cache sem valor velho (C-12 + C-13)

**Files:** alterar os 5 arquivos acima · Test: `HistorySaldoInicialCacheTest`, `HistoryCargaInvalidacaoTest`, `HistoryViewModelFalhaResumoTest` (ou novo `HistoryViewModelSaldoIndisponivelTest`).

**Interfaces — Produces:**
- `HistorySaldoInicialCache.obter(empregoId: Long, dataInicio: LocalDate): Int?` (null = indisponível; **não** cacheia null); campo interno de geração (`AtomicLong`) lido antes do cálculo e conferido antes de gravar; `invalidar()` incrementa-o e limpa.
- `CargaHistorico.saldoInicial: Int?` (era `Int`); onde for null, o `MontarDiasHistoricoUseCase` recebe 0 só como semente interna e o resultado é marcado indisponível.
- `HistoryUiState.saldoInicialIndisponivel: Boolean = false`; `saldoAcumuladoAte(data: LocalDate): Int?` devolve `null` quando indisponível; `HistoryEstadoJanela.paraNovoEmprego` zera a flag.

- [ ] **Step 1 (testes que falham):** (a) `obter` devolve `null` quando `calcularSaldoInicialOuNull` dá `null` e não cacheia (segunda chamada recalcula); (b) cálculo em voo iniciado antes de `invalidar()` não grava no cache (segunda chamada recalcula e devolve o valor novo); (c) carga com saldo inicial indisponível produz `saldoInicialIndisponivel = true` no estado e `saldoAcumuladoAte` nulo; carga normal mantém a flag falsa e os números atuais; (d) cancelamento durante o cálculo propaga `CancellationException` sem marcar indisponível.
- [ ] **Step 2:** rodar `--tests '*HistorySaldoInicialCacheTest' --tests '*HistoryCargaInvalidacaoTest' --tests '*HistoryViewModel*'` → falham.
- [ ] **Step 3:** implementar. Consumidores de `CargaHistorico.saldoInicial` em `HistoryCarga.kt` (janela ~110/140, mês de RH ~169/186) e `HistoryViewModel.carregarResumoMesRh` (~277) propagam o `Int?`. Não alterar `calcularSaldoInicialDoPeriodo` (usado só em testes).
- [ ] **Step 4:** testes passam (exceto a falha conhecida de `HistoryViewModelJanelaTest`); `check_tamanho_arquivos.sh` ok. **Step 5:** commit `fix(historico): saldo inicial indisponível não vira zero e cache descarta cálculo velho`.

### Task 2: "—" quando o saldo está indisponível (C-12, UI)

**Files:** `history/HistoryResumoPeriodo.kt` (cartões "Saldo inicial" ~256/388 e "Banco de horas" ~265/398 e `saldoColor`), `history/HistoryResumoCabecalho.kt` (~280), `history/HistoryPainelDia.kt` (~207) · Test: teste de apresentação existente do resumo/painel (padrão `HistoryPainelDiaTest`) ou função pura extraída.

**Interfaces — Consumes:** `HistoryUiState.saldoInicialIndisponivel` e `saldoAcumuladoAte` nulo (Task 1). **Produces:** quando indisponível, os dois cartões mostram "—" em cor neutra (nunca verde/vermelho) com `contentDescription` "Saldo indisponível"; texto curto de aviso no cabeçalho: "Não foi possível calcular o saldo inicial." (uma linha, quebra por palavra a 2.0×).

- [ ] **Step 1 (testes):** função pura de formatação (`textoSaldoOuTraco(minutos: Int?, indisponivel: Boolean)`) devolve "—" quando indisponível e o formato atual caso contrário; painel do dia com `saldoAcumulado = null` não mostra o bloco de acumulado.
- [ ] **Step 2:** rodar → falham. **Step 3:** implementar sem crescer arquivo da allowlist; só tokens do tema. **Step 4:** passam; `compileDebugKotlin`, `check_tokens.sh`, `check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(historico): mostra traço quando o saldo inicial está indisponível`.

### Task 3: falhas silenciosas do Histórico e dos feriados (C-16)

**Files:** os 5 arquivos do mapa · Test: novos `HistorySaldoCalculadorTest`, `HistoryExportadorTest`, `ImportarFeriadosNacionaisUseCaseTest`; estender `HistoryViewModelFeriadosTest`.

**Interfaces:** sem assinatura pública nova. Comportamento: (1) `HistorySaldoCalculador.calcularSaldoBancoRealAteData` relança `CancellationException` (hoje o `catch (Exception)` ~l.28 a engole e devolve null); o `ensureActive` do cache passa a ser redundante e pode ser removido. (2) `HistoryPreferenciasObservador` (~l.29 e 39-49): `catch` não-Cancellation nos `collect`, mantendo o último valor; escritas em `HistoryViewModel` (~106/118/130/386-387) envolvidas para não derrubar o `viewModelScope` (aviso via mecanismo existente). (3) `HistoryExportador` (~l.29/50): no caminho da janela, buscar os ajustes do período em vez de `emptyMap()` (mesma fonte que `GerarResumoPeriodoUseCase` usa no outro ramo) para o CSV/resumo bater com o do mês de RH. (4) `ImportarFeriadosNacionaisUseCase` (~l.81-82): relançar `CancellationException`; `Resultado.Erro` com mensagem fixa em pt-BR ("Não foi possível importar os feriados. Verifique a conexão e tente de novo.") e a exceção em `exception`, sem `e.message` no texto; `HistoryFeriados.importarNacionais` repassa só a mensagem.

- [ ] **Step 1 (testes que falham):** calculador relança cancelamento e devolve null só para falha real; exportador da janela com ajuste no período devolve o mesmo total que o ramo do caso de uso; importar feriados com `IOException` → `Resultado.Erro` sem a mensagem técnica; com cancelamento → relança; observador de preferência que falha uma vez não encerra o fluxo e mantém o último valor.
- [ ] **Step 2:** rodar os testes novos e `HistoryViewModelFeriadosTest` → falham. **Step 3:** implementar. **Step 4:** passam; `check_tamanho_arquivos.sh` ok. **Step 5:** commit `fix(historico): cancelamento não vira erro, ajustes na exportação e mensagem clara na importação de feriados`.

### Task 4: dívida do lote e das Pendências (#98)

**Files:** `domain/usecase/pendencias/ResolverInconsistenciaUseCase.kt`, `presentation/screen/pendencias/PendenciasViewModel.kt`, `PendenciasUiState.kt` · Test: `ResolverInconsistenciaUseCaseTest`, `PendenciasViewModelTest`.

**Interfaces:** `PendenciasUiState` ganha `ultimoLoteEmpregoId: Long? = null` (preenchido com o emprego do lote junto de `ultimoLote`); `desfazerLote` usa esse id. Comportamento: (1) `ResolverInconsistenciaUseCase` (~l.56): relançar `CancellationException`; `Resultado.Erro` com "Não foi possível salvar a justificativa. Tente de novo." (sem `e.message`); `PendenciasViewModel.carregarPendencias` (~l.198) idem. (2) Lote em que `aplicados` está vazio e `recusados > 0` (ViewModel ~l.114-126): vai para `mensagemErro` (não `mensagemSucesso`), mantém `lote` aberto com o motivo digitado e não zera `ultimoLote` anterior. (3) `PendenciasScreen.kt` não pode crescer (498 linhas).

- [ ] **Step 1 (testes):** use case relança cancelamento e devolve a mensagem fixa; ViewModel: recusa total → `mensagemErro` preenchida, `lote` ainda aberto com o motivo; `DesfazerLote` após trocar o emprego ativo chama `desfazer` com o `ultimoLoteEmpregoId`; `carregarPendencias` com cancelamento não define `mensagemErro`.
- [ ] **Step 2:** rodar `--tests '*ResolverInconsistenciaUseCaseTest' --tests '*PendenciasViewModelTest'` → falham. **Step 3:** implementar. **Step 4:** passam; `check_tamanho_arquivos.sh` ok. **Step 5:** commit `fix(pendencias): recusa total do lote é erro, desfazer usa o emprego do lote e cancelamento não vira erro`.

### Task 5: Home — recarga de pendências sem corrida (#98)

**Files:** `presentation/screen/home/HomeCargaDoDia.kt` (+ `recarregarConfiguracaoEmprego`, ~l.59-65) · Test: `HomeRecarregarPendenciasAoVoltarTest`, `HomeViewModelPendenciasGeraisTest`.

**Interfaces:** `carregarPendenciasGerais(empregoId)` guarda o `Job` (padrão de `pontosCollectionJob`, ~l.57/125-130) e cancela o anterior antes de lançar; relança `CancellationException`; comentário de bloco de `recarregarConfiguracaoEmprego` passa a dizer que também recarrega as pendências (nome mantido para não tocar 5 arquivos).

- [ ] **Step 1 (testes):** duas recargas seguidas: só a última grava `pendenciasGerais` (a primeira, mais lenta, é cancelada); cancelamento não limpa a lista atual; sem emprego ativo não faz nada.
- [ ] **Step 2:** rodar `--tests '*HomeRecarregarPendenciasAoVoltarTest' --tests '*HomeViewModelPendenciasGeraisTest'` → falham. **Step 3:** implementar. **Step 4:** passam, mais `presentation.screen.home.*`; `check_tamanho_arquivos.sh` ok. **Step 5:** commit `fix(home): recarga de pendências cancela a anterior e relança cancelamento`.

### Task 6: portão do PR A

- [ ] **Step 1:** suíte completa e lint em segundo plano (`:app:testDebugUnitTest :app:lintDebug --continue`), `check_tokens.sh`, `check_tamanho_arquivos.sh`.
- [ ] **Step 2:** `/code-review` (e `/pr-review-toolkit:review-pr` se o diff tocar cálculo/saldo — toca o saldo inicial do Histórico); corrigir Critical/Important numa rodada única.
- [ ] **Step 3 (aparelho, se conectado):** backup, `adb install -r`, conferir Histórico: saldo inicial e Banco **iguais** aos de hoje (nada de "—" com dados reais); Home e Pendências abrem sem erro.
- [ ] **Step 4:** abrir o PR ("Parte de #103 e #104"), mesclar com permissão, voltar à master, `git pull`, apagar a branch; atualizar `plano-correcoes.md` (C-12, C-13, C-16 → Implementada/Revisada) e `PLANEJAMENTO.md`.

## Auto-revisão

- **Cobertura:** C-12 (T1, T2), C-13 (T1), C-16 (T3), dívida #98 (T4, T5); C-03/C-09/C-10 e C-14/C-15/C-17 ficam para os PRs C e B (Ruling 1).
- **Tipos consistentes:** `Int?` do cache → `CargaHistorico.saldoInicial` → flag no estado (T1) → UI (T2).
- **Proporção:** 6 tarefas; texto = assinaturas, comportamento e testes.
