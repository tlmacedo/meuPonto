# Histórico: seletor "Mês de RH | Ciclo do banco" (PR a da onda visual) Implementation Plan

> **Para executores:** use `superpowers:subagent-driven-development` (recomendado) ou `superpowers:executing-plans`. Passos com checkbox (`- [ ]`).

**Objetivo:** o cabeçalho do Histórico ganha dois botões lado a lado, "Mês de RH" e "Ciclo do banco"; no modo Ciclo, Trabalhado, Saldo e Pendências passam a ser do ciclo do banco que contém o dia à vista, com rótulo `dd/MM a dd/MM`. Vale no calendário e na Lista; a escolha fica lembrada; sem banco de horas o seletor não aparece.

**Arquitetura:** a escolha vira uma preferência (DataStore) lida pelo `HistoryPreferenciasObservador` e guardada no `HistoryUiState`. Uma função pura `periodoDoCicloBanco` (extraída de `GraficosViewModel.calcularPeriodoCicloBanco`, que já sintetiza ciclos retroativos) dá o intervalo do ciclo que contém a data. O resumo do cabeçalho passa a ser carregado para o **período do resumo visível** (mês de RH ou ciclo) com a mesma carga (`HistoryCarga.observar`, que já aceita qualquer `dataInicio..dataFim`) e o mesmo cálculo; nada de regra nova.

**Tech Stack:** Kotlin, Compose (Material3), DataStore, coroutines/Flow, MockK/JUnit.

**Spec:** `docs/superpowers/specs/2026-11-02-onda-visual-historico-design.md` (decisão 1 e "Minhas decisões" 0–7).

## Global Constraints

- JDK 21; **um Gradle por vez** (`ps aux | grep GradleWrapperMain` antes); testes focados com `--tests`; suíte completa só na Task 5, em segundo plano. Esperado: **0 falhas**.
- pt-BR em código, KDoc, mensagens e testes. Datas de teste fixas; `Clock` do harness (`relogio`), sem `now()` real novo.
- Só tokens do tema (nada de `Color(0x…)`/raios fixos); `.kt` de `presentation/` ≤ 500 linhas fora da allowlist (`tools/check_tamanho_arquivos.sh`). **`HistoryViewModel.kt` está em 496 linhas** — a mudança deve **reduzi-lo ou mantê-lo** (extrair para classe nova, como `HistoryCarga`/`HistoryExportador`); `HistoryUiState.kt` 479 (folga ~20: usar extensões em `HistoryEstadoJanela.kt`, 133 linhas).
- Telas validadas a 360 dp com fonte 2.0× (na Lista, que é o que aparece a 2.0×); botões sem quebrar palavra; acessibilidade sem depender só de cor.
- **Números do Mês de RH inalterados** (teste de caracterização existente continua verde sem edição); banco de horas, ciclos e zeramentos intocáveis (só leitura; **não** chamar `GerenciarCicloBancoHorasUseCase.invoke`, que grava).
- Aparelho do dono = dados reais: backup antes, `adb install -r`, nunca desinstalar.

## Rulings do plano (conferir)

1. **Saldo do ciclo = saldo do período** (`ResumoPeriodo.saldoPeriodoMinutos`, o mesmo cálculo do mês de RH aplicado ao intervalo do ciclo). Para um ciclo fechado com saldo inicial 0, deve **igualar o banco acumulado no último dia do ciclo** que a tela "Histórico de Ciclos" mostra (`calcularSerieBancoHistoricoNoIntervalo(...).values.lastOrNull()`); um teste prova isso. Custo se errado: ciclo cujo saldo inicial ≠ 0 mostraria só o saldo do período, não o banco acumulado.
2. **Intervalo do ciclo:** extrair `calcularPeriodoCicloBanco` do `GraficosViewModel` para função pura reutilizável e fazer os Gráficos usarem a mesma (testes dos Gráficos verdes). Custo se errado: leve mudança no arquivo dos Gráficos.
3. **Exportação CSV** passa a exportar o **período mostrado** (mês de RH ou ciclo) e o nome do arquivo reflete o período. Custo se errado: quem esperava só mês de RH exporta ciclo se estiver nesse modo.
4. **Ciclo atual que termina no futuro NÃO é "previsão"** (`previsao` só vale se o início do período for futuro, como hoje).
5. **Preferência booleana** `historico_resumo_ciclo` (padrão `false` = Mês de RH).

## Review Focus

1. **Mês de RH idêntico** antes/depois (inclusive `HistoryViewModelJanelaTest` "cabecalho com dia de inicio 11…" sem edição).
2. **O ciclo bate com "Histórico de Ciclos"** (Ruling 1) para um ciclo fechado e para o atual.
3. **Sem banco de horas** (`VersaoJornada.temBancoHoras == false`): o seletor não aparece e, com "Ciclo" lembrado, o cartão cai em Mês de RH **sem apagar** a preferência.
4. **Rolar para outro ciclo** troca o cartão (mesma regra do mês de RH visível: só recarrega quando o período muda) e o rótulo.
5. **Saldo inicial indisponível** no modo Ciclo mostra "—" (como no mês de RH), nunca 0.
6. **Troca de emprego** com um sem banco: volta a Mês de RH sem erro; troca de volta restaura a escolha.

## Mapa de arquivos (caminhos relativos a `app/src/main/java/br/com/tlmacedo/meuponto/`; testes em `app/src/test/java/br/com/tlmacedo/meuponto/`; `H` = `presentation/screen/history/`)

| Arquivo | Mudança |
| --- | --- |
| `domain/usecase/banco/PeriodoCicloBanco.kt` (novo), `presentation/screen/graficos/GraficosViewModel.kt` (~l.421) | T1 |
| `domain/repository/PreferenciasRepository.kt` (~l.401), `data/repository/PreferenciasRepositoryImpl.kt` (~l.128, 211, 721), `H/HistoryPreferenciasObservador.kt`, `H/HistoryUiState.kt` | T2 |
| `H/HistoryCicloResumo.kt` (novo), `H/HistoryEstadoJanela.kt`, `H/HistoryViewModel.kt`, `H/HistoryUiState.kt`, `H/HistoryExportador.kt` | T3 |
| `H/HistoryResumoSeletor.kt` (novo), `H/HistoryCorpo.kt` (~l.86-102), `H/HistoryResumoCabecalho.kt` | T4 |

---

### Task 1: período do ciclo como função pura (reuso dos Gráficos)

**Files:** criar `domain/usecase/banco/PeriodoCicloBanco.kt`; alterar `presentation/screen/graficos/GraficosViewModel.kt` (`calcularPeriodoCicloBanco` ~l.421) · Test: `domain/usecase/banco/PeriodoCicloBancoTest.kt` (novo) e os testes existentes dos Gráficos.

**Interfaces — Produces:** `data class PeriodoCicloBanco(val dataInicio: LocalDate, val dataFim: LocalDate)` e `fun periodoDoCicloBanco(dataReferencia: LocalDate, versao: VersaoJornada): PeriodoCicloBanco?` — `null` quando `!versao.temBancoHoras`; senão anda de `versao.dataInicioCicloBancoAtual` para trás ou para a frente pelo período do banco (anos, meses, semanas, dias) até conter `dataReferencia` (mesma lógica de `calcularPeriodoCicloBanco`). `GraficosViewModel` passa a chamá-la e a converter para `PeriodoGraficoUi`, sem mudar comportamento.

- [ ] **Step 1 (testes que falham):** `PeriodoCicloBancoTest`: sem banco → `null`; data dentro do ciclo atual → intervalo do ciclo atual; data antes do início do ciclo atual (ciclo anterior sintetizado, borda de início e de fim: o dia do fim e o dia do início do seguinte); data no futuro (ciclo seguinte); período em meses e em semanas (um caso cada); a função devolve o mesmo intervalo que o `GraficosViewModel` produzia (comparar com os valores esperados dos testes existentes dos Gráficos).
- [ ] **Step 2:** `--tests '*PeriodoCicloBancoTest' --tests '*Graficos*'` → o novo falha (símbolo inexistente). **Step 3:** extrair e ligar os Gráficos. **Step 4:** passam; `compileDebugKotlin` e `compileDebugUnitTestKotlin` ok. **Step 5:** commit `refactor(banco): período do ciclo do banco como função pura reutilizável`.

### Task 2: preferência lembrada "resumo por ciclo"

**Files:** os 4 do mapa · Test: `data/repository/PreferenciasRepositoryCalendarioTest.kt` (ou novo `…ResumoCicloTest`), `H/HistoryPreferenciasObservadorTest.kt`, `HistoryVmHarness.kt` (stub do `observar…` novo).

**Interfaces — Produces:** em `PreferenciasRepository`: `suspend fun isHistoricoResumoCiclo(): Boolean`, `suspend fun definirHistoricoResumoCiclo(ciclo: Boolean)`, `fun observarHistoricoResumoCiclo(): Flow<Boolean>`; chave `booleanPreferencesKey("historico_resumo_ciclo")`, `Defaults.HISTORICO_RESUMO_CICLO = false`. `HistoryUiState.resumoPorCiclo: Boolean = false`; `HistoryPreferenciasObservador` observa e aplica (com `resilienteALeitura`, como a visão do calendário).

- [ ] **Step 1 (testes):** padrão é `false`; `definir` e `observar` fazem round-trip; o observador aplica o valor no estado e, com leitura que falha uma vez, mantém o último valor (padrão do teste existente).
- [ ] **Step 2:** rodar → falham. **Step 3:** implementar seguindo o padrão de `HistoricoVisualizacaoCalendario` (e stubar o `observar` novo no harness). **Step 4:** passam. **Step 5:** commit `feat(historico): preferência lembrada do resumo por ciclo`.

### Task 3: resumo do período visível (mês de RH ou ciclo)

**Files:** criar `H/HistoryCicloResumo.kt`; alterar `H/HistoryViewModel.kt` (`carregarResumoMesRh` ~l.282-306 e chamadores ~215, 239, 345, 369; leitura da versão vigente ~l.174-186), `H/HistoryEstadoJanela.kt` (`comResumoDoMes` ~l.119, `paraNovoEmprego`), `H/HistoryUiState.kt` (`mesRhVisivel`/`resumoEmDia` ~l.429-433), `H/HistoryExportador.kt` · Test: `HistoryViewModelJanelaTest` (caracterização, sem edição), `HistoryResumoEmDiaTest`, `HistoryViewModelFalhaResumoTest`, novo `HistoryCicloResumoTest`, `HistoryEstadoJanelaTest`.

**Interfaces — Consumes:** `periodoDoCicloBanco` (T1), `resumoPorCiclo` (T2), `VersaoJornada.temBancoHoras`/`dataInicioCicloBancoAtual` (versão vigente já lida na troca de emprego).
**Produces:** `HistoryUiState.bancoHorasHabilitado: Boolean`, `HistoryUiState.versaoCiclo` (o que o resolvedor precisar da `VersaoJornada`, mínimo), `val HistoryUiState.periodoResumoVisivel: PeriodoHistorico` (= o ciclo que contém `diaVisivel` quando `resumoPorCiclo && bancoHorasHabilitado` e o resolvedor devolve intervalo; senão `mesRhVisivel`), `val HistoryUiState.resumoEmDia: Boolean` (compara `periodoDoResumo` com `periodoResumoVisivel`), `HistoryUiState.modoResumoEfetivo` (Mês de RH ou Ciclo, já com o fallback). A carga do resumo usa `periodoResumoVisivel` e **recarrega só quando o período muda** (ao rolar ou ao alternar o modo). O resolvedor e a decisão ficam em `H/HistoryCicloResumo.kt` (classe/funções puras), **fora do `HistoryViewModel`** (que não cresce).

- [ ] **Step 1 (testes que falham):** (a) modo Mês de RH → comportamento idêntico ao atual (todos os testes de caracterização do cabeçalho passam **sem edição**); (b) modo Ciclo com banco → o resumo é carregado para o intervalo do ciclo que contém o dia visível e `periodoResumoVisivel` tem esse intervalo; (c) **o Saldo do ciclo fechado com saldo inicial 0 é igual ao banco acumulado no último dia do ciclo** (`calcularSerieBancoHistoricoNoIntervalo(...).values.lastOrNull()`, o número do Histórico de Ciclos); (d) rolar para um dia de outro ciclo recarrega o resumo para o novo ciclo; rolar dentro do mesmo ciclo **não** recarrega (`coVerify(exactly = 1)`); (e) sem banco (`temBancoHoras = false`) com `resumoPorCiclo = true` → `periodoResumoVisivel == mesRhVisivel` e a preferência **não é alterada**; (f) saldo inicial indisponível no modo Ciclo → `saldoInicialIndisponivel` verdadeiro; (g) troca de emprego (A com banco, B sem banco) → B usa Mês de RH, voltar a A restaura "Ciclo"; (h) falha ao carregar o resumo do ciclo → `erroResumo` e limpeza, como no mês de RH; (i) exportar CSV no modo Ciclo exporta os dias do ciclo e o nome do arquivo reflete o intervalo (`nomeArquivoCsv(periodo)`).
- [ ] **Step 2:** rodar `--tests '*HistoryCicloResumoTest' --tests '*HistoryViewModel*' --tests '*HistoryEstadoJanelaTest' --tests '*HistoryResumoEmDiaTest'` → os novos falham. **Step 3:** implementar; ler `temBancoHoras` e `dataInicioCicloBancoAtual` da versão vigente já buscada na troca de emprego (~l.174-186); `HistoryViewModel.kt` ≤ 496 linhas. **Step 4:** passam (inclusive todos os de caracterização sem edição); `check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(historico): resumo do cabeçalho por ciclo do banco`.

### Task 4: seletor e rótulos na UI

**Files:** criar `H/HistoryResumoSeletor.kt`; alterar `H/HistoryCorpo.kt` (~l.86-102, acima do cartão, dentro do `Column` fixo, comum a calendário e Lista), `H/HistoryResumoCabecalho.kt` (título do período e folha de detalhes ~l.243) · Test: `HistoryResumoSeletorTest` (funções puras de rótulo/visibilidade), `HistoryActionTest` se houver ação.

**Interfaces — Produces:** `@Composable fun HistoryResumoSeletor(modoCiclo: Boolean, visivel: Boolean, onSelecionar: (ciclo: Boolean) -> Unit, modifier: Modifier = Modifier)` — controle segmentado Material3 (`SingleChoiceSegmentedButtonRow`, primeiro uso no projeto) com "Mês de RH" e "Ciclo do banco"; selecionado em destaque; só desenhado quando `visivel` (= `bancoHorasHabilitado`); cada botão com `contentDescription`/estado selecionado para o TalkBack; rótulos que quebram só entre palavras (sem cortar a 360 dp/2.0×). `HistoryAction.DefinirResumoCiclo(ciclo: Boolean)` (nome a critério do implementador) grava a preferência via `gravarPreferencia`. No cartão, quando o modo efetivo é Ciclo, o título mostra **"Ciclo do banco"** e o intervalo `dd/MM a dd/MM` (`rotuloIntervalo()`); a folha de detalhes mostra "Ciclo do banco · dd/MM a dd/MM" em vez de "Mês de RH · …". Ciclo atual que termina no futuro **não** vira "previsão".

- [ ] **Step 1 (testes):** função pura de rótulo do cartão (nome e intervalo por modo); `HistoryResumoSeletor` não é desenhado sem banco (função pura de visibilidade); o rótulo da folha de detalhes por modo; ciclo cujo `dataFim` é futuro mas `dataInicio` passado não é previsão.
- [ ] **Step 2:** rodar `--tests '*HistoryResumoSeletorTest' --tests '*HistoryViewModel*'` → falham. **Step 3:** implementar (arquivo novo para o seletor; tokens do tema; `HistoryCorpo.kt` 223 linhas). **Step 4:** passam; `check_tokens.sh` e `check_tamanho_arquivos.sh` ok. **Step 5:** commit `feat(historico): seletor Mês de RH | Ciclo do banco no cabeçalho`.

### Task 5: portão do PR (a)

- [ ] **Step 1:** suíte completa e lint em segundo plano (`:app:testDebugUnitTest :app:lintDebug --continue`), `check_tokens.sh`, `check_tamanho_arquivos.sh`; **esperado 0 falhas**.
- [ ] **Step 2:** revisão ampla do PR (`/code-review`; mexe em período/resumo do Histórico e em preferências, então também testes/falhas silenciosas); corrigir Critical/Important numa rodada única.
- [ ] **Step 3 (aparelho, conectado e desbloqueado):** backup (`tools/db_manage.sh backup`), `adb install -r`; no Histórico: Mês de RH igual ao de antes (Trabalhado 123h47, Saldo +03h49, Pendências 5 em 11/10 a 10/11); alternar para Ciclo e conferir o rótulo do ciclo atual (início em 11/08/2026) e os números contra a tela "Histórico de Ciclos"; rolar para um ciclo anterior e ver o cartão trocar; fechar e reabrir o app (escolha lembrada); Lista com fonte grande (2.0× se possível) com o seletor sem texto cortado.
- [ ] **Step 4:** abrir o PR ("Parte de #99; Closes #99 se a Lista e o calendário cobrirem"), mesclar com permissão, voltar à master, `git pull`, apagar a branch; atualizar `plano-correcoes.md` (C-02 Revisada) e `PLANEJAMENTO.md`; seguir para o PR (b).

## Auto-revisão

- **Cobertura da spec (decisão 1 e minhas decisões):** seletor opção A (T4), ciclo que contém o dia à vista (T3), rótulo `dd/MM a dd/MM` (T4), calendário contínuo e Lista (T4: cabeçalho comum), sem banco (T3/T4), escolha lembrada global (T2), origem do número do ciclo = mesmo cálculo e bate com Histórico de Ciclos (T3 c), dia fora de ciclo → Mês de RH (T1 devolve `null` só sem banco; ciclos retroativos são sintetizados, então sem lacunas; fallback coberto em T3 e), exportação (T3 i).
- **Tipos consistentes:** `PeriodoCicloBanco`/`periodoDoCicloBanco` (T1) usados em T3; `resumoPorCiclo` (T2) usado em T3; `periodoResumoVisivel`/`modoResumoEfetivo` (T3) usados em T4.
- **Proporção:** 5 tarefas; texto = assinaturas, comportamento e testes.
